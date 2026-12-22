package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reptile.GardenSnakeEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a garden snake of its kind; a young one small. */
public class GardenSnakeRenderer extends MobRenderer<GardenSnakeEntity, GardenSnakeModel> {
    private static final Map<GardenSnakeEntity.Kind, ResourceLocation> TEXTURES = new EnumMap<>(GardenSnakeEntity.Kind.class);
    private static final float SCALE = 0.6F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.0F;

    static {
        for (GardenSnakeEntity.Kind kind : GardenSnakeEntity.Kind.values()) {
            TEXTURES.put(kind, ReikosFarming.id("textures/entity/garden_snake/" + kind.getSerializedName() + ".png"));
        }
    }

    public GardenSnakeRenderer(EntityRendererProvider.Context context) {
        super(context, new GardenSnakeModel(context.bakeLayer(GardenSnakeModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(GardenSnakeEntity animal) {
        return TEXTURES.get(animal.getKind());
    }

    @Override
    protected void scale(GardenSnakeEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(GardenSnakeEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
