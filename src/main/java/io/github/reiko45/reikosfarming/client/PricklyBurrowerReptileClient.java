package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.chipmunk.Chipmunks;
import io.github.reiko45.reikosfarming.porcupine.Porcupines;
import io.github.reiko45.reikosfarming.prairiedog.PrairieDogs;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Porcupines, chipmunks, prairie dogs, lizards and garden snakes on the client: their models and renderers. */
public final class PricklyBurrowerReptileClient {
    private PricklyBurrowerReptileClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(PorcupineModel.LAYER, PorcupineModel::createBodyLayer);
            event.registerLayerDefinition(ChipmunkModel.LAYER, ChipmunkModel::createBodyLayer);
            event.registerLayerDefinition(PrairieDogModel.LAYER, PrairieDogModel::createBodyLayer);
            event.registerLayerDefinition(LizardModel.LAYER, LizardModel::createBodyLayer);
            event.registerLayerDefinition(GardenSnakeModel.LAYER, GardenSnakeModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Porcupines.ENTITY.get(), PorcupineRenderer::new);
            event.registerEntityRenderer(Chipmunks.ENTITY.get(), ChipmunkRenderer::new);
            event.registerEntityRenderer(PrairieDogs.ENTITY.get(), PrairieDogRenderer::new);
            event.registerEntityRenderer(Reptiles.LIZARD.get(), LizardRenderer::new);
            event.registerEntityRenderer(Reptiles.GARDEN_SNAKE.get(), GardenSnakeRenderer::new);
        });
    }
}
