package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.fryer.Frying;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The Fryer on the client: what's frying in its oil. */
public final class FryerHolidayClient {
    private FryerHolidayClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Frying.FRYER_BLOCK_ENTITY.get(), FryerRenderer::new));
    }
}
