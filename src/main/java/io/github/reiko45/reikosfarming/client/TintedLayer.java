package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** Something an animal has on, painted in white on a texture of its own and drawn over its coat in a colour: a collar, or a sweater. */
public class TintedLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private final ResourceLocation texture;
    private final Predicate<T> wearsIt;
    private final ToIntFunction<T> color;

    public TintedLayer(RenderLayerParent<T, M> parent, ResourceLocation texture, Predicate<T> wearsIt, ToIntFunction<T> color) {
        super(parent);
        this.texture = texture;
        this.wearsIt = wearsIt;
        this.color = color;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (wearsIt.test(animal) && !animal.isInvisible()) {
            renderColoredCutoutModel(getParentModel(), texture, pose, buffers, light, animal, color.applyAsInt(animal));
        }
    }
}
