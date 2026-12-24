package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlock;
import io.github.reiko45.reikosfarming.icehouse.IceBoxBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the drinks in an Ice Box standing up in the ice, one in each corner of the crate, each turned a little differently.
 * With no ice they stand on the straw at the bottom.
 */
public class IceBoxRenderer implements BlockEntityRenderer<IceBoxBlockEntity> {
    private static final float ITEM_SCALE = 0.42F;
    /** Where the four spots are, across the crate. */
    private static final float[][] SPOTS = {{0.32F, 0.32F}, {0.68F, 0.32F}, {0.32F, 0.68F}, {0.68F, 0.68F}};
    private static final float[] TURNS = {20.0F, -35.0F, 60.0F, -10.0F};

    private final ItemRenderer itemRenderer;

    public IceBoxRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    /** How high the ice comes in a box this full, in blocks: the straw at the bottom when it's empty. */
    public static float iceHeight(int fill) {
        return switch (fill) {
            case 0 -> 2.0F / 16.0F;
            case 1 -> 5.0F / 16.0F;
            case 2 -> 8.0F / 16.0F;
            case 3 -> 10.0F / 16.0F;
            default -> 12.0F / 16.0F;
        };
    }

    @Override
    public void render(IceBoxBlockEntity box, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (box.getLevel() == null) {
            return;
        }
        float surface = iceHeight(box.getBlockState().getValue(IceBoxBlock.FILL));
        int seed = (int) box.getBlockPos().asLong();
        for (int slot = 0; slot < IceBoxBlockEntity.SLOTS; slot++) {
            ItemStack drink = box.drinks().get(slot);
            if (drink.isEmpty()) {
                continue;
            }
            pose.pushPose();
            // Sunk a little way into the ice, so it looks packed in.
            pose.translate(SPOTS[slot][0], surface - 1.5F / 16.0F, SPOTS[slot][1]);
            pose.mulPose(Axis.YP.rotationDegrees(TURNS[slot]));
            ShownItems.standInMiddle(pose, itemRenderer.getModel(drink, box.getLevel(), null, seed + slot), ITEM_SCALE);
            itemRenderer.renderStatic(drink, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    box.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
