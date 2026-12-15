package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.grain.GrainSackItem;
import io.github.reiko45.reikosfarming.smithy.Smithy;
import io.github.reiko45.reikosfarming.tractor.Combines;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** The Blacksmith's Forge's screen, the tractor combine's model and its bagging platform's screen, and full Grain Sacks. */
public final class SmithyClient {
    private SmithyClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(Smithy.FORGE_MENU.get(), ForgeScreen::new);
            event.register(Combines.MENU.get(), ContainerScreen::new);
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(CombineModel.LAYER, CombineModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(Combines.ENTITY.get(), CombineRenderer::new));
        // A Grain Sack with grain in it is tied off and plump.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(Combines.GRAIN_SACK.get(),
                ReikosFarming.id("filled"), (stack, level, entity, seed) -> GrainSackItem.isEmpty(stack) ? 0.0F : 1.0F)));
    }
}
