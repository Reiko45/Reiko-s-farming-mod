package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlock;
import io.github.reiko45.reikosfarming.bakery.BakeryOvenBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what's in a Bakery Oven on its hearth, seen through the mouth: the batch baking, or the first of the baked goods waiting
 * on the shelves. Up to three of it lie in a row on the oven floor.
 */
public class BakeryOvenRenderer implements BlockEntityRenderer<BakeryOvenBlockEntity> {
    private static final float ITEM_SCALE = 0.34F;
    /** Where each item lies, in sixteenths, with the mouth on the north side as the model is drawn. */
    private static final float[][] SPOTS = {{8.0F, 7.0F}, {6.2F, 9.2F}, {9.8F, 9.4F}};
    private static final float[] TURN = {8.0F, -22.0F, 30.0F};
    private static final float FLOOR_Y = 4.15F;

    private final ItemRenderer itemRenderer;

    public BakeryOvenRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BakeryOvenBlockEntity oven, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        ItemStack stack = oven.shownOnFloor();
        if (oven.getLevel() == null || stack.isEmpty()) {
            return;
        }
        Direction facing = oven.getBlockState().getValue(BakeryOvenBlock.FACING);
        int shown = Math.min(SPOTS.length, stack.getCount());
        int seed = (int) oven.getBlockPos().asLong();
        for (int i = 0; i < shown; i++) {
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180.0F) % 360.0F)));
            pose.translate(SPOTS[i][0] / 16.0F - 0.5F, FLOOR_Y / 16.0F + i * 0.002F, SPOTS[i][1] / 16.0F - 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(TURN[i]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, oven.getLevel(), seed + i);
            pose.popPose();
        }
    }
}
