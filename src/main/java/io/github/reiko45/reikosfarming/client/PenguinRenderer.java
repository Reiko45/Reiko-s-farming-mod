package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.penguin.PenguinEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a penguin: emperor, gentoo or African (their size is an attribute of their own), or a downy chick. */
public class PenguinRenderer extends MobRenderer<PenguinEntity, PenguinModel> {
    private static final float SCALE = 1.0F;
    private static final float YOUNG_SCALE = 0.55F;
    private static final float SHADOW = 0.3F;

    public PenguinRenderer(EntityRendererProvider.Context context) {
        super(context, new PenguinModel(context.bakeLayer(PenguinModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), PenguinEntity::getCarried, 0.6F));
    }

    @Override
    public ResourceLocation getTextureLocation(PenguinEntity animal) {
        return ReikosFarming.id("textures/entity/penguin/" + animal.getKind().getSerializedName() + (animal.isBaby() ? "_chick" : "") + ".png");
    }

    @Override
    protected void scale(PenguinEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(PenguinEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
