package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Draws an animal whose model is built bigger or smaller than it is in the world (small ones are built big, for room to paint them): it
 * only takes a texture, a scale and a shadow. The sea life and the shorebirds use it.
 */
public class ScaledMobRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final Function<T, String> texture;
    private final ToDoubleFunction<T> scale;
    private final float shadow;

    /**
     * @param shadow  how wide its shadow is at a scale of 1
     * @param texture the name of its texture, in textures/entity/
     * @param scale   how much bigger than its model it is
     */
    public ScaledMobRenderer(EntityRendererProvider.Context context, M model, float shadow, Function<T, String> texture, ToDoubleFunction<T> scale) {
        super(context, model, shadow);
        this.texture = texture;
        this.scale = scale;
        this.shadow = shadow;
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return ReikosFarming.id("textures/entity/" + texture.apply(animal) + ".png");
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float size = (float) scale.applyAsDouble(animal);
        pose.scale(size, size, size);
    }

    @Override
    public void render(T animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = shadow * (float) scale.applyAsDouble(animal);
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
