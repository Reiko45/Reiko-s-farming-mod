package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/**
 * Draws a Farm Dog, a herding dog, a working dog or a pet dog in its coat, a tame one's collar in the colour its owner dyed it, its
 * harness while it's in a Dog Sled's traces, and whatever it's carrying in its mouth. Each breed has its own model and its own folder of
 * textures: one for each {@link DogCoat} it comes in, and its collar. Puppies are half size, give or take.
 */
public class FarmDogRenderer<M extends HierarchicalModel<FarmDogEntity> & MouthItemLayer.Mouth<FarmDogEntity>> extends MobRenderer<FarmDogEntity, M> {
    /** The breeds with a texture for their harness. Any others that pull a sled do it in their collar. */
    private static final Set<String> HARNESSED = Set.of("husky", "german_shepherd", "saint_bernard", "great_pyrenees");

    private final Map<String, ResourceLocation> skins = new HashMap<>();
    private final String folder;
    private final float shadow;
    private final float grownScale;
    private final float puppyScale;

    /** A dog drawn with {@code model} as it is, its textures in {@code textures/entity/<folder>/}. */
    public FarmDogRenderer(EntityRendererProvider.Context context, M model, String folder, float shadow, float puppyScale) {
        this(context, model, folder, shadow, 1.0F, puppyScale);
    }

    /** A dog drawn with {@code model} at {@code grownScale}, or at {@code puppyScale} when it's a puppy. */
    public FarmDogRenderer(EntityRendererProvider.Context context, M model, String folder, float shadow, float grownScale, float puppyScale) {
        super(context, model, shadow);
        this.folder = folder;
        this.shadow = shadow;
        this.grownScale = grownScale;
        this.puppyScale = puppyScale;
        if (HARNESSED.contains(folder)) {
            addLayer(new TintedLayer<>(this, texture("harness"), FarmDogEntity::isHitched, dog -> -1));
        }
        addLayer(new TintedLayer<>(this, texture("collar"), FarmDogEntity::isTame, dog -> dog.getCollarColor().getTextureDiffuseColor()));
        addLayer(new BallModel.InMouth<>(this, context, LivingEntity::getMainHandItem, 1.0F / grownScale));
    }

    /** A Farm Dog's. */
    public static FarmDogRenderer<FarmDogModel> farmDog(EntityRendererProvider.Context context) {
        return new FarmDogRenderer<>(context, new FarmDogModel(context.bakeLayer(FarmDogModel.LAYER)), "farm_dog", 0.45F,
                FarmDogModel.SCALE, FarmDogModel.SCALE * 0.55F);
    }

    private ResourceLocation texture(String name) {
        return ReikosFarming.id("textures/entity/" + folder + "/" + name + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(FarmDogEntity dog) {
        return skins.computeIfAbsent(dog.skin(), this::texture);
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
}
