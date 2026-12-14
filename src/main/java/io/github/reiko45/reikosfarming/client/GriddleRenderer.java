package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import io.github.reiko45.reikosfarming.worldbread.GriddleBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws what lies on a Griddle: up to four things laid flat on the iron, two by two, each turned a little. */
public class GriddleRenderer implements BlockEntityRenderer<GriddleBlockEntity> {
    private static final float ITEM_SCALE = 0.42F;
    /** Where each spot is, in sixteenths. */
    private static final float[][] SPOTS = {{5.0F, 5.0F}, {11.0F, 5.0F}, {11.0F, 11.0F}, {5.0F, 11.0F}};
    private static final float[] TURN = {-10.0F, 14.0F, 32.0F, -24.0F};
    /** The top of the plate. */
    private static final float PLATE_Y = 2.02F;

    private final ItemRenderer itemRenderer;

    public GriddleRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(GriddleBlockEntity griddle, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (griddle.getLevel() == null) {
            return;
        }
        int seed = (int) griddle.getBlockPos().asLong();
        for (int spot = 0; spot < CookSpotsBlockEntity.SLOTS; spot++) {
            ItemStack stack = griddle.items().get(spot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(SPOTS[spot][0] / 16.0F, PLATE_Y / 16.0F + spot * 0.002F, SPOTS[spot][1] / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(TURN[spot]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, griddle.getLevel(),
                    seed + spot);
            pose.popPose();
        }
    }
}
