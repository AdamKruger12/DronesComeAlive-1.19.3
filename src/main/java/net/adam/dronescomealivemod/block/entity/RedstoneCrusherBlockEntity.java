package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.ModBlocks;
import net.adam.dronescomealivemod.block.custom.RedstoneCrusherBlock;
import net.adam.dronescomealivemod.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RedstoneCrusherBlockEntity extends BlockEntity implements RedstonePowerConsumer {
    public static final int ENERGY_PER_TICK = 20;
    public static final int CRUSH_TICKS = 400;
    private final SimpleContainer inventory = new SimpleContainer(2);
    private int energy;
    private int progress;
    private long lastEnergyReceived = Long.MIN_VALUE;
    private ItemStack progressInput = ItemStack.EMPTY;
    private int animationTick;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> energy;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public RedstoneCrusherBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REDSTONE_CRUSHER.get(), pos, state);
        this.inventory.addListener(container -> this.setChanged());
    }

    public SimpleContainer getInventory() {
        return this.inventory;
    }

    public ContainerData getData() {
        return this.data;
    }

    public float getAnimation(float partialTick) {
        return (this.animationTick + (this.getBlockState().getValue(RedstoneCrusherBlock.ACTIVE) ? partialTick : 0)) / 20.0F;
    }

    @Nullable
    public static Item dustFor(ItemStack stack) {
        if (stack.is(Items.IRON_ORE) || stack.is(Items.DEEPSLATE_IRON_ORE) || stack.is(Items.RAW_IRON)) {
            return ModItems.IRON_DUST.get();
        }
        if (stack.is(Items.GOLD_ORE) || stack.is(Items.DEEPSLATE_GOLD_ORE)
                || stack.is(Items.NETHER_GOLD_ORE) || stack.is(Items.RAW_GOLD)) {
            return ModItems.GOLD_DUST.get();
        }
        if (stack.is(Items.COPPER_ORE) || stack.is(Items.DEEPSLATE_COPPER_ORE) || stack.is(Items.RAW_COPPER)) {
            return ModItems.COPPER_DUST.get();
        }
        if (stack.is(ModBlocks.TITANIUM_ORE_BLOCK.get().asItem()) || stack.is(ModItems.TITANIUM_ORE.get())) {
            return ModItems.TITANIUM_DUST.get();
        }
        return null;
    }

    private boolean canWork() {
        Item dust = dustFor(this.inventory.getItem(0));
        ItemStack output = this.inventory.getItem(1);
        return dust != null && (output.isEmpty() || (output.is(dust) && output.getCount() <= output.getMaxStackSize() - 3));
    }

    @Override
    public boolean acceptsWireFrom(Direction side) {
        return RedstoneCrusherBlock.acceptsWireFrom(this.getBlockState(), side);
    }

    @Override
    public int receiveEnergy(int requested, boolean simulate) {
        if (!this.canWork() || requested <= 0) {
            return 0;
        }
        int received = Math.min(requested, ENERGY_PER_TICK - this.energy);
        if (!simulate && received > 0) {
            this.energy += received;
            if (this.level != null) {
                this.lastEnergyReceived = this.level.getGameTime();
            }
            this.setChanged();
        }
        return received;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RedstoneCrusherBlockEntity crusher) {
        ItemStack input = crusher.inventory.getItem(0);
        if (!ItemStack.isSameItemSameTags(input, crusher.progressInput)) {
            crusher.progress = 0;
            crusher.progressInput = input.copyWithCount(1);
            crusher.setChanged();
        }
        boolean canWork = crusher.canWork();
        if (canWork && crusher.energy < ENERGY_PER_TICK) {
            Direction back = state.getValue(RedstoneCrusherBlock.FACING).getOpposite();
            for (Direction side : new Direction[]{back, Direction.DOWN}) {
                for (CopperWireNetwork.Route route : CopperWireNetwork.findBatteries(level, pos.relative(side))) {
                    int amount = CopperWireNetwork.extract(level, route, ENERGY_PER_TICK - crusher.energy);
                    if (amount > 0) {
                        crusher.receiveEnergy(amount, false);
                    }
                    if (crusher.energy == ENERGY_PER_TICK) {
                        break;
                    }
                }
                if (crusher.energy == ENERGY_PER_TICK) {
                    break;
                }
            }
        }
        boolean working = canWork && crusher.energy >= ENERGY_PER_TICK;
        boolean active = canWork && (working || crusher.lastEnergyReceived >= level.getGameTime() - 1);
        if (working) {
            crusher.energy -= ENERGY_PER_TICK;
            crusher.progress++;
            if (crusher.progress >= CRUSH_TICKS) {
                Item dust = dustFor(input);
                int count = level.random.nextInt(20) == 0 ? 3 : 2;
                ItemStack output = crusher.inventory.getItem(1);
                if (output.isEmpty()) {
                    crusher.inventory.setItem(1, new ItemStack(dust, count));
                } else {
                    output.grow(count);
                }
                crusher.inventory.removeItem(0, 1);
                crusher.progress = 0;
            }
            crusher.setChanged();
        }
        if (state.getValue(RedstoneCrusherBlock.ACTIVE) != active) {
            level.setBlock(pos, state.setValue(RedstoneCrusherBlock.ACTIVE, active), Block.UPDATE_ALL);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RedstoneCrusherBlockEntity crusher) {
        if (state.getValue(RedstoneCrusherBlock.ACTIVE)) {
            crusher.animationTick++;
            if (crusher.animationTick % 20 == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.CHAIN_HIT, SoundSource.BLOCKS, 0.35F, 0.8F, false);
            }
            if (crusher.animationTick % 40 == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.35F, 0.7F, false);
            }
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.inventory.setItem(0, ItemStack.of(tag.getCompound("Input")));
        this.inventory.setItem(1, ItemStack.of(tag.getCompound("Output")));
        this.progressInput = ItemStack.of(tag.getCompound("ProgressInput"));
        this.progress = Mth.clamp(tag.getInt("Progress"), 0, CRUSH_TICKS - 1);
        this.energy = Mth.clamp(tag.getInt("Energy"), 0, ENERGY_PER_TICK);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Input", this.inventory.getItem(0).save(new CompoundTag()));
        tag.put("Output", this.inventory.getItem(1).save(new CompoundTag()));
        tag.put("ProgressInput", this.progressInput.save(new CompoundTag()));
        tag.putInt("Progress", this.progress);
        tag.putInt("Energy", this.energy);
    }
}
