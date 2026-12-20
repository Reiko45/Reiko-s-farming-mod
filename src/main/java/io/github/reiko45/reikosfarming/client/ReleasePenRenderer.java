package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.gamebird.PartridgeEntity;
import io.github.reiko45.reikosfarming.gamebird.PheasantEntity;
import io.github.reiko45.reikosfarming.gamebird.ReleasePenBlock;
import io.github.reiko45.reikosfarming.gamebird.ReleasePenBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Draws what's in a Release Pen: the poults on the straw, pecking and looking about (growing from striped chicks into young
 * birds in a hen's plumage), the eggs in the nest box at the back, and seeds in the feeder trough at the front.
 *
 * <p>Laid out for a pen facing north (its feeder to the north), then turned with it.
 */
public class ReleasePenRenderer implements BlockEntityRenderer<ReleasePenBlockEntity> {
    /** Where the poults stand on the straw, in sixteenths, clear of the feeder and the nest box. */
    private static final float[][] SPOTS = {{4.5F, 7.5F}, {9.0F, 6.0F}, {12.5F, 4.5F}, {5.5F, 11.5F}, {2.8F, 9.5F}, {12.0F, 8.0F},
            {7.5F, 9.0F}, {13.5F, 6.5F}};
    private static final float[] YAWS = {30.0F, 210.0F, 120.0F, 290.0F, 80.0F, 250.0F, 170.0F, 10.0F};
    /** Where the eggs lie in the nest box, in sixteenths. */
    private static final float[][] NEST = {{11.0F, 12.0F}, {13.0F, 12.5F}, {12.0F, 13.8F}, {10.5F, 13.5F}, {13.5F, 11.0F}, {11.8F, 11.0F}};
    /** The straw's surface, in sixteenths. */
    private static final float FLOOR = 1.0F;
    /** The nest's straw, in sixteenths. */
    private static final float NEST_TOP = 2.5F;
    private static final float CHICK_SCALE = 0.28F;
    private static final float GROWN_SCALE = 0.5F;
    private static final ItemStack SEEDS = new ItemStack(Items.WHEAT_SEEDS);

    private final GameBirdModel<PheasantEntity> pheasant;
    private final GameBirdModel<PartridgeEntity> partridge;
    private final ItemRenderer itemRenderer;

    public ReleasePenRenderer(BlockEntityRendererProvider.Context context) {
        this.pheasant = new GameBirdModel<>(context.bakeLayer(GameBirdModel.PHEASANT));
        this.partridge = new GameBirdModel<>(context.bakeLayer(GameBirdModel.PARTRIDGE));
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ReleasePenBlockEntity pen, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight,
            int packedOverlay) {
        if (pen.getLevel() == null) {
            return;
        }
        Direction facing = pen.getBlockState().getValue(ReleasePenBlock.FACING);
        float time = pen.getLevel().getGameTime() + partialTick;
        int seed = (int) pen.getBlockPos().asLong();
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-(facing.toYRot() + 180.0F)));
        pose.translate(-0.5F, 0.0F, -0.5F);

        List<ReleasePenBlockEntity.Shown> poults = pen.shown();
        for (int i = 0; i < poults.size() && i < SPOTS.length; i++) {
            renderPoult(poults.get(i), i, seed, time, pose, buffers, packedLight);
        }

        // The eggs in the nest box: the clutch setting, and any the pen's hens have laid.
        ItemStack clutch = pen.clutchEggs();
        int setting = clutch.isEmpty() ? 0 : Math.min(NEST.length, pen.clutchCount());
        ItemStack trayEgg = pen.trayEgg();
        int laid = trayEgg.isEmpty() ? 0 : Math.min(NEST.length - setting, pen.eggCount());
        for (int i = 0; i < setting + laid; i++) {
            ItemStack egg = i < setting ? clutch : trayEgg;
            pose.pushPose();
            pose.translate(NEST[i][0] / 16.0F, NEST_TOP / 16.0F + 0.02F, NEST[i][1] / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(i * 61.0F));
            pose.mulPose(Axis.XP.rotationDegrees(80.0F));
            pose.scale(0.2F, 0.2F, 0.2F);
            itemRenderer.renderStatic(egg, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers, pen.getLevel(),
                    seed + i);
            pose.popPose();
        }
        // Seeds in the feeder trough.
        if (pen.seedCount() > 0) {
            int heaps = pen.seedCount() > 32 ? 3 : pen.seedCount() > 8 ? 2 : 1;
            for (int i = 0; i < heaps; i++) {
                pose.pushPose();
                pose.translate((3.2F + i * 1.6F) / 16.0F, 2.1F / 16.0F, 2.8F / 16.0F);
                pose.mulPose(Axis.XP.rotationDegrees(90.0F));
                pose.mulPose(Axis.ZP.rotationDegrees(i * 70.0F));
                pose.scale(0.22F, 0.22F, 0.22F);
                itemRenderer.renderStatic(SEEDS, ItemDisplayContext.FIXED, packedLight, OverlayTexture.NO_OVERLAY, pose, buffers,
                        pen.getLevel(), seed - i);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private void renderPoult(ReleasePenBlockEntity.Shown poult, int index, int seed, float time, PoseStack pose, MultiBufferSource buffers,
            int light) {
        boolean isPheasant = poult.type().equals(GameBirds.PHEASANT.getId());
        boolean chick = poult.grown() < 0.5F;
        float cycle = (time + index * 41.0F + (seed & 63)) % 80.0F;
        float peck = cycle < 10.0F ? Mth.sin(cycle / 10.0F * Mth.PI) : 0.0F;
        float look = Mth.sin((time + index * 53.0F) / 37.0F) * 0.6F;
        float scale = Mth.lerp(poult.grown(), CHICK_SCALE, GROWN_SCALE);
        GameBirdModel<?> model = isPheasant ? pheasant : partridge;
        ResourceLocation texture = GameBirdRenderer.texture(isPheasant, poult.variant(), false, chick);
        pose.pushPose();
        pose.translate(SPOTS[index][0] / 16.0F, FLOOR / 16.0F, SPOTS[index][1] / 16.0F);
        pose.mulPose(Axis.YP.rotationDegrees(YAWS[index]));
        pose.scale(scale, scale, scale);
        // The mob model's own space: upside down, its feet at y 24.
        pose.scale(-1.0F, -1.0F, 1.0F);
        pose.translate(0.0F, -1.501F, 0.0F);
        model.poseStill(false, peck, look);
        model.renderToBuffer(pose, buffers.getBuffer(model.renderType(texture)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
