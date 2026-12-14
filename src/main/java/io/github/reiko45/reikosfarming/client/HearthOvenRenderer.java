package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what lies on a Stone Hearth Oven's floor, seen through its mouth: up to four loaves or pizzas, two by two, in front of
 * the fire at the back.
 */
public class HearthOvenRenderer implements BlockEntityRenderer<HearthOvenBlockEntity> {
    private static final float ITEM_SCALE = 0.3F;
    /** Where each spot is, in sixteenths, with the mouth on the north side as the model is drawn. */
    private static final float[][] SPOTS = {{5.6F, 7.2F}, {10.4F, 7.2F}, {6.4F, 10.6F}, {10.0F, 10.8F}};
    private static final float[] TURN = {-12.0F, 15.0F, 28.0F, -20.0F};
    private static final float FLOOR_Y = 5.05F;

    private final ItemRenderer itemRenderer;

    public HearthOvenRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(HearthOvenBlockEntity oven, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (oven.getLevel() == null || !oven.getBlockState().hasProperty(HearthOvenBlock.FACING)) {
            return;
        }
        Direction facing = oven.getBlockState().getValue(HearthOvenBlock.FACING);
        int seed = (int) oven.getBlockPos().asLong();
        for (int spot = 0; spot < HearthOvenBlockEntity.SPOTS; spot++) {
            ItemStack stack = oven.shown(spot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180.0F) % 360.0F)));
            pose.translate(SPOTS[spot][0] / 16.0F - 0.5F, FLOOR_Y / 16.0F + spot * 0.003F, SPOTS[spot][1] / 16.0F - 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(TURN[spot]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, oven.getLevel(), seed + spot);
            pose.popPose();
        }
    }
}
