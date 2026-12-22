package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.seal.SealEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a seal: harbor, grey or harp, and the harp's pure white pup. */
public class SealRenderer extends MobRenderer<SealEntity, SealModel> {
    private static final float SCALE = 1.0F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.55F;

    public SealRenderer(EntityRendererProvider.Context context) {
        super(context, new SealModel(context.bakeLayer(SealModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), SealEntity::getCarried, 0.8F));
    }

    @Override
    public ResourceLocation getTextureLocation(SealEntity animal) {
        String kind = animal.getKind().getSerializedName();
        return ReikosFarming.id("textures/entity/seal/" + kind + (animal.isBaby() && animal.getKind() == SealEntity.Kind.HARP ? "_pup" : "") + ".png");
    }

    @Override
    protected void scale(SealEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(SealEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
