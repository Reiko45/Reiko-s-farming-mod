package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.reindeer.Reindeer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Reindeer and the Reindeer Sled on the client: their models and renderers. */
public final class ReindeerClient {
    private ReindeerClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(ReindeerModel.LAYER, ReindeerModel::createBodyLayer);
            event.registerLayerDefinition(ReindeerSledModel.LAYER, ReindeerSledModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Reindeer.ENTITY.get(), ReindeerRenderer::new);
            event.registerEntityRenderer(Reindeer.SLED.get(), ReindeerSledRenderer::new);
        });
    }
}
