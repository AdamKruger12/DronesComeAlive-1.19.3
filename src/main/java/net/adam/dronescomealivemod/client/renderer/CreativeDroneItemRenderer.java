package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Draws the creative drone item as a miniature of the 3D drone entity model (inventory, hand, item frame, dropped item).
 */
public class CreativeDroneItemRenderer extends BlockEntityWithoutLevelRenderer {
    // Shrinks the ~2 block wide drone model to fit inside a 1 block item space.
    private static final float MODEL_SCALE = 0.45F;
    // Vertical centre of the model in model pixels (the model spans roughly y = 13..21).
    private static final float MODEL_CENTRE_Y_PIXELS = 17.0F;

    private CreateDroneEntityModel<CreateDroneEntity> model;

    public CreativeDroneItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(@NotNull ItemStack stack, @NotNull ItemDisplayContext displayContext, @NotNull PoseStack poseStack,
                             @NotNull MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (this.model == null) {
            this.model = new CreateDroneEntityModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CreateDroneEntityModel.LAYER_LOCATION));
        }
        Minecraft minecraft = Minecraft.getInstance();
        float ageInTicks = minecraft.level != null ? minecraft.level.getGameTime() + minecraft.getFrameTime() : 0.0F;
        this.model.spinFans(ageInTicks);

        poseStack.pushPose();
        // Item space is a 0..1 cube; entity models are upside down and measured in pixels from y = 24 (the feet).
        poseStack.translate(0.5F, 0.5F + MODEL_SCALE * MODEL_CENTRE_Y_PIXELS / 16.0F, 0.5F);
        poseStack.scale(MODEL_SCALE, -MODEL_SCALE, -MODEL_SCALE);
        this.model.renderToBuffer(poseStack, buffers.getBuffer(this.model.renderType(CreateDroneEntityRenderer.TEXTURE)),
                packedLight, packedOverlay, 1.0F, 1.0F, 1.0F, 1.0F);
        poseStack.popPose();
    }
}
