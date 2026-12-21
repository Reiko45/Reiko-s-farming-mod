package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.client.particle.PestParticle;
import io.github.reiko45.reikosfarming.swallow.BarnSwallows;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/** Brown bats and barn swallows on the client: their renderers, the swallow's model, and the flies buzzing round livestock. */
public final class BatSwallowClient {
    private BatSwallowClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(BarnSwallowModel.LAYER, BarnSwallowModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(BatHouses.ENTITY.get(), BrownBatRenderer::new);
            event.registerEntityRenderer(BarnSwallows.ENTITY.get(), BarnSwallowRenderer::new);
        });
        // Flies dart about like crop bugs do, only bigger and darker.
        modEventBus.addListener((RegisterParticleProvidersEvent event) ->
                event.registerSpriteSet(BarnSwallows.FLY.get(), PestParticle.Provider::new));
    }
}
