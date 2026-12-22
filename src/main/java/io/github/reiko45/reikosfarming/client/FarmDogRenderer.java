package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a Farm Dog, a herding dog or a working dog in its coat, and a tame one's collar in the colour its owner dyed it. Each breed
 * has its own model and its own folder of textures: a coat for each {@link DogCoat} it comes in, and its collar. Puppies are
 * half size, give or take.
 */
public class FarmDogRenderer extends MobRenderer<FarmDogEntity, HierarchicalModel<FarmDogEntity>> {
    private final Map<DogCoat, ResourceLocation> coats = new EnumMap<>(DogCoat.class);
    private final ResourceLocation collar;
    private final float shadow;
    private final float grownScale;
    private final float puppyScale;

    /** A Farm Dog. */
    public FarmDogRenderer(EntityRendererProvider.Context context) {
        this(context, new FarmDogModel(context.bakeLayer(FarmDogModel.LAYER)), "farm_dog", 0.45F, 0.55F);
    }

    /** A dog drawn with {@code model} as it is, its textures in {@code textures/entity/<folder>/}. */
    public FarmDogRenderer(EntityRendererProvider.Context context, HierarchicalModel<FarmDogEntity> model, String folder, float shadow,
            float puppyScale) {
        this(context, model, folder, shadow, 1.0F, puppyScale);
    }

    /** A dog drawn with {@code model} at {@code grownScale}, or at {@code puppyScale} when it's a puppy. */
    public FarmDogRenderer(EntityRendererProvider.Context context, HierarchicalModel<FarmDogEntity> model, String folder, float shadow,
            float grownScale, float puppyScale) {
        super(context, model, shadow);
        for (DogCoat coat : DogCoat.values()) {
            coats.put(coat, ReikosFarming.id("textures/entity/" + folder + "/" + coat.getSerializedName() + ".png"));
        }
        this.collar = ReikosFarming.id("textures/entity/" + folder + "/collar.png");
        this.shadow = shadow;
        this.grownScale = grownScale;
        this.puppyScale = puppyScale;
        addLayer(new CollarLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(FarmDogEntity dog) {
        return coats.get(dog.getCoat());
    }

    @Override
    protected void scale(FarmDogEntity dog, PoseStack pose, float partialTick) {
        float scale = dog.isBaby() ? puppyScale : grownScale;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(FarmDogEntity dog, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = dog.isBaby() ? shadow * 0.55F : shadow;
        super.render(dog, entityYaw, partialTick, pose, buffers, light);
    }

    /** The collar on a tame dog's neck, tinted its dye colour. */
    private final class CollarLayer extends RenderLayer<FarmDogEntity, HierarchicalModel<FarmDogEntity>> {
        CollarLayer(RenderLayerParent<FarmDogEntity, HierarchicalModel<FarmDogEntity>> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, FarmDogEntity dog, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (dog.isTame() && !dog.isInvisible()) {
                renderColoredCutoutModel(getParentModel(), collar, pose, buffers, light, dog, dog.getCollarColor().getTextureDiffuseColor());
            }
        }
    }
}
