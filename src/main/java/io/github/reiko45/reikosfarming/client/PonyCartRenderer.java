package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pony.PonyCartEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a Pony Cart, its wheels turning as it rolls. */
public class PonyCartRenderer extends EntityRenderer<PonyCartEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/pony_cart.png");

    private final PonyCartModel model;

    public PonyCartRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new PonyCartModel(context.bakeLayer(PonyCartModel.LAYER));
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(PonyCartEntity cart, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        float yaw = Mth.rotLerp(partialTick, cart.yRotO, cart.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        // The wheels roll forward: in model space (x flipped) that's turning about +x the other way.
        model.setupAnim(Mth.lerp(partialTick, cart.wheelTurnO, cart.wheelTurn));
        model.render(pose, buffer, packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(cart, entityYaw, partialTick, pose, buffers, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PonyCartEntity cart) {
        return TEXTURE;
    }
}
