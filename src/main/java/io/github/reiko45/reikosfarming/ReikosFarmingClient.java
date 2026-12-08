package io.github.reiko45.reikosfarming;

import io.github.reiko45.reikosfarming.client.ProduceCrateRenderer;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only entry point. Code that touches rendering, screens or key binds goes here,
 * so it never loads on a dedicated server.
 */
@Mod(value = ReikosFarming.MOD_ID, dist = Dist.CLIENT)
public final class ReikosFarmingClient {
    public ReikosFarmingClient(IEventBus modEventBus, ModContainer container) {
        // Adds a "Config" button for this mod on the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(ReikosFarmingClient::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Shows what a Produce Crate holds on its front.
        event.registerBlockEntityRenderer(ModRegistries.PRODUCE_CRATE_BLOCK_ENTITY.get(), ProduceCrateRenderer::new);
    }
}
