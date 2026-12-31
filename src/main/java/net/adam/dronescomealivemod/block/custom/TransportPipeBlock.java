package net.adam.dronescomealivemod.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import org.jetbrains.annotations.NotNull;

/**
 * Creative Transport Pipe: a see-through tube that links export/import module sockets to inventories. It only carries
 * items when a module drives it; on its own it does nothing.
 */
public class TransportPipeBlock extends PipeBlock {
    public TransportPipeBlock(Properties properties) {
        super(0.25F, properties);
        BlockState state = stateDefinition.any();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction),
                    connectsTo(context.getLevel(), context.getClickedPos().relative(direction), direction));
        }
        return state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull Direction direction, @NotNull BlockState neighbourState,
                                           @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighbourPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), connectsTo(level, neighbourPos, direction));
    }

    /** Whether a pipe connects towards the block at {@code neighbourPos}, which lies in {@code direction} from the pipe. */
    private static boolean connectsTo(BlockGetter level, BlockPos neighbourPos, Direction direction) {
        BlockState neighbour = level.getBlockState(neighbourPos);
        if (neighbour.getBlock() instanceof TransportPipeBlock) {
            return true;
        }
        if (neighbour.getBlock() instanceof HubModuleBlock module) {
            return module.acceptsPipe(neighbour, direction.getOpposite());
        }
        if (neighbour.getBlock() instanceof DroneHubBlock) {
            return false;
        }
        BlockEntity blockEntity = level.getBlockEntity(neighbourPos);
        return blockEntity != null && blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, direction.getOpposite()).isPresent();
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean skipRendering(@NotNull BlockState state, @NotNull BlockState neighbour, @NotNull Direction direction) {
        return false;
    }

    @Override
    public boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }
}
