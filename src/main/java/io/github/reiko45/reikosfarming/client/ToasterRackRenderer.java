package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.toast.ToasterRackBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what leans on a Toaster Rack: one thing against each of its four wire sides, standing on the plate and tipped in toward
 * the middle post.
 */
public class ToasterRackRenderer implements BlockEntityRenderer<ToasterRackBlockEntity> {
    private static final float ITEM_SCALE = 0.38F;
    /** How far out from the middle each piece stands, in blocks: just outside the wire it leans on. */
    private static final float OUT = 0.27F;
    /** How far each piece leans in, in degrees: as far as the wires do in the model. */
    private static final float LEAN = 22.5F;

    private final ItemRenderer itemRenderer;

    public ToasterRackRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ToasterRackBlockEntity rack, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (rack.getLevel() == null) {
            return;
        }
        int seed = (int) rack.getBlockPos().asLong();
        for (int slot = 0; slot < ToasterRackBlockEntity.SLOTS; slot++) {
            ItemStack stack = rack.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 1.0F / 16.0F, 0.5F);
            // Slot 0 leans on the north side, then east, south and west.
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F * slot));
            pose.translate(0.0F, 0.0F, -OUT);
            pose.mulPose(Axis.XP.rotationDegrees(LEAN));
            pose.translate(0.0F, ITEM_SCALE / 2.0F, 0.0F);
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, rack.getLevel(),
                    seed + slot);
            pose.popPose();
        }
    }
}
