package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.adam.dronescomealivemod.block.entity.LandmarkBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

/** Draws the red outline of a linked landmark area, running through the landmarks' lamps. */
public class LandmarkRenderer implements BlockEntityRenderer<LandmarkBlockEntity> {
    // Height of the lamp centre above the landmark's block position.
    private static final double LAMP_HEIGHT = 10.75D / 16.0D;
    private static final double LINE_HALF_WIDTH = 0.025D;
    private static final double GLOW_HALF_WIDTH = 0.06D;

    public LandmarkRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(LandmarkBlockEntity landmark, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource buffers,
                       int packedLight, int packedOverlay) {
        if (!landmark.drawsArea() || !landmark.isLinked() || landmark.getLevel() == null) {
            return;
        }
        BlockPos origin = landmark.getBlockPos();
        Vec3 min = lampCentre(landmark.getAreaMin(), origin);
        Vec3 max = lampCentre(landmark.getAreaMax(), origin);
        float pulse = 0.75F + 0.25F * Mth.sin((landmark.getLevel().getGameTime() + partialTick) * 0.15F);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        drawOutline(consumer, matrix, min, max, GLOW_HALF_WIDTH, 1.0F, 0.1F, 0.05F, 0.25F * pulse);
        drawOutline(consumer, matrix, min, max, LINE_HALF_WIDTH, 1.0F, 0.15F, 0.1F, 0.9F * pulse);
    }

    private static Vec3 lampCentre(BlockPos landmarkPos, BlockPos origin) {
        return new Vec3(landmarkPos.getX() - origin.getX() + 0.5D, landmarkPos.getY() - origin.getY() + LAMP_HEIGHT,
                landmarkPos.getZ() - origin.getZ() + 0.5D);
    }

    // The 12 edges of the box between min and max; for a flat area the top and bottom rectangles coincide.
    private static void drawOutline(VertexConsumer consumer, Matrix4f matrix, Vec3 min, Vec3 max, double halfWidth,
                                    float red, float green, float blue, float alpha) {
        double[] xs = {min.x, max.x};
        double[] ys = {min.y, max.y};
        double[] zs = {min.z, max.z};
        for (double y : ys) {
            for (double z : zs) {
                bar(consumer, matrix, min.x, y, z, max.x, y, z, halfWidth, red, green, blue, alpha);
            }
            for (double x : xs) {
                bar(consumer, matrix, x, y, min.z, x, y, max.z, halfWidth, red, green, blue, alpha);
            }
            if (min.y == max.y) {
                break;
            }
        }
        if (min.y != max.y) {
            for (double x : xs) {
                for (double z : zs) {
                    bar(consumer, matrix, x, min.y, z, x, max.y, z, halfWidth, red, green, blue, alpha);
                }
            }
        }
    }

    // An axis-aligned glowing bar from (x0, y0, z0) to (x1, y1, z1), drawn as a thin box.
    private static void bar(VertexConsumer c, Matrix4f m, double x0, double y0, double z0, double x1, double y1, double z1,
                            double w, float r, float g, float b, float a) {
        float ax = (float) (Math.min(x0, x1) - w), bx = (float) (Math.max(x0, x1) + w);
        float ay = (float) (Math.min(y0, y1) - w), by = (float) (Math.max(y0, y1) + w);
        float az = (float) (Math.min(z0, z1) - w), bz = (float) (Math.max(z0, z1) + w);
        quad(c, m, ax, ay, az, bx, ay, az, bx, by, az, ax, by, az, r, g, b, a);
        quad(c, m, ax, ay, bz, ax, by, bz, bx, by, bz, bx, ay, bz, r, g, b, a);
        quad(c, m, ax, ay, az, ax, by, az, ax, by, bz, ax, ay, bz, r, g, b, a);
        quad(c, m, bx, ay, az, bx, ay, bz, bx, by, bz, bx, by, az, r, g, b, a);
        quad(c, m, ax, ay, az, ax, ay, bz, bx, ay, bz, bx, ay, az, r, g, b, a);
        quad(c, m, ax, by, az, bx, by, az, bx, by, bz, ax, by, bz, r, g, b, a);
    }

    private static void quad(VertexConsumer c, Matrix4f m, float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4, float r, float g, float b, float a) {
        c.vertex(m, x1, y1, z1).color(r, g, b, a).endVertex();
        c.vertex(m, x2, y2, z2).color(r, g, b, a).endVertex();
        c.vertex(m, x3, y3, z3).color(r, g, b, a).endVertex();
        c.vertex(m, x4, y4, z4).color(r, g, b, a).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull LandmarkBlockEntity landmark) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }
}
