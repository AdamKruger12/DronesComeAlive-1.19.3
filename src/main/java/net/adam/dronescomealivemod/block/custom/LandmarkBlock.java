package net.adam.dronescomealivemod.block.custom;

import net.adam.dronescomealivemod.block.entity.LandmarkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Area marker. Place landmarks on the corners of a rectangle (and optionally one straight above or below a corner to give
 * the area height), then right-click any of them to link them and show the area outline. Right-click again to unlink.
 * Like a torch it stands on the floor or mounts on a wall; either way the lamp sits at the block centre so outlines line up.
 */
public class LandmarkBlock extends BaseEntityBlock {
    public static final int MAX_LINK_DISTANCE = 64;
    /** UP = standing on the floor; a horizontal direction = mounted on a wall, pointing away from it. */
    public static final DirectionProperty FACING = DirectionProperty.create("facing", direction -> direction != Direction.DOWN);
    private static final VoxelShape STANDING_SHAPE = Block.box(5, 0, 5, 11, 12.5, 11);
    private static final Map<Direction, VoxelShape> WALL_SHAPES = HorizontalShapes.fromNorth(new double[][]{
            {6.5, 5.5, 6.5, 9.5, 12.5, 16}});

    public LandmarkBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Direction clicked = context.getClickedFace();
        if (clicked != Direction.DOWN) {
            BlockState preferred = defaultBlockState().setValue(FACING, clicked);
            if (preferred.canSurvive(level, pos)) {
                return preferred;
            }
        }
        for (Direction looking : context.getNearestLookingDirections()) {
            BlockState state = defaultBlockState().setValue(FACING, looking == Direction.DOWN ? Direction.UP : looking.getOpposite());
            if (looking != Direction.UP && state.canSurvive(level, pos)) {
                return state;
            }
        }
        return null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, @NotNull LevelReader level, @NotNull BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        return facing == Direction.UP
                ? canSupportCenter(level, support, Direction.UP)
                : level.getBlockState(support).isFaceSturdy(level, support, facing);
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState updateShape(BlockState state, @NotNull Direction direction, @NotNull BlockState neighborState,
                                           @NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockPos neighborPos) {
        if (direction == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(level.getBlockEntity(pos) instanceof LandmarkBlockEntity landmark)) {
            return InteractionResult.PASS;
        }
        if (landmark.isLinked()) {
            unlinkArea(level, landmark);
            player.displayClientMessage(Component.translatable("message.dronescomealivemod.landmark_unlinked"), true);
            level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.5F, 1.8F);
            return InteractionResult.CONSUME;
        }

        LandmarkBlockEntity linked = linkArea(level, pos);
        if (linked == null) {
            player.displayClientMessage(Component.translatable("message.dronescomealivemod.landmark_missing", MAX_LINK_DISTANCE), true);
            return InteractionResult.CONSUME;
        }
        BlockPos min = linked.getAreaMin();
        BlockPos max = linked.getAreaMax();
        player.displayClientMessage(Component.translatable("message.dronescomealivemod.landmark_linked",
                max.getX() - min.getX() + 1, max.getY() - min.getY() + 1, max.getZ() - min.getZ() + 1), true);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.5F, 1.8F);
        return InteractionResult.CONSUME;
    }

    /**
     * Links the area that the landmark at {@code pos} belongs to, using only landmarks that aren't already linked, and
     * returns the clicked landmark, which then draws the outline; null if the landmarks don't form an area.
     */
    @Nullable
    public static LandmarkBlockEntity linkArea(Level level, BlockPos pos) {
        BlockPos corner = findCorner(level, pos);
        if (corner == null) {
            return null;
        }
        BlockPos alongX = findLandmarkAlong(level, corner, Direction.Axis.X);
        BlockPos alongZ = findLandmarkAlong(level, corner, Direction.Axis.Z);

        // Three landmarks in an L are enough; a fourth on the opposite corner is optional.
        List<BlockPos> landmarks = new ArrayList<>(List.of(corner, alongX, alongZ));
        BlockPos oppositeCorner = new BlockPos(alongX.getX(), corner.getY(), alongZ.getZ());
        if (isFreeLandmark(level, oppositeCorner)) {
            landmarks.add(oppositeCorner);
        }
        // Height is optional: a landmark straight above or below any corner sets it.
        BlockPos heightMarker = null;
        for (BlockPos base : List.of(corner, alongX, alongZ, oppositeCorner)) {
            heightMarker = findLandmarkAlong(level, base, Direction.Axis.Y);
            if (heightMarker != null) {
                landmarks.add(heightMarker);
                break;
            }
        }
        if (!landmarks.contains(pos)) {
            return null;
        }

        int minY = heightMarker != null ? Math.min(corner.getY(), heightMarker.getY()) : corner.getY();
        int maxY = heightMarker != null ? Math.max(corner.getY(), heightMarker.getY()) : corner.getY();
        BlockPos min = new BlockPos(Math.min(corner.getX(), alongX.getX()), minY, Math.min(corner.getZ(), alongZ.getZ()));
        BlockPos max = new BlockPos(Math.max(corner.getX(), alongX.getX()), maxY, Math.max(corner.getZ(), alongZ.getZ()));

        for (BlockPos landmarkPos : landmarks) {
            if (level.getBlockEntity(landmarkPos) instanceof LandmarkBlockEntity other) {
                other.link(min, max, landmarks, landmarkPos.equals(pos));
            }
        }
        return level.getBlockEntity(pos) instanceof LandmarkBlockEntity clicked ? clicked : null;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, @NotNull Level level, @NotNull BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LandmarkBlockEntity landmark && landmark.isLinked()) {
            unlinkArea(level, landmark);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    private static void unlinkArea(Level level, LandmarkBlockEntity landmark) {
        for (BlockPos other : List.copyOf(landmark.getLinked())) {
            if (level.getBlockEntity(other) instanceof LandmarkBlockEntity otherLandmark) {
                otherLandmark.unlink();
            }
        }
        landmark.unlink();
    }

    /**
     * The corner where the area's X and Z edges meet: the clicked landmark itself, or one of its straight-line neighbours
     * (so clicking the end of an L or the height marker on top still works).
     */
    @Nullable
    private static BlockPos findCorner(Level level, BlockPos clicked) {
        List<BlockPos> candidates = new ArrayList<>();
        candidates.add(clicked);
        for (Direction.Axis axis : Direction.Axis.values()) {
            BlockPos neighbour = findLandmarkAlong(level, clicked, axis);
            if (neighbour != null) {
                candidates.add(neighbour);
            }
        }
        for (BlockPos candidate : candidates) {
            if (findLandmarkAlong(level, candidate, Direction.Axis.X) != null && findLandmarkAlong(level, candidate, Direction.Axis.Z) != null) {
                return candidate;
            }
        }
        return null;
    }

    /** The nearest unlinked landmark in a straight line from {@code from} along {@code axis}, in either direction. */
    @Nullable
    private static BlockPos findLandmarkAlong(Level level, BlockPos from, Direction.Axis axis) {
        Direction positive = Direction.get(Direction.AxisDirection.POSITIVE, axis);
        for (int distance = 1; distance <= MAX_LINK_DISTANCE; distance++) {
            for (int sign : new int[]{1, -1}) {
                BlockPos candidate = from.relative(positive, sign * distance);
                if (isFreeLandmark(level, candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    /** Landmarks already part of a linked area are left alone, so a neighbouring area can't steal them. */
    private static boolean isFreeLandmark(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof LandmarkBlock
                && !(level.getBlockEntity(pos) instanceof LandmarkBlockEntity landmark && landmark.isLinked());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new LandmarkBlockEntity(pos, state);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        Direction facing = state.getValue(FACING);
        return facing == Direction.UP ? STANDING_SHAPE : WALL_SHAPES.get(facing);
    }
}
