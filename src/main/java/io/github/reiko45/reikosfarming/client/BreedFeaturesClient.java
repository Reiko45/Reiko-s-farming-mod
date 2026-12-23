package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.breed.Mohair;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.goat.Goat;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * The parts that cattle, sheep, goats, pigs and horses of a breed wear over the vanilla animal ({@link BreedFeaturesLayer}). Each breed's are in
 * its texture, {@code textures/entity/breed/<breed>_features.png}.
 */
public final class BreedFeaturesClient {
    /** The cattle that are built differently, and how. */
    private static final Map<AnimalBreed, Supplier<LayerDefinition>> CATTLE_SHAPES = Map.of(
            AnimalBreed.BRAHMAN, CattleBreedShapes::brahman,
            AnimalBreed.GIR, CattleBreedShapes::gir,
            AnimalBreed.NELORE, CattleBreedShapes::nelore,
            AnimalBreed.ANKOLE_WATUSI, CattleBreedShapes::watusi,
            AnimalBreed.HIGHLAND, CattleBreedShapes::highland);
    private static final ResourceLocation ANGORA_SHORN = ReikosFarming.id("textures/entity/breed/angora_shorn_features.png");

    private BreedFeaturesClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(BreedFeaturesClient::registerShapes);
        modEventBus.addListener(BreedFeaturesClient::addLayers);
    }

    private static void registerShapes(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CattleFeaturesModel.LAYER, CattleFeaturesModel::createLayer);
        CATTLE_SHAPES.forEach((breed, shape) -> event.registerLayerDefinition(cattleLayer(breed), shape));
        event.registerLayerDefinition(SheepFeaturesModel.LAYER, SheepFeaturesModel::createLayer);
        event.registerLayerDefinition(SheepFeaturesModel.FLEECE_LAYER, SheepFeaturesModel::createFleeceLayer);
        event.registerLayerDefinition(GoatFeaturesModel.LAYER, GoatFeaturesModel::createLayer);
        event.registerLayerDefinition(PigFeaturesModel.LAYER, PigFeaturesModel::createLayer);
        event.registerLayerDefinition(HorseFeaturesModel.LAYER, HorseFeaturesModel::createLayer);
    }

    private static ModelLayerLocation cattleLayer(AnimalBreed breed) {
        return CATTLE_SHAPES.containsKey(breed)
                ? new ModelLayerLocation(CattleFeaturesModel.LAYER.getModel(), breed.getSerializedName()) : CattleFeaturesModel.LAYER;
    }

    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        EntityModelSet models = event.getEntityModels();
        add(event, EntityType.COW, byBreed(AnimalBreed.Kind.COW,
                breed -> new CattleFeaturesModel<Cow>(models.bakeLayer(cattleLayer(breed)))));
        SheepFeaturesModel sheep = new SheepFeaturesModel(models.bakeLayer(SheepFeaturesModel.LAYER));
        add(event, EntityType.SHEEP, byBreed(AnimalBreed.Kind.SHEEP, breed -> sheep));
        GoatFeaturesModel<Goat> goat = new GoatFeaturesModel<>(models.bakeLayer(GoatFeaturesModel.LAYER));
        Function<Goat, BreedFeaturesLayer.Look<Goat>> goats = byBreed(AnimalBreed.Kind.GOAT, breed -> goat);
        BreedFeaturesLayer.Look<Goat> shorn = new BreedFeaturesLayer.Look<>(goat, ANGORA_SHORN);
        add(event, EntityType.GOAT, animal -> Mohair.looksShorn(animal) ? shorn : goats.apply(animal));
        PigFeaturesModel<Pig> pig = new PigFeaturesModel<>(models.bakeLayer(PigFeaturesModel.LAYER));
        add(event, EntityType.PIG, byBreed(AnimalBreed.Kind.PIG, breed -> pig));
        HorseFeaturesModel horse = new HorseFeaturesModel(models.bakeLayer(HorseFeaturesModel.LAYER));
        add(event, EntityType.HORSE, byBreed(AnimalBreed.Kind.HORSE, breed -> horse));
    }

    /** What each breed of {@code kind} wears. */
    private static <T extends LivingEntity> Function<T, BreedFeaturesLayer.Look<T>> byBreed(AnimalBreed.Kind kind,
            Function<AnimalBreed, EntityModel<T>> model) {
        Map<AnimalBreed, BreedFeaturesLayer.Look<T>> looks = new EnumMap<>(AnimalBreed.class);
        for (AnimalBreed breed : kind.breeds()) {
            looks.put(breed, new BreedFeaturesLayer.Look<>(model.apply(breed),
                    ReikosFarming.id("textures/entity/breed/" + breed.getSerializedName() + "_features.png")));
        }
        return animal -> looks.get(Breeds.breed(animal));
    }

    private static <T extends LivingEntity, M extends EntityModel<T>> void add(EntityRenderersEvent.AddLayers event, EntityType<T> type,
            Function<T, BreedFeaturesLayer.Look<T>> looks) {
        LivingEntityRenderer<T, M> renderer = event.getRenderer(type);
        if (renderer != null) {
            renderer.addLayer(new BreedFeaturesLayer<>(renderer, looks));
        }
    }
}
