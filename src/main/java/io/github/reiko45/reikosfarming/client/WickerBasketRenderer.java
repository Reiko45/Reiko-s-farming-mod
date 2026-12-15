package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.basketry.WickerBasketBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what's in a Wicker Basket heaped up in it: each stack lying tipped this way and that, the first ones at the bottom, so a
 * full basket is piled to the brim.
 */
public class WickerBasketRenderer implements BlockEntityRenderer<WickerBasketBlockEntity> {
    private static final float ITEM_SCALE = 0.42F;
    /**
     * Where each slot's item lies across the basket, in sixteenths from the middle, and how high in the heap. The heap starts
     * halfway up the sides (the walls hide what's under it), so even a few things show over the rim.
     */
    private static final float[][] SPOTS = {
            {-2.0F, -2.0F, 4.5F}, {2.0F, 2.0F, 4.7F}, {-2.0F, 2.0F, 4.9F}, {2.0F, -2.0F, 5.1F}, {0.0F, 0.0F, 5.8F},
            {-2.5F, 0.0F, 6.2F}, {2.5F, 0.0F, 6.4F}, {0.0F, 2.5F, 6.7F}, {0.0F, -2.5F, 7.0F}};

    private final ItemRenderer itemRenderer;

    public WickerBasketRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(WickerBasketBlockEntity basket, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (basket.getLevel() == null) {
            return;
        }
        int seed = (int) basket.getBlockPos().asLong();
        for (int slot = 0; slot < WickerBasketBlockEntity.SIZE; slot++) {
            ItemStack stack = basket.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            float[] spot = SPOTS[slot];
            pose.pushPose();
            pose.translate(0.5F + spot[0] / 16.0F, spot[2] / 16.0F, 0.5F + spot[1] / 16.0F);
            // Lying nearly flat, each turned its own way.
            pose.mulPose(Axis.YP.rotationDegrees(slot * 73.0F + (seed & 31)));
            pose.mulPose(Axis.XP.rotationDegrees(80.0F + (slot % 3) * 6.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    basket.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
