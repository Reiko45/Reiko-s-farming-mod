package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.leather.LeatherApronItem;
import io.github.reiko45.reikosfarming.leather.Leatherwork;
import io.github.reiko45.reikosfarming.tractor.StonePickers;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.FastColor;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * The Harness on horses, donkeys and mules, the Leather Apron's colour, and the tractor Stone Picker's model and its bin's screen.
 * (The Tanning Rack, Tanning Vat, Hide Rug and field stones are plain block models.)
 */
public final class LeatherStoneClient {
    private LeatherStoneClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(StonePickerModel.LAYER, StonePickerModel::createBodyLayer);
            event.registerLayerDefinition(HarnessLayer.LAYER, HarnessLayer::createLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(StonePickers.ENTITY.get(), StonePickerRenderer::new));
        modEventBus.addListener(LeatherStoneClient::addHarnessLayers);
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(StonePickers.MENU.get(), ContainerScreen::new));
        // The apron in its colour (layer 0); its ties and buckle (layer 1) keep theirs.
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register((stack, tintIndex) -> tintIndex == 0
                ? FastColor.ARGB32.opaque(DyedItemColor.getOrDefault(stack, LeatherApronItem.TAN)) : -1,
                (Item) Leatherwork.LEATHER_APRON.get()));
    }

    private static void addHarnessLayers(EntityRenderersEvent.AddLayers event) {
        addHarnessLayer(event, EntityType.HORSE);
        addHarnessLayer(event, EntityType.DONKEY);
        addHarnessLayer(event, EntityType.MULE);
    }

    private static <T extends AbstractHorse, M extends HorseModel<T>> void addHarnessLayer(EntityRenderersEvent.AddLayers event,
            EntityType<T> type) {
        LivingEntityRenderer<T, M> renderer = event.getRenderer(type);
        if (renderer != null) {
            renderer.addLayer(new HarnessLayer<>(renderer, event.getEntityModels()));
        }
    }
}
