package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.alligator.Alligators;
import io.github.reiko45.reikosfarming.ratite.Rheas;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Alligators and rheas on the client: their models and renderers. (The rhea shares the ostrich's and emu's model with a shape
 * of its own; the Nest Mound is a plain block model.)
 */
public final class AlligatorRheaClient {
    private AlligatorRheaClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(AlligatorModel.LAYER, AlligatorModel::createBodyLayer);
            event.registerLayerDefinition(RatiteModel.RHEA_LAYER, RatiteModel::createRheaLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Alligators.ENTITY.get(), AlligatorRenderer::new);
            event.registerEntityRenderer(Rheas.RHEA.get(), RheaRenderer::new);
        });
    }
}
