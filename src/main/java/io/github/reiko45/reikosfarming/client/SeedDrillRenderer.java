package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drill.SeedDrillEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Seed Drill, its handles up when someone's pushing it, and the seeds in its box: a layer of them that rises as
 * the box fills. A drill someone's pushing is placed from where they're drawn this frame, so it stays in front of them.
 */
public class SeedDrillRenderer extends EntityRenderer<SeedDrillEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/seed_drill.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** Where the seeds lie across the box, in pixels from the middle. */
    private static final float[] SEED_SPOTS = {-12.0F, -4.0F, 4.0F, 12.0F};

    private final SeedDrillModel model;
    private final ItemRenderer itemRenderer;

    public SeedDrillRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SeedDrillModel(context.bakeLayer(SeedDrillModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.8F;
    }

    @Override
    public void render(SeedDrillEntity drill, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, drill.yRotO, drill.getYRot());
        Player pusher = drill.pusher();
        if (pusher != null) {
            Vec3 at = SeedDrillEntity.poseFor(pusher.getPosition(partialTick), yaw);
            Vec3 drawnAt = drill.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, 0.0, at.z - drawnAt.z);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        renderSeeds(drill, pose, buffers, packedLight);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(drill.spin(partialTick), pusher != null);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(drill, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Lays the seeds in the box, flat, a little higher the fuller it is. */
    private void renderSeeds(SeedDrillEntity drill, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack seeds = drill.shown();
        float fill = drill.fill();
        if (seeds.isEmpty() || fill <= 0.0F) {
            return;
        }
        float height = SeedDrillModel.BOX_FLOOR + 0.6F + fill * (SeedDrillModel.BOX_DEPTH - 1.5F);
        int shown = Mth.clamp(Mth.ceil(fill * SEED_SPOTS.length * 2), 1, SEED_SPOTS.length);
        for (int i = 0; i < shown; i++) {
            pose.pushPose();
            pose.translate(SEED_SPOTS[i] * PIXEL, height * PIXEL, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(i * 67.0F + 20.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F)); // lying down
            pose.scale(0.36F, 0.36F, 0.36F);
            itemRenderer.renderStatic(seeds, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, drill.level(),
                    drill.getId() * 31 + i);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(SeedDrillEntity drill) {
        return TEXTURE;
    }
}
