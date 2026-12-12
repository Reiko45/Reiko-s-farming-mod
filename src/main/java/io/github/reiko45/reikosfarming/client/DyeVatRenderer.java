package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlock;
import io.github.reiko45.reikosfarming.dyeing.DyeVatBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the cloth soaking in a Dye Vat: laid flat just under the water, turning slowly while it soaks, and in its new
 * colour once it's done.
 */
public class DyeVatRenderer implements BlockEntityRenderer<DyeVatBlockEntity> {
    private static final float ITEM_SCALE = 0.55F;

    private final ItemRenderer itemRenderer;

    public DyeVatRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DyeVatBlockEntity vat, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        ItemStack soaking = vat.getSoaking();
        if (vat.getLevel() == null || soaking.isEmpty()) {
            return;
        }
        int level = vat.getBlockState().getValue(DyeVatBlock.LEVEL);
        float surface = (2.0F + level * 2.5F) / 16.0F;
        float turn = vat.isDone() ? 20.0F : (vat.getLevel().getGameTime() + partialTick) * 0.6F % 360.0F;
        pose.pushPose();
        pose.translate(0.5F, surface - 0.04F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
        itemRenderer.renderStatic(soaking, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                vat.getLevel(), (int) vat.getBlockPos().asLong());
        pose.popPose();
    }
}
