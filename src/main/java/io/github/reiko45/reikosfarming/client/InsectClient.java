package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.client.particle.FireflyGlowParticle;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Butterflies and fireflies on the client: their models and renderers, and the glow in a Firefly Jar. */
public final class InsectClient {
    private InsectClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(ButterflyModel.LAYER, ButterflyModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(GardenInsects.BUTTERFLY.get(), ButterflyRenderer::new);
            event.registerEntityRenderer(GardenInsects.FIREFLY_ENTITY.get(), FireflyRenderer::new);
        });
        modEventBus.addListener((RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(GardenInsects.FIREFLY_GLOW.get(), FireflyGlowParticle.Provider::new));
    }
}
