package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.plough.HorseHarrows;
import io.github.reiko45.reikosfarming.plough.HorsePloughs;
import io.github.reiko45.reikosfarming.plough.HorseSeeders;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The horse-drawn tools on the client: the Horse Plough's, Horse Harrow's and Horse Seeder's models and renderers, and the seeder's box. */
public final class HorseImplementsClient {
    private HorseImplementsClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) -> {
            event.registerLayerDefinition(HorsePloughModel.LAYER, HorsePloughModel::createBodyLayer);
            event.registerLayerDefinition(HorseHarrowModel.LAYER, HorseHarrowModel::createBodyLayer);
            event.registerLayerDefinition(HorseSeederModel.LAYER, HorseSeederModel::createBodyLayer);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(HorsePloughs.ENTITY.get(), HorsePloughRenderer::new);
            event.registerEntityRenderer(HorseHarrows.ENTITY.get(), HorseHarrowRenderer::new);
            event.registerEntityRenderer(HorseSeeders.ENTITY.get(), HorseSeederRenderer::new);
        });
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(HorseSeeders.MENU.get(), ContainerScreen::new));
    }
}
