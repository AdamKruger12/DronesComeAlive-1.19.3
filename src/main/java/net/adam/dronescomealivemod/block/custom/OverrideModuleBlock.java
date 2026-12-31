package net.adam.dronescomealivemod.block.custom;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * Manual override: a lever module. While it is switched on, every drone working the hub's area drops what it is doing,
 * flies home, docks and pushes its whole inventory into the hub. Switching it off lets them go back to work.
 */
public class OverrideModuleBlock extends HubModuleBlock {
    public static final BooleanProperty ENGAGED = BooleanProperty.create("engaged");

    public OverrideModuleBlock(Properties properties) {
        super(ModuleType.OVERRIDE, properties);
        registerDefaultState(defaultBlockState().setValue(ENGAGED, false));
    }

    @Override
    @SuppressWarnings("deprecation")
    public @NotNull InteractionResult use(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player,
                                          @NotNull InteractionHand hand, @NotNull BlockHitResult hit) {
        // Holding a block (a pipe or another module) places it against the module instead of flipping the lever.
        if (player.getItemInHand(hand).getItem() instanceof BlockItem) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean engaged = !state.getValue(ENGAGED);
            level.setBlock(pos, state.setValue(ENGAGED, engaged), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.4F, engaged ? 0.6F : 0.5F);
            level.playSound(null, pos, engaged ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE,
                    SoundSource.BLOCKS, 0.4F, 1.6F);
            player.displayClientMessage(Component.translatable(engaged
                    ? "message.dronescomealivemod.override_engaged" : "message.dronescomealivemod.override_released"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ENGAGED);
    }
}
