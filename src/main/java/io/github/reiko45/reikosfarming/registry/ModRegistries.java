package io.github.reiko45.reikosfarming.registry;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registers for everything this mod adds. New blocks, items and creative tabs are
 * declared here (or in classes next to this one) and registered when the mod loads.
 *
 * <p>Example, once there is something to add:
 * <pre>{@code
 * public static final DeferredItem<Item> WATERING_CAN =
 *         ITEMS.registerSimpleItem("watering_can", new Item.Properties().stacksTo(1));
 * }</pre>
 */
public final class ModRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosFarming.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosFarming.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosFarming.MOD_ID);

    private ModRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
    }
}
