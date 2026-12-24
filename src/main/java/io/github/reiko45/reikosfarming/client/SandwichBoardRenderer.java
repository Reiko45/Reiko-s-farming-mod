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
    /** The most a layer adds to the pile, in blocks: a taller filling is pressed down to it. */
    private static final float BREAD_HEIGHT = 0.09F;
    private static final float FILLING_HEIGHT = 0.055F;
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
        float height = 1.0F / 16.0F;
        for (int layer = 0; layer < SandwichBoardBlockEntity.LAYERS; layer++) {
            ItemStack stack = board.layers().get(layer);
            if (stack.isEmpty()) {
                continue;
            }
            boolean bread = layer == 0;
            float scale = bread ? BREAD_SCALE : FILLING_SCALE;
            ShownItems.Room room = ShownItems.room(itemRenderer.getModel(stack, board.getLevel(), null, seed + layer));
            float thick = Math.min(scale, (bread ? BREAD_HEIGHT : FILLING_HEIGHT) / room.depth());
            pose.pushPose();
            pose.translate(0.5F, height + room.back() * thick, 0.5F);
            height += room.depth() * thick;
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + TURNS[layer % TURNS.length]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(scale, scale, thick);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, board.getLevel(),
                    seed + layer);
            pose.popPose();
        }
    }
}
