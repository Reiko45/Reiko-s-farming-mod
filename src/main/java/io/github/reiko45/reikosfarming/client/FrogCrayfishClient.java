package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.crayfish.CrayfishPonds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Crayfish ponds on the client: the crayfish's model and renderer. (The Crayfish Hide and Pond Lamp are plain block models.) */
public final class FrogCrayfishClient {
    private FrogCrayfishClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(CrayfishModel.LAYER, CrayfishModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(CrayfishPonds.ENTITY.get(), CrayfishRenderer::new));
    }
}
