package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlock;
import io.github.reiko45.reikosfarming.smokehouse.SmokehouseBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what hangs in a Smokehouse: up to six pieces of meat or fish hanging from its two rails,
 * three on the rail behind the door and three on the back rail, seen through the bars of the door.
 */
public class SmokehouseRenderer implements BlockEntityRenderer<SmokehouseBlockEntity> {
    private static final float ITEM_SCALE = 0.3125F;
    /** Where the middle of each hanging item is, in sixteenths: three across, under the front rail then the back rail. */
    private static final float[] HOOK_X = {5.5F, 8.0F, 10.5F};
    private static final float[] RAIL_Z = {5.5F, 10.0F};
    private static final float ITEM_Y = 8.5F;
    /** A little turn each way, so the meat hangs naturally. */
    private static final float[] TWIST = {-14.0F, 6.0F, 16.0F, 10.0F, -8.0F, -16.0F};

    private final ItemRenderer itemRenderer;

    public SmokehouseRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SmokehouseBlockEntity smokehouse, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (smokehouse.getLevel() == null) {
            return;
        }
        Direction facing = smokehouse.getBlockState().getValue(SmokehouseBlock.FACING);
        int seed = (int) smokehouse.getBlockPos().asLong();
        for (int slot = 0; slot < SmokehouseBlockEntity.SLOTS; slot++) {
            ItemStack stack = smokehouse.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            int rail = slot / HOOK_X.length;
            int hook = slot % HOOK_X.length;
            pose.pushPose();
            // Turn the block's space so the door is on the north side, as the model is drawn.
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(-((facing.toYRot() + 180.0F) % 360.0F)));
            pose.translate(HOOK_X[hook] / 16.0F - 0.5F, ITEM_Y / 16.0F + ITEM_SCALE / 2.0F, RAIL_Z[rail] / 16.0F - 0.5F + hook * 0.01F);
            pose.mulPose(Axis.YP.rotationDegrees(TWIST[slot]));
            ShownItems.hang(pose, itemRenderer.getModel(stack, smokehouse.getLevel(), null, seed + slot), ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    smokehouse.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
