package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Draws an animal in its coat, {@code textures/entity/<coat>.png}, at its size: {@code coat} and {@code size} say which, and how much
 * smaller or bigger than its model it is. Its model is drawn from its feet up, whatever the size.
 */
public class CoatRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final Map<String, ResourceLocation> textures = new HashMap<>();
    private final Function<T, String> coat;
    private final ToDoubleFunction<T> size;

    public CoatRenderer(EntityRendererProvider.Context context, M model, float shadow, Function<T, String> coat, ToDoubleFunction<T> size) {
        super(context, model, shadow);
        this.coat = coat;
        this.size = size;
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return textures.computeIfAbsent(coat.apply(animal), name -> ReikosFarming.id("textures/entity/" + name + ".png"));
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float scale = (float) size.applyAsDouble(animal);
        pose.scale(scale, scale, scale);
    }
}
