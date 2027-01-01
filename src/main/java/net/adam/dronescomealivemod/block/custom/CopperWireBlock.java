package net.adam.dronescomealivemod.block.custom;

import net.adam.dronescomealivemod.block.entity.CopperWireBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CopperWireBlock extends PipeBlock implements EntityBlock {
    private static final String LAST_SHOCK = "dronescomealivemod:last_wire_shock";

    public CopperWireBlock(Properties properties) {
        super(0.125F, properties);
        BlockState state = this.stateDefinition.any();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), false);
        }
        this.registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = this.defaultBlockState();
        for (Direction direction : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction),
                    connectsTo(context.getLevel(), context.getClickedPos().relative(direction), direction));
        }
        return state;
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull BlockState updateShape(@NotNull BlockState state, @NotNull Direction direction,
                                           @NotNull BlockState neighbourState, @NotNull LevelAccessor level,
                                           @NotNull BlockPos pos, @NotNull BlockPos neighbourPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), connectsTo(level, neighbourPos, direction));
    }

    private static boolean connectsTo(BlockGetter level, BlockPos pos, Direction direction) {
        BlockState neighbour = level.getBlockState(pos);
        if (neighbour.getBlock() instanceof CopperWireBlock) {
            return true;
        }
        if (neighbour.getBlock() instanceof RedstoneBatteryBlock) {
            return RedstoneBatteryBlock.acceptsWireFrom(direction.getOpposite());
        }
        if (neighbour.getBlock() instanceof RedstoneCrusherBlock) {
            return RedstoneCrusherBlock.acceptsWireFrom(neighbour, direction.getOpposite());
        }
        if (neighbour.getBlock() instanceof RedstoneFurnaceBlock) {
            return RedstoneFurnaceBlock.acceptsWireFrom(neighbour, direction.getOpposite());
        }
        return neighbour.getBlock() instanceof RedstoneGeneratorBlock
                && neighbour.getValue(RedstoneGeneratorBlock.FACING) == direction.getOpposite();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void tick(@NotNull BlockState state, @NotNull ServerLevel level, @NotNull BlockPos pos, @NotNull RandomSource random) {
        BlockState updated = state;
        for (Direction direction : new Direction[]{Direction.UP, Direction.DOWN}) {
            updated = updated.setValue(PROPERTY_BY_DIRECTION.get(direction),
                    connectsTo(level, pos.relative(direction), direction));
        }
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_ALL);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Entity entity) {
        if (entity instanceof Player player) {
            shockIfTouching(player);
        }
    }

    public static void shockIfTouching(Player player) {
        Level level = player.level();
        if (level.isClientSide) {
            return;
        }
        long tick = level.getGameTime();
        var data = player.getPersistentData();
        long lastShock = data.getLong(LAST_SHOCK);
        if (data.contains(LAST_SHOCK) && tick >= lastShock && tick - lastShock < 20) {
            return;
        }
        AABB playerBox = player.getBoundingBox().inflate(0.01);
        int maxTransfer = 0;
        for (BlockPos candidate : BlockPos.betweenClosed(
                BlockPos.containing(playerBox.minX, playerBox.minY, playerBox.minZ),
                BlockPos.containing(playerBox.maxX, playerBox.maxY, playerBox.maxZ))) {
            if (!level.hasChunkAt(candidate) || !(level.getBlockEntity(candidate) instanceof CopperWireBlockEntity wire)) {
                continue;
            }
            BlockState wireState = level.getBlockState(candidate);
            boolean touching = wireState.getShape(level, candidate).toAabbs().stream()
                    .anyMatch(box -> box.move(candidate).intersects(playerBox));
            if (touching) {
                maxTransfer = Math.max(maxTransfer, wire.recentTransfer(tick));
            }
        }
        if (maxTransfer > 0 && player.hurt(level.damageSources().lightningBolt(), maxTransfer / 10.0F)) {
            data.putLong(LAST_SHOCK, tick);
        }
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new CopperWireBlockEntity(pos, state);
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable BlockGetter level,
                                @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.copper_wire_limit",
                CopperWireBlockEntity.MAX_FE_PER_TICK).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.copper_wire_warning").withStyle(ChatFormatting.RED));
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean propagatesSkylightDown(@NotNull BlockState state, @NotNull BlockGetter level, @NotNull BlockPos pos) {
        return true;
    }
}
