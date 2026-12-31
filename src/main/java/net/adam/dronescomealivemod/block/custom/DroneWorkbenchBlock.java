package net.adam.dronescomealivemod.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Decorative drone workbench. The model (models/block/drone_workbench.json) is built facing north, with the pegboard at
 * the back; the block turns to face the player who places it.
 */
public class DroneWorkbenchBlock extends HorizontalDirectionalBlock {
    // Outline/collision boxes for the north-facing model, in pixels: {minX, minY, minZ, maxX, maxY, maxZ}.
    private static final double[][] NORTH_BOXES = {
            {0, 11, 0, 16, 13, 16},   // tabletop
            {1, 0, 1, 3, 11, 3}, {13, 0, 1, 15, 11, 3}, {1, 0, 13, 3, 11, 15}, {13, 0, 13, 15, 11, 15}, // legs
            {2, 3, 2, 14, 4, 14},     // shelf
            {0.5, 13, 15, 15.5, 16, 16}, // pegboard (clipped to the block height)
            {6, 13, 5, 10, 15, 9},    // drone on the table
    };
    private static final Map<Direction, VoxelShape> SHAPES = HorizontalShapes.fromNorth(NORTH_BOXES);

    public DroneWorkbenchBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }
}
