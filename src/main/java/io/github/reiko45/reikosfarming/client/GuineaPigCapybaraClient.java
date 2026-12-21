package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Guinea pigs and capybaras on the client: their models and renderers. */
public final class GuineaPigCapybaraClient {
    private GuineaPigCapybaraClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(GuineaPigModel.LAYER, GuineaPigModel::createBodyLayer);
            event.registerLayerDefinition(CapybaraModel.LAYER, CapybaraModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(GuineaPigs.ENTITY.get(), GuineaPigRenderer::new);
            event.registerEntityRenderer(Capybaras.ENTITY.get(), CapybaraRenderer::new);
        });
    }
}
