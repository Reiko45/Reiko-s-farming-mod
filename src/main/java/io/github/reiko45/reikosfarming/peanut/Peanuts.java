package io.github.reiko45.reikosfarming.peanut;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Peanuts: a new crop, roasted for a snack, ground into Peanut Butter, and pressed for oil.
 *
 * <ul>
 *   <li>A Peanut is planted on farmland like a potato, and a ripe plant is dug for more. They turn up now and then in the grass
 *       of jungles and savannas ({@link WildPeanutModifier}), and wandering traders sell them. HarvestCraft 2 Crops has its own
 *       peanut, which takes the place of this mod's when it's installed; everything here takes either, through
 *       {@code c:crops/peanut}.</li>
 *   <li>Peanuts roast in any fire into Roasted Peanuts (HarvestCraft's Roasted Peanut, with Crops). Two roasted peanuts grind
 *       in the Grain Mill into Peanut Butter (HarvestCraft's, with Food Extended), which is a nut butter to every recipe:
 *       HarvestCraft's cookies, cups and pancakes take it.</li>
 *   <li>Peanut Butter, bread and a jam or jelly from the Canning Stove make a PB&amp;J Sandwich; roasted peanuts and sugar
 *       make Peanut Brittle, and with roasted sunflower seeds and dried fruit, Trail Mix.</li>
 *   <li>Peanuts are nuts, so the Oil Press squeezes them into cooking oil.</li>
 * </ul>
 */
public final class Peanuts {
    /** Emeralds a wandering trader asks for four Peanuts. */
    public static final int TRADER_PRICE = 2;

    public static final DeferredBlock<PeanutCropBlock> PEANUT_CROP = ModRegistries.BLOCKS.register("peanut_crop",
            () -> new PeanutCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POTATOES)));
    /** A peanut in its shell: planted to grow more, roasted to eat, pressed for oil. */
    public static final DeferredItem<ItemNameBlockItem> PEANUT = ModRegistries.ITEMS.register("peanut",
            () -> new ItemNameBlockItem(PEANUT_CROP.get(), new Item.Properties()));

    /** Peanuts roasted in their shells: a quick snack. */
    public static final DeferredItem<Item> ROASTED_PEANUTS = ModRegistries.ITEMS.register("roasted_peanuts",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).fast().build())));
    /** Roasted peanuts ground smooth in the Grain Mill. */
    public static final DeferredItem<Item> PEANUT_BUTTER = ModRegistries.ITEMS.register("peanut_butter",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    /** Peanut butter and jam or jelly on bread. */
    public static final DeferredItem<Item> PEANUT_BUTTER_AND_JELLY_SANDWICH = ModRegistries.ITEMS.register("peanut_butter_and_jelly_sandwich",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationModifier(0.8F).build())));
    /** Roasted peanuts set in caramelized sugar. */
    public static final DeferredItem<Item> PEANUT_BRITTLE = ModRegistries.ITEMS.register("peanut_brittle",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).fast().build())));
    /** Roasted peanuts, roasted sunflower seeds and dried fruit: a handful for the road. */
    public static final DeferredItem<Item> TRAIL_MIX = ModRegistries.ITEMS.register("trail_mix",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).fast().build())));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildPeanutModifier>> WILD_PEANUT_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_peanuts", () -> WildPeanutModifier.CODEC);

    /** The peanut goods, at the end of the tab after the sunflower ones. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ROASTED_PEANUTS, PEANUT_BUTTER, PEANUT_BUTTER_AND_JELLY_SANDWICH,
            PEANUT_BRITTLE, TRAIL_MIX);
    /** The Peanut, with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(PEANUT);

    // --- Tags

    /** HarvestCraft's tag for peanuts. This mod's joins it. */
    public static final TagKey<Item> CROPS_PEANUT = common("crops/peanut");
    /** Peanuts as nuts, which the Oil Press presses. */
    public static final TagKey<Item> NUTS_PEANUT = common("nuts/peanut");
    /** Roasted peanuts, this mod's and HarvestCraft's: what the Grain Mill grinds into Peanut Butter. */
    public static final TagKey<Item> ROASTED_PEANUTS_TAG = ItemTags.create(ReikosFarming.id("roasted_peanuts"));
    /** Every nut butter: HarvestCraft's recipes ask for this. */
    public static final TagKey<Item> NUT_BUTTERS = common("nutbutters");
    /** Peanut butter, this mod's and HarvestCraft's. */
    public static final TagKey<Item> PEANUT_BUTTERS = common("nutbutters/peanutbutter");
    /** What goes on a PB&amp;J with the peanut butter: this mod's jams, and every jelly. */
    public static final TagKey<Item> SANDWICH_SPREADS = ItemTags.create(ReikosFarming.id("sandwich_spreads"));
    /** The dried fruit in Trail Mix: Dried Fruit from the Drying Rack, and HarvestCraft's raisins. */
    public static final TagKey<Item> TRAIL_MIX_FRUITS = ItemTags.create(ReikosFarming.id("trail_mix_fruits"));

    /** Biomes where grass sometimes drops a Peanut: jungles and savannas. */
    public static final TagKey<Biome> WILD_PEANUT_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("wild_peanut_biomes"));

    private Peanuts() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Peanuts::onWandererTrades);
    }

    /** Whether HarvestCraft 2 Crops' own peanut takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What jungle and savanna grass gives: HarvestCraft's peanut seed when it replaces this mod's peanut, otherwise a Peanut. */
    public static Item wildPeanut() {
        if (harvestCraftReplaces()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "peanutseeditem"));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return PEANUT.get();
    }

    /** Wandering traders sell four peanuts to plant (HarvestCraft's seeds, when its peanut replaces this mod's). */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) ->
                new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(wildPeanut(), 4), 8, 1, 0.05F));
    }
}
