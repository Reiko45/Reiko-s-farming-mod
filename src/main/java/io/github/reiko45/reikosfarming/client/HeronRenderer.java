package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.heron.HeronEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a heron: great blue, grey or a white egret, or a grey, downy chick. */
public class HeronRenderer extends MobRenderer<HeronEntity, HeronModel> {
    private static final float SCALE = 1.0F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.35F;

    public HeronRenderer(EntityRendererProvider.Context context) {
        super(context, new HeronModel(context.bakeLayer(HeronModel.LAYER)), SHADOW);
        addLayer(new MouthItemLayer<>(this, context.getItemInHandRenderer(), HeronEntity::getCarried, 0.6F));
    }

    @Override
    public ResourceLocation getTextureLocation(HeronEntity animal) {
        String kind = animal.isBaby() ? "chick" : animal.getKind().getSerializedName();
        return ReikosFarming.id("textures/entity/heron/" + kind + ".png");
    }

    @Override
    protected void scale(HeronEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(HeronEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
