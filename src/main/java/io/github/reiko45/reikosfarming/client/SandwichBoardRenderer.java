package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.sandwich.SandwichBoardBlock;
import io.github.reiko45.reikosfarming.sandwich.SandwichBoardBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a sandwich being built on a Sandwich Board: the bread lying on the board, then each filling on top of the last, each a
 * little turned, so it piles up as it's made.
 */
public class SandwichBoardRenderer implements BlockEntityRenderer<SandwichBoardBlockEntity> {
    private static final float BREAD_SCALE = 0.62F;
    private static final float FILLING_SCALE = 0.5F;
    /** How much higher each layer lies than the one below, in blocks. */
    private static final float LAYER_HEIGHT = 0.035F;
    /** How far each layer is turned from the board, in degrees, bottom first. */
    private static final float[] TURNS = {0.0F, 14.0F, -11.0F, 23.0F, -19.0F, 8.0F, -27.0F};

    private final ItemRenderer itemRenderer;

    public SandwichBoardRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SandwichBoardBlockEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (board.getLevel() == null || board.isEmpty()) {
            return;
        }
        Direction facing = board.getBlockState().getValue(SandwichBoardBlock.FACING);
        int seed = (int) board.getBlockPos().asLong();
        for (int layer = 0; layer < SandwichBoardBlockEntity.LAYERS; layer++) {
            ItemStack stack = board.layers().get(layer);
            if (stack.isEmpty()) {
                continue;
            }
            float scale = layer == 0 ? BREAD_SCALE : FILLING_SCALE;
            pose.pushPose();
            pose.translate(0.5F, 1.0F / 16.0F + 0.01F + layer * LAYER_HEIGHT, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + TURNS[layer % TURNS.length]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(scale, scale, scale);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, board.getLevel(),
                    seed + layer);
            pose.popPose();
        }
    }
}
