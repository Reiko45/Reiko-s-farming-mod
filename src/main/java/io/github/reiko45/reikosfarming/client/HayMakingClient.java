package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.tractor.HayMaking;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The tractor Mower's and Tedder's models. (Rows of hay are plain block models.) */
public final class HayMakingClient {
    private HayMakingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(MowerModel.LAYER, MowerModel::createBodyLayer);
            event.registerLayerDefinition(TedderModel.LAYER, TedderModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(HayMaking.MOWER_ENTITY.get(), MowerRenderer::new);
            event.registerEntityRenderer(HayMaking.TEDDER_ENTITY.get(), TedderRenderer::new);
        });
    }
}
