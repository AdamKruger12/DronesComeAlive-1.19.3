package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.adam.dronescomealivemod.block.custom.RedstoneCrusherBlock;
import net.adam.dronescomealivemod.block.entity.RedstoneCrusherBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class RedstoneCrusherRenderer implements BlockEntityRenderer<RedstoneCrusherBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public RedstoneCrusherRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(RedstoneCrusherBlockEntity crusher, float partialTick, @NotNull PoseStack pose,
                       @NotNull MultiBufferSource buffers, int light, int overlay) {
        float lift = (1.0F - Mth.cos(crusher.getAnimation(partialTick) * Mth.TWO_PI)) / 16.0F;
        pose.pushPose();
        pose.translate(7.0 / 16.0, 11.5 / 16.0, 7.0 / 16.0);
        pose.scale(2.0F / 16.0F, 0.5F / 16.0F + lift, 2.0F / 16.0F);
        this.blocks.renderSingleBlock(Blocks.IRON_BLOCK.defaultBlockState(), pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(5.0 / 16.0, 12.0 / 16.0 + lift, 5.0 / 16.0);
        pose.scale(6.0F / 16.0F, 2.0F / 16.0F, 6.0F / 16.0F);
        this.blocks.renderSingleBlock(Blocks.POLISHED_ANDESITE.defaultBlockState(), pose, buffers, light, overlay);
        pose.popPose();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F
                - crusher.getBlockState().getValue(RedstoneCrusherBlock.FACING).toYRot()));
        pose.translate(-0.5, 0, -0.5);
        float angle = crusher.getAnimation(partialTick) * 90.0F;
        this.renderCog(pose, buffers, light, overlay, angle);
        pose.translate(1, 0, 1);
        pose.mulPose(Axis.YP.rotationDegrees(180));
        this.renderCog(pose, buffers, light, overlay, -angle);
        pose.popPose();
    }

    private void renderCog(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float angle) {
        pose.pushPose();
        pose.translate(0, 7.0 / 16.0, 8.0 / 16.0);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        BlockState copper = Blocks.CUT_COPPER.defaultBlockState();
        this.renderGearPart(copper, pose, buffers, light, overlay, 0.02F, 0.035F, -2, -2, 4, 4);
        this.renderGearPart(copper, pose, buffers, light, overlay, 0.02F, 0.035F, -3, -2, 1, 4);
        this.renderGearPart(copper, pose, buffers, light, overlay, 0.02F, 0.035F, 2, -2, 1, 4);
        this.renderGearPart(copper, pose, buffers, light, overlay, 0.02F, 0.035F, -2, -3, 4, 1);
        this.renderGearPart(copper, pose, buffers, light, overlay, 0.02F, 0.035F, -2, 2, 4, 1);
        this.renderGearPart(Blocks.IRON_BLOCK.defaultBlockState(), pose, buffers, light, overlay,
                0.005F, 0.015F, -1, -1, 2, 2);
        pose.popPose();
    }

    private void renderGearPart(BlockState material, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                float x, float thickness, float y, float z, float height, float depth) {
        pose.pushPose();
        pose.translate(x, y / 16.0F, z / 16.0F);
        pose.scale(thickness, height / 16.0F, depth / 16.0F);
        this.blocks.renderSingleBlock(material, pose, buffers, light, overlay);
        pose.popPose();
    }
}
