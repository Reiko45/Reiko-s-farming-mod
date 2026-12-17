package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.potato.ChittingTrayBlock;
import io.github.reiko45.reikosfarming.potato.ChittingTrayBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the potatoes in a Chitting Tray's six cups, sat up a little in each so you can see them from the side; a chitted one is
 * drawn as itself, sprouts and all.
 */
public class ChittingTrayRenderer implements BlockEntityRenderer<ChittingTrayBlockEntity> {
    /** In the cups, which are 1 to 3 sixteenths up. */
    private static final float ITEM_Y = 2.6F / 16.0F;
    private static final float ITEM_SCALE = 0.3F;
    /** The cups' middles across the tray (3 of them) and along it (2), for a tray facing north, in sixteenths. */
    private static final float[] ACROSS = {3.85F, 8.0F, 12.15F};
    private static final float[] ALONG = {5.85F, 10.15F};

    private final ItemRenderer itemRenderer;

    public ChittingTrayRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ChittingTrayBlockEntity tray, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (tray.getLevel() == null) {
            return;
        }
        Direction facing = tray.getBlockState().getValue(ChittingTrayBlock.FACING);
        int seed = (int) tray.getBlockPos().asLong();
        for (int cup = 0; cup < ChittingTrayBlockEntity.CUPS; cup++) {
            ItemStack stack = tray.items().get(cup);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() + 180.0F));
            pose.translate(ACROSS[cup % 3] / 16.0F - 0.5F, ITEM_Y, ALONG[cup / 3] / 16.0F - 0.5F);
            // Sat up a little, leaning back, each turned its own way.
            pose.mulPose(Axis.YP.rotationDegrees(((seed + cup * 37) & 3) * 12.0F - 18.0F));
            pose.mulPose(Axis.XP.rotationDegrees(65.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    tray.getLevel(), seed + cup);
            pose.popPose();
        }
    }
}
