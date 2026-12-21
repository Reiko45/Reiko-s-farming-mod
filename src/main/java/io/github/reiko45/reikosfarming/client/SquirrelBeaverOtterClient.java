package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Squirrels, beavers and river otters on the client: their models and renderers. */
public final class SquirrelBeaverOtterClient {
    private SquirrelBeaverOtterClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(SquirrelModel.LAYER, SquirrelModel::createBodyLayer);
            event.registerLayerDefinition(BeaverModel.LAYER, BeaverModel::createBodyLayer);
            event.registerLayerDefinition(OtterModel.LAYER, OtterModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Squirrels.ENTITY.get(), SquirrelRenderer::new);
            event.registerEntityRenderer(Beavers.ENTITY.get(), BeaverRenderer::new);
            event.registerEntityRenderer(Otters.ENTITY.get(), OtterRenderer::new);
        });
    }
}
