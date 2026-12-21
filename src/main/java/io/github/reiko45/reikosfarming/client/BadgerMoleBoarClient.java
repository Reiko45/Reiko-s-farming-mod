package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.boar.WildBoars;
import io.github.reiko45.reikosfarming.mole.Moles;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Badgers, moles and wild boar on the client: their models and renderers, and the Mole Chaser's turning sails. */
public final class BadgerMoleBoarClient {
    private BadgerMoleBoarClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(BadgerModel.LAYER, BadgerModel::createBodyLayer);
            event.registerLayerDefinition(MoleModel.LAYER, MoleModel::createBodyLayer);
            event.registerLayerDefinition(WildBoarModel.LAYER, WildBoarModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Badgers.ENTITY.get(), BadgerRenderer::new);
            event.registerEntityRenderer(Moles.ENTITY.get(), MoleRenderer::new);
            event.registerEntityRenderer(WildBoars.ENTITY.get(), WildBoarRenderer::new);
            event.registerBlockEntityRenderer(Moles.MOLE_CHASER_BLOCK_ENTITY.get(), MoleChaserRenderer::new);
        });
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(MoleChaserRenderer.SAILS));
    }
}
