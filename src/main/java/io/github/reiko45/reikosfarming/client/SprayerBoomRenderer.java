package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.SprayMix;
import io.github.reiko45.reikosfarming.tractor.SprayerBoomEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a Sprayer Boom behind its tractor like any attachment, with the liquid in its sight gauges as high as the tank is
 * full, in the colour of what's in it.
 */
public class SprayerBoomRenderer extends EntityRenderer<SprayerBoomEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/sprayer_boom.png");

    private final SprayerBoomModel model;

    public SprayerBoomRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SprayerBoomModel(context.bakeLayer(SprayerBoomModel.LAYER));
        this.shadowRadius = 0.8F;
    }

    @Override
    public void render(SprayerBoomEntity boom, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        poseStack.pushPose();
        AttachmentRenderer.turnToModel(boom, entityYaw, partialTick, poseStack);
        model.setupAnim(boom.lift(partialTick), boom.spin(partialTick), boom.hasWings());
        model.showLevel(boom.fillLevel());
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        model.render(poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        SprayMix mix = boom.mix();
        if (mix != null && boom.amount() > 0) {
            model.renderLiquid(poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY, 0xFF000000 | mix.color());
        }
        poseStack.popPose();
        super.render(boom, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SprayerBoomEntity boom) {
        return TEXTURE;
    }
}
