package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plough.HorseSeederEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Horse Seeder, its openers down in the soil or lifted, the seeds in its box (a layer of them that rises as the box
 * fills), and its traces (see {@link HorseImplementRenderer}).
 */
public class HorseSeederRenderer extends HorseImplementRenderer<HorseSeederEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/horse_seeder.png");
    private static final int[] STRAP_PATCH = {HorseSeederModel.STRAP_U, HorseSeederModel.STRAP_V, 8, 4,
            HorseSeederModel.TEXTURE_WIDTH, HorseSeederModel.TEXTURE_HEIGHT};
    /** Where the seeds lie across the box, in pixels from the middle. */
    private static final float[] SEED_SPOTS = {-16.0F, -8.0F, 0.0F, 8.0F, 16.0F};

    private final HorseSeederModel model;
    private final ItemRenderer itemRenderer;

    public HorseSeederRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HorseSeederModel(context.bakeLayer(HorseSeederModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 1.0F;
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }

    @Override
    protected int[] strapPatch() {
        return STRAP_PATCH;
    }

    @Override
    protected void renderBody(HorseSeederEntity seeder, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        renderSeeds(seeder, pose, buffers, packedLight);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up, +x to its right
        model.setupAnim(seeder.spin(partialTick), seeder.raised(partialTick));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
    }

    /** Lays the seeds in the box, flat, a little higher the fuller it is (quickly at first, so a few seeds still show over its deep sides). */
    private void renderSeeds(HorseSeederEntity seeder, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack seeds = seeder.shown();
        float fill = seeder.fill();
        if (seeds.isEmpty() || fill <= 0.0F) {
            return;
        }
        float height = HorseSeederModel.BOX_FLOOR + 0.6F + Mth.sqrt(fill) * (HorseSeederModel.BOX_DEPTH - 1.5F);
        int shown = Mth.clamp(Mth.ceil(fill * SEED_SPOTS.length * 2), 1, SEED_SPOTS.length);
        for (int i = 0; i < shown; i++) {
            pose.pushPose();
            pose.translate(SEED_SPOTS[i] * PIXEL, height * PIXEL, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(i * 67.0F + 20.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F)); // lying down
            pose.scale(0.36F, 0.36F, 0.36F);
            itemRenderer.renderStatic(seeds, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, seeder.level(),
                    seeder.getId() * 31 + i);
            pose.popPose();
        }
    }

    @Override
    protected Vec3 whippletreeEnd(HorseSeederEntity seeder, int side, float yaw, float partialTick) {
        return pointAt(side * HorseSeederModel.WHIPPLETREE_SIDE, HorseSeederModel.WHIPPLETREE_HEIGHT, HorseSeederModel.WHIPPLETREE_FORWARD, yaw);
    }
}
