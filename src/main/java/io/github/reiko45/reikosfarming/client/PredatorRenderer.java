package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Draws a coyote or bobcat in its coat, and asleep, with its eyes shut ({@code <coat>_asleep.png}). */
public class PredatorRenderer<T extends PredatorEntity, M extends EntityModel<T>> extends NightCritterRenderer<T, M> {
    private final String kind;
    private final Map<String, ResourceLocation> asleep = new HashMap<>();

    public PredatorRenderer(EntityRendererProvider.Context context, M model, String kind, float scale, float shadow) {
        super(context, model, kind, scale, shadow);
        this.kind = kind;
    }

    @Override
    public ResourceLocation getTextureLocation(T predator) {
        return predator.isAsleep() ? asleep.computeIfAbsent(predator.variantName(),
                coat -> ReikosFarming.id("textures/entity/" + kind + "/" + coat + "_asleep.png")) : super.getTextureLocation(predator);
    }
}
