package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.felt.Felting;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Felting on the client: what's on a Felting Table and its rolling pin rolling, felt and felt goods in their colour, and the
 * Saddle Pad on a horse, donkey or mule.
 */
public final class FeltingClient {
    private FeltingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> {
            event.register(FeltingTableRenderer.FIBER);
            event.register(FeltingTableRenderer.FELT);
            event.register(FeltingTableRenderer.PIN);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Felting.FELTING_TABLE_BLOCK_ENTITY.get(), FeltingTableRenderer::new));
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(SaddlePadLayer.LAYER, SaddlePadLayer::createLayer));
        modEventBus.addListener(FeltingClient::addSaddlePadLayers);
        modEventBus.addListener(FeltingClient::registerItemColors);
    }

    /** Felt in its fiber's colour or its dye; felt goods in their felt's colour, on layer 0 (their stitching keeps its own). */
    private static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(Felting.colorOf(stack)) : -1,
                Felting.FELTS.stream().map(felt -> (Item) felt.get()).toArray(Item[]::new));
        event.register((stack, tintIndex) -> tintIndex == 0 ? FastColor.ARGB32.opaque(Felting.pieceColor(stack)) : -1,
                Felting.FELT_HAT.get(), Felting.FELT_SLIPPERS.get(), Felting.FELT_BOOTS.get(), Felting.SADDLE_PAD.get());
    }

    private static void addSaddlePadLayers(EntityRenderersEvent.AddLayers event) {
        addSaddlePadLayer(event, EntityType.HORSE);
        addSaddlePadLayer(event, EntityType.DONKEY);
        addSaddlePadLayer(event, EntityType.MULE);
    }

    private static <T extends AbstractHorse, M extends HorseModel<T>> void addSaddlePadLayer(EntityRenderersEvent.AddLayers event,
            EntityType<T> type) {
        LivingEntityRenderer<T, M> renderer = event.getRenderer(type);
        if (renderer != null) {
            renderer.addLayer(new SaddlePadLayer<>(renderer, event.getEntityModels()));
        }
    }
}
