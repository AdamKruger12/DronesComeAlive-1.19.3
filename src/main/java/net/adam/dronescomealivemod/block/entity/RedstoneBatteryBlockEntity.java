package net.adam.dronescomealivemod.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.energy.EnergyStorage;
import org.jetbrains.annotations.NotNull;

public class RedstoneBatteryBlockEntity extends BlockEntity {
    public static final int CAPACITY = 5_000;
    private final EnergyStorage energy = new EnergyStorage(CAPACITY, CAPACITY, CAPACITY) {
        @Override
        public int receiveEnergy(int amount, boolean simulate) {
            int received = super.receiveEnergy(amount, simulate);
            if (!simulate && received > 0) {
                RedstoneBatteryBlockEntity.this.setChanged();
            }
            return received;
        }

        @Override
        public int extractEnergy(int amount, boolean simulate) {
            int extracted = super.extractEnergy(amount, simulate);
            if (!simulate && extracted > 0) {
                RedstoneBatteryBlockEntity.this.setChanged();
            }
            return extracted;
        }
    };

    public RedstoneBatteryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.REDSTONE_BATTERY.get(), pos, state);
    }

    public int getEnergyStored() {
        return this.energy.getEnergyStored();
    }

    public int receiveEnergy(int amount, boolean simulate) {
        return this.energy.receiveEnergy(amount, simulate);
    }

    public int extractEnergy(int amount, boolean simulate) {
        return this.energy.extractEnergy(amount, simulate);
    }

    @Override
    public void load(@NotNull CompoundTag tag) {
        super.load(tag);
        this.energy.deserializeNBT(net.minecraft.nbt.IntTag.valueOf(Mth.clamp(tag.getInt("Energy"), 0, CAPACITY)));
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("Energy", this.getEnergyStored());
    }
}
