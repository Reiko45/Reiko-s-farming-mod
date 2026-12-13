package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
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
 * </ul>
 *
 * <p>HarvestCraft 2 has no hops, malt, ale or mead, so these are always this mod's.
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
    public static final DeferredItem<Item> WORT_BUCKET = ModRegistries.ITEMS.register("wort_bucket",
            () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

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

    // --- Tags

    /** Grain that sprouts for malting: wheat, and HarvestCraft 2's barley, oats and rye. */
    public static final TagKey<Item> MALTING_GRAINS = ItemTags.create(ReikosFarming.id("malting_grains"));
    /** What a Brew Kettle takes as malt. */
    public static final TagKey<Item> BREWING_MALTS = ItemTags.create(ReikosFarming.id("brewing_malts"));
    /** What a Brew Kettle takes as hops: {@code c:crops/hops}, of any mod. */
    public static final TagKey<Item> BREWING_HOPS = ItemTags.create(ReikosFarming.id("brewing_hops"));
    /** Ale and Aged Ale, in {@code c:drinks/ale}. */
    public static final TagKey<Item> ALES = ItemTags.create(ReikosFarming.id("ales"));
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
