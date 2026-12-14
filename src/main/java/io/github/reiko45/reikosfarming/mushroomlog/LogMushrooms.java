package io.github.reiko45.reikosfarming.mushroomlog;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Mushroom logs: shiitake and oyster mushrooms grown outdoors, on logs in the shade, where the Mushroom Bed grows its
 * mushrooms in the dark.
 *
 * <ul>
 *   <li>Shiitake turn up now and then on the logs of living oak and dark oak trees as they're chopped, and Oyster Mushrooms
 *       on birch ({@link WildLogMushroomModifier}); wandering traders sell a few of each.</li>
 *   <li>Right-click a log with its bark on, of any wood, with one ({@link LogMushroomItem}) to push it in as spawn: the log
 *       becomes a Shiitake or Oyster Log of the same wood ({@link MushroomLogBlock}).</li>
 *   <li>In the shade, under leaves or a roof, it fruits in flushes: pins, young caps, then a crop ready to pick, faster in the
 *       rain or beside water. Picking (by hand, sickle, Auto-Harvester or Farm Golem) leaves it to fruit again.</li>
 *   <li>Both are mushrooms to other mods ({@code c:mushrooms}): HarvestCraft's mushroom dishes and the Canning Stove take
 *       them. They grill into Grilled Mushrooms (HarvestCraft 2 Crops' Roasted Mushroom, with it), and fry with cooking oil
 *       into a Mushroom Stir-Fry.</li>
 * </ul>
 */
public final class LogMushrooms {
    /** Emeralds a wandering trader asks for two of either mushroom. */
    public static final int TRADER_PRICE = 3;

    // --- The mushrooms

    /** A Shiitake: picked off a Shiitake Log, and pushed into a plain log to start one. */
    public static final DeferredItem<LogMushroomItem> SHIITAKE = ModRegistries.ITEMS.register("shiitake",
            () -> new LogMushroomItem(LogMushroom.SHIITAKE, new Item.Properties()));
    /** An Oyster Mushroom: picked off an Oyster Log, and pushed into a plain log to start one. */
    public static final DeferredItem<LogMushroomItem> OYSTER_MUSHROOM = ModRegistries.ITEMS.register("oyster_mushroom",
            () -> new LogMushroomItem(LogMushroom.OYSTER, new Item.Properties()));

    // --- The logs

    public static final DeferredBlock<MushroomLogBlock> SHIITAKE_LOG = log("shiitake_log", LogMushroom.SHIITAKE);
    public static final DeferredItem<MushroomLogItem> SHIITAKE_LOG_ITEM = ModRegistries.ITEMS.register("shiitake_log",
            () -> new MushroomLogItem(SHIITAKE_LOG.get(), new Item.Properties()));
    public static final DeferredBlock<MushroomLogBlock> OYSTER_LOG = log("oyster_log", LogMushroom.OYSTER);
    public static final DeferredItem<MushroomLogItem> OYSTER_LOG_ITEM = ModRegistries.ITEMS.register("oyster_log",
            () -> new MushroomLogItem(OYSTER_LOG.get(), new Item.Properties()));

    // --- What they make

    /** Shiitake or oyster mushrooms grilled in any fire. */
    public static final DeferredItem<Item> GRILLED_MUSHROOMS = ModRegistries.ITEMS.register("grilled_mushrooms",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    /** Shiitake and oyster mushrooms fried in cooking oil: it gives the bowl back. */
    public static final DeferredItem<Item> MUSHROOM_STIR_FRY = ModRegistries.ITEMS.register("mushroom_stir_fry",
            () -> new Item(new Item.Properties().stacksTo(1)
                    .food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F).usingConvertsTo(Items.BOWL).build())));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildLogMushroomModifier>> WILD_LOG_MUSHROOM_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_log_mushrooms", () -> WildLogMushroomModifier.CODEC);

    /** The logs, in the creative tab after the Mushroom Bed. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SHIITAKE_LOG_ITEM, OYSTER_LOG_ITEM);
    /** The mushrooms and what they make, after the Truffle Mushroom Stew. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(SHIITAKE, OYSTER_MUSHROOM, GRILLED_MUSHROOMS, MUSHROOM_STIR_FRY);
    public static final List<DeferredBlock<MushroomLogBlock>> LOGS = List.of(SHIITAKE_LOG, OYSTER_LOG);

    // --- Tags

    /** Logs Shiitake are found on when a living tree is chopped: oak and dark oak. */
    public static final TagKey<Block> SHIITAKE_TREES = BlockTags.create(ReikosFarming.id("shiitake_trees"));
    /** Logs Oyster Mushrooms are found on: birch. */
    public static final TagKey<Block> OYSTER_TREES = BlockTags.create(ReikosFarming.id("oyster_trees"));
    /** Shiitake and Oyster Mushrooms: what grills into Grilled Mushrooms. */
    public static final TagKey<Item> LOG_MUSHROOMS = ItemTags.create(ReikosFarming.id("log_mushrooms"));
    /** Shiitake, as a mushroom to other mods. */
    public static final TagKey<Item> C_SHIITAKE = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "mushrooms/shiitake"));
    /** Oyster Mushrooms, as a mushroom to other mods. */
    public static final TagKey<Item> C_OYSTER = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "mushrooms/oyster"));

    private LogMushrooms() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(LogMushrooms::onWandererTrades);
    }

    /** Wandering traders sell two of each mushroom, for those far from oak and birch woods. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(TRADER_PRICE, new ItemStack(SHIITAKE.get(), 2), 6, 1));
        event.getGenericTrades().add(new BasicItemListing(TRADER_PRICE, new ItemStack(OYSTER_MUSHROOM.get(), 2), 6, 1));
    }

    private static DeferredBlock<MushroomLogBlock> log(String name, LogMushroom kind) {
        return ModRegistries.BLOCKS.register(name, () -> new MushroomLogBlock(kind, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG)));
    }
}
