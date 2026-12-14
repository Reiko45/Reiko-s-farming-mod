package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.fryer.FryerBlock;
import io.github.reiko45.reikosfarming.fryer.FryerBlockEntity;
import io.github.reiko45.reikosfarming.worldbread.CookSpotsBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Draws what's in a Fryer: up to four things floating in the oil, two by two, each turned a little; in hot oil they bob gently.
 * With no oil they lie on the bottom of the pot.
 */
public class FryerRenderer implements BlockEntityRenderer<FryerBlockEntity> {
    private static final float ITEM_SCALE = 0.38F;
    /** Where each spot is, in sixteenths. */
    private static final float[][] SPOTS = {{5.5F, 5.5F}, {10.5F, 5.5F}, {10.5F, 10.5F}, {5.5F, 10.5F}};
    private static final float[] TURN = {-14.0F, 18.0F, 36.0F, -28.0F};

    private final ItemRenderer itemRenderer;

    public FryerRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(FryerBlockEntity fryer, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (fryer.getLevel() == null) {
            return;
        }
        BlockState state = fryer.getBlockState();
        int oil = state.hasProperty(FryerBlock.OIL) ? state.getValue(FryerBlock.OIL) : 0;
        boolean hot = state.hasProperty(FryerBlock.HOT) && state.getValue(FryerBlock.HOT);
        float surface = oil > 0 ? 1 + oil * 1.75F : 1.1F;
        float time = fryer.getLevel().getGameTime() + partialTick;
        int seed = (int) fryer.getBlockPos().asLong();
        for (int spot = 0; spot < CookSpotsBlockEntity.SLOTS; spot++) {
            ItemStack stack = fryer.items().get(spot);
            if (stack.isEmpty()) {
                continue;
            }
            // Just above the oil, so the surface never hides them; in hot oil they bob a little.
            float bob = hot ? (float) Math.sin(time * 0.25F + spot * 1.7F) * 0.12F : 0.0F;
            pose.pushPose();
            pose.translate(SPOTS[spot][0] / 16.0F, (surface + 0.35F + bob) / 16.0F + spot * 0.002F, SPOTS[spot][1] / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(TURN[spot]));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, fryer.getLevel(),
                    seed + spot);
            pose.popPose();
        }
    }
}
