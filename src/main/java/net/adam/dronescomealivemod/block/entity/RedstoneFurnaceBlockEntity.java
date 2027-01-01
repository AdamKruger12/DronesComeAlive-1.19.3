package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.RedstoneFurnaceBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RedstoneFurnaceBlockEntity extends BlockEntity implements RedstonePowerConsumer {
    public static final int ENERGY_PER_TICK = 10;
    public static final int SMELT_TICKS = 400;
    private final SimpleContainer inventory = new SimpleContainer(2);
    private int energy;
    private int progress;
    private ItemStack progressInput = ItemStack.EMPTY;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> energy;
                case 2 -> getBlockState().getValue(RedstoneFurnaceBlock.ACTIVE) ? ENERGY_PER_TICK : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public RedstoneFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REDSTONE_FURNACE.get(), pos, state);
        this.inventory.addListener(container -> this.setChanged());
    }

    public SimpleContainer getInventory() {
        return this.inventory;
    }

    public ContainerData getData() {
        return this.data;
    }

    @Nullable
    private SmeltingRecipe recipe() {
        return this.level == null ? null : this.level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, this.inventory, this.level).orElse(null);
    }

    private ItemStack result() {
        SmeltingRecipe recipe = this.recipe();
        return recipe == null ? ItemStack.EMPTY : recipe.assemble(this.inventory, this.level.registryAccess());
    }

    private boolean canWork(ItemStack result) {
        ItemStack output = this.inventory.getItem(1);
        return !result.isEmpty() && (output.isEmpty()
                ? result.getCount() <= result.getMaxStackSize()
                : ItemStack.isSameItemSameTags(output, result)
                    && output.getCount() + result.getCount() <= output.getMaxStackSize());
    }

    @Override
    public boolean acceptsWireFrom(Direction side) {
        return RedstoneFurnaceBlock.acceptsWireFrom(this.getBlockState(), side);
    }

    @Override
    public int receiveEnergy(int requested, boolean simulate) {
        if (requested <= 0 || !this.canWork(this.result())) {
            return 0;
        }
        int received = Math.min(requested, ENERGY_PER_TICK - this.energy);
        if (!simulate && received > 0) {
            this.energy += received;
            this.setChanged();
        }
        return received;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RedstoneFurnaceBlockEntity furnace) {
        ItemStack input = furnace.inventory.getItem(0);
        if (!ItemStack.isSameItemSameTags(input, furnace.progressInput)) {
            furnace.progress = 0;
            furnace.progressInput = input.copyWithCount(1);
            furnace.setChanged();
        }
        ItemStack result = furnace.result();
        boolean canWork = furnace.canWork(result);
        if (canWork && furnace.energy < ENERGY_PER_TICK) {
            Direction back = state.getValue(RedstoneFurnaceBlock.FACING).getOpposite();
            for (Direction side : new Direction[]{back, Direction.DOWN}) {
                for (CopperWireNetwork.Route route : CopperWireNetwork.findBatteries(level, pos.relative(side))) {
                    int amount = CopperWireNetwork.extract(level, route, ENERGY_PER_TICK - furnace.energy);
                    if (amount > 0) {
                        furnace.receiveEnergy(amount, false);
                    }
                    if (furnace.energy == ENERGY_PER_TICK) {
                        break;
                    }
                }
                if (furnace.energy == ENERGY_PER_TICK) {
                    break;
                }
            }
        }
        boolean working = canWork && furnace.energy >= ENERGY_PER_TICK;
        if (working) {
            furnace.energy -= ENERGY_PER_TICK;
            if (++furnace.progress >= SMELT_TICKS) {
                ItemStack output = furnace.inventory.getItem(1);
                if (output.isEmpty()) {
                    furnace.inventory.setItem(1, result);
                } else {
                    output.grow(result.getCount());
                }
                furnace.inventory.removeItem(0, 1);
                furnace.progress = 0;
                level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.7F, 1.5F);
            }
            furnace.setChanged();
        }
        if (state.getValue(RedstoneFurnaceBlock.ACTIVE) != working) {
            level.setBlock(pos, state.setValue(RedstoneFurnaceBlock.ACTIVE, working), Block.UPDATE_ALL);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RedstoneFurnaceBlockEntity furnace) {
        if (state.getValue(RedstoneFurnaceBlock.ACTIVE) && level.random.nextInt(50) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.5F, 1.0F, false);
        }
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.inventory.setItem(0, ItemStack.of(tag.getCompound("Input")));
        this.inventory.setItem(1, ItemStack.of(tag.getCompound("Output")));
        this.progressInput = ItemStack.of(tag.getCompound("ProgressInput"));
        this.progress = Mth.clamp(tag.getInt("Progress"), 0, SMELT_TICKS - 1);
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
