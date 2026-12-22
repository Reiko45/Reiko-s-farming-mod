package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.wilddog.AfricanWildDogEntity;
import io.github.reiko45.reikosfarming.wilddog.DholeEntity;
import io.github.reiko45.reikosfarming.wilddog.JackalEntity;
import io.github.reiko45.reikosfarming.wilddog.ManedWolfEntity;
import io.github.reiko45.reikosfarming.wilddog.WildDogs;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The working dogs and the wild dogs on the client: their models and renderers. */
public final class DogsClient {
    /** How big young ones are next to grown ones. */
    private static final float YOUNG = 0.52F;

    private DogsClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(GreatPyreneesModel.LAYER, GreatPyreneesModel::createBodyLayer);
            event.registerLayerDefinition(JackRussellModel.LAYER, JackRussellModel::createBodyLayer);
            event.registerLayerDefinition(BloodhoundModel.LAYER, BloodhoundModel::createBodyLayer);
            event.registerLayerDefinition(AfricanWildDogModel.LAYER, AfricanWildDogModel::createBodyLayer);
            event.registerLayerDefinition(DholeModel.LAYER, DholeModel::createBodyLayer);
            event.registerLayerDefinition(JackalModel.LAYER, JackalModel::createBodyLayer);
            event.registerLayerDefinition(ManedWolfModel.LAYER, ManedWolfModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            working(event, WorkingDogs.GREAT_PYRENEES.get(), GreatPyreneesModel::new, GreatPyreneesModel.LAYER, "great_pyrenees", 0.6F, GreatPyreneesModel.SCALE);
            working(event, WorkingDogs.JACK_RUSSELL.get(), JackRussellModel::new, JackRussellModel.LAYER, "jack_russell_terrier", 0.3F, JackRussellModel.SCALE);
            working(event, WorkingDogs.BLOODHOUND.get(), BloodhoundModel::new, BloodhoundModel.LAYER, "bloodhound", 0.48F, BloodhoundModel.SCALE);
            wild(event, WildDogs.AFRICAN_WILD_DOG.get(), AfricanWildDogModel::new, AfricanWildDogModel.LAYER, animal -> "african_wild_dog/" + animal.getCoat(),
                    AfricanWildDogEntity::isAsleep, 0.45F, AfricanWildDogModel.SCALE);
            wild(event, WildDogs.DHOLE.get(), DholeModel::new, DholeModel.LAYER, animal -> "dhole/" + animal.getCoat(),
                    DholeEntity::isAsleep, 0.42F, DholeModel.SCALE);
            wild(event, WildDogs.JACKAL.get(), JackalModel::new, JackalModel.LAYER, animal -> "jackal/" + animal.variantName(),
                    JackalEntity::isAsleep, 0.36F, JackalModel.SCALE);
            wild(event, WildDogs.MANED_WOLF.get(), ManedWolfModel::new, ManedWolfModel.LAYER, animal -> "maned_wolf/" + animal.variantName(),
                    ManedWolfEntity::isAsleep, 0.48F, ManedWolfModel.SCALE);
        });
    }

    private static void working(EntityRenderersEvent.RegisterRenderers event, EntityType<? extends FarmDogEntity> type,
            Function<ModelPart, CanineModel<FarmDogEntity>> model, ModelLayerLocation layer, String folder, float shadow, float scale) {
        event.registerEntityRenderer(type, context -> new FarmDogRenderer(context, model.apply(context.bakeLayer(layer)), folder, shadow, scale, scale * YOUNG));
    }

    /** One that sleeps with its eyes shut: each coat comes with a second texture for that. */
    private static <T extends Animal> void wild(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type,
            Function<ModelPart, CanineModel<T>> model, ModelLayerLocation layer, Function<T, String> coat, Predicate<T> asleep, float shadow, float scale) {
        event.registerEntityRenderer(type, (EntityRendererProvider.Context context) -> new CoatRenderer<T, CanineModel<T>>(context,
                model.apply(context.bakeLayer(layer)), shadow, animal -> coat.apply(animal) + (asleep.test(animal) ? "_asleep" : ""),
                animal -> animal.isBaby() ? scale * YOUNG : scale));
    }
}
