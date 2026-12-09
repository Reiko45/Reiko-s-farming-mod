package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plow.PlowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Draws a plow behind its tractor, placed from where the tractor is drawn this frame so the two never come apart. */
public class PlowRenderer extends EntityRenderer<PlowEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/plow.png");

    private final PlowModel model;

    public PlowRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new PlowModel(context.bakeLayer(PlowModel.LAYER));
        this.shadowRadius = 0.8F;
    }

    @Override
    public void render(PlowEntity plow, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        float yaw = entityYaw;
        CarEntity tractor = plow.tractor();
        if (tractor != null) {
            float tractorYaw = Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
            Vec3 at = PlowEntity.poseFor(tractor.getPosition(partialTick), tractorYaw, tractor.carType());
            Vec3 drawnAt = plow.getPosition(partialTick);
            poseStack.translate(at.x - drawnAt.x, at.y - drawnAt.y, at.z - drawnAt.z);
            yaw = tractorYaw;
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        model.setLift(plow.lift(partialTick));
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(plow, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PlowEntity plow) {
        return TEXTURE;
    }
}
