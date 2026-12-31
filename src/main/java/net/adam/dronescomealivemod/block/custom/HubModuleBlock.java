package net.adam.dronescomealivemod.block.custom;

import net.adam.dronescomealivemod.block.entity.HubModuleBlockEntity;
import net.adam.dronescomealivemod.block.entity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.adam.dronescomealivemod.menu.ModuleFilterMenu;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * A module that plugs into a Drone Hub's side connectors, directly or through other modules. Its own left and right
 * sides are connectors too, so modules can be chained. Export and import modules have a pipe socket on the front.
 */
public class HubModuleBlock extends BaseEntityBlock {
    public enum ModuleType {
        /** Pushes items from the hub's storage into the pipe on its front. */
        EXPORT,
        /** Pulls items from inventories on its front pipe into the hub's storage. */
        IMPORT,
        /** An extra landing pad, so more drones can dock at once. */
        DOCK,
        /** A lever that recalls every drone of the area to dock and unload. */
        OVERRIDE;

        public boolean hasPipeSocket() {
            return this == EXPORT || this == IMPORT;
        }
    }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");

    private static final Map<Direction, VoxelShape> SHAPES = HorizontalShapes.fromNorth(new double[][]{
            {0, 0, 0, 16, 12, 16},
            {3, 12, 3, 13, 12.5, 13}});

    private final ModuleType type;

    public HubModuleBlock(ModuleType type, Properties properties) {
        super(properties);
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CONNECTED, false));
    }

    public ModuleType getType() {
        return this.type;
    }

    @Nullable
    public static ModuleType typeAt(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof HubModuleBlock module ? module.type : null;
    }

    /** Whether a module sits at {@code pos} with its connector sides along the axis perpendicular to {@code facingAxis}. */
    public static boolean isModuleOnAxis(BlockGetter level, BlockPos pos, Direction.Axis facingAxis) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof HubModuleBlock && state.getValue(FACING).getAxis() == facingAxis;
    }

    /** Whether a pipe on the given side of this module plugs into its socket. */
    public boolean acceptsPipe(BlockState state, Direction side) {
        return this.type.hasPipeSocket() && state.getValue(FACING) == side;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        // Holding a block (a pipe or another module) places it against the module instead of opening the filter.
        if (!this.type.hasPipeSocket() || player.getItemInHand(hand).getItem() instanceof BlockItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HubModuleBlockEntity) {
            NetworkHooks.openScreen((ServerPlayer) player, new SimpleMenuProvider(
                    (id, inventory, p) -> new ModuleFilterMenu(id, inventory, pos), this.getName()), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CONNECTED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new HubModuleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(@NotNull Level level, @NotNull BlockState state,
                                                                            @NotNull BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.HUB_MODULE.get(), HubModuleBlockEntity::serverTick);
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull VoxelShape getShape(BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos, @NotNull CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
