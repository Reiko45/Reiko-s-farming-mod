package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.pigeon.Pigeons;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Pigeons, pheasants and partridges on the client: their models and renderers, and the poults and eggs in a Release Pen. */
public final class PigeonGameBirdClient {
    private PigeonGameBirdClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(PigeonModel.LAYER, PigeonModel::createBodyLayer);
            event.registerLayerDefinition(GameBirdModel.PHEASANT, GameBirdModel::createPheasantLayer);
            event.registerLayerDefinition(GameBirdModel.PARTRIDGE, GameBirdModel::createPartridgeLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Pigeons.ENTITY.get(), PigeonRenderer::new);
            event.registerEntityRenderer(GameBirds.PHEASANT.get(), GameBirdRenderer::pheasant);
            event.registerEntityRenderer(GameBirds.PARTRIDGE.get(), GameBirdRenderer::partridge);
            event.registerBlockEntityRenderer(GameBirds.RELEASE_PEN_BLOCK_ENTITY.get(), ReleasePenRenderer::new);
        });
    }
}
