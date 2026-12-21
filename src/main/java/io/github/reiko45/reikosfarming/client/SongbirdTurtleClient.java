package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Songbirds and pond turtles on the client: their models and renderers. */
public final class SongbirdTurtleClient {
    private SongbirdTurtleClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(SongbirdModel.LAYER, SongbirdModel::createBodyLayer);
            event.registerLayerDefinition(PondTurtleModel.LAYER, PondTurtleModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Songbirds.ROBIN.get(), SongbirdRenderer::new);
            event.registerEntityRenderer(Songbirds.CARDINAL.get(), SongbirdRenderer::new);
            event.registerEntityRenderer(Songbirds.BLUE_JAY.get(), SongbirdRenderer::new);
            event.registerEntityRenderer(PondTurtles.ENTITY.get(), PondTurtleRenderer::new);
        });
    }
}
