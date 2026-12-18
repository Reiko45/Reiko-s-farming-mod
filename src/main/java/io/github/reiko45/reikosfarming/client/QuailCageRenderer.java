package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.quail.QuailCageBlock;
import io.github.reiko45.reikosfarming.quail.QuailCageBlockEntity;
import io.github.reiko45.reikosfarming.quail.Quails;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Draws what's in a Quail Cage: the quail on the straw, pecking and looking about (chicks smaller), eggs in the tray across the
 * front, and seeds in the feeder along the back while there are any.
 *
 * <p>Laid out for a cage facing north (its tray to the north), then turned with it.
 */
public class QuailCageRenderer implements BlockEntityRenderer<QuailCageBlockEntity> {
    /** Where the quail stand on the straw, in sixteenths: as many spots as the most a cage can be set to hold. */
    private static final float[][] SPOTS = {{5.0F, 8.0F}, {11.0F, 11.5F}, {11.0F, 7.5F}, {5.0F, 12.0F}, {8.0F, 9.8F}, {3.5F, 10.0F},
            {12.5F, 9.5F}, {8.0F, 13.0F}};
    /** Which way each quail faces, in degrees. */
    private static final float[] YAWS = {20.0F, 200.0F, 130.0F, 300.0F, 75.0F, 250.0F, 160.0F, 15.0F};
    /** The straw's surface, in sixteenths. */
    private static final float FLOOR = 2.0F;
    private static final float ADULT_SCALE = 0.55F;
    private static final float CHICK_SCALE = 0.3F;
    /** How many eggs show in the tray at most. */
    private static final int TRAY_EGGS = 5;
    private static final ItemStack EGG = new ItemStack(Quails.QUAIL_EGG.get());
    private static final ItemStack SEEDS = new ItemStack(Items.WHEAT_SEEDS);

    private final QuailModel model;
    private final ItemRenderer itemRenderer;

    public QuailCageRenderer(BlockEntityRendererProvider.Context context) {
        this.model = new QuailModel(context.bakeLayer(QuailModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(QuailCageBlockEntity cage, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (cage.getLevel() == null) {
            return;
        }
        Direction facing = cage.getBlockState().getValue(QuailCageBlock.FACING);
        float time = cage.getLevel().getGameTime() + partialTick;
        int seed = (int) cage.getBlockPos().asLong();
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-(facing.toYRot() + 180.0F)));
        pose.translate(-0.5F, 0.0F, -0.5F);

        List<QuailCageBlockEntity.Shown> quail = cage.shown();
        for (int i = 0; i < quail.size() && i < SPOTS.length; i++) {
            renderQuail(quail.get(i), i, seed, time, pose, buffers, packedLight);
        }

        // Eggs in a row along the tray, and seeds in the feeder.
        int eggs = Math.min(TRAY_EGGS, cage.eggCount());
        for (int i = 0; i < eggs; i++) {
            pose.pushPose();
            // Each egg stands in the tray leaning back a little, so they show over its lip from the front.
            pose.translate((3.0F + i * 2.5F) / 16.0F, 3.0F / 16.0F, 1.9F / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.mulPose(Axis.XP.rotationDegrees(-25.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(i * 47.0F % 30.0F - 15.0F));
            pose.scale(0.22F, 0.22F, 0.22F);
            itemRenderer.renderStatic(EGG, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                    cage.getLevel(), seed + i);
            pose.popPose();
        }
        if (cage.seedCount() > 0) {
            int heaps = cage.seedCount() > 32 ? 3 : cage.seedCount() > 8 ? 2 : 1;
            for (int i = 0; i < heaps; i++) {
                pose.pushPose();
                pose.translate((5.0F + i * 3.0F) / 16.0F, 3.6F / 16.0F, 14.0F / 16.0F);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(i * 70.0F));
                pose.scale(0.3F, 0.3F, 0.3F);
                itemRenderer.renderStatic(SEEDS, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        cage.getLevel(), seed - i);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private void renderQuail(QuailCageBlockEntity.Shown quail, int index, int seed, float time, PoseStack pose,
            MultiBufferSource buffers, int light) {
        // Each bird pecks at the straw now and then, and looks about the rest of the time, out of step with the others.
        float cycle = (time + index * 37.0F + (seed & 63)) % 90.0F;
        float peck = cycle < 12.0F ? Mth.sin(cycle / 12.0F * Mth.PI) : 0.0F;
        float look = Mth.sin((time + index * 53.0F) / 40.0F) * 0.6F;
        float scale = (quail.baby() ? CHICK_SCALE : ADULT_SCALE) * (float) (1.0 + Breeds.size(quail.breed()));
        pose.pushPose();
        pose.translate(SPOTS[index][0] / 16.0F, FLOOR / 16.0F, SPOTS[index][1] / 16.0F);
        pose.mulPose(Axis.YP.rotationDegrees(YAWS[index]));
        pose.scale(scale, scale, scale);
        // The mob model's own space: upside down, its feet at y 24.
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        model.poseResting(peck, look);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(QuailRenderer.texture(quail.variant(), quail.breed(), quail.baby()))), light,
                OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
