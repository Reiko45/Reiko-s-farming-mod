package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.pony.Ponies;
import io.github.reiko45.reikosfarming.pony.PonyEntity;
import io.github.reiko45.reikosfarming.ranch.RangeGame;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Ponies and the Pony Cart, mule deer and pronghorn on the client: their models and renderers, and a pony's harness and saddle pad. */
public final class PonyRangeClient {
    private PonyRangeClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(PonyModel.LAYER, PonyModel::createBodyLayer);
            event.registerLayerDefinition(PonyCartModel.LAYER, PonyCartModel::createBodyLayer);
            event.registerLayerDefinition(MuleDeerModel.LAYER, MuleDeerModel::createBodyLayer);
            event.registerLayerDefinition(PronghornModel.LAYER, PronghornModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Ponies.PONY.get(), PonyRenderer::new);
            event.registerEntityRenderer(Ponies.CART.get(), PonyCartRenderer::new);
            event.registerEntityRenderer(RangeGame.MULE_DEER.get(), RangeGameRenderers.MuleDeer::new);
            event.registerEntityRenderer(RangeGame.PRONGHORN.get(), RangeGameRenderers.Pronghorn::new);
        });
        modEventBus.addListener(PonyRangeClient::addPonyLayers);
    }

    /** A pony wears a horse's Harness and Saddle Pad. */
    private static void addPonyLayers(EntityRenderersEvent.AddLayers event) {
        LivingEntityRenderer<PonyEntity, PonyModel> renderer = event.getRenderer(Ponies.PONY.get());
        if (renderer != null) {
            renderer.addLayer(new HarnessLayer<>(renderer, event.getEntityModels()));
            renderer.addLayer(new SaddlePadLayer<>(renderer, event.getEntityModels()));
        }
    }
}
