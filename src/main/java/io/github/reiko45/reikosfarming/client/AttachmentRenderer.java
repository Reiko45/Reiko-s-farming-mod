package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a tractor attachment behind its tractor, placed from where the tractor is drawn this frame so the two never come
 * apart.
 */
public class AttachmentRenderer<T extends AttachmentEntity> extends EntityRenderer<T> {
    private final AttachmentModel model;
    private final ResourceLocation texture;

    public AttachmentRenderer(EntityRendererProvider.Context context, AttachmentModel model, ResourceLocation texture) {
        super(context);
        this.model = model;
        this.texture = texture;
        this.shadowRadius = 0.8F;
    }

    @Override
    public void render(T attachment, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        turnToModel(attachment, entityYaw, partialTick, poseStack);
        model.setupAnim(attachment.lift(partialTick), attachment.spin(partialTick), attachment.hasWings());
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(attachment, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /**
     * Moves the pose from where {@code part} is drawn to its place on its tractor as the tractor is drawn this frame, and
     * turns it to model space: facing +z the way the tractor faces, with -y up.
     */
    static void turnToModel(TractorPartEntity part, float entityYaw, float partialTick, PoseStack poseStack) {
        float yaw = entityYaw;
        CarEntity tractor = part.tractor();
        if (tractor != null) {
            float tractorYaw = Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
            Vec3 at = part.placeOn(tractor.getPosition(partialTick), tractorYaw, tractor.carType());
            Vec3 drawnAt = part.getPosition(partialTick);
            poseStack.translate(at.x - drawnAt.x, at.y - drawnAt.y, at.z - drawnAt.z);
            yaw = tractorYaw;
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(-yaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(T attachment) {
        return texture;
    }
}
