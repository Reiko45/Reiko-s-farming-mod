package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.critter.NightCritters;
import io.github.reiko45.reikosfarming.critter.OpossumEntity;
import io.github.reiko45.reikosfarming.critter.SkunkEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Raccoons, skunks and opossums on the client: their models and renderers, and what's drawn inside a Live Trap. */
public final class NightCritterClient {
    private NightCritterClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(RaccoonModel.LAYER, RaccoonModel::createBodyLayer);
            event.registerLayerDefinition(SkunkModel.LAYER, SkunkModel::createBodyLayer);
            event.registerLayerDefinition(OpossumModel.LAYER, OpossumModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(NightCritters.RACCOON.get(), NightCritterRenderer::raccoon);
            event.registerEntityRenderer(NightCritters.SKUNK.get(), context -> new NightCritterRenderer<SkunkEntity, SkunkModel>(context,
                    new SkunkModel(context.bakeLayer(SkunkModel.LAYER)), "skunk", 1.0F, 0.3F));
            event.registerEntityRenderer(NightCritters.OPOSSUM.get(), context -> new NightCritterRenderer<OpossumEntity, OpossumModel>(
                    context, new OpossumModel(context.bakeLayer(OpossumModel.LAYER)), "opossum", 1.0F, 0.3F));
            event.registerBlockEntityRenderer(NightCritters.LIVE_TRAP_BLOCK_ENTITY.get(), LiveTrapRenderer::new);
        });
    }
}
