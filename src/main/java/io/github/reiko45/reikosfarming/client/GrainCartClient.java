package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.tractor.GrainCarts;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The Grain Cart's model, with its auger swinging, and its screen. */
public final class GrainCartClient {
    private GrainCartClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(GrainCartModel.LAYER, GrainCartModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(GrainCarts.ENTITY.get(), GrainCartRenderer::new));
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(GrainCarts.MENU.get(), GrainCartScreen::new));
    }
}
