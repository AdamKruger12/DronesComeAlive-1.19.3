package net.adam.dronescomealivemod.block.entity;

import net.adam.dronescomealivemod.block.custom.CopperWireBlock;
import net.adam.dronescomealivemod.block.custom.RedstoneBatteryBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CopperWireBlockEntity extends BlockEntity {
    public static final int MAX_FE_PER_TICK = 40;
    private long transferTick = Long.MIN_VALUE;
    private int transferred;

    public CopperWireBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COPPER_WIRE.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        BlockState state = this.getBlockState();
        for (Direction side : new Direction[]{Direction.UP, Direction.DOWN}) {
            if (state.getValue(CopperWireBlock.PROPERTY_BY_DIRECTION.get(side))
                    && this.level.getBlockState(this.worldPosition.relative(side)).getBlock() instanceof RedstoneBatteryBlock) {
                this.level.scheduleTick(this.worldPosition, state.getBlock(), 1);
                break;
            }
        }
    }

    public int currentTransfer(long tick) {
        return this.transferTick == tick ? this.transferred : 0;
    }

    public int recentTransfer(long tick) {
        return this.transferTick == tick || this.transferTick == tick - 1 ? this.transferred : 0;
    }

    public void addTransfer(long tick, int amount) {
        this.transferred = this.currentTransfer(tick) + amount;
        this.transferTick = tick;
    }
}
