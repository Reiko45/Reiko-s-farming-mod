package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.swan.Swans;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Swans on the client: their model and renderer. (Call ducks are drawn by {@link DuckRenderer}.) */
public final class SwanCallDuckClient {
    private SwanCallDuckClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(SwanModel.LAYER, SwanModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Swans.ENTITY.get(), SwanRenderer::new));
    }
}
