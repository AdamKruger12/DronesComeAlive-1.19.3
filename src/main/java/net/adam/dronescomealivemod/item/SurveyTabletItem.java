package net.adam.dronescomealivemod.item;

import net.adam.dronescomealivemod.block.custom.LandmarkBlock;
import net.adam.dronescomealivemod.block.entity.LandmarkBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Handheld survey tablet. Right-click a landmark to save its area (linking the landmarks first if needed). Areas
 * without a height marker reach up to the world's build limit. Sneak + right-click the air to clear the tablet.
 */
public class SurveyTabletItem extends Item {
    private static final String AREA_TAG = "SurveyArea";

    public SurveyTabletItem(Properties properties) {
        super(properties);
    }

    /** A saved survey area; min and max are inclusive block positions. */
    public record SurveyArea(BlockPos min, BlockPos max, String dimension) {
        public int width() {
            return max.getX() - min.getX() + 1;
        }

        public int height() {
            return max.getY() - min.getY() + 1;
        }

        public int depth() {
            return max.getZ() - min.getZ() + 1;
        }

        public CompoundTag toTag() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("MinX", min.getX());
            tag.putInt("MinY", min.getY());
            tag.putInt("MinZ", min.getZ());
            tag.putInt("MaxX", max.getX());
            tag.putInt("MaxY", max.getY());
            tag.putInt("MaxZ", max.getZ());
            tag.putString("Dimension", dimension);
            return tag;
        }

        @Nullable
        public static SurveyArea fromTag(@Nullable CompoundTag tag) {
            if (tag == null || !tag.contains("MinX")) {
                return null;
            }
            return new SurveyArea(new BlockPos(tag.getInt("MinX"), tag.getInt("MinY"), tag.getInt("MinZ")),
                    new BlockPos(tag.getInt("MaxX"), tag.getInt("MaxY"), tag.getInt("MaxZ")), tag.getString("Dimension"));
        }
    }

    @Nullable
    public static SurveyArea getArea(ItemStack stack) {
        return stack.getItem() instanceof SurveyTabletItem ? SurveyArea.fromTag(stack.getTagElement(AREA_TAG)) : null;
    }

    private static void setArea(ItemStack stack, SurveyArea area) {
        stack.addTagElement(AREA_TAG, area.toTag());
    }

    // Runs before the landmark's own right-click, so scanning never toggles the area's link.
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        if (!(level.getBlockState(pos).getBlock() instanceof LandmarkBlock)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        LandmarkBlockEntity landmark = level.getBlockEntity(pos) instanceof LandmarkBlockEntity existing && existing.isLinked()
                ? existing : LandmarkBlock.linkArea(level, pos);
        if (landmark == null) {
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.dronescomealivemod.landmark_missing",
                        LandmarkBlock.MAX_LINK_DISTANCE), true);
            }
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.6F);
            return InteractionResult.CONSUME;
        }

        BlockPos min = landmark.getAreaMin();
        BlockPos max = landmark.getAreaMax();
        if (min.getY() == max.getY()) {
            // No height marker: the area reaches from the landmarks up to the build limit.
            max = new BlockPos(max.getX(), level.getMaxBuildHeight() - 1, max.getZ());
        }
        SurveyArea area = new SurveyArea(min, max, level.dimension().location().toString());
        setArea(stack, area);
        if (player != null) {
            player.displayClientMessage(Component.translatable("message.dronescomealivemod.survey_saved",
                    area.width(), area.height(), area.depth()).withStyle(ChatFormatting.GREEN), true);
        }
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.6F);
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && getArea(stack) != null) {
            if (!level.isClientSide) {
                stack.removeTagKey(AREA_TAG);
                player.displayClientMessage(Component.translatable("message.dronescomealivemod.survey_cleared"), true);
                level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.6F, 0.8F);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public boolean isFoil(@NotNull ItemStack stack) {
        return getArea(stack) != null;
    }

    @Override
    public void appendHoverText(@NotNull ItemStack stack, @Nullable Level level, @NotNull List<Component> tooltip, @NotNull TooltipFlag flag) {
        SurveyArea area = getArea(stack);
        if (area == null) {
            tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_size", area.width(), area.height(), area.depth())
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_from",
                area.min().getX(), area.min().getY(), area.min().getZ()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_to",
                area.max().getX(), area.max().getY(), area.max().getZ()).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.dronescomealivemod.survey_clear_hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
