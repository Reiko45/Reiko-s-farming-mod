package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.wildbee.WildBees;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Bumblebees and mason bees on the client: their models and renderers. */
public final class WildBeeClient {
    private WildBeeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(WildBeeModel.BUMBLEBEE, WildBeeModel::createBumblebeeLayer);
            event.registerLayerDefinition(WildBeeModel.MASON_BEE, WildBeeModel::createMasonBeeLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(WildBees.BUMBLEBEE_ENTITY.get(), WildBeeRenderer::bumblebee);
            event.registerEntityRenderer(WildBees.MASON_BEE_ENTITY.get(), WildBeeRenderer::masonBee);
        });
    }
}
