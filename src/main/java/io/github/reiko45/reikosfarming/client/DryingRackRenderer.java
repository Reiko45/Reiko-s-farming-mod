package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.drying.DryingRackBlock;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what lies on a Drying Rack: up to four items laid flat on the tray, one in each corner,
 * the way a campfire draws the food on it.
 */
public class DryingRackRenderer implements BlockEntityRenderer<DryingRackBlockEntity> {
    /** Just above the mesh, which is 8 sixteenths up. */
    private static final float ITEM_Y = 8.3F / 16.0F;
    private static final float ITEM_SCALE = 0.375F;
    /** How far each item sits from the middle of the tray. */
    private static final float OFFSET = 0.3125F;

    private final ItemRenderer itemRenderer;

    public DryingRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DryingRackBlockEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (rack.getLevel() == null) {
            return;
        }
        Direction facing = rack.getBlockState().getValue(DryingRackBlock.FACING);
        int seed = (int) rack.getBlockPos().asLong();
        for (int slot = 0; slot < DryingRackBlockEntity.SLOTS; slot++) {
            ItemStack stack = rack.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, ITEM_Y, 0.5F);
            Direction corner = Direction.from2DDataValue((slot + facing.get2DDataValue()) % 4);
            pose.mulPose(Axis.YP.rotationDegrees(-corner.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.translate(-OFFSET, -OFFSET, 0.0F);
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    rack.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
