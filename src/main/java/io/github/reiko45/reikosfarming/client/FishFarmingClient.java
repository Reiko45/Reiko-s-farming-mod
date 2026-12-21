package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.koi.KoiPonds;
import io.github.reiko45.reikosfarming.warmfish.WarmWaterFish;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Fish farming's and the Butchery Block's client side: carp, trout, catfish, tilapia and koi (and their fry), and the meat lying
 * on the block.
 */
public final class FishFarmingClient {
    private FishFarmingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(FarmFishModel.CARP_LAYER, FarmFishModel::createCarpLayer);
            event.registerLayerDefinition(FarmFishModel.TROUT_LAYER, FarmFishModel::createTroutLayer);
            event.registerLayerDefinition(FarmFishModel.CATFISH_LAYER, FarmFishModel::createCatfishLayer);
            event.registerLayerDefinition(FarmFishModel.TILAPIA_LAYER, FarmFishModel::createTilapiaLayer);
            event.registerLayerDefinition(FarmFishModel.KOI_LAYER, FarmFishModel::createKoiLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(FishFarming.CARP.get(), FarmFishRenderer::carp);
            event.registerEntityRenderer(FishFarming.TROUT.get(), FarmFishRenderer::trout);
            event.registerEntityRenderer(WarmWaterFish.CATFISH.get(), FarmFishRenderer::catfish);
            event.registerEntityRenderer(WarmWaterFish.TILAPIA.get(), FarmFishRenderer::tilapia);
            event.registerEntityRenderer(KoiPonds.KOI.get(), KoiRenderer::new);
            event.registerBlockEntityRenderer(Butchery.BUTCHERY_BLOCK_ENTITY.get(), ButcheryBlockRenderer::new);
        });
    }
}
