package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.petcat.PetCatEntity;
import io.github.reiko45.reikosfarming.petcat.PetCats;
import io.github.reiko45.reikosfarming.petcat.SphynxEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import java.util.function.Consumer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** The pet breeds of dog and cat on the client: their models and renderers, the Dog Sled's and the Ball's. */
public final class PetsClient {
    /** How big kittens are next to grown cats. */
    private static final float KITTEN = 0.5F;

    private PetsClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HuskyModel.LAYER, HuskyModel::createBodyLayer);
            event.registerLayerDefinition(DalmatianModel.LAYER, DalmatianModel::createBodyLayer);
            event.registerLayerDefinition(GoldenRetrieverModel.LAYER, GoldenRetrieverModel::createBodyLayer);
            event.registerLayerDefinition(GermanShepherdModel.LAYER, GermanShepherdModel::createBodyLayer);
            event.registerLayerDefinition(DachshundModel.LAYER, DachshundModel::createBodyLayer);
            event.registerLayerDefinition(PoodleModel.LAYER, PoodleModel::createBodyLayer);
            event.registerLayerDefinition(PugModel.LAYER, PugModel::createBodyLayer);
            event.registerLayerDefinition(SaintBernardModel.LAYER, SaintBernardModel::createBodyLayer);
            event.registerLayerDefinition(DogSledModel.LAYER, DogSledModel::createBodyLayer);
            event.registerLayerDefinition(BallModel.LAYER, BallModel::createLayer);
            event.registerLayerDefinition(PetCatLayers.MAINE_COON.layer(), PetCatLayers::maineCoon);
            event.registerLayerDefinition(PetCatLayers.SIAMESE.layer(), PetCatLayers::siamese);
            event.registerLayerDefinition(PetCatLayers.PERSIAN.layer(), PetCatLayers::persian);
            event.registerLayerDefinition(PetCatLayers.SPHYNX.layer(), PetCatLayers::sphynx);
            event.registerLayerDefinition(PetCatLayers.BENGAL.layer(), PetCatLayers::bengal);
            event.registerLayerDefinition(PetCatLayers.SCOTTISH_FOLD.layer(), PetCatLayers::scottishFold);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            DogsClient.working(event, PetDogs.HUSKY.get(), HuskyModel::new, HuskyModel.LAYER, "husky", 0.48F, HuskyModel.SCALE);
            DogsClient.working(event, PetDogs.DALMATIAN.get(), DalmatianModel::new, DalmatianModel.LAYER, "dalmatian", 0.45F, DalmatianModel.SCALE);
            DogsClient.working(event, PetDogs.GOLDEN_RETRIEVER.get(), GoldenRetrieverModel::new, GoldenRetrieverModel.LAYER, "golden_retriever", 0.48F,
                    GoldenRetrieverModel.SCALE);
            DogsClient.working(event, PetDogs.GERMAN_SHEPHERD.get(), GermanShepherdModel::new, GermanShepherdModel.LAYER, "german_shepherd", 0.48F,
                    GermanShepherdModel.SCALE);
            DogsClient.working(event, PetDogs.DACHSHUND.get(), DachshundModel::new, DachshundModel.LAYER, "dachshund", 0.3F, DachshundModel.SCALE);
            DogsClient.working(event, PetDogs.POODLE.get(), PoodleModel::new, PoodleModel.LAYER, "poodle", 0.42F, PoodleModel.SCALE);
            DogsClient.working(event, PetDogs.PUG.get(), PugModel::new, PugModel.LAYER, "pug", 0.3F, PugModel.SCALE);
            DogsClient.working(event, PetDogs.SAINT_BERNARD.get(), SaintBernardModel::new, SaintBernardModel.LAYER, "saint_bernard", 0.62F,
                    SaintBernardModel.SCALE);
            event.registerEntityRenderer(PetDogs.BALL_ENTITY.get(), BallModel.Renderer::new);
            event.registerEntityRenderer(PetDogs.DOG_SLED.get(), DogSledRenderer::new);

            cat(event, PetCats.MAINE_COON.get(), PetCatLayers.MAINE_COON, 0.42F);
            cat(event, PetCats.SIAMESE.get(), PetCatLayers.SIAMESE, 0.3F);
            cat(event, PetCats.PERSIAN.get(), PetCatLayers.PERSIAN, 0.35F);
            cat(event, PetCats.SPHYNX.get(), PetCatLayers.SPHYNX, 0.3F, renderer -> renderer.addLayer(new TintedLayer<>(renderer,
                    ReikosFarming.id("textures/entity/sphynx/sweater.png"), sphynx -> !sphynx.getSweater().isEmpty(), SphynxEntity::sweaterColor)));
            cat(event, PetCats.BENGAL.get(), PetCatLayers.BENGAL, 0.32F);
            cat(event, PetCats.SCOTTISH_FOLD.get(), PetCatLayers.SCOTTISH_FOLD, 0.32F);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(
                (stack, layer) -> layer == 0 ? DyedItemColor.getOrDefault(stack, PetCats.SWEATER_COLOR) : -1, PetCats.CAT_SWEATER.get()));
    }

    private static <T extends PetCatEntity> void cat(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type, PadfootModel.Build build, float shadow) {
        cat(event, type, build, shadow, renderer -> { });
    }

    /** A breed of cat, its textures in the folder of its name: one for each coat, and its collar. */
    private static <T extends PetCatEntity> void cat(EntityRenderersEvent.RegisterRenderers event, EntityType<T> type, PadfootModel.Build build, float shadow,
            Consumer<CoatRenderer<T, PetCatModel<T>>> dress) {
        String folder = build.layer().getModel().getPath();
        event.registerEntityRenderer(type, context -> {
            CoatRenderer<T, PetCatModel<T>> renderer = new CoatRenderer<>(context, new PetCatModel<>(context.bakeLayer(build.layer()), build), shadow,
                    cat -> folder + "/" + cat.skin(), cat -> build.scale() * (cat.isBaby() ? KITTEN : 1.0));
            renderer.addLayer(new TintedLayer<>(renderer, ReikosFarming.id("textures/entity/" + folder + "/collar.png"), Cat::isTame,
                    cat -> cat.getCollarColor().getTextureDiffuseColor()));
            dress.accept(renderer);
            return renderer;
        });
    }
}
