package io.github.reiko45.reikosfarming.tea;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Tea and coffee: bushes picked by hand, their leaves and cherries dried on the Drying Rack, and brewed into Tea and
 * Coffee.
 *
 * <ul>
 *   <li>Tea Bushes grow wild in cherry groves, meadows and bamboo jungles, Coffee Bushes in jungles; wandering traders
 *       sell cuttings of both. Shears snip cuttings off a grown bush.</li>
 *   <li>Tea Leaves dry on a Drying Rack into Dried Tea Leaves. Coffee Cherries dry into Coffee Beans, which roast in a
 *       furnace, a smoker or over a campfire.</li>
 *   <li>Dried leaves or roasted beans brew with water into two cups of Tea or Coffee (in HarvestCraft's pot, with its
 *       water, when Food Core is there). A cup perks you up (see {@link Caffeine}).</li>
 * </ul>
 *
 * <p>HarvestCraft 2 Crops has its own tea leaves and coffee beans, and Hot Tea and Hot Coffee. With it, the bushes give
 * its leaves and beans, and brewing pours its Hot Tea and Hot Coffee, so its tea and coffee recipes all work from the
 * bushes. Its leaves and beans dry and brew the same as this mod's.
 */
public final class TeaAndCoffee {
    // --- The bushes, planted from cuttings

    public static final DeferredBlock<BeverageBushBlock> TEA_BUSH = ModRegistries.BLOCKS.register("tea_bush",
            () -> new BeverageBushBlock(BushKind.TEA, BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredBlock<BeverageBushBlock> COFFEE_BUSH = ModRegistries.BLOCKS.register("coffee_bush",
            () -> new BeverageBushBlock(BushKind.COFFEE, BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));

    public static final DeferredItem<CuttingItem> TEA_CUTTING = ModRegistries.ITEMS.register("tea_cutting",
            () -> new CuttingItem(TEA_BUSH.get(), new Item.Properties()));
    public static final DeferredItem<CuttingItem> COFFEE_CUTTING = ModRegistries.ITEMS.register("coffee_cutting",
            () -> new CuttingItem(COFFEE_BUSH.get(), new Item.Properties()));

    // --- What's picked, and what it dries and roasts into

    /** Fresh tips picked from a Tea Bush. */
    public static final DeferredItem<Item> TEA_LEAVES = ModRegistries.ITEMS.registerSimpleItem("tea_leaves");
    /** Ripe red cherries picked from a Coffee Bush. */
    public static final DeferredItem<Item> COFFEE_CHERRIES = ModRegistries.ITEMS.registerSimpleItem("coffee_cherries");
    /** Tea leaves dried on a Drying Rack, ready to brew. */
    public static final DeferredItem<Item> DRIED_TEA_LEAVES = ModRegistries.ITEMS.registerSimpleItem("dried_tea_leaves");
    /** Coffee cherries dried on a Drying Rack: pale green beans, still to roast. */
    public static final DeferredItem<Item> COFFEE_BEANS = ModRegistries.ITEMS.registerSimpleItem("coffee_beans");
    /** Coffee beans roasted dark, ready to brew. */
    public static final DeferredItem<Item> ROASTED_COFFEE_BEANS = ModRegistries.ITEMS.registerSimpleItem("roasted_coffee_beans");

    // --- The drinks

    /** A cup of tea: a little food, and Haste for a minute (see {@link Caffeine}). */
    public static final DeferredItem<CaffeinatedDrinkItem> TEA = ModRegistries.ITEMS.register("tea",
            () -> new CaffeinatedDrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible().build())));
    /** A cup of coffee: a little food, and Haste and Speed for a minute and a half (see {@link Caffeine}). */
    public static final DeferredItem<CaffeinatedDrinkItem> COFFEE = ModRegistries.ITEMS.register("coffee",
            () -> new CaffeinatedDrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible().build())));

    /** The cuttings and what's picked, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(TEA_CUTTING, TEA_LEAVES, COFFEE_CUTTING, COFFEE_CHERRIES);
    /** What they dry, roast and brew into, after the crops in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(DRIED_TEA_LEAVES, TEA, COFFEE_BEANS, ROASTED_COFFEE_BEANS, COFFEE);

    // --- Tags

    /** Drinks that give a cup of tea's Haste: this mod's Tea, and HarvestCraft's Hot Tea and its teas made with tea leaves. */
    public static final TagKey<Item> TEA_DRINKS = ItemTags.create(ReikosFarming.id("tea_drinks"));
    /** Drinks that give a cup of coffee's Haste and Speed: this mod's Coffee, and HarvestCraft's Hot Coffee and its coffees. */
    public static final TagKey<Item> COFFEE_DRINKS = ItemTags.create(ReikosFarming.id("coffee_drinks"));
    /** Biomes where Tea Bushes grow wild: cherry groves, meadows and bamboo jungles. */
    public static final TagKey<Biome> HAS_WILD_TEA_BUSHES = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_tea_bushes"));
    /** Biomes where Coffee Bushes grow wild: jungles. */
    public static final TagKey<Biome> HAS_WILD_COFFEE_BUSHES = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_coffee_bushes"));

    /** Emeralds a wandering trader asks for a cutting. */
    public static final int CUTTING_PRICE = 3;

    private TeaAndCoffee() {
    }

    /** Both bushes. */
    public static List<BeverageBushBlock> bushes() {
        return List.of(TEA_BUSH.get(), COFFEE_BUSH.get());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Caffeine::onFinishUsing);
        NeoForge.EVENT_BUS.addListener(TeaAndCoffee::onWandererTrades);
    }

    /** Wandering traders sell tea and coffee cuttings, like the saplings they carry, for those far from a jungle. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(TEA_CUTTING.get()), 8, 1));
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(COFFEE_CUTTING.get()), 8, 1));
    }
}
