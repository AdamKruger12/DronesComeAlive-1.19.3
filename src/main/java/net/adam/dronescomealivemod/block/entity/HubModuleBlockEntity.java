package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.DroneHubBlock;
import net.adam.dronescomealivemod.block.custom.HubModuleBlock;
import net.adam.dronescomealivemod.block.custom.TransportPipeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.InvWrapper;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Finds the hub a module is plugged into and, for export/import modules, moves items through the pipe on its front.
 * Export/import modules carry an item filter: up to {@link #FILTER_SLOTS} blueprint items and an allow/block switch.
 */
public class HubModuleBlockEntity extends BlockEntity {
    public static final int FILTER_SLOTS = 16;
    // Creative pipes are instant: export/import modules move up to a full stack every tick.
    private static final int MAX_PIPES = 1024;

    @Nullable
    private BlockPos hubPos;
    // Blueprints: single-item copies that only describe what to filter; they're never real items.
    private final SimpleContainer filter = new SimpleContainer(FILTER_SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            HubModuleBlockEntity.this.setChanged();
        }
    };
    // Allow mode lets only the blueprinted items through; block mode lets everything else through.
    private boolean allowList;

    /**
     * Something on a module's pipe network that holds items: a chest-like block, or another hub's storage reached
     * through one of its modules. Another hub only hands items out through an export module and only takes them in
     * through an import module, and that module's filter applies.
     */
    public record Endpoint(IItemHandler handler, Predicate<ItemStack> filter, boolean canInsert, boolean canExtract) {
    }

    public HubModuleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HUB_MODULE.get(), pos, state);
    }

    public Container getFilter() {
        return this.filter;
    }

    public boolean isAllowList() {
        return this.allowList;
    }

    public void setAllowList(boolean allowList) {
        this.allowList = allowList;
        this.setChanged();
    }

    /** Whether the filter lets this item through. An empty block list passes everything; an empty allow list nothing. */
    public boolean passes(ItemStack stack) {
        for (int slot = 0; slot < FILTER_SLOTS; slot++) {
            if (ItemStack.isSameItem(this.filter.getItem(slot), stack)) {
                return this.allowList;
            }
        }
        return !this.allowList;
    }

    public boolean isImport() {
        return this.getBlockState().getBlock() instanceof HubModuleBlock block && block.getType() == HubModuleBlock.ModuleType.IMPORT;
    }

    /** Everything that holds items on the pipe in front of this module, except the storage of {@code ownHub}. */
    public List<Endpoint> pipeNetwork(BlockPos ownHub) {
        BlockState state = this.getBlockState();
        if (this.level == null || !(state.getBlock() instanceof HubModuleBlock block) || !block.getType().hasPipeSocket()) {
            return List.of();
        }
        return findInventories(this.level, this.worldPosition.relative(state.getValue(HubModuleBlock.FACING)), ownHub);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.allowList = tag.getBoolean("AllowList");
        NonNullList<ItemStack> items = NonNullList.withSize(FILTER_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag.getCompound("Filter"), items);
        for (int slot = 0; slot < FILTER_SLOTS; slot++) {
            this.filter.setItem(slot, items.get(slot));
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("AllowList", this.allowList);
        NonNullList<ItemStack> items = NonNullList.withSize(FILTER_SLOTS, ItemStack.EMPTY);
        for (int slot = 0; slot < FILTER_SLOTS; slot++) {
            items.set(slot, this.filter.getItem(slot));
        }
        tag.put("Filter", ContainerHelper.saveAllItems(new CompoundTag(), items));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HubModuleBlockEntity module) {
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) {
            module.hubPos = findHub(level, pos, state);
            boolean connected = module.hubPos != null;
            if (state.getValue(HubModuleBlock.CONNECTED) != connected) {
                level.setBlock(pos, state.setValue(HubModuleBlock.CONNECTED, connected), Block.UPDATE_ALL);
            }
        }
        if (module.hubPos == null || !(state.getBlock() instanceof HubModuleBlock block) || !block.getType().hasPipeSocket()
                || !(level.getBlockEntity(module.hubPos) instanceof DroneHubBlockEntity hub)) {
            return;
        }
        List<Endpoint> network = module.pipeNetwork(module.hubPos);
        if (network.isEmpty()) {
            return; // No storage on the pipe: nothing to do.
        }
        IItemHandler storage = new InvWrapper(hub.getStorage());
        boolean export = block.getType() == HubModuleBlock.ModuleType.EXPORT;
        for (Endpoint endpoint : network) {
            if (export ? !endpoint.canInsert() : !endpoint.canExtract()) {
                continue;
            }
            Predicate<ItemStack> filter = stack -> module.passes(stack) && endpoint.filter().test(stack);
            boolean moved = export
                    ? transferOneStack(storage, List.of(endpoint.handler()), filter)
                    : transferOneStack(endpoint.handler(), List.of(storage), filter);
            if (moved) {
                break;
            }
        }
    }

    /** Walks along the module chain on this module's connector axis until it reaches a hub that accepts the chain. */
    @Nullable
    private static BlockPos findHub(Level level, BlockPos pos, BlockState state) {
        Direction.Axis axis = state.getValue(HubModuleBlock.FACING).getAxis();
        Direction facing = state.getValue(HubModuleBlock.FACING);
        for (Direction side : new Direction[]{facing.getClockWise(), facing.getCounterClockWise()}) {
            BlockPos next = pos;
            for (int i = 0; i < DroneHubBlockEntity.MAX_MODULES_PER_SIDE; i++) {
                next = next.relative(side);
                BlockState nextState = level.getBlockState(next);
                if (nextState.getBlock() instanceof DroneHubBlock) {
                    if (nextState.getValue(DroneHubBlock.FACING).getAxis() == axis) {
                        return next;
                    }
                    break;
                }
                if (!HubModuleBlock.isModuleOnAxis(level, next, axis)) {
                    break;
                }
            }
        }
        return null;
    }

    /** Every inventory touching the pipe network that starts at {@code start}, other hubs included. */
    private static List<Endpoint> findInventories(Level level, BlockPos start, BlockPos ownHub) {
        List<Endpoint> found = new ArrayList<>();
        if (!(level.getBlockState(start).getBlock() instanceof TransportPipeBlock)) {
            return found;
        }
        Set<BlockPos> visited = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);
        while (!queue.isEmpty() && visited.size() < MAX_PIPES) {
            BlockPos pipe = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos neighbour = pipe.relative(direction);
                if (!level.isLoaded(neighbour) || visited.contains(neighbour)) {
                    continue;
                }
                BlockState neighbourState = level.getBlockState(neighbour);
                if (neighbourState.getBlock() instanceof TransportPipeBlock) {
                    visited.add(neighbour);
                    queue.add(neighbour);
                } else if (neighbourState.getBlock() instanceof HubModuleBlock moduleBlock) {
                    // Another hub's export/import module with its socket on this pipe: share that hub's storage.
                    visited.add(neighbour);
                    if (moduleBlock.getType().hasPipeSocket() && neighbourState.getValue(HubModuleBlock.FACING) == direction.getOpposite()
                            && level.getBlockEntity(neighbour) instanceof HubModuleBlockEntity other && other.hubPos != null
                            && !other.hubPos.equals(ownHub) && level.getBlockEntity(other.hubPos) instanceof DroneHubBlockEntity otherHub) {
                        boolean exports = moduleBlock.getType() == HubModuleBlock.ModuleType.EXPORT;
                        found.add(new Endpoint(new InvWrapper(otherHub.getStorage()), other::passes, !exports, exports));
                    }
                } else if (!(neighbourState.getBlock() instanceof DroneHubBlock)) {
                    BlockEntity blockEntity = level.getBlockEntity(neighbour);
                    if (blockEntity != null) {
                        blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).ifPresent(handler -> {
                            if (found.stream().noneMatch(endpoint -> endpoint.handler() == handler)) {
                                found.add(new Endpoint(handler, stack -> true, true, true));
                            }
                        });
                        visited.add(neighbour);
                    }
                }
            }
        }
        return found;
    }

    /**
     * Moves the first stack from {@code source} that the filter lets through and that fits somewhere in {@code targets}.
     * Returns true if anything moved.
     */
    private static boolean transferOneStack(IItemHandler source, List<IItemHandler> targets, Predicate<ItemStack> filter) {
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, 64, true);
            if (available.isEmpty() || !filter.test(available)) {
                continue;
            }
            for (IItemHandler target : targets) {
                if (target == source) {
                    continue;
                }
                ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, available.copy(), true);
                int moved = available.getCount() - remainder.getCount();
                if (moved > 0) {
                    ItemStack extracted = source.extractItem(slot, moved, false);
                    ItemStack leftOver = ItemHandlerHelper.insertItemStacked(target, extracted, false);
                    if (!leftOver.isEmpty()) {
                        source.insertItem(slot, leftOver, false);
                    }
                    return true;
                }
            }
        }
        return false;
    }
}
