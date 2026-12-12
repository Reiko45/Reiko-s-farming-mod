package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Draws a Farm Dog in its coat, and a tame one's collar in the colour its owner dyed it. Puppies are half size. */
public class FarmDogRenderer extends MobRenderer<FarmDogEntity, FarmDogModel> {
    private static final Map<DogCoat, ResourceLocation> COATS = new EnumMap<>(DogCoat.class);
    private static final ResourceLocation COLLAR = ReikosFarming.id("textures/entity/farm_dog/collar.png");

    static {
        for (DogCoat coat : DogCoat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/farm_dog/" + coat.getSerializedName() + ".png"));
        }
    }

    public FarmDogRenderer(EntityRendererProvider.Context context) {
        super(context, new FarmDogModel(context.bakeLayer(FarmDogModel.LAYER)), 0.45F);
        addLayer(new CollarLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(FarmDogEntity dog) {
        return COATS.get(dog.getCoat());
    }

    @Override
    protected void scale(FarmDogEntity dog, PoseStack pose, float partialTick) {
        if (dog.isBaby()) {
            pose.scale(0.55F, 0.55F, 0.55F);
        }
    }

    @Override
    public void render(FarmDogEntity dog, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = dog.isBaby() ? 0.25F : 0.45F;
        super.render(dog, entityYaw, partialTick, pose, buffers, light);
    }

    /** The collar on a tame dog's ruff, tinted its dye colour. */
    private static final class CollarLayer extends RenderLayer<FarmDogEntity, FarmDogModel> {
        CollarLayer(RenderLayerParent<FarmDogEntity, FarmDogModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, FarmDogEntity dog, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (dog.isTame() && !dog.isInvisible()) {
                renderColoredCutoutModel(getParentModel(), COLLAR, pose, buffers, light, dog, dog.getCollarColor().getTextureDiffuseColor());
            }
        }
    }
}
