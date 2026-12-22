package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.heron.Herons;
import io.github.reiko45.reikosfarming.kingfisher.Kingfishers;
import io.github.reiko45.reikosfarming.penguin.Penguins;
import io.github.reiko45.reikosfarming.seal.Seals;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Herons, kingfishers, seals and penguins on the client: their models and renderers. */
public final class ShorelineClient {
    private ShorelineClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HeronModel.LAYER, HeronModel::createBodyLayer);
            event.registerLayerDefinition(KingfisherModel.LAYER, KingfisherModel::createBodyLayer);
            event.registerLayerDefinition(SealModel.LAYER, SealModel::createBodyLayer);
            event.registerLayerDefinition(PenguinModel.LAYER, PenguinModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Herons.ENTITY.get(), HeronRenderer::new);
            event.registerEntityRenderer(Kingfishers.ENTITY.get(), KingfisherRenderer::new);
            event.registerEntityRenderer(Seals.ENTITY.get(), SealRenderer::new);
            event.registerEntityRenderer(Penguins.ENTITY.get(), PenguinRenderer::new);
        });
    }
}
