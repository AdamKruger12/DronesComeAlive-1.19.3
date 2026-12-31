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

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the outline of a linked landmark area through the landmarks' lamps: red normally, a blue hologram while a
 * Drone Hub powers the area.
 */
public class LandmarkRenderer implements BlockEntityRenderer<LandmarkBlockEntity> {
    // Height of the lamp centre above the landmark's block position.
    private static final double LAMP_HEIGHT = 10.75D / 16.0D;
    private static final double LINE_HALF_WIDTH = 0.025D;
    private static final double GLOW_HALF_WIDTH = 0.06D;
    private static final double TICK_LENGTH = 0.12D;
    private static final double PULSE_SPEED = 0.15D;
    private static final double PULSE_LENGTH = 0.6D;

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
        float time = landmark.getLevel().getGameTime() + partialTick;
        List<Vec3[]> edges = edges(min, max);

        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.debugQuads());
        if (landmark.isPowered()) {
            drawHologram(consumer, matrix, edges, time);
        } else {
            float pulse = 0.75F + 0.25F * Mth.sin(time * 0.15F);
            for (Vec3[] edge : edges) {
                bar(consumer, matrix, edge[0], edge[1], GLOW_HALF_WIDTH, 1.0F, 0.1F, 0.05F, 0.25F * pulse);
                bar(consumer, matrix, edge[0], edge[1], LINE_HALF_WIDTH, 1.0F, 0.15F, 0.1F, 0.9F * pulse);
            }
        }
    }

    /** A powered area: a flickering cyan hologram with tick marks every block and bright pulses running along the edges. */
    private static void drawHologram(VertexConsumer consumer, Matrix4f matrix, List<Vec3[]> edges, float time) {
        // Mostly steady with a gentle shimmer, plus an occasional quick flicker like a projected image.
        float flicker = 0.85F + 0.1F * Mth.sin(time * 0.4F) + (Mth.sin(time * 2.3F) > 0.97F ? -0.35F : 0.0F);
        for (Vec3[] edge : edges) {
            Vec3 a = edge[0];
            Vec3 b = edge[1];
            bar(consumer, matrix, a, b, GLOW_HALF_WIDTH * 1.4D, 0.1F, 0.6F, 1.0F, 0.18F * flicker);
            bar(consumer, matrix, a, b, LINE_HALF_WIDTH, 0.45F, 0.9F, 1.0F, 0.75F * flicker);

            Vec3 along = b.subtract(a);
            double length = along.length();
            if (length < 0.01D) {
                continue;
            }
            Vec3 dir = along.scale(1.0D / length);
            // Short perpendicular ticks at each block boundary give the line a grid / measuring-tape look.
            Vec3 tick = Math.abs(dir.y) > 0.5D ? new Vec3(TICK_LENGTH, 0, 0) : new Vec3(0, TICK_LENGTH, 0);
            for (double d = 1.0D; d < length - 0.01D; d += 1.0D) {
                Vec3 p = a.add(dir.scale(d));
                bar(consumer, matrix, p.subtract(tick), p.add(tick), LINE_HALF_WIDTH * 0.6D, 0.5F, 0.95F, 1.0F, 0.6F * flicker);
            }
            // Two data pulses chasing each other along every edge.
            for (int i = 0; i < 2; i++) {
                double head = ((time * PULSE_SPEED + i * length / 2.0D) % length);
                double tail = Math.max(0.0D, head - PULSE_LENGTH);
                bar(consumer, matrix, a.add(dir.scale(tail)), a.add(dir.scale(head)), LINE_HALF_WIDTH * 1.8D,
                        0.85F, 1.0F, 1.0F, 0.9F);
            }
        }
    }

    private static Vec3 lampCentre(BlockPos landmarkPos, BlockPos origin) {
        return new Vec3(landmarkPos.getX() - origin.getX() + 0.5D, landmarkPos.getY() - origin.getY() + LAMP_HEIGHT,
                landmarkPos.getZ() - origin.getZ() + 0.5D);
    }

    // The 12 edges of the box between min and max; a flat area only has the 4 edges of its rectangle.
    private static List<Vec3[]> edges(Vec3 min, Vec3 max) {
        List<Vec3[]> edges = new ArrayList<>();
        double[] xs = {min.x, max.x};
        double[] zs = {min.z, max.z};
        double[] ys = min.y == max.y ? new double[]{min.y} : new double[]{min.y, max.y};
        for (double y : ys) {
            for (double z : zs) {
                edges.add(new Vec3[]{new Vec3(min.x, y, z), new Vec3(max.x, y, z)});
            }
            for (double x : xs) {
                edges.add(new Vec3[]{new Vec3(x, y, min.z), new Vec3(x, y, max.z)});
            }
        }
        if (min.y != max.y) {
            for (double x : xs) {
                for (double z : zs) {
                    edges.add(new Vec3[]{new Vec3(x, min.y, z), new Vec3(x, max.y, z)});
                }
            }
        }
        return edges;
    }

    private static void bar(VertexConsumer c, Matrix4f m, Vec3 a, Vec3 b, double w, float r, float g, float bl, float alpha) {
        bar(c, m, a.x, a.y, a.z, b.x, b.y, b.z, w, r, g, bl, alpha);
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
