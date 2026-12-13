package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.traps.FishTrapBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws what a Fish Trap has caught lying on the floor of the cage, seen through the net. */
public class FishTrapRenderer implements BlockEntityRenderer<FishTrapBlockEntity> {
    private static final float ITEM_SCALE = 0.38F;
    /** Where the first few catches lie, and which way each points. */
    private static final float[][] SPOTS = {{0.42F, 0.45F, 30.0F}, {0.6F, 0.58F, -50.0F}, {0.45F, 0.65F, 110.0F}, {0.62F, 0.38F, 200.0F}};

    private final ItemRenderer itemRenderer;

    public FishTrapRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(FishTrapBlockEntity trap, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        if (trap.getLevel() == null) {
            return;
        }
        int seed = (int) trap.getBlockPos().asLong();
        int drawn = 0;
        for (ItemStack stack : trap.catches()) {
            for (int copy = 0; copy < Math.min(2, stack.getCount()) && drawn < SPOTS.length; copy++, drawn++) {
                float[] spot = SPOTS[drawn];
                pose.pushPose();
                pose.translate(spot[0], 2.0F / 16.0F + drawn * 0.01F, spot[1]);
                pose.mulPose(Axis.YP.rotationDegrees(spot[2]));
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
                itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        trap.getLevel(), seed + drawn);
                pose.popPose();
            }
        }
    }
}
