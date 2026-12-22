package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a prairie dog in its coat; a pup small. */
public class PrairieDogRenderer extends MobRenderer<PrairieDogEntity, PrairieDogModel> {
    private static final Map<PrairieDogEntity.Coat, ResourceLocation> TEXTURES = new EnumMap<>(PrairieDogEntity.Coat.class);
    private static final float SCALE = 0.7F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.22F;

    static {
        for (PrairieDogEntity.Coat coat : PrairieDogEntity.Coat.values()) {
            TEXTURES.put(coat, ReikosFarming.id("textures/entity/prairie_dog/" + coat.getSerializedName() + ".png"));
        }
    }

    public PrairieDogRenderer(EntityRendererProvider.Context context) {
        super(context, new PrairieDogModel(context.bakeLayer(PrairieDogModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(PrairieDogEntity animal) {
        return TEXTURES.get(animal.getCoat());
    }

    @Override
    protected void scale(PrairieDogEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(PrairieDogEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
