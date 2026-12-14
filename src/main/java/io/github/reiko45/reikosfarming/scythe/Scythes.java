package io.github.reiko45.reikosfarming.scythe;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The scythes (see {@link ScytheItem}): a long two-handed blade for mowing a meadow or cutting a field of grain in wide
 * sweeps, beside the sickles, which pick a patch of any crop. Iron, gold, diamond and netherite, like the sickles, each
 * reaching further.
 */
public final class Scythes {
    /** Plants a scythe mows down, whatever their age: grass, ferns and dead bushes. Not flowers, saplings or crops. */
    public static final TagKey<Block> CUTS = BlockTags.create(ReikosFarming.id("scythe_cuts"));
    /**
     * Crops a scythe harvests (and replants) when they're ripe: the grains. They must also be crops that right-click
     * harvesting works on ({@code reikosfarming:right_click_harvestable}).
     */
    public static final TagKey<Block> CROPS = BlockTags.create(ReikosFarming.id("scythe_crops"));

    // Same durability, repair material and enchantability as the sickles (and vanilla tools) of each material.
    public static final DeferredItem<ScytheItem> IRON_SCYTHE = ModRegistries.ITEMS.register("iron_scythe",
            () -> new ScytheItem(new Item.Properties().durability(250), Tags.Items.INGOTS_IRON, Config.IRON_SCYTHE_REACH::getAsInt, 14));
    public static final DeferredItem<ScytheItem> GOLDEN_SCYTHE = ModRegistries.ITEMS.register("golden_scythe",
            () -> new ScytheItem(new Item.Properties().durability(32), Tags.Items.INGOTS_GOLD, Config.GOLDEN_SCYTHE_REACH::getAsInt, 22));
    public static final DeferredItem<ScytheItem> DIAMOND_SCYTHE = ModRegistries.ITEMS.register("diamond_scythe",
            () -> new ScytheItem(new Item.Properties().durability(1561), Tags.Items.GEMS_DIAMOND, Config.DIAMOND_SCYTHE_REACH::getAsInt, 10));
    public static final DeferredItem<ScytheItem> NETHERITE_SCYTHE = ModRegistries.ITEMS.register("netherite_scythe",
            () -> new ScytheItem(new Item.Properties().durability(2031).fireResistant(), Tags.Items.INGOTS_NETHERITE,
                    Config.NETHERITE_SCYTHE_REACH::getAsInt, 15));

    /** The scythes, in creative tab order. */
    public static final List<DeferredItem<ScytheItem>> ALL = List.of(IRON_SCYTHE, GOLDEN_SCYTHE, DIAMOND_SCYTHE, NETHERITE_SCYTHE);

    private Scythes() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
    }
}
