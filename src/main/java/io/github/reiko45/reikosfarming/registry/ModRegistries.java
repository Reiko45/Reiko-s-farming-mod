package io.github.reiko45.reikosfarming.registry;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.item.SickleItem;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Deferred registers for everything this mod adds. New blocks, items and creative tabs are
 * declared here (or in classes next to this one) and registered when the mod loads.
 */
public final class ModRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosFarming.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosFarming.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosFarming.MOD_ID);

    // --- Data components (extra data stored on item stacks)

    /** How much water a watering can holds, 0 to {@link WateringCanItem#CAPACITY}. Saved and synced to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER =
            DATA_COMPONENTS.registerComponentType("water",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    // --- Blocks

    public static final DeferredBlock<SprinklerBlock> SPRINKLER = BLOCKS.register("sprinkler",
            () -> new SprinklerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    // --- Items

    /** Same durability as iron tools; repaired with iron ingots. */
    public static final DeferredItem<SickleItem> IRON_SICKLE = ITEMS.register("iron_sickle",
            () -> new SickleItem(new Item.Properties().durability(250), Tags.Items.INGOTS_IRON));

    public static final DeferredItem<WateringCanItem> WATERING_CAN = ITEMS.register("watering_can",
            () -> new WateringCanItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> SPRINKLER_ITEM = ITEMS.registerSimpleBlockItem(SPRINKLER);

    private ModRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(ModRegistries::addToCreativeTabs);
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(IRON_SICKLE);
            event.accept(WATERING_CAN);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SPRINKLER_ITEM);
        }
    }
}
