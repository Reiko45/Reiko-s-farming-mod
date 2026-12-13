package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The brewery: hops grown on a Trellis, malt from the Grain Mill, a Brew Kettle that boils them into wort over a fire,
 * and an Ale Cask where the wort ferments into Ale and then slowly ages into Aged Ale, faster in the dark and faster
 * again in a root cellar.
 *
 * <ul>
 *   <li>Hops: cutting ferns now and then gives some ({@link WildHopsModifier}). Right-click the bottom Trellis on soil
 *       with them to plant a hop bine (a {@link io.github.reiko45.reikosfarming.vineyard.VineKind#HOPS}), which grows,
 *       climbs and is picked just like a grape vine.</li>
 *   <li>Malt: grain soaked in water sprouts (eight grain and a water bucket make eight Sprouted Grain), and the Grain
 *       Mill grinds Sprouted Grain into Malt. HarvestCraft 2's barley, oats and rye sprout too.</li>
 *   <li>Wort: a {@link BrewKettleBlock} over a fire boils a bucket of water, {@value BrewKettleBlockEntity#MALT_PER_BATCH}
 *       Malt and {@value BrewKettleBlockEntity#HOPS_PER_BATCH} Hops into a bucket of wort, leaving Spent Grain for the
 *       animals.</li>
 *   <li>Ale: an {@link AleCaskBlock} takes the wort (by bucket, or straight from a kettle beside it), ferments it into
 *       Ale and then ages it into Aged Ale. Glass bottles draw it off.</li>
 *   <li>Mead: honey bottles in brine ferment in a Fermentation Crock into Mead, which ages in an Ale Cask (poured in by the
 *       bottle) into Aged Mead.</li>
 *   <li>Beer styles: Malt roasted in a furnace turns into Roasted Malt, and roasted again into Black Malt; Malt and wheat make
 *       Wheat Malt. Each boils into its own wort, which ferments into its own beer ({@link Brew}): an ale with wild yeast or
 *       Brewer's Yeast, a lager with Lager Yeast. Finished batches leave yeast to skim off for the next; Lager Yeast first
 *       comes from Brewer's Yeast chilled with snow or ice.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has no hops, malt, beer or mead, so these are always this mod's.
 */
public final class Brewing {
    // --- Hops, malt and what's left over

    /** Hop cones, picked from a hop bine. Plant them on a Trellis for more. In {@code c:crops/hops}. */
    public static final DeferredItem<Item> HOPS = ModRegistries.ITEMS.register("hops", () -> new Item(new Item.Properties()));
    /** Grain soaked until it sprouts, ready for the Grain Mill to grind into Malt. */
    public static final DeferredItem<Item> SPROUTED_GRAIN = ModRegistries.ITEMS.register("sprouted_grain", () -> new Item(new Item.Properties()));
    /** Ground from Sprouted Grain by the Grain Mill: the sweet base of every ale. */
    public static final DeferredItem<Item> MALT = ModRegistries.ITEMS.register("malt", () -> new Item(new Item.Properties()));
    /** What's left of the malt after brewing: animal feed and compost. */
    public static final DeferredItem<Item> SPENT_GRAIN = ModRegistries.ITEMS.register("spent_grain", () -> new Item(new Item.Properties()));
    /** A bucket of wort from a Brew Kettle, to pour into an Ale Cask. */
    public static final DeferredItem<Item> WORT_BUCKET = wortBucket("wort_bucket");

    // --- Malts, yeasts and worts for the other beers

    /** Malt roasted brown in a furnace: it boils into dark wort, for Porter and Dark Lager. */
    public static final DeferredItem<Item> ROASTED_MALT = ModRegistries.ITEMS.registerSimpleItem("roasted_malt");
    /** Roasted Malt roasted again until it's black: it boils into black wort, for Stout and Black Lager. */
    public static final DeferredItem<Item> BLACK_MALT = ModRegistries.ITEMS.registerSimpleItem("black_malt");
    /** Malt mixed with wheat: it boils into cloudy wheat wort, for Wheat Beer. */
    public static final DeferredItem<Item> WHEAT_MALT = ModRegistries.ITEMS.registerSimpleItem("wheat_malt");
    /** Skimmed off a finished batch of ale. Pitched into wort, it ferments twice as fast. */
    public static final DeferredItem<Item> BREWERS_YEAST = ModRegistries.ITEMS.registerSimpleItem("brewers_yeast");
    /** Brewer's Yeast that's taken to the cold, or skimmed off a lager. Pitched into wort, it makes a lager. */
    public static final DeferredItem<Item> LAGER_YEAST = ModRegistries.ITEMS.registerSimpleItem("lager_yeast");
    /** A bucket of cloudy wheat wort, boiled from Wheat Malt. */
    public static final DeferredItem<Item> WHEAT_WORT_BUCKET = wortBucket("wheat_wort_bucket");
    /** A bucket of dark wort, boiled from Roasted Malt. */
    public static final DeferredItem<Item> DARK_WORT_BUCKET = wortBucket("dark_wort_bucket");
    /** A bucket of black wort, boiled from Black Malt. */
    public static final DeferredItem<Item> BLACK_WORT_BUCKET = wortBucket("black_wort_bucket");

    // --- The kettle and the cask

    public static final DeferredBlock<BrewKettleBlock> BREW_KETTLE = ModRegistries.BLOCKS.register("brew_kettle",
            () -> new BrewKettleBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .instrument(NoteBlockInstrument.IRON_XYLOPHONE)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> BREW_KETTLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BREW_KETTLE);

    public static final DeferredBlock<AleCaskBlock> ALE_CASK = ModRegistries.BLOCKS.register("ale_cask",
            () -> new AleCaskBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> ALE_CASK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ALE_CASK);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BrewKettleBlockEntity>> BREW_KETTLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("brew_kettle",
                    () -> BlockEntityType.Builder.of(BrewKettleBlockEntity::new, BREW_KETTLE.get()).build(null));
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AleCaskBlockEntity>> ALE_CASK_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("ale_cask",
                    () -> BlockEntityType.Builder.of(AleCaskBlockEntity::new, ALE_CASK.get()).build(null));

    // --- What it makes

    /** Fresh from the cask: a little filling, and a minute of Haste for the work ahead. */
    public static final DeferredItem<DrinkItem> ALE = ModRegistries.ITEMS.register("ale", () -> new DrinkItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 1200, 0), 1.0F)
                    .build())));
    /** Left to age in the cask: richer, with three minutes of Haste and a minute of Absorption. */
    public static final DeferredItem<DrinkItem> AGED_ALE = ModRegistries.ITEMS.register("aged_ale", () -> new DrinkItem(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 3600, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 1200, 0), 1.0F)
                    .build())));

    // --- The other beers: each has its own effect, which lasts three times as long once it has aged, with a second one added.

    /** Crisp and pale, fermented cold with Lager Yeast: a minute of Speed. */
    public static final DeferredItem<DrinkItem> LAGER = beer("lager", 3, 0.3F, effect(MobEffects.MOVEMENT_SPEED, 1200));
    /** Lager left to age in the cold: three minutes of Speed and a minute of Fire Resistance. */
    public static final DeferredItem<DrinkItem> AGED_LAGER = beer("aged_lager", 4, 0.5F, effect(MobEffects.MOVEMENT_SPEED, 3600),
            effect(MobEffects.FIRE_RESISTANCE, 1200));
    /** Cloudy and bready, from Wheat Malt: filling, with a minute of Jump Boost. */
    public static final DeferredItem<DrinkItem> WHEAT_BEER = beer("wheat_beer", 5, 0.5F, effect(MobEffects.JUMP, 1200));
    /** Wheat Beer left to age: three minutes of Jump Boost and a little Regeneration. */
    public static final DeferredItem<DrinkItem> AGED_WHEAT_BEER = beer("aged_wheat_beer", 6, 0.6F, effect(MobEffects.JUMP, 3600),
            effect(MobEffects.REGENERATION, 200));
    /** Dark and malty, from Roasted Malt, the drink of the porters who carried the loads: a minute of Strength. */
    public static final DeferredItem<DrinkItem> PORTER = beer("porter", 3, 0.4F, effect(MobEffects.DAMAGE_BOOST, 1200));
    /** Porter left to age: three minutes of Strength and a minute of Haste. */
    public static final DeferredItem<DrinkItem> AGED_PORTER = beer("aged_porter", 4, 0.6F, effect(MobEffects.DAMAGE_BOOST, 3600),
            effect(MobEffects.DIG_SPEED, 1200));
    /** Black and strong, from Black Malt: filling, with a minute of Resistance. */
    public static final DeferredItem<DrinkItem> STOUT = beer("stout", 5, 0.5F, effect(MobEffects.DAMAGE_RESISTANCE, 1200));
    /** Stout left to age: three minutes of Resistance and a minute of Absorption. */
    public static final DeferredItem<DrinkItem> AGED_STOUT = beer("aged_stout", 6, 0.7F, effect(MobEffects.DAMAGE_RESISTANCE, 3600),
            effect(MobEffects.ABSORPTION, 1200));
    /** Roasted Malt fermented cold with Lager Yeast, smooth and dark: a minute of Night Vision. */
    public static final DeferredItem<DrinkItem> DARK_LAGER = beer("dark_lager", 3, 0.4F, effect(MobEffects.NIGHT_VISION, 1200));
    /** Dark Lager left to age in the cold: three minutes of Night Vision and a minute of Speed. */
    public static final DeferredItem<DrinkItem> AGED_DARK_LAGER = beer("aged_dark_lager", 4, 0.6F, effect(MobEffects.NIGHT_VISION, 3600),
            effect(MobEffects.MOVEMENT_SPEED, 1200));
    /** Black Malt fermented cold with Lager Yeast, dark as deep water but light to drink: a minute of Water Breathing. */
    public static final DeferredItem<DrinkItem> BLACK_LAGER = beer("black_lager", 3, 0.4F, effect(MobEffects.WATER_BREATHING, 1200));
    /** Black Lager left to age in the cold: three minutes of Water Breathing and a minute of Night Vision. */
    public static final DeferredItem<DrinkItem> AGED_BLACK_LAGER = beer("aged_black_lager", 4, 0.6F,
            effect(MobEffects.WATER_BREATHING, 3600), effect(MobEffects.NIGHT_VISION, 1200));

    /**
     * Honey and water fermented in a Fermentation Crock: sweet and strong, with a minute of Health Boost. It ages in an Ale
     * Cask into Aged Mead.
     */
    public static final DeferredItem<DrinkItem> MEAD = ModRegistries.ITEMS.register("mead", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 1200, 0), 1.0F)
                    .build())));
    /** Mead left to age in a cask: golden and smooth, with three minutes of Health Boost and a little Regeneration. */
    public static final DeferredItem<DrinkItem> AGED_MEAD = ModRegistries.ITEMS.register("aged_mead", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.HEALTH_BOOST, 3600, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 0), 1.0F)
                    .build())));

    /** What's in an Ale Cask, kept on its item when it's broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CaskContents>> CASK_CONTENTS =
            ModRegistries.DATA_COMPONENTS.registerComponentType("cask_contents",
                    builder -> builder.persistent(CaskContents.CODEC).networkSynchronized(CaskContents.STREAM_CODEC));

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildHopsModifier>> WILD_HOPS_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_hops", () -> WildHopsModifier.CODEC);

    /** The kettle and the cask, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(BREW_KETTLE_ITEM, ALE_CASK_ITEM);
    /** The hops, malt and ale, at the end of the tab with the other produce and food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(HOPS, SPROUTED_GRAIN, MALT, SPENT_GRAIN, WORT_BUCKET,
            ALE, AGED_ALE);

    /** Mead and Aged Mead, right after the Aged Ale in the creative tab. */
    public static final List<DeferredItem<? extends Item>> MEAD_GOODS = List.of(MEAD, AGED_MEAD);

    /** The other malts, right after the Malt in the creative tab. */
    public static final List<DeferredItem<? extends Item>> MALTS = List.of(ROASTED_MALT, BLACK_MALT, WHEAT_MALT);
    /** The yeasts, right after the Spent Grain. */
    public static final List<DeferredItem<? extends Item>> YEASTS = List.of(BREWERS_YEAST, LAGER_YEAST);
    /** The other buckets of wort, right after the Bucket of Wort. */
    public static final List<DeferredItem<? extends Item>> WORT_BUCKETS = List.of(WHEAT_WORT_BUCKET, DARK_WORT_BUCKET, BLACK_WORT_BUCKET);
    /** The other beers, young and aged, right after the Aged Ale. */
    public static final List<DeferredItem<? extends Item>> BEERS = List.of(LAGER, AGED_LAGER, WHEAT_BEER, AGED_WHEAT_BEER, PORTER,
            AGED_PORTER, STOUT, AGED_STOUT, DARK_LAGER, AGED_DARK_LAGER, BLACK_LAGER, AGED_BLACK_LAGER);

    // --- Tags

    /** Grain that sprouts for malting: wheat, and HarvestCraft 2's barley, oats and rye. */
    public static final TagKey<Item> MALTING_GRAINS = ItemTags.create(ReikosFarming.id("malting_grains"));
    /** What a Brew Kettle takes as malt. */
    public static final TagKey<Item> BREWING_MALTS = ItemTags.create(ReikosFarming.id("brewing_malts"));
    /** What a Brew Kettle takes as hops: {@code c:crops/hops}, of any mod. */
    public static final TagKey<Item> BREWING_HOPS = ItemTags.create(ReikosFarming.id("brewing_hops"));
    /** Every beer, young and aged: Ale, Lager, Wheat Beer, Porter, Stout, Dark Lager and Black Lager. */
    public static final TagKey<Item> ALES = ItemTags.create(ReikosFarming.id("ales"));
    /** Every beer too, under a name for other mods: the same as {@link #ALES}. */
    public static final TagKey<Item> BEERS_TAG = ItemTags.create(ReikosFarming.id("beers"));
    /** Malt that boils into dark wort: Roasted Malt. */
    public static final TagKey<Item> ROASTED_MALTS = ItemTags.create(ReikosFarming.id("roasted_malts"));
    /** Malt that boils into black wort: Black Malt. */
    public static final TagKey<Item> BLACK_MALTS = ItemTags.create(ReikosFarming.id("black_malts"));
    /** Malt that boils into wheat wort: Wheat Malt. */
    public static final TagKey<Item> WHEAT_MALTS = ItemTags.create(ReikosFarming.id("wheat_malts"));
    /** Brewer's Yeast and Lager Yeast. */
    public static final TagKey<Item> YEASTS_TAG = ItemTags.create(ReikosFarming.id("yeasts"));
    /** Blocks that keep an Ale Cask beside them cold enough for lager: ice, snow and the Ice Box. */
    public static final TagKey<Block> LAGER_CHILLERS = BlockTags.create(ReikosFarming.id("lager_chillers"));
    /** Mead and Aged Mead, in {@code c:drinks/mead}. */
    public static final TagKey<Item> MEADS = ItemTags.create(ReikosFarming.id("meads"));
    /** What ferments into mead in a Fermentation Crock with brine: honey bottles, and anything in {@code c:honey}. */
    public static final TagKey<Item> MEAD_HONEYS = ItemTags.create(ReikosFarming.id("mead_honeys"));
    /** What heats a Brew Kettle from right below it: whatever heats a Sap Boiler (a lit campfire, fire, magma or lava). */
    public static final TagKey<Block> KETTLE_HEAT_SOURCES = BlockTags.create(ReikosFarming.id("brew_kettle_heat_sources"));
    /** Blocks that drop hops now and then when broken without shears: ferns and large ferns. */
    public static final TagKey<Block> WILD_HOPS = BlockTags.create(ReikosFarming.id("wild_hops"));

    private Brewing() {
    }

    private static DeferredItem<Item> wortBucket(String name) {
        return ModRegistries.ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));
    }

    private static Supplier<MobEffectInstance> effect(Holder<MobEffect> effect, int ticks) {
        return () -> new MobEffectInstance(effect, ticks, 0);
    }

    /** A beer: drunk from a glass bottle, which is left over. */
    @SafeVarargs
    private static DeferredItem<DrinkItem> beer(String name, int nutrition, float saturation, Supplier<MobEffectInstance>... effects) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE);
            for (Supplier<MobEffectInstance> effect : effects) {
                food.effect(effect, 1.0F);
            }
            return new DrinkItem(new Item.Properties().food(food.build()));
        });
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Brewing::registerCapabilities);
    }

    /** Hoppers fill the kettle with malt and hops and take out the Spent Grain; pipes pour water in. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BREW_KETTLE_BLOCK_ENTITY.get(), (kettle, side) -> kettle.getItemHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BREW_KETTLE_BLOCK_ENTITY.get(), (kettle, side) -> kettle.getFluidHandler());
    }
}
