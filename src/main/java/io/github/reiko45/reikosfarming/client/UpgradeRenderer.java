package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.tractor.FrontTankEntity;
import io.github.reiko45.reikosfarming.tractor.TractorPartEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** Draws a tractor upgrade in its place on its tractor, placed from where the tractor is drawn this frame. */
public class UpgradeRenderer<T extends TractorPartEntity> extends EntityRenderer<T> {
    private final UpgradeModel model;
    private final ResourceLocation texture;

    public UpgradeRenderer(EntityRendererProvider.Context context, UpgradeModel model, ResourceLocation texture) {
        super(context);
        this.model = model;
        this.texture = texture;
        this.shadowRadius = 0.0F; // the tractor's own shadow covers it
    }

    @Override
    public void render(T part, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        AttachmentRenderer.turnToModel(part, entityYaw, partialTick, poseStack);
        model.setupAnim(part instanceof FrontTankEntity tank ? tank.fillLevel() : 0.0F);
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(part, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(T part) {
        return texture;
    }
}
