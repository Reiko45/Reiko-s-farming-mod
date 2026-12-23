package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mini.MiniAnimal;
import io.github.reiko45.reikosfarming.mini.MiniCowEntity;
import io.github.reiko45.reikosfarming.mini.MiniGoatEntity;
import io.github.reiko45.reikosfarming.mini.MiniKind;
import io.github.reiko45.reikosfarming.mini.MiniPigEntity;
import java.util.List;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/**
 * Draws a mini cow, goat or pig in its coat, on the stocky {@link MiniModels} built from the vanilla animal's own layer. The
 * entity's scale attribute shrinks the model and its shadow.
 */
public class MiniAnimalRenderer<T extends Mob & MiniAnimal, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final List<ResourceLocation> coats;

    private MiniAnimalRenderer(EntityRendererProvider.Context context, M model, EntityModel<T> features, float shadow, MiniKind kind) {
        super(context, model, shadow);
        this.coats = textures(kind, "");
        List<BreedFeaturesLayer.Look<T>> looks = textures(kind, "_features").stream()
                .map(texture -> new BreedFeaturesLayer.Look<>(features, texture)).toList();
        addLayer(new BreedFeaturesLayer<>(this, animal -> looks.get(coatOf(animal))));
    }

    private static List<ResourceLocation> textures(MiniKind kind, String suffix) {
        return kind.coats().stream()
                .map(coat -> ReikosFarming.id("textures/entity/mini/" + kind.getSerializedName() + "_" + coat + suffix + ".png"))
                .toList();
    }

    public static MiniAnimalRenderer<MiniCowEntity, MiniModels.Cow> cow(EntityRendererProvider.Context context) {
        return new MiniAnimalRenderer<>(context, new MiniModels.Cow(context.bakeLayer(ModelLayers.COW)),
                new MiniModels.CowFeatures(context.bakeLayer(CattleFeaturesModel.LAYER)), 0.7F, MiniKind.COW);
    }

    public static MiniAnimalRenderer<MiniGoatEntity, MiniModels.Goat> goat(EntityRendererProvider.Context context) {
        return new MiniAnimalRenderer<>(context, new MiniModels.Goat(context.bakeLayer(ModelLayers.GOAT)),
                new MiniModels.GoatFeatures(context.bakeLayer(GoatFeaturesModel.LAYER)), 0.7F, MiniKind.GOAT);
    }

    public static MiniAnimalRenderer<MiniPigEntity, MiniModels.Pig> pig(EntityRendererProvider.Context context) {
        return new MiniAnimalRenderer<>(context, new MiniModels.Pig(context.bakeLayer(ModelLayers.PIG)),
                new MiniModels.PigFeatures(context.bakeLayer(PigFeaturesModel.LAYER)), 0.7F, MiniKind.PIG);
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return coats.get(coatOf(animal));
    }

    private int coatOf(T animal) {
        int coat = animal.getCoat();
        return coat >= 0 && coat < coats.size() ? coat : 0;
    }
}
