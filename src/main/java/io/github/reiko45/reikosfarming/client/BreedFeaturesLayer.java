package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws what an animal of a breed has more than the vanilla animal (ears, a nose, horns, a tail, an udder) over it, in the same pose. An
 * animal without a look of its own (a common cow) gets nothing.
 */
public class BreedFeaturesLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private final Function<T, Look<T>> looks;

    /** @param looks what an animal wears, or null for nothing */
    public BreedFeaturesLayer(RenderLayerParent<T, M> parent, Function<T, Look<T>> looks) {
        super(parent);
        this.looks = looks;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Look<T> look = looks.apply(animal);
        if (look != null) {
            coloredCutoutModelCopyLayerRender(getParentModel(), look.model(), look.texture(), pose, buffers, light, animal, limbSwing,
                    limbSwingAmount, ageInTicks, netHeadYaw, headPitch, partialTick, -1);
        }
    }

    /** The parts to draw, and their texture. */
    public record Look<T extends LivingEntity>(EntityModel<T> model, ResourceLocation texture) {
    }
}
