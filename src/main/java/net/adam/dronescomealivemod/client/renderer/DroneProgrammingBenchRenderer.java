package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.adam.dronescomealivemod.block.custom.DroneProgrammingBenchBlock;
import net.adam.dronescomealivemod.block.entity.DroneProgrammingBenchBlockEntity;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the docked drone sitting in the bench's cradle (sliding down into it when it's first docked) and the Survey
 * Tablet lying on the deck beside the keyboard.
 */
public class DroneProgrammingBenchRenderer implements BlockEntityRenderer<DroneProgrammingBenchBlockEntity> {
    private static final float MODEL_SCALE = 0.42F;
    // Bottom of the drone model in model pixels (the model spans roughly y = 13..21).
    private static final float MODEL_BOTTOM_Y_PIXELS = 21.0F;
    // Top of the cradle rails, in blocks.
    private static final float SEAT_HEIGHT = 12.5F / 16.0F;

    private static final float DOCK_ANIMATION_TICKS = 12.0F;
    private static final float DOCK_DROP_HEIGHT = 0.6F;
    // After programming the rotors spin up and wind down over this many ticks. Chosen so they come to rest at the same
    // angle they started from (half of it * 50 degrees/tick is a whole number of turns), avoiding a visible jump.
    private static final float SPIN_TICKS = 72.0F;

    // Where the tablet lies, in pixels on the north-facing model: the front-right corner, overlapping the keyboard's edge.
    private static final float TABLET_X = 13.6F;
    private static final float TABLET_Y = 12.65F;
    private static final float TABLET_Z = 3.0F;
    private static final float TABLET_SCALE = 0.3F;
    private static final float TABLET_TWIST_DEGREES = -18.0F;

    private final CreateDroneEntityModel<CreateDroneEntity> model;

    public DroneProgrammingBenchRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new CreateDroneEntityModel<>(context.bakeLayer(CreateDroneEntityModel.LAYER_LOCATION));
    }

    @Override
    public void render(DroneProgrammingBenchBlockEntity bench, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (bench.getLevel() == null) {
            return;
        }
        Direction facing = bench.getBlockState().getValue(DroneProgrammingBenchBlock.FACING);
        int light = LevelRenderer.getLightColor(bench.getLevel(), bench.getBlockPos().above());
        ItemStack tablet = bench.getTablet();
        if (!tablet.isEmpty()) {
            this.renderTablet(bench, tablet, facing, poseStack, buffers, light);
        }
        if (!bench.hasDrone()) {
            return;
        }
        float now = bench.getLevel().getGameTime() + partialTick;

        float dockProgress = Mth.clamp((now - bench.getDockedAt()) / DOCK_ANIMATION_TICKS, 0.0F, 1.0F);
        float eased = 1.0F - (1.0F - dockProgress) * (1.0F - dockProgress) * (1.0F - dockProgress);
        float lift = (1.0F - eased) * DOCK_DROP_HEIGHT;

        float spinTime = now - bench.getProgrammedAt();
        this.model.spinFans(spinTime >= 0.0F && spinTime < SPIN_TICKS ? spinTime - spinTime * spinTime / (2.0F * SPIN_TICKS) : 0.0F);

        poseStack.pushPose();
        poseStack.translate(0.5F, SEAT_HEIGHT + lift + MODEL_SCALE * MODEL_BOTTOM_Y_PIXELS / 16.0F, 0.5F);
        // The model faces south by default; turn it to look out of the bench's front.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        poseStack.scale(-MODEL_SCALE, -MODEL_SCALE, MODEL_SCALE);
        this.model.renderToBuffer(poseStack, buffers.getBuffer(this.model.renderType(CreateDroneEntityRenderer.TEXTURE)),
                light, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }

    private void renderTablet(DroneProgrammingBenchBlockEntity bench, ItemStack tablet, Direction facing, PoseStack poseStack,
                              MultiBufferSource buffers, int light) {
        poseStack.pushPose();
        // Work in the north-facing model's coordinates, turned to match the bench's facing like the block model.
        poseStack.translate(0.5F, 0.0F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
        poseStack.translate(-0.5F, 0.0F, -0.5F);
        poseStack.translate(TABLET_X / 16.0F, TABLET_Y / 16.0F, TABLET_Z / 16.0F);
        poseStack.mulPose(Axis.YP.rotationDegrees(TABLET_TWIST_DEGREES));
        // Lay the flat item face-up with its top edge pointing away from the player standing at the front.
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.scale(TABLET_SCALE, TABLET_SCALE, TABLET_SCALE);
        Minecraft.getInstance().getItemRenderer().renderStatic(tablet, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                poseStack, buffers, bench.getLevel(), (int) bench.getBlockPos().asLong());
        poseStack.popPose();
    }
}
