package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws one of the jungle's animals or the small hunters: its texture by what it is and does ({@code textures/entity/<texture>.png}), at
 * its size, a baby at half that.
 */
public class WildAnimalRenderer<T extends Mob, M extends PartsModel<T>> extends MobRenderer<T, M> {
    private static final float BABY_SCALE = 0.5F;
    private static final Map<String, ResourceLocation> TEXTURES = new HashMap<>();

    private final float shadow;
    private final Function<T, String> texture;
    private final Function<T, Float> scale;

    public WildAnimalRenderer(EntityRendererProvider.Context context, M model, float shadow, Function<T, Float> scale, Function<T, String> texture) {
        super(context, model, shadow);
        this.shadow = shadow;
        this.scale = scale;
        this.texture = texture;
    }

    static ResourceLocation texture(String name) {
        return TEXTURES.computeIfAbsent(name, path -> ReikosFarming.id("textures/entity/" + path + ".png"));
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return texture(texture.apply(animal));
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float size = scale.apply(animal) * (animal.isBaby() ? BABY_SCALE : 1.0F);
        pose.scale(size, size, size);
    }

    @Override
    public void render(T animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? shadow * BABY_SCALE : shadow;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }

    /** With what it's carrying drawn {@code size} blocks across, where {@code place} (in the posed model) puts it. */
    WildAnimalRenderer<T, M> carrying(EntityRendererProvider.Context context, Function<T, ItemStack> item, float size, BiConsumer<M, PoseStack> place) {
        addLayer(new CarriedLayer<>(this, context.getItemInHandRenderer(), item, size, place));
        return this;
    }

    /** With another skin over its own: {@code texture} (null for none). */
    WildAnimalRenderer<T, M> wearing(Function<T, String> texture) {
        addLayer(new CoatLayer<>(this, texture));
        return this;
    }

    /** What's in its hand, foot or mouth. */
    private static final class CarriedLayer<T extends Mob, M extends PartsModel<T>> extends RenderLayer<T, M> {
        private final ItemInHandRenderer itemRenderer;
        private final Function<T, ItemStack> item;
        private final float size;
        private final BiConsumer<M, PoseStack> place;

        CarriedLayer(RenderLayerParent<T, M> parent, ItemInHandRenderer itemRenderer, Function<T, ItemStack> item, float size,
                BiConsumer<M, PoseStack> place) {
            super(parent);
            this.itemRenderer = itemRenderer;
            this.item = item;
            this.size = size;
            this.place = place;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack carried = item.apply(animal);
            if (carried.isEmpty() || animal.isInvisible()) {
                return;
            }
            pose.pushPose();
            place.accept(getParentModel(), pose);
            pose.scale(size, -size, -size); // the model's built upside down, for the game's way of drawing it
            itemRenderer.renderItem(animal, carried, ItemDisplayContext.FIXED, false, pose, buffers, light);
            pose.popPose();
        }
    }

    /** What's growing in its coat. */
    private static final class CoatLayer<T extends Mob, M extends PartsModel<T>> extends RenderLayer<T, M> {
        private final Function<T, String> texture;

        CoatLayer(RenderLayerParent<T, M> parent, Function<T, String> texture) {
            super(parent);
            this.texture = texture;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            String name = texture.apply(animal);
            if (name != null && !animal.isInvisible()) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture(name))), light,
                        LivingEntityRenderer.getOverlayCoords(animal, 0.0F));
            }
        }
    }
}
