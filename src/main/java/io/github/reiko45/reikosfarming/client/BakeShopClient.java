package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The bakery shop on the client: what's on display on Bread Shelves and in Bakery Counters. */
public final class BakeShopClient {
    private BakeShopClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(BakeShop.BREAD_SHELF_BLOCK_ENTITY.get(), BakeryDisplayRenderer::shelf);
            event.registerBlockEntityRenderer(BakeShop.BAKERY_COUNTER_BLOCK_ENTITY.get(), BakeryDisplayRenderer::counter);
        });
    }
}
