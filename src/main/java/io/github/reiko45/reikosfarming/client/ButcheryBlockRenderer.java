package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlock;
import io.github.reiko45.reikosfarming.butchery.ButcheryBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the meat lying on a Butchery Block: flat on its top, one piece, or a few overlapping as more are laid on, each a
 * little turned.
 */
public class ButcheryBlockRenderer implements BlockEntityRenderer<ButcheryBlockEntity> {
    private static final float ITEM_SCALE = 0.5F;
    /** Where each of the pieces shown lies, in sixteenths from the middle of the top, and how far it's turned. */
    private static final float[][] PIECES = {{0.0F, 0.0F, 8.0F}, {-2.0F, 1.5F, -24.0F}, {2.0F, -1.5F, 30.0F}};

    private final ItemRenderer itemRenderer;

    public ButcheryBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ButcheryBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        ItemStack meat = block.meat();
        if (meat.isEmpty() || block.getLevel() == null) {
            return;
        }
        Direction facing = block.getBlockState().getValue(ButcheryBlock.FACING);
        int shown = Math.min(PIECES.length, meat.getCount() >= 8 ? 3 : meat.getCount() >= 2 ? 2 : 1);
        int seed = (int) block.getBlockPos().asLong();
        for (int i = 0; i < shown; i++) {
            float[] piece = PIECES[i];
            pose.pushPose();
            pose.translate(0.5F, 1.0F + 0.02F + i * 0.02F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            pose.translate(piece[0] / 16.0F, 0.0F, piece[1] / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(piece[2]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(meat, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    block.getLevel(), seed + i);
            pose.popPose();
        }
    }
}
