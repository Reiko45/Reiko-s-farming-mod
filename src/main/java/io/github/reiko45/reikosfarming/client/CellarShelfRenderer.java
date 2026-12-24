package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlock;
import io.github.reiko45.reikosfarming.cellar.CellarShelfBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what's kept on a Cellar Shelf: up to two things on each board, standing up and facing out, with a second and a
 * third behind them when there's plenty of it, so a full stack looks like a heap.
 */
public class CellarShelfRenderer implements BlockEntityRenderer<CellarShelfBlockEntity> {
    private static final float ITEM_SCALE = 0.42F;
    /** How far each spot sits from the middle, sideways. */
    private static final float SIDE = 0.23F;
    /** The boards' tops: the upper one 8 sixteenths up, the lower one 1. */
    private static final float[] BOARD = {8.0F / 16.0F, 1.0F / 16.0F};
    /** How far out from the middle the front one's front is. */
    private static final float FRONT = 0.25F;

    private final ItemRenderer itemRenderer;

    public CellarShelfRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CellarShelfBlockEntity shelf, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (shelf.getLevel() == null) {
            return;
        }
        Direction facing = shelf.getBlockState().getValue(CellarShelfBlock.FACING);
        Direction left = facing.getClockWise();
        int seed = (int) shelf.getBlockPos().asLong();
        for (int slot = 0; slot < CellarShelfBlockEntity.SLOTS; slot++) {
            ItemStack stack = shelf.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            float side = slot % 2 == 0 ? SIDE : -SIDE;
            float y = BOARD[slot / 2];
            BakedModel model = itemRenderer.getModel(stack, shelf.getLevel(), null, seed + slot);
            float behind = Math.max(0.12F, ShownItems.room(model).depth() * ITEM_SCALE * 0.7F);
            int copies = 1 + (stack.getCount() > 16 ? 1 : 0) + (stack.getCount() > 40 ? 1 : 0);
            for (int copy = copies - 1; copy >= 0; copy--) {
                // The back ones first: further in, a little higher and to the side.
                float out = FRONT - copy * behind;
                float shift = copy == 0 ? 0.0F : copy == 1 ? 0.05F : -0.05F;
                pose.pushPose();
                pose.translate(0.5F + left.getStepX() * (side + shift) + facing.getStepX() * out,
                        y + copy * 0.03F,
                        0.5F + left.getStepZ() * (side + shift) + facing.getStepZ() * out);
                pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + (copy == 0 ? 0.0F : copy == 1 ? 12.0F : -10.0F)));
                ShownItems.stand(pose, model, ITEM_SCALE);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        shelf.getLevel(), seed + slot * 3 + copy);
                pose.popPose();
            }
        }
    }
}
