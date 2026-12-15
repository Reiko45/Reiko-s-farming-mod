package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.tractor.HedgeCutters;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The tractor's Hedge Cutter on the client: its model and renderer. */
public final class HedgeCutterClient {
    private HedgeCutterClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(HedgeCutterModel.LAYER, HedgeCutterModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(HedgeCutters.ENTITY.get(), HedgeCutterRenderer::new));
    }
}
