package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.SnowPlowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Snow Plow on its tractor, placed from where the tractor is drawn this frame (its push frame reaches back to the
 * tractor's nose), with its blade raised or lowered and angled the way it throws.
 */
public class SnowPlowRenderer extends EntityRenderer<SnowPlowEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/snow_plow.png");

    private final SnowPlowModel model;

    public SnowPlowRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SnowPlowModel(context.bakeLayer(SnowPlowModel.LAYER));
        this.shadowRadius = 0.0F; // the tractor's own shadow covers it
    }

    @Override
    public void render(SnowPlowEntity plow, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        Vec3 drawnAt = plow.getPosition(partialTick);
        CarEntity tractor = plow.tractor();
        float yaw = entityYaw;
        Vec3 origin;
        if (tractor != null) {
            yaw = Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
            origin = tractor.getPosition(partialTick);
        } else {
            // Its tractor's out of sight: work back from where the blade is.
            origin = drawnAt.subtract(Vec3.directionFromRotation(0.0F, yaw).scale(SnowPlowEntity.AHEAD));
        }
        pose.translate(origin.x - drawnAt.x, origin.y - drawnAt.y, origin.z - drawnAt.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: +z forward, -y up
        model.setupAnim(plow.lift(partialTick), plow.angle(partialTick));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(plow, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SnowPlowEntity plow) {
        return TEXTURE;
    }
}
