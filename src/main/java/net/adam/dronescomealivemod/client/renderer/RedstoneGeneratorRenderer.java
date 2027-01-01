package net.adam.dronescomealivemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.adam.dronescomealivemod.block.entity.RedstoneGeneratorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class RedstoneGeneratorRenderer implements BlockEntityRenderer<RedstoneGeneratorBlockEntity> {
    private final BlockRenderDispatcher blocks;

    public RedstoneGeneratorRenderer(BlockEntityRendererProvider.Context context) {
        this.blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(RedstoneGeneratorBlockEntity generator, float partialTick, @NotNull PoseStack pose,
                       @NotNull MultiBufferSource buffers, int light, int overlay) {
        float lift = generator.getPistonLift(partialTick) * 16.0F;
        this.renderPart(Blocks.IRON_BLOCK.defaultBlockState(), pose, buffers, light, overlay,
                7, 11, 7, 2, 1.5F + lift, 2);
        this.renderPart(Blocks.CUT_COPPER.defaultBlockState(), pose, buffers, light, overlay,
                5.5F, 12.5F + lift, 5.5F, 5, 1, 5);
        this.renderPart(Blocks.IRON_BLOCK.defaultBlockState(), pose, buffers, light, overlay,
                7, 13.5F + lift, 7, 2, 0.5F, 2);
    }

    private void renderPart(BlockState material, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                            float x, float y, float z, float width, float height, float depth) {
        pose.pushPose();
        pose.translate(x / 16.0F, y / 16.0F, z / 16.0F);
        pose.scale(width / 16.0F, height / 16.0F, depth / 16.0F);
        this.blocks.renderSingleBlock(material, pose, buffers, light, overlay);
        pose.popPose();
    }
}
