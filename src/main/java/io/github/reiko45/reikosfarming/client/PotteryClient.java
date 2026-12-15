package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.pottery.Pottery;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

/** The Potter's Wheel's spinning head, and the clay or pot on it. */
public final class PotteryClient {
    private PotteryClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(PottersWheelRenderer.HEAD));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Pottery.POTTERS_WHEEL_BLOCK_ENTITY.get(), PottersWheelRenderer::new));
    }
}
