package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity.Kind;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws a hawk or an eagle, grown or in its brown young plumage, with the stick or the fish it's carrying in its talons. */
public class RaptorRenderer extends MobRenderer<RaptorEntity, RaptorModel> {
    private static final float HAWK_SCALE = 0.8F;
    private static final float EAGLE_SCALE = 1.12F;

    public RaptorRenderer(EntityRendererProvider.Context context) {
        super(context, new RaptorModel(context.bakeLayer(RaptorModel.LAYER)), 0.35F);
        addLayer(new CarriedLayer(this, context.getItemRenderer()));
    }

    @Override
    protected void scale(RaptorEntity bird, PoseStack poseStack, float partialTick) {
        float scale = bird.kind().isEagle() ? EAGLE_SCALE : HAWK_SCALE;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(RaptorEntity bird) {
        return texture(bird.kind(), bird.isYoung());
    }

    private static ResourceLocation texture(Kind kind, boolean young) {
        return ReikosFarming.id("textures/entity/raptor/" + kind.getSerializedName() + (young ? "_young" : "") + ".png");
    }

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(RaptorEntity bird, float partialTick) {
        float flap = Mth.lerp(partialTick, bird.oFlap, bird.flap);
        float speed = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }

    /** A stick for the nest, or a fish, slung under it. */
    private static final class CarriedLayer extends RenderLayer<RaptorEntity, RaptorModel> {
        private final ItemRenderer itemRenderer;

        CarriedLayer(RaptorRenderer renderer, ItemRenderer itemRenderer) {
            super(renderer);
            this.itemRenderer = itemRenderer;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, RaptorEntity bird, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack carried = bird.carried();
            if (carried.isEmpty() || bird.isInvisible()) {
                return;
            }
            pose.pushPose();
            // Lengthwise, in its talons.
            pose.translate(0.0F, bird.isFlying() ? 1.1F : 1.45F, bird.isFlying() ? 0.5F : -0.1F);
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
            pose.scale(0.6F, 0.6F, 0.6F);
            itemRenderer.renderStatic(bird, carried, ItemDisplayContext.FIXED, false, pose, buffers, bird.level(), light,
                    OverlayTexture.NO_OVERLAY, bird.getId());
            pose.popPose();
        }
    }
}
