package io.github.reiko45.reikosfarming;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only entry point. Code that touches rendering, screens or key binds goes here,
 * so it never loads on a dedicated server.
 */
@Mod(value = ReikosFarming.MOD_ID, dist = Dist.CLIENT)
public final class ReikosFarmingClient {
    public ReikosFarmingClient(ModContainer container) {
        // Adds a "Config" button for this mod on the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
