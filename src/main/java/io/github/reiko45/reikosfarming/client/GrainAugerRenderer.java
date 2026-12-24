package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.conveying.GrainAugerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Shows the item a Grain Auger has been set to move, like a label on its intake: flat on top of the tube when the auger lies down,
 * and on the side of the tube facing the way the auger was built when it stands up.
 */
public class GrainAugerRenderer implements BlockEntityRenderer<GrainAugerBlockEntity> {
    private static final float SCALE = 0.3F;

    private final ItemRenderer itemRenderer;

    public GrainAugerRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(GrainAugerBlockEntity auger, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        ItemStack filter = auger.getFilter();
        if (filter.isEmpty() || auger.getLevel() == null || !auger.isIntake()) {
            return;
        }
        Direction facing = auger.getFacing();
        pose.pushPose();
        pose.translate(0.5F, 0.5F, 0.5F);
        if (facing.getAxis().isHorizontal()) {
            // Lying flat on top of the tube, its top toward the spout.
            pose.translate(facing.getStepX() * 0.15F, 12.3F / 16.0F - 0.5F, facing.getStepZ() * 0.15F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        } else {
            // Standing against the tube's north side, above the funnel (or below it, hanging down), facing out.
            pose.translate(0.0F, facing == Direction.UP ? 0.2F : -0.2F, 4.0F / 16.0F - 0.5F - 0.01F);
        }
        pose.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(filter, facing.getAxis().isHorizontal() ? ShownItems.LYING : ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                auger.getLevel(), (int) auger.getBlockPos().asLong());
        pose.popPose();
    }
}
