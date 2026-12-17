package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.conveying.Conveying;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * What's riding on Conveyor Belts, Belt Splitters and Belt Sorters, the items a sorter's gates send off to their sides, and the item
 * a Grain Auger has been set to move, shown on its intake.
 */
public final class ConveyingClient {
    private ConveyingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(ConveyingClient::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Conveying.CONVEYOR_BELT_BLOCK_ENTITY.get(), ConveyorBeltRenderer::new);
        event.registerBlockEntityRenderer(Conveying.BELT_SPLITTER_BLOCK_ENTITY.get(), ConveyorBeltRenderer::new);
        event.registerBlockEntityRenderer(Conveying.BELT_SORTER_BLOCK_ENTITY.get(), BeltSorterRenderer::new);
        event.registerBlockEntityRenderer(Conveying.GRAIN_AUGER_BLOCK_ENTITY.get(), GrainAugerRenderer::new);
    }
}
