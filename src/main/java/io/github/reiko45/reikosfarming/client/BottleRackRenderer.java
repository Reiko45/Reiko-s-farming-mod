package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.drinks.BottleRackBlock;
import io.github.reiko45.reikosfarming.drinks.BottleRackBlockEntity;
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
 * Draws the bottles in a Bottle Rack, each lying on its side in its cubby with its neck to the left, a little way in from the
 * front. They're turned a few degrees this way and that, as bottles never quite line up.
 */
public class BottleRackRenderer implements BlockEntityRenderer<BottleRackBlockEntity> {
    private static final float SCALE = 0.36F;
    /** The middle of each cubby across (from the left as you face it) and up (from the top), in sixteenths. */
    private static final float[] CENTRES = {3.0F, 8.0F, 13.0F};
    /** How far in from the front the bottles lie. */
    private static final float INSET = 4.5F / 16.0F;
    private static final float[] TILTS = {4.0F, -3.0F, 2.0F, -5.0F, 3.0F, -2.0F, 5.0F, -4.0F, 1.0F};

    private final ItemRenderer itemRenderer;

    public BottleRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(BottleRackBlockEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (rack.getLevel() == null) {
            return;
        }
        Direction facing = rack.getBlockState().getValue(BottleRackBlock.FACING);
        Direction left = facing.getClockWise();
        int seed = (int) rack.getBlockPos().asLong();
        for (int slot = 0; slot < BottleRackBlockEntity.SLOTS; slot++) {
            ItemStack bottle = rack.bottles().get(slot);
            if (bottle.isEmpty()) {
                continue;
            }
            int row = slot / BottleRackBlockEntity.PER_ROW;
            int column = slot % BottleRackBlockEntity.PER_ROW;
            // From the middle of the block: positive is toward the left as you face the rack.
            float side = 0.5F - CENTRES[column] / 16.0F;
            float y = 1.0F - CENTRES[row] / 16.0F;
            float out = 0.5F - INSET;
            pose.pushPose();
            pose.translate(0.5F + left.getStepX() * side + facing.getStepX() * out, y,
                    0.5F + left.getStepZ() * side + facing.getStepZ() * out);
            pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F + TILTS[slot]));
            // Its middle in the middle of its place, both ways.
            BakedModel model = itemRenderer.getModel(bottle, rack.getLevel(), null, seed + slot);
            ShownItems.Room room = ShownItems.room(model);
            pose.translate(0.0F, -(room.top() - room.foot()) / 2.0F * SCALE, 0.0F);
            ShownItems.standInMiddle(pose, model, SCALE);
            itemRenderer.renderStatic(bottle, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    rack.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
