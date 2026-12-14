package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Fish farming's and the Butchery Block's client side: carp and trout (and their fry), and the meat lying on the block. */
public final class FishFarmingClient {
    private FishFarmingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(FarmFishModel.CARP_LAYER, FarmFishModel::createCarpLayer);
            event.registerLayerDefinition(FarmFishModel.TROUT_LAYER, FarmFishModel::createTroutLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(FishFarming.CARP.get(), FarmFishRenderer::carp);
            event.registerEntityRenderer(FishFarming.TROUT.get(), FarmFishRenderer::trout);
            event.registerBlockEntityRenderer(Butchery.BUTCHERY_BLOCK_ENTITY.get(), ButcheryBlockRenderer::new);
        });
    }
}
