package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The Horse Plough on the client: its model and renderer. */
public final class HorsePloughClient {
    private HorsePloughClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(HorsePloughModel.LAYER, HorsePloughModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(HorsePloughs.ENTITY.get(), HorsePloughRenderer::new));
    }
}
