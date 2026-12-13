package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import io.github.reiko45.reikosfarming.herbs.DryingHookBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws the bunches tied to a Drying Hook: up to four herbs or flowers hanging head down from the ends of its cross of sticks,
 * each turned outwards, the way herbs are hung to dry.
 */
public class DryingHookRenderer implements BlockEntityRenderer<DryingHookBlockEntity> {
    private static final float ITEM_SCALE = 0.4375F;
    /** How far out along the cross each bunch hangs, from the middle of the block. */
    private static final float ARM = 5.5F / 16.0F;
    /** The middle of each bunch: its tied end just under the cross (at 12 sixteenths), the flowers hanging below. */
    private static final float ITEM_Y = 12.0F / 16.0F - ITEM_SCALE / 2.0F;
    /** A little twist each way, so the bunches don't hang stiffly alike. */
    private static final float[] TWIST = {-8.0F, 6.0F, 10.0F, -5.0F};

    private final ItemRenderer itemRenderer;

    public DryingHookRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(DryingHookBlockEntity hook, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (hook.getLevel() == null) {
            return;
        }
        int seed = (int) hook.getBlockPos().asLong();
        for (int slot = 0; slot < DryingRackBlockEntity.SLOTS; slot++) {
            ItemStack stack = hook.items().get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            // The four arms of the cross point east, south, west and north; each bunch faces out along its arm.
            pose.mulPose(Axis.YP.rotationDegrees(-90.0F * slot + TWIST[slot]));
            pose.translate(ARM, ITEM_Y, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            // Head down: tied by the stems.
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    hook.getLevel(), seed + slot);
            pose.popPose();
        }
    }
}
