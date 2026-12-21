package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.hedgehog.Hedgehogs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Hedgehogs on the client: their model and renderer. */
public final class HedgehogClient {
    private HedgehogClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(HedgehogModel.LAYER, HedgehogModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Hedgehogs.ENTITY.get(), HedgehogRenderer::new));
    }
}
