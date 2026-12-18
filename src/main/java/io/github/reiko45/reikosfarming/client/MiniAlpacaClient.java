package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.mini.WickerCarrierItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.util.FastColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Mini animals and alpacas on the client: their models and renderers, Alpaca Fiber in its natural shade (or its dye), and the
 * Wicker Carrier showing an animal inside when it holds one.
 */
public final class MiniAlpacaClient {
    private MiniAlpacaClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(AlpacaModel.LAYER, AlpacaModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(MiniAnimals.MINI_COW.get(), MiniAnimalRenderer::cow);
            event.registerEntityRenderer(MiniAnimals.MINI_GOAT.get(), MiniAnimalRenderer::goat);
            event.registerEntityRenderer(MiniAnimals.MINI_PIG.get(), MiniAnimalRenderer::pig);
            event.registerEntityRenderer(Alpacas.ENTITY.get(), AlpacaRenderer::new);
        });
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) ->
                tintIndex == 0 ? FastColor.ARGB32.opaque(Alpacas.colorOf(stack)) : -1, Alpacas.ALPACA_FIBER.get()));
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(
                MiniAnimals.WICKER_CARRIER.get(), ReikosFarming.id("full"),
                (stack, level, entity, seed) -> WickerCarrierItem.isFull(stack) ? 1.0F : 0.0F)));
    }
}
