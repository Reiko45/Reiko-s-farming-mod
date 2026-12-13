package io.github.reiko45.reikosfarming.spirits;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.CuttingItem;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * More spirits for the Copper Still: rum from molasses, vodka filtered through charcoal, gin flavoured with juniper and herbs,
 * and tequila from a desert agave.
 *
 * <ul>
 *   <li>Rum: Molasses from the Cane Press ferments in a Fermentation Crock of water into Molasses Wash. The still runs four of
 *       it into White Rum, which ages in a Spirit Cask into Dark Rum. With cinnamon or vanilla in the still's basket it runs
 *       into Spiced Rum instead.</li>
 *   <li>Vodka: potatoes with a Malt ferment into Potato Mash. With Charcoal in the basket to filter it, four Potato Mash (or
 *       four Grain Mash, which would otherwise make Moonshine) run into a clean, clear Vodka.</li>
 *   <li>Gin: Juniper Bushes grow wild in taigas and are picked like a tea bush. Three Juniper Berries and a dried herb or spice
 *       make three Gin Botanicals; with one in the basket, two Vodka run again into two Gin.</li>
 *   <li>Tequila: an Agave grows slowly on sand in deserts and badlands. Cut out its heart when it's grown and a pup takes its
 *       place. Roast the heart, ferment it in water into Agave Wash, and four of that run into Tequila Blanco. It ages in a
 *       Spirit Cask into Tequila Reposado, and left longer, into Tequila Añejo.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 Crops has juniper berries and agave of its own. With it, a Juniper Bush gives its Juniper Berry, and its
 * agave roasts like an Agave Heart. HarvestCraft has no spirits.
 */
public final class Spirits {
    // --- The plants: a juniper bush picked again and again, and an agave whose heart is cut out

    public static final DeferredBlock<JuniperBushBlock> JUNIPER_BUSH = ModRegistries.BLOCKS.register("juniper_bush",
            () -> new JuniperBushBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredItem<CuttingItem> JUNIPER_CUTTING = ModRegistries.ITEMS.register("juniper_cutting",
            () -> new CuttingItem(JUNIPER_BUSH.get(), new Item.Properties()));
    /** Dusty blue berries picked from a Juniper Bush: what gives gin its taste. */
    public static final DeferredItem<Item> JUNIPER_BERRIES = ModRegistries.ITEMS.registerSimpleItem("juniper_berries");

    public static final DeferredBlock<AgaveBlock> AGAVE = ModRegistries.BLOCKS.register("agave",
            () -> new AgaveBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    /** A young agave from beside a grown one: plants an Agave. */
    public static final DeferredItem<CuttingItem> AGAVE_PUP = ModRegistries.ITEMS.register("agave_pup",
            () -> new CuttingItem(AGAVE.get(), new Item.Properties()));
    /** The heart of a grown agave, its leaves cut off: roast it before it ferments. */
    public static final DeferredItem<Item> AGAVE_HEART = ModRegistries.ITEMS.registerSimpleItem("agave_heart");
    /** A roasted agave heart: sweet and smoky, good to chew on, and ready to ferment into Agave Wash. */
    public static final DeferredItem<Item> ROASTED_AGAVE = ModRegistries.ITEMS.register("roasted_agave",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
    /** Juniper berries and a dried herb or spice, tied up to hang in the still's basket for gin. */
    public static final DeferredItem<Item> GIN_BOTANICALS = ModRegistries.ITEMS.registerSimpleItem("gin_botanicals");

    // --- What the crock ferments for the still

    /** Molasses fermented in water: what rum is distilled from. */
    public static final DeferredItem<Item> MOLASSES_WASH = ModRegistries.ITEMS.registerSimpleItem("molasses_wash");
    /** Potatoes fermented in water with a little Malt: distilled through Charcoal into Vodka. */
    public static final DeferredItem<Item> POTATO_MASH = ModRegistries.ITEMS.registerSimpleItem("potato_mash");
    /** Roasted agave fermented in water: what tequila is distilled from. */
    public static final DeferredItem<Item> AGAVE_WASH = ModRegistries.ITEMS.registerSimpleItem("agave_wash");

    // --- The spirits

    /** Rum from the still: a sailor's drink, a minute of Dolphin's Grace. */
    public static final DeferredItem<DrinkItem> WHITE_RUM = Distilling.spirit("white_rum", MobEffects.DOLPHINS_GRACE, 1200, null, 0);
    /** White Rum aged in a cask: two minutes of Dolphin's Grace, and a minute of Water Breathing. */
    public static final DeferredItem<DrinkItem> DARK_RUM = Distilling.spirit("dark_rum", MobEffects.DOLPHINS_GRACE, 2400,
            MobEffects.WATER_BREATHING, 1200);
    /** Rum run over cinnamon or vanilla: Dolphin's Grace, and the spice's warmth as half a minute of Fire Resistance. */
    public static final DeferredItem<DrinkItem> SPICED_RUM = Distilling.spirit("spiced_rum", MobEffects.DOLPHINS_GRACE, 1800,
            MobEffects.FIRE_RESISTANCE, 600);
    /** Filtered clean through charcoal: a minute of Resistance. */
    public static final DeferredItem<DrinkItem> VODKA = Distilling.spirit("vodka", MobEffects.DAMAGE_RESISTANCE, 1200, null, 0);
    /** Vodka run again over juniper and herbs: two minutes of Night Vision. */
    public static final DeferredItem<DrinkItem> GIN = Distilling.spirit("gin", MobEffects.NIGHT_VISION, 2400, null, 0);
    /** Tequila straight from the still: a minute of Jump Boost. */
    public static final DeferredItem<DrinkItem> TEQUILA_BLANCO = Distilling.spirit("tequila_blanco", MobEffects.JUMP, 1200, null, 0);
    /** Tequila rested in a cask: two minutes of Jump Boost, and half a minute of Slow Falling. */
    public static final DeferredItem<DrinkItem> TEQUILA_REPOSADO = Distilling.spirit("tequila_reposado", MobEffects.JUMP, 2400,
            MobEffects.SLOW_FALLING, 600);
    /** Tequila aged longest: three minutes of Jump Boost and a minute of Slow Falling. */
    public static final DeferredItem<DrinkItem> TEQUILA_ANEJO = Distilling.spirit("tequila_anejo", MobEffects.JUMP, 3600,
            MobEffects.SLOW_FALLING, 1200);

    /** The cuttings, pups and what the plants give, in the order they go in the creative tab (at the end, with the crops). */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(JUNIPER_CUTTING, JUNIPER_BERRIES, AGAVE_PUP, AGAVE_HEART,
            ROASTED_AGAVE, GIN_BOTANICALS);
    /** The washes and the spirits, right after the distillery's in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MOLASSES_WASH, POTATO_MASH, AGAVE_WASH, WHITE_RUM, DARK_RUM,
            SPICED_RUM, VODKA, GIN, TEQUILA_BLANCO, TEQUILA_REPOSADO, TEQUILA_ANEJO);

    // --- Tags

    /** What ferments into Molasses Wash: Molasses from the Cane Press. */
    public static final TagKey<Item> RUM_SUGARS = ItemTags.create(ReikosFarming.id("rum_sugars"));
    /** What spices Molasses Wash into Spiced Rum in the still's basket: cinnamon and vanilla, whole or ground. */
    public static final TagKey<Item> RUM_SPICES = ItemTags.create(ReikosFarming.id("rum_spices"));
    /** Potatoes that ferment into Potato Mash. */
    public static final TagKey<Item> MASH_POTATOES = ItemTags.create(ReikosFarming.id("mash_potatoes"));
    /** What filters a mash into Vodka in the still's basket: Charcoal. */
    public static final TagKey<Item> VODKA_FILTERS = ItemTags.create(ReikosFarming.id("vodka_filters"));
    /** The dried herb or spice tied up with juniper for Gin Botanicals: Dried Herbs, chamomile, pepper, cinnamon, citrus. */
    public static final TagKey<Item> GIN_HERBS = ItemTags.create(ReikosFarming.id("gin_herbs"));
    /** What roasts into Roasted Agave: an Agave Heart, and HarvestCraft's agave. */
    public static final TagKey<Item> ROASTABLE_AGAVE = ItemTags.create(ReikosFarming.id("roastable_agave"));
    /** HarvestCraft's tag for juniper berries. This mod's join it. */
    public static final TagKey<Item> CROPS_JUNIPER_BERRY = common("crops/juniperberry");
    /** HarvestCraft's tag for agave. The Agave Heart joins it. */
    public static final TagKey<Item> CROPS_AGAVE = common("crops/agave");

    /** Biomes where Juniper Bushes grow wild: taigas and windswept hills. */
    public static final TagKey<Biome> HAS_WILD_JUNIPER = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_juniper"));
    /** Biomes where Agaves grow wild: deserts and badlands. */
    public static final TagKey<Biome> HAS_WILD_AGAVE = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_agave"));

    /** Emeralds a wandering trader asks for a Juniper Cutting or an Agave Pup. */
    public static final int CUTTING_PRICE = 3;

    private Spirits() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Whether HarvestCraft 2 Crops' Juniper Berry takes the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** The berries a ripe Juniper Bush gives: HarvestCraft's Juniper Berry when it replaces this mod's, otherwise this mod's. */
    public static Item juniperBerries() {
        if (harvestCraftReplaces()) {
            Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, "juniperberryitem"));
            if (item != Items.AIR) {
                return item;
            }
        }
        return JUNIPER_BERRIES.get();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Spirits::onWandererTrades);
    }

    /** Wandering traders sell Juniper Cuttings and Agave Pups, for those far from a taiga or a desert. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(JUNIPER_CUTTING.get()), 8, 1));
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(AGAVE_PUP.get()), 8, 1));
    }
}
