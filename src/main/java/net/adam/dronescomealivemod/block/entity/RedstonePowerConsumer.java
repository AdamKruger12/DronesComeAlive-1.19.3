package net.adam.dronescomealivemod.block.entity;

import net.minecraft.core.Direction;

public interface RedstonePowerConsumer {
    boolean acceptsWireFrom(Direction side);
    int receiveEnergy(int requested, boolean simulate);
}
