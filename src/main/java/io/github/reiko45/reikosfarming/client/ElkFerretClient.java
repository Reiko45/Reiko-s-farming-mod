package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.elk.ElkMoose;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Elk, moose and ferrets on the client: their models and renderers. */
public final class ElkFerretClient {
    private ElkFerretClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(ElkModel.LAYER, ElkModel::createBodyLayer);
            event.registerLayerDefinition(MooseModel.LAYER, MooseModel::createBodyLayer);
            event.registerLayerDefinition(FerretModel.LAYER, FerretModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ElkMoose.ELK.get(), ElkRenderer::new);
            event.registerEntityRenderer(ElkMoose.MOOSE.get(), MooseRenderer::new);
            event.registerEntityRenderer(Ferrets.ENTITY.get(), FerretRenderer::new);
        });
    }
}
