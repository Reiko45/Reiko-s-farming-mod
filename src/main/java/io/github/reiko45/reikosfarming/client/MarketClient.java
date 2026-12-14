package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.market.Market;
import io.github.reiko45.reikosfarming.market.MarketStallBlock;
import net.minecraft.util.FastColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The farmers' market on the client: the Market Stall's screen, its canopy in its colour, and what's on its counter. */
public final class MarketClient {
    private MarketClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(Market.MARKET_STALL_MENU.get(), MarketStallScreen::new));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Market.MARKET_STALL_BLOCK_ENTITY.get(), MarketStallRenderer::new));
        // Tint 0 is the canopy's coloured stripes.
        modEventBus.addListener((RegisterColorHandlersEvent.Block event) -> event.register((state, level, pos, tintIndex) ->
                tintIndex == 0 ? FastColor.ARGB32.opaque(state.getValue(MarketStallBlock.CANOPY).getTextureDiffuseColor()) : -1,
                Market.MARKET_STALL.get()));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) ->
                tintIndex == 0 ? FastColor.ARGB32.opaque(MarketStallBlock.canopyOf(stack).getTextureDiffuseColor()) : -1,
                Market.MARKET_STALL_ITEM.get()));
    }
}
