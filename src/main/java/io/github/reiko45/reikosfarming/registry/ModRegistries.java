package io.github.reiko45.reikosfarming.registry;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.item.SickleItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registers for everything this mod adds. New blocks, items and creative tabs are
 * declared here (or in classes next to this one) and registered when the mod loads.
 */
public final class ModRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosFarming.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosFarming.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosFarming.MOD_ID);

    /** Same durability as iron tools; repaired with iron ingots. */
    public static final DeferredItem<SickleItem> IRON_SICKLE = ITEMS.register("iron_sickle",
            () -> new SickleItem(new Item.Properties().durability(250), Tags.Items.INGOTS_IRON));

    private ModRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(ModRegistries::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(IRON_SICKLE);
        }
    }
}
