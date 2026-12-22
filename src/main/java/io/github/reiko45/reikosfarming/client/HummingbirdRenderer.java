package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity.Kind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a hummingbird. The feathers on a male's throat (his gorget) shine like metal: nearly black from most sides, they flash into
 * full colour as he turns to face you ({@link GorgetLayer}).
 */
public class HummingbirdRenderer extends MobRenderer<HummingbirdEntity, HummingbirdModel> {
    private static final float SCALE = 0.42F;
    /** A violet sabrewing is a giant among them. */
    private static final float SABREWING_SCALE = 0.54F;

    public HummingbirdRenderer(EntityRendererProvider.Context context) {
        super(context, new HummingbirdModel(context.bakeLayer(HummingbirdModel.LAYER)), 0.1F);
        addLayer(new GorgetLayer(this));
    }

    @Override
    protected void scale(HummingbirdEntity bird, PoseStack poseStack, float partialTick) {
        float scale = bird.kind() == Kind.VIOLET_SABREWING ? SABREWING_SCALE : SCALE;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(HummingbirdEntity bird) {
        return texture(bird, bird.isFemale() ? "_female" : "_male");
    }

    private static ResourceLocation texture(HummingbirdEntity bird, String which) {
        return ReikosFarming.id("textures/entity/hummingbird/" + bird.kindName() + which + ".png");
    }

    /** How far through its wing beat it is. */
    @Override
    protected float getBob(HummingbirdEntity bird, float partialTick) {
        float flap = Mth.lerp(partialTick, bird.oFlap, bird.flap);
        float speed = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }

    /** How brightly {@code bird}'s gorget shines at someone at {@code eye}: 0 from the side or behind, 1 face to face. */
    static float shine(HummingbirdEntity bird, Vec3 eye) {
        Vec3 toward = eye.subtract(bird.getEyePosition()).normalize();
        Vec3 facing = Vec3.directionFromRotation(0.0F, bird.getYHeadRot());
        return (float) Mth.clamp((facing.dot(toward) - 0.35) / 0.45, 0.0, 1.0);
    }

    /** The gorget: the throat (all the head, for an Anna's) drawn again over the bird, dark or shining. */
    private static final class GorgetLayer extends RenderLayer<HummingbirdEntity, HummingbirdModel> {
        GorgetLayer(HummingbirdRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, HummingbirdEntity bird, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (bird.isInvisible() || bird.isFemale()) {
                return;
            }
            float shine = shine(bird, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
            float bright = 0.22F + 0.78F * shine;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture(bird, "_gorget"))), light,
                    LivingEntityRenderer.getOverlayCoords(bird, 0.0F), FastColor.ARGB32.colorFromFloat(1.0F, bright, bright, bright));
        }
    }
}
