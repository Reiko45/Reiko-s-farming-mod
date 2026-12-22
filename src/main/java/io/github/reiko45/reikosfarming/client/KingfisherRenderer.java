package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kingfisher.KingfisherEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a kingfisher, belted (the hen with her rusty band) or common, its wings whirring in flight. */
public class KingfisherRenderer extends MobRenderer<KingfisherEntity, KingfisherModel> {
    private static final ResourceLocation BELTED = ReikosFarming.id("textures/entity/kingfisher/belted.png");
    private static final ResourceLocation BELTED_HEN = ReikosFarming.id("textures/entity/kingfisher/belted_female.png");
    private static final ResourceLocation COMMON = ReikosFarming.id("textures/entity/kingfisher/common.png");
    private static final float SCALE = 0.75F;
    /** A common kingfisher is a good deal smaller than a belted one. */
    private static final float COMMON_SCALE = 0.6F;
    private static final float SHADOW = 0.15F;

    public KingfisherRenderer(EntityRendererProvider.Context context) {
        super(context, new KingfisherModel(context.bakeLayer(KingfisherModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), KingfisherEntity::getCarried, 0.35F));
    }

    @Override
    public ResourceLocation getTextureLocation(KingfisherEntity bird) {
        if (bird.getKind() == KingfisherEntity.Kind.COMMON) {
            return COMMON;
        }
        return bird.isFemale() ? BELTED_HEN : BELTED;
    }

    @Override
    protected void scale(KingfisherEntity bird, PoseStack pose, float partialTick) {
        float scale = bird.getKind() == KingfisherEntity.Kind.COMMON ? COMMON_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(KingfisherEntity bird, float partialTick) {
        float flap = Mth.lerp(partialTick, bird.oFlap, bird.flap);
        float speed = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }
}
