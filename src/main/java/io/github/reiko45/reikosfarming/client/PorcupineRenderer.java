package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.porcupine.PorcupineEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a porcupine in its coat, its eyes shut while it dozes; a porcupette small. */
public class PorcupineRenderer extends MobRenderer<PorcupineEntity, PorcupineModel> {
    private static final Map<PorcupineEntity.Coat, ResourceLocation> TEXTURES = new EnumMap<>(PorcupineEntity.Coat.class);
    private static final Map<PorcupineEntity.Coat, ResourceLocation> ASLEEP = new EnumMap<>(PorcupineEntity.Coat.class);
    private static final float SCALE = 0.95F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.4F;

    static {
        for (PorcupineEntity.Coat coat : PorcupineEntity.Coat.values()) {
            TEXTURES.put(coat, ReikosFarming.id("textures/entity/porcupine/" + coat.getSerializedName() + ".png"));
            ASLEEP.put(coat, ReikosFarming.id("textures/entity/porcupine/" + coat.getSerializedName() + "_asleep.png"));
        }
    }

    public PorcupineRenderer(EntityRendererProvider.Context context) {
        super(context, new PorcupineModel(context.bakeLayer(PorcupineModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(PorcupineEntity animal) {
        return (animal.getAction() == PorcupineEntity.Action.DOZING ? ASLEEP : TEXTURES).get(animal.getCoat());
    }

    @Override
    protected void scale(PorcupineEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(PorcupineEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
