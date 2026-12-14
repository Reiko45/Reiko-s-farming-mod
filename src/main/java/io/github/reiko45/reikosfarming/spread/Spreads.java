package io.github.reiko45.reikosfarming.spread;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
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
 * Spreads and dips to go with bread and toast: Hummus, Garlic Butter and Olive Tapenade (with the kitchen herbs' Herb Butter),
 * and the crops they need.
 *
 * <ul>
 *   <li>Chickpeas and garlic are new crops, planted as themselves on farmland like potatoes ({@link SpreadCrop}). They turn up now
 *       and then in wild grass (chickpeas on savannas, garlic in woods), and wandering traders sell them. HarvestCraft 2 Crops'
 *       own take their place when it's installed. Olives grow in a Citrus Pot, from an Olive Seedling or an olive (see
 *       {@link io.github.reiko45.reikosfarming.fruit.CitrusKind#OLIVE}).</li>
 *   <li>Hummus is chickpeas, garlic, lemon and oil; Olive Tapenade is olives, garlic and oil; Garlic Butter is butter and garlic.
 *       With HarvestCraft's Food Extended, hummus comes out as its own. Garlic Butter is butter to every recipe, like Herb
 *       Butter.</li>
 *   <li>On bread: Hummus Toast and Tapenade Toast, a Hummus Plate with a flatbread to dip, and Garlic Bread baked in the Bakery
 *       Oven from a loaf (a stale one does nicely) and Garlic Butter (HarvestCraft's, with Food Extended). Hummus and tapenade
 *       also go in sandwiches on the Sandwich Board.</li>
 * </ul>
 */
public final class Spreads {
    /** Emeralds a wandering trader asks for four chickpeas or garlic. */
    public static final int TRADER_PRICE = 1;

    public static final DeferredBlock<SpreadCropBlock> CHICKPEA_CROP = crop(SpreadCrop.CHICKPEA, () -> Spreads.CHICKPEA.get());
    /** A dried chickpea: planted to grow more, and mashed into hummus. */
    public static final DeferredItem<ItemNameBlockItem> CHICKPEA = ModRegistries.ITEMS.register("chickpea",
            () -> new ItemNameBlockItem(CHICKPEA_CROP.get(), new Item.Properties()));
    public static final DeferredBlock<SpreadCropBlock> GARLIC_CROP = crop(SpreadCrop.GARLIC, () -> Spreads.GARLIC.get());
    /** A bulb of garlic: its cloves plant more, and flavour the spreads. */
    public static final DeferredItem<ItemNameBlockItem> GARLIC = ModRegistries.ITEMS.register("garlic",
            () -> new ItemNameBlockItem(GARLIC_CROP.get(), new Item.Properties()));

    /** Chickpeas mashed with garlic, lemon and oil. */
    public static final DeferredItem<Item> HUMMUS = food("hummus", 4, 0.5F);
    /** Butter beaten with garlic: butter to every recipe, and the makings of Garlic Bread. */
    public static final DeferredItem<Item> GARLIC_BUTTER = ModRegistries.ITEMS.registerSimpleItem("garlic_butter");
    /** Olives chopped with garlic and oil into a dark, salty paste. */
    public static final DeferredItem<Item> OLIVE_TAPENADE = food("olive_tapenade", 3, 0.4F);
    /** A bowl of hummus with a flatbread to dip in it. */
    public static final DeferredItem<Item> HUMMUS_PLATE = food("hummus_plate", 9, 0.8F);
    /** Toast spread thick with hummus. */
    public static final DeferredItem<Item> HUMMUS_TOAST = food("hummus_toast", 7, 0.7F);
    /** Toast spread with olive tapenade. */
    public static final DeferredItem<Item> TAPENADE_TOAST = food("tapenade_toast", 6, 0.7F);
    /** Slices of a loaf baked with garlic butter. HarvestCraft's Food Extended bakes its own Garlic Bread instead. */
    public static final DeferredItem<Item> GARLIC_BREAD = food("garlic_bread", 7, 0.8F);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildSpreadCropModifier>> WILD_CROP_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_chickpeas_and_garlic", () -> WildSpreadCropModifier.CODEC);

    /** Chickpeas and garlic, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(CHICKPEA, GARLIC);
    /** The spreads and what's made with them, after the toast and sandwiches. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(HUMMUS, GARLIC_BUTTER, OLIVE_TAPENADE, HUMMUS_PLATE, HUMMUS_TOAST,
            TAPENADE_TOAST, GARLIC_BREAD);

    // --- Tags

    /** The spreads and dips: Hummus (HarvestCraft's too), Garlic Butter, Herb Butter and Olive Tapenade. */
    public static final TagKey<Item> SPREADS = ItemTags.create(ReikosFarming.id("spreads"));
    /** Hummus, this mod's and HarvestCraft's: what Hummus Toast and a Hummus Plate take. */
    public static final TagKey<Item> HUMMUS_TAG = ItemTags.create(ReikosFarming.id("hummus"));
    /** Flatbreads to dip in hummus: Pita, Flatbread, Barley Flatbread and Naan (HarvestCraft's too). */
    public static final TagKey<Item> DIPPING_BREADS = ItemTags.create(ReikosFarming.id("dipping_breads"));
    /** Olives, this mod's (from a Citrus Pot) and HarvestCraft's: {@code c:crops/olive}. */
    public static final TagKey<Item> OLIVES = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "crops/olive"));

    private Spreads() {
    }

    private static DeferredBlock<SpreadCropBlock> crop(SpreadCrop kind, Supplier<Item> seed) {
        return ModRegistries.BLOCKS.register(kind.getSerializedName() + "_crop",
                () -> new SpreadCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.POTATOES), kind, seed));
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Spreads::onWandererTrades);
    }

    /** This mod's chickpea or garlic. */
    public static Item own(SpreadCrop kind) {
        return switch (kind) {
            case CHICKPEA -> CHICKPEA.get();
            case GARLIC -> GARLIC.get();
        };
    }

    /** The crop blocks, in the order of {@link SpreadCrop}. */
    public static List<SpreadCropBlock> cropBlocks() {
        return List.of(CHICKPEA_CROP.get(), GARLIC_CROP.get());
    }

    /** Whether HarvestCraft 2 Crops' own chickpeas and garlic take the place of this mod's. */
    public static boolean harvestCraftReplaces() {
        return HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS) && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What wild grass gives, and traders sell: HarvestCraft's seed when its crop replaces this mod's, otherwise this mod's. */
    public static Item wildCrop(SpreadCrop kind) {
        if (harvestCraftReplaces()) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, kind.harvestCraftSeed()));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return own(kind);
    }

    /** The crops that grow wild in {@code biome}'s grass. */
    public static List<SpreadCrop> wildIn(Holder<Biome> biome) {
        List<SpreadCrop> kinds = new ArrayList<>();
        for (SpreadCrop kind : SpreadCrop.values()) {
            if (biome.is(kind.wildBiomes())) {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    /** Wandering traders sell four chickpeas or four garlic to plant (HarvestCraft's seeds, when its crops replace these). */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            SpreadCrop kind = SpreadCrop.values()[random.nextInt(SpreadCrop.values().length)];
            return new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(wildCrop(kind), 4), 8, 1, 0.05F);
        });
    }
}
