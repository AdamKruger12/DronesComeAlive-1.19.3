package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.adam.dronescomealivemod.DronesComeAliveMod;
import net.adam.dronescomealivemod.client.model.CreateDroneEntityModel;
import net.adam.dronescomealivemod.entity.CreateDroneEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

public class CreateDroneEntityRenderer extends MobRenderer<CreateDroneEntity, CreateDroneEntityModel<CreateDroneEntity>> {
    public static final ResourceLocation TEXTURE = new ResourceLocation(DronesComeAliveMod.MOD_ID, "textures/entity/creative_drone.png");

    // Beam layers from the outside in: {half width, red, green, blue, alpha}. The red layers are alpha blended so they stay
    // red against any background; the core is drawn additively so it glows white-hot.
    private static final float[][] RED_BEAM_LAYERS = {
            {0.11F, 0.9F, 0.0F, 0.0F, 0.3F},
            {0.055F, 1.0F, 0.05F, 0.02F, 0.85F},
    };
    private static final float[] CORE_BEAM_LAYER = {0.02F, 1.0F, 0.6F, 0.55F, 1.0F};
    // How far in front of the drone's centre the beam starts (its nose).
    private static final double MUZZLE_FORWARD_OFFSET = 0.6D;

    private final ItemRenderer itemRenderer;

    public CreateDroneEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new CreateDroneEntityModel<>(context.bakeLayer(CreateDroneEntityModel.LAYER_LOCATION)), 0.5f);
        this.itemRenderer = context.getItemRenderer();
    }

    // The item the drone carries dangles just under its belly, swaying gently.
    private void renderCarried(CreateDroneEntity drone, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        ItemStack carried = drone.getCarriedDisplay();
        if (carried.isEmpty()) {
            return;
        }
        float time = drone.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0.0D, 0.02D + Mth.sin(time * 0.1F) * 0.015D, 0.0D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, drone.yBodyRotO, drone.yBodyRot)));
        poseStack.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * 0.08F) * 6.0F));
        poseStack.scale(0.5F, 0.5F, 0.5F);
        this.itemRenderer.renderStatic(carried, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffers,
                drone.level(), drone.getId());
        poseStack.popPose();
    }

    @Override
    public @NotNull ResourceLocation getTextureLocation(@NotNull CreateDroneEntity entity) {
        return TEXTURE;
    }

    @Override
    public void render(@NotNull CreateDroneEntity drone, float entityYaw, float partialTick, @NotNull PoseStack poseStack,
                       @NotNull MultiBufferSource buffers, int packedLight) {
        super.render(drone, entityYaw, partialTick, poseStack, buffers, packedLight);
        this.renderCarried(drone, partialTick, poseStack, buffers, packedLight);

        float strength = drone.getBeamStrength(partialTick);
        if (strength <= 0.0F) {
            return;
        }
        // The pose stack is centred on the drone's interpolated position, so build the beam relative to that.
        Vec3 origin = drone.getPosition(partialTick);
        Vec3 start = new Vec3(0.0D, drone.getEyeHeight(), 0.0D).add(drone.getViewVector(partialTick).scale(MUZZLE_FORWARD_OFFSET));
        Vec3 end = drone.getBeamEnd().subtract(origin);
        Vec3 axis = end.subtract(start);
        if (axis.lengthSqr() < 1.0E-4D) {
            return;
        }
        axis = axis.normalize();
        Vec3 up = Math.abs(axis.y) > 0.99D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
        Vec3 side1 = axis.cross(up).normalize();
        Vec3 side2 = axis.cross(side1).normalize();

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer red = buffers.getBuffer(RenderType.debugQuads());
        for (float[] layer : RED_BEAM_LAYERS) {
            drawBeamLayer(red, matrix, start, end, side1, side2, layer, strength);
        }
        drawBeamLayer(buffers.getBuffer(RenderType.lightning()), matrix, start, end, side1, side2, CORE_BEAM_LAYER, strength);
    }

    private static void drawBeamLayer(VertexConsumer consumer, Matrix4f matrix, Vec3 start, Vec3 end, Vec3 side1, Vec3 side2,
                                      float[] layer, float strength) {
        // The beam also gets thinner as it fades out.
        float halfWidth = layer[0] * (0.4F + 0.6F * strength);
        drawBeamPrism(consumer, matrix, start, end, side1.scale(halfWidth), side2.scale(halfWidth),
                layer[1], layer[2], layer[3], layer[4] * strength);
    }

    private static void drawBeamPrism(VertexConsumer consumer, Matrix4f matrix, Vec3 start, Vec3 end, Vec3 side1, Vec3 side2,
                                      float red, float green, float blue, float alpha) {
        Vec3[] corners = {side1, side2, side1.reverse(), side2.reverse()};
        for (int i = 0; i < corners.length; i++) {
            Vec3 a = corners[i];
            Vec3 b = corners[(i + 1) % corners.length];
            // Emit both windings so the faces are visible from every angle regardless of culling.
            quad(consumer, matrix, start.add(a), start.add(b), end.add(b), end.add(a), red, green, blue, alpha);
            quad(consumer, matrix, start.add(a), end.add(a), end.add(b), start.add(b), red, green, blue, alpha);
        }
    }

    private static void quad(VertexConsumer consumer, Matrix4f matrix, Vec3 p1, Vec3 p2, Vec3 p3, Vec3 p4,
                             float red, float green, float blue, float alpha) {
        for (Vec3 p : new Vec3[]{p1, p2, p3, p4}) {
            consumer.vertex(matrix, (float) p.x, (float) p.y, (float) p.z).color(red, green, blue, alpha).endVertex();
        }
    }
}
