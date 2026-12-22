package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.hummingbird.Hummingbirds;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.woodpecker.Woodpeckers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Hawks and eagles, hummingbirds and woodpeckers on the client: their models and renderers. */
public final class WildBirdClient {
    private WildBirdClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(RaptorModel.LAYER, RaptorModel::createBodyLayer);
            event.registerLayerDefinition(HummingbirdModel.LAYER, HummingbirdModel::createBodyLayer);
            event.registerLayerDefinition(WoodpeckerModel.LAYER, WoodpeckerModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Raptors.HAWK.get(), RaptorRenderer::new);
            event.registerEntityRenderer(Raptors.EAGLE.get(), RaptorRenderer::new);
            event.registerEntityRenderer(Hummingbirds.ENTITY.get(), HummingbirdRenderer::new);
            event.registerEntityRenderer(Woodpeckers.ENTITY.get(), WoodpeckerRenderer::new);
        });
    }
}
