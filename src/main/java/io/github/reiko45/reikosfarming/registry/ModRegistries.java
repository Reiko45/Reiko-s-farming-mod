package io.github.reiko45.reikosfarming.registry;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.icehouse.IceHouse;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.mice.BarnCats;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.turkey.Turkeys;
import io.github.reiko45.reikosfarming.goose.Geese;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.planter.Planters;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.beekeeping.Beekeeping;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.maple.MapleTapping;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.chocolate.ChocolateMaking;
import io.github.reiko45.reikosfarming.pasta.PastaMaking;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.fortified.FortifiedWines;
import io.github.reiko45.reikosfarming.coldframe.ColdFrames;
import io.github.reiko45.reikosfarming.tavern.Tavern;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.herbs.HerbDrying;
import io.github.reiko45.reikosfarming.bell.FarmBells;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.vineyard.Vineyard;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.bamboo.BambooGrove;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import io.github.reiko45.reikosfarming.keg.Kegs;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.grain.Grains;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.baker.Baker;
import io.github.reiko45.reikosfarming.bakeshop.BakeShop;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.toast.Toasting;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.spirits.Spirits;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.BeeProducts;
import io.github.reiko45.reikosfarming.bees.BeeQueens;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlock;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlockEntity;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.block.GreenhouseGlassBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlockEntity;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.block.RainCollectorBlockEntity;
import io.github.reiko45.reikosfarming.block.ScarecrowBlock;
import io.github.reiko45.reikosfarming.block.SeedMakerBlock;
import io.github.reiko45.reikosfarming.block.SeedMakerBlockEntity;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklist;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.crossbreeding.CropSticksBlock;
import io.github.reiko45.reikosfarming.crossbreeding.CrossbreedingRecipe;
import io.github.reiko45.reikosfarming.crossbreeding.Discoveries;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.irrigation.IrrigationNetwork;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.item.AlmanacItem;
import io.github.reiko45.reikosfarming.item.AnimalFeedItem;
import io.github.reiko45.reikosfarming.item.CropSprayItem;
import io.github.reiko45.reikosfarming.item.SprayerItem;
import io.github.reiko45.reikosfarming.disease.CropHealth;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import io.github.reiko45.reikosfarming.winery.Winery;
import io.github.reiko45.reikosfarming.drill.SeedDrills;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.tractor.SnowPlows;
import io.github.reiko45.reikosfarming.tractor.SprayerBooms;
import io.github.reiko45.reikosfarming.tractor.RotaryTillers;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
import io.github.reiko45.reikosfarming.irrigation.DripIrrigation;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.neoforge.attachment.AttachmentType;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import io.github.reiko45.reikosfarming.item.ProduceCrateItem;
import io.github.reiko45.reikosfarming.item.SeedBagItem;
import io.github.reiko45.reikosfarming.item.SickleItem;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.item.WateringCanItem;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.mushroomlog.LogMushrooms;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.scarecrow.ScarecrowOutfits;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.smokehouse.Smokehouse;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.cooking.HybridDishes;
import io.github.reiko45.reikosfarming.tractor.AttachmentItem;
import io.github.reiko45.reikosfarming.tractor.AttachmentMenu;
import io.github.reiko45.reikosfarming.tractor.HarvesterEntity;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.stable.Stables;
import io.github.reiko45.reikosfarming.tractor.PlowEntity;
import io.github.reiko45.reikosfarming.tractor.SeederEntity;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.quality.CropQualityModifier;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import io.github.reiko45.reikosfarming.villager.Grocer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.wildlife.Wildlife;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Deferred registers for everything this mod adds. New blocks, items and creative tabs are
 * declared here (or in classes next to this one) and registered when the mod loads.
 */
public final class ModRegistries {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosFarming.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosFarming.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(Registries.POINT_OF_INTEREST_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosFarming.MOD_ID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, ReikosFarming.MOD_ID);
    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, ReikosFarming.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ReikosFarming.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(Registries.MENU, ReikosFarming.MOD_ID);

    // --- Crossbreeding: which two crops make which hybrid (data files of this recipe type)

    public static final DeferredHolder<RecipeType<?>, RecipeType<CrossbreedingRecipe>> CROSSBREEDING_TYPE =
            RECIPE_TYPES.register("crossbreeding", () -> RecipeType.simple(ReikosFarming.id("crossbreeding")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrossbreedingRecipe>> CROSSBREEDING_SERIALIZER =
            RECIPE_SERIALIZERS.register("crossbreeding", CrossbreedingRecipe.Serializer::new);

    // --- Data attachments (extra data saved on chunks)

    /** Which crops in a chunk are sick or were sprayed recently. Saved with the chunk when not empty. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CropHealth>> CROP_HEALTH =
            ATTACHMENT_TYPES.register("crop_health",
                    () -> AttachmentType.builder(CropHealth::new).serialize(CropHealth.CODEC, health -> !health.isEmpty()).build());

    /** The crosses a player has discovered, by recipe ID. Saved on the player and kept when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<ResourceLocation>>> DISCOVERED_CROSSES =
            ATTACHMENT_TYPES.register("discovered_crosses",
                    () -> AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>())
                            .serialize(Discoveries.CODEC, crosses -> !crosses.isEmpty())
                            .copyOnDeath()
                            .build());

    /** The shiny hybrids a player has seen sprout, by shiny crop block ID. Saved on the player and kept when they die. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<ResourceLocation>>> DISCOVERED_SHINIES =
            ATTACHMENT_TYPES.register("discovered_shinies",
                    () -> AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>())
                            .serialize(Discoveries.CODEC, shinies -> !shinies.isEmpty())
                            .copyOnDeath()
                            .build());

    // --- Particles

    /** Spores drifting off a crop with blight. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLIGHT_SPORE =
            PARTICLE_TYPES.register("blight_spore", () -> new SimpleParticleType(false));
    /** Bugs buzzing around a crop with pests. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> PEST =
            PARTICLE_TYPES.register("pest", () -> new SimpleParticleType(false));

    // --- Data components (extra data stored on item stacks)

    /** How much water a watering can holds, 0 to {@link WateringCanItem#CAPACITY}. Saved and synced to clients. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WATER =
            DATA_COMPONENTS.registerComponentType("water",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** What a seed bag, or a produce crate that was broken, holds: one item and a count. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BulkContents>> BULK_CONTENTS =
            DATA_COMPONENTS.registerComponentType("bulk_contents",
                    builder -> builder.persistent(BulkContents.CODEC).networkSynchronized(BulkContents.STREAM_CODEC));

    /** How many sprays a sprayer has left, 0 to {@link SprayerItem#CAPACITY}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SPRAY =
            DATA_COMPONENTS.registerComponentType("spray",
                    builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Silver or gold quality on harvested produce. Plain produce has none. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Quality>> QUALITY =
            DATA_COMPONENTS.registerComponentType("quality",
                    builder -> builder.persistent(Quality.CODEC).networkSynchronized(Quality.STREAM_CODEC));

    // --- Global loot modifiers (changes to drops that apply to many loot tables at once)

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, ReikosFarming.MOD_ID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<CropQualityModifier>> CROP_QUALITY_MODIFIER =
            LOOT_MODIFIERS.register("crop_quality", () -> CropQualityModifier.CODEC);

    // --- Blocks

    public static final DeferredBlock<SprinklerBlock> SPRINKLER = BLOCKS.register("sprinkler",
            () -> new SprinklerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<ProduceCrateBlock> PRODUCE_CRATE = BLOCKS.register("produce_crate",
            () -> new ProduceCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredBlock<SeedMakerBlock> SEED_MAKER = BLOCKS.register("seed_maker",
            () -> new SeedMakerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)));

    public static final DeferredBlock<AutoHarvesterBlock> AUTO_HARVESTER = BLOCKS.register("auto_harvester",
            () -> new AutoHarvesterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 4.8F)
                    .sound(SoundType.METAL)));

    public static final DeferredBlock<RainCollectorBlock> RAIN_COLLECTOR = BLOCKS.register("rain_collector",
            () -> new RainCollectorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    /** Carries water from Rain Collectors and other tanks to sprinklers further away. */
    public static final DeferredBlock<IrrigationPipeBlock> IRRIGATION_PIPE = BLOCKS.register("irrigation_pipe",
            () -> new IrrigationPipeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()));

    public static final DeferredBlock<CompostBinBlock> COMPOST_BIN = BLOCKS.register("compost_bin",
            () -> new CompostBinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.6F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredBlock<ScarecrowBlock> SCARECROW = BLOCKS.register("scarecrow",
            () -> new ScarecrowBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .lightLevel(ScarecrowOutfits::lightLevel)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));

    public static final DeferredBlock<GreenhouseGlassBlock> GREENHOUSE_GLASS = BLOCKS.register("greenhouse_glass",
            () -> new GreenhouseGlassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));

    /** Marks a spot on farmland for crossbreeding. Breaks at once, like a crop, and has no hitbox to walk into. */
    public static final DeferredBlock<CropSticksBlock> CROP_STICKS = BLOCKS.register("crop_sticks",
            () -> new CropSticksBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .noCollission()
                    .instabreak()
                    .sound(SoundType.SCAFFOLDING)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));

    // --- Points of interest (blocks the game can find quickly, like villagers find beds)

    /** Lets scarecrows be found nearby without scanning every block. */
    public static final DeferredHolder<PoiType, PoiType> SCARECROW_POI = POI_TYPES.register("scarecrow",
            () -> new PoiType(ImmutableSet.copyOf(SCARECROW.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Block entities (blocks that store data)

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ProduceCrateBlockEntity>> PRODUCE_CRATE_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("produce_crate",
                    () -> BlockEntityType.Builder.of(ProduceCrateBlockEntity::new, PRODUCE_CRATE.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SeedMakerBlockEntity>> SEED_MAKER_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("seed_maker",
                    () -> BlockEntityType.Builder.of(SeedMakerBlockEntity::new, SEED_MAKER.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RainCollectorBlockEntity>> RAIN_COLLECTOR_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("rain_collector",
                    () -> BlockEntityType.Builder.of(RainCollectorBlockEntity::new, RAIN_COLLECTOR.get()).build(null));

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AutoHarvesterBlockEntity>> AUTO_HARVESTER_BLOCK_ENTITY =
            BLOCK_ENTITY_TYPES.register("auto_harvester",
                    () -> BlockEntityType.Builder.of(AutoHarvesterBlockEntity::new, AUTO_HARVESTER.get()).build(null));

    // --- Items

    // Sickles: same durability, repair material and enchantability as vanilla tools of each material.
    public static final DeferredItem<SickleItem> IRON_SICKLE = ITEMS.register("iron_sickle",
            () -> new SickleItem(new Item.Properties().durability(250), Tags.Items.INGOTS_IRON,
                    Config.IRON_SICKLE_RADIUS::getAsInt, 14));
    public static final DeferredItem<SickleItem> GOLDEN_SICKLE = ITEMS.register("golden_sickle",
            () -> new SickleItem(new Item.Properties().durability(32), Tags.Items.INGOTS_GOLD,
                    Config.GOLDEN_SICKLE_RADIUS::getAsInt, 22));
    public static final DeferredItem<SickleItem> DIAMOND_SICKLE = ITEMS.register("diamond_sickle",
            () -> new SickleItem(new Item.Properties().durability(1561), Tags.Items.GEMS_DIAMOND,
                    Config.DIAMOND_SICKLE_RADIUS::getAsInt, 10));
    public static final DeferredItem<SickleItem> NETHERITE_SICKLE = ITEMS.register("netherite_sickle",
            () -> new SickleItem(new Item.Properties().durability(2031).fireResistant(), Tags.Items.INGOTS_NETHERITE,
                    Config.NETHERITE_SICKLE_RADIUS::getAsInt, 15));

    public static final DeferredItem<WateringCanItem> WATERING_CAN = ITEMS.register("watering_can",
            () -> new WateringCanItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<BlockItem> SPRINKLER_ITEM = ITEMS.registerSimpleBlockItem(SPRINKLER);

    public static final DeferredItem<ProduceCrateItem> PRODUCE_CRATE_ITEM = ITEMS.register("produce_crate",
            () -> new ProduceCrateItem(PRODUCE_CRATE.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> SEED_MAKER_ITEM = ITEMS.registerSimpleBlockItem(SEED_MAKER);
    public static final DeferredItem<BlockItem> AUTO_HARVESTER_ITEM = ITEMS.registerSimpleBlockItem(AUTO_HARVESTER);
    public static final DeferredItem<BlockItem> RAIN_COLLECTOR_ITEM = ITEMS.registerSimpleBlockItem(RAIN_COLLECTOR);
    public static final DeferredItem<BlockItem> IRRIGATION_PIPE_ITEM = ITEMS.registerSimpleBlockItem(IRRIGATION_PIPE);

    public static final DeferredItem<BlockItem> COMPOST_BIN_ITEM = ITEMS.registerSimpleBlockItem(COMPOST_BIN);
    public static final DeferredItem<FertilizerItem> FERTILIZER = ITEMS.register("fertilizer",
            () -> new FertilizerItem(new Item.Properties()));
    public static final DeferredItem<BlockItem> SCARECROW_ITEM = ITEMS.registerSimpleBlockItem(SCARECROW);
    public static final DeferredItem<AnimalFeedItem> ANIMAL_FEED = ITEMS.register("animal_feed",
            () -> new AnimalFeedItem(new Item.Properties()));
    public static final DeferredItem<SprayerItem> SPRAYER = ITEMS.register("sprayer",
            () -> new SprayerItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<CropSprayItem> CROP_SPRAY = ITEMS.register("crop_spray",
            () -> new CropSprayItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<BlockItem> GREENHOUSE_GLASS_ITEM = ITEMS.registerSimpleBlockItem(GREENHOUSE_GLASS);
    public static final DeferredItem<BlockItem> CROP_STICKS_ITEM = ITEMS.registerSimpleBlockItem(CROP_STICKS);

    public static final DeferredItem<AlmanacItem> FARMERS_ALMANAC = ITEMS.register("farmers_almanac",
            () -> new AlmanacItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<SeedBagItem> SEED_BAG = ITEMS.register("seed_bag",
            () -> new SeedBagItem(new Item.Properties().stacksTo(1)));

    // --- Attachments for the Farm Tractor from Reiko's Car Mod: the plow, the seeder and the harvester

    public static final DeferredItem<AttachmentItem> PLOW = ITEMS.register("plow",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), ModRegistries.PLOW_ENTITY));
    public static final DeferredItem<AttachmentItem> SEEDER = ITEMS.register("seeder",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), ModRegistries.SEEDER_ENTITY));
    public static final DeferredItem<AttachmentItem> HARVESTER = ITEMS.register("harvester",
            () -> new AttachmentItem(new Item.Properties().stacksTo(1), ModRegistries.HARVESTER_ENTITY));

    // Hitched attachments. Their hitboxes are narrower than they're drawn, so they don't get in the way of clicking the tractor.
    public static final DeferredHolder<EntityType<?>, EntityType<PlowEntity>> PLOW_ENTITY = ENTITY_TYPES.register("plow",
            () -> EntityType.Builder.<PlowEntity>of(PlowEntity::new, MobCategory.MISC)
                    .sized(2.2F, 0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("plow"));
    public static final DeferredHolder<EntityType<?>, EntityType<SeederEntity>> SEEDER_ENTITY = ENTITY_TYPES.register("seeder",
            () -> EntityType.Builder.<SeederEntity>of(SeederEntity::new, MobCategory.MISC)
                    .sized(2.2F, 1.1F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("seeder"));
    public static final DeferredHolder<EntityType<?>, EntityType<HarvesterEntity>> HARVESTER_ENTITY = ENTITY_TYPES.register("harvester",
            () -> EntityType.Builder.<HarvesterEntity>of(HarvesterEntity::new, MobCategory.MISC)
                    .sized(2.2F, 1.1F)
                    .clientTrackingRange(10)
                    .updateInterval(10)
                    .setShouldReceiveVelocityUpdates(false)
                    .build("harvester"));

    /** The seeder's seed box: one row of nine slots that only take seeds. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> SEEDER_MENU =
            attachmentMenu("seeder", SeederEntity.ROWS, SeederEntity::canSow);
    /** The harvester's bin: three rows that crops only come out of. */
    public static final DeferredHolder<MenuType<?>, MenuType<ChestMenu>> HARVESTER_MENU =
            attachmentMenu("harvester", HarvesterEntity.ROWS, stack -> false);

    /** A menu type for an attachment's store. On the client the store starts empty, until the server fills it in. */
    private static DeferredHolder<MenuType<?>, MenuType<ChestMenu>> attachmentMenu(String name, int rows, Predicate<ItemStack> mayPlace) {
        @SuppressWarnings("unchecked")
        DeferredHolder<MenuType<?>, MenuType<ChestMenu>>[] self = new DeferredHolder[1];
        self[0] = MENU_TYPES.register(name, () -> new MenuType<ChestMenu>((id, inventory) ->
                new AttachmentMenu(self[0].get(), id, inventory, new SimpleContainer(rows * 9), rows, mayPlace), FeatureFlags.DEFAULT_FLAGS));
        return self[0];
    }

    private ModRegistries() {
    }

    // --- Creative tab: everything the mod adds, tools first, then blocks, then the hybrid crops and their dishes

    /** Every item in the Reiko's Farming creative tab, in order. A game test checks none is missing. */
    public static List<DeferredItem<? extends Item>> creativeTabItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>(List.of(
                IRON_SICKLE, GOLDEN_SICKLE, DIAMOND_SICKLE, NETHERITE_SICKLE,
                WATERING_CAN, SPRAYER, SEED_BAG, PLOW, SEEDER, HARVESTER, FERTILIZER, CROP_SPRAY, ANIMAL_FEED, FARMERS_ALMANAC,
                SPRINKLER_ITEM, RAIN_COLLECTOR_ITEM, IRRIGATION_PIPE_ITEM, PRODUCE_CRATE_ITEM, SeedVaults.ITEM, SEED_MAKER_ITEM,
                COMPOST_BIN_ITEM, AUTO_HARVESTER_ITEM, SCARECROW_ITEM, GREENHOUSE_GLASS_ITEM, CROP_STICKS_ITEM));
        // Growth, Quality and Yield Fertilizer next to the Fertilizer they are made from, and the
        // Apiary with the other farm blocks.
        items.addAll(items.indexOf(FERTILIZER) + 1, Fertilizers.ALL);
        items.add(items.indexOf(SCARECROW_ITEM) + 1, Bees.APIARY_ITEM);
        // The tractor's upgrades after its attachments, and the Farm Trailer after them.
        items.addAll(items.indexOf(HARVESTER) + 1, TractorUpgrades.ITEMS);
        items.add(items.indexOf(TractorUpgrades.WING_KIT) + 1, FarmTrailers.ITEM);
        // The Farm Sign beside the Produce Crate: both label what's in them.
        items.add(items.indexOf(PRODUCE_CRATE_ITEM) + 1, FarmSigns.FARM_SIGN_ITEM);
        // The Feeding Trough and Silo after the Auto-Harvester, with the other farm machines.
        items.addAll(items.indexOf(AUTO_HARVESTER_ITEM) + 1, Livestock.ITEMS);
        // The Loading Chute right after them: it goes in a pen's fence, to load a livestock trailer.
        items.addAll(items.indexOf(Livestock.SILO_ITEM) + 1, io.github.reiko45.reikosfarming.chute.LoadingChutes.ITEMS);
        // The Farm Golem right after the Auto-Harvester: both pick and replant ripe crops by themselves.
        items.add(items.indexOf(AUTO_HARVESTER_ITEM) + 1, FarmGolems.ITEM);
        // The Farm Dog's spawn egg right after the Farm Golem: the other helper that looks after the farm by itself.
        items.add(items.indexOf(FarmGolems.ITEM) + 1, FarmDogs.SPAWN_EGG);
        // The Hydroponic Tray and Greenhouse Controller after the Greenhouse Glass.
        items.addAll(items.indexOf(GREENHOUSE_GLASS_ITEM) + 1, IndoorFarming.ITEMS);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            items.add(hybrid.seeds());
            items.add(hybrid.produce());
            items.add(hybrid.shinySeeds());
        }
        for (HybridDishes.Dish dish : HybridDishes.ALL) {
            items.add(dish.item());
        }
        // The Mushroom Bed with the other farm blocks, and the Black Truffle and its stew at the end.
        items.add(items.indexOf(CROP_STICKS_ITEM) + 1, MushroomFarm.MUSHROOM_BED_ITEM);
        items.add(MushroomFarm.BLACK_TRUFFLE);
        items.add(MushroomFarm.TRUFFLE_MUSHROOM_STEW);
        // The Drying Rack after the Seed Maker (both turn crops into something else), and the Fish
        // Feeder after the Silo, with the other things that feed animals. The dried goods go last.
        items.add(items.indexOf(SEED_MAKER_ITEM) + 1, Drying.DRYING_RACK_ITEM);
        items.add(items.indexOf(Livestock.SILO_ITEM) + 1, FishPonds.FISH_FEEDER_ITEM);
        items.addAll(Drying.GOODS);
        // The Spore Jar with the other hand tools, and the scarecrow's outfits right after it.
        items.add(items.indexOf(SEED_BAG) + 1, MushroomFarm.SPORE_JAR);
        items.addAll(items.indexOf(SCARECROW_ITEM) + 1, ScarecrowOutfits.ALL);
        // The Cornucopia, the Seed Catalog's reward, next to the Farmer's Almanac the catalog is in.
        items.add(items.indexOf(FARMERS_ALMANAC) + 1, SeedCatalog.CORNUCOPIA);
        // The Compost Tea Brewer and its bucket after the Irrigation Pipe that carries the tea.
        items.addAll(items.indexOf(IRRIGATION_PIPE_ITEM) + 1, CompostTea.ITEMS);
        // The Grape Trellis and Wine Press after the Drying Rack, and the grapes and juice at the end.
        items.addAll(items.indexOf(Drying.DRYING_RACK_ITEM) + 1, Vineyard.BLOCK_ITEMS);
        items.addAll(Vineyard.PRODUCE);
        // Beeswax and Beeswax Candles right after the Apiary they come from. The Butter Churn and
        // Cheese Press after the Drying Rack, and the butter and cheese at the end with the other food.
        items.addAll(items.indexOf(Bees.APIARY_ITEM) + 1, BeeProducts.ITEMS);
        items.addAll(items.indexOf(Drying.DRYING_RACK_ITEM) + 1, Dairy.MACHINES);
        items.addAll(Dairy.GOODS);
        // The Smokehouse right after the Drying Rack, and the smoked meat and fish at the end with
        // the other food. The Nesting Box and Incubator after the Fish Feeder, with the other
        // things for farm animals.
        items.add(items.indexOf(Drying.DRYING_RACK_ITEM) + 1, Smokehouse.SMOKEHOUSE_ITEM);
        items.addAll(Smokehouse.GOODS);
        items.addAll(items.indexOf(FishPonds.FISH_FEEDER_ITEM) + 1, ChickenCoop.ITEMS);
        // The Windmill, Mill Shaft and Grain Mill, and the Fermentation Crock, after the Wine Press: more blocks that turn
        // crops into food. Flour and the crock's pickles, vinegar and wine at the end with the other food.
        items.addAll(items.indexOf(Vineyard.WINE_PRESS_ITEM) + 1, Fermentation.BLOCK_ITEMS);
        items.addAll(items.indexOf(Vineyard.WINE_PRESS_ITEM) + 1, Milling.BLOCK_ITEMS);
        items.add(Milling.FLOUR);
        items.addAll(Fermentation.GOODS);
        // The Harvest Sack with the other bags, the Weaving Loom after the Drying Rack, with the other blocks that turn
        // crops into something else, and the fiber crops, cloth and rope at the end.
        items.add(items.indexOf(SEED_BAG) + 1, Textiles.HARVEST_SACK);
        items.add(items.indexOf(Drying.DRYING_RACK_ITEM) + 1, Textiles.WEAVING_LOOM_ITEM);
        items.addAll(Textiles.CROPS);
        items.addAll(Textiles.GOODS);
        // The Dye Vat right after the Weaving Loom whose cloth it colours, and the dye plants at the end. The Cellar
        // Thermometer and Cellar Shelf after the Fermentation Crock, whose pickles keep in a root cellar.
        items.add(items.indexOf(Textiles.WEAVING_LOOM_ITEM) + 1, Dyeing.DYE_VAT_ITEM);
        items.addAll(Dyeing.CROPS);
        items.addAll(items.indexOf(Fermentation.CROCK_ITEM) + 1, RootCellars.ITEMS);
        // The Worm Composter, its Earthworms and the Vermicompost they make right after the Compost Bin.
        items.addAll(items.indexOf(COMPOST_BIN_ITEM) + 1, Soils.ITEMS);
        // The Oil Press after the Grain Mill, which a windmill turns the same way. The Tree Tap and Sap Boiler after the
        // Fermentation Crock, with the other blocks that turn what the farm grows into food. Their oil, syrup and sugar at the end.
        items.addAll(items.indexOf(Milling.GRAIN_MILL_ITEM) + 1, OilPressing.BLOCK_ITEMS);
        items.addAll(items.indexOf(Fermentation.CROCK_ITEM) + 1, MapleTapping.BLOCK_ITEMS);
        items.addAll(MapleTapping.GOODS);
        items.addAll(OilPressing.GOODS);
        // The Shearing Station right after the Feeding Trough: both look after the animals in a pen by themselves.
        items.add(items.indexOf(Livestock.FEEDING_TROUGH_ITEM) + 1, Shearing.SHEARING_STATION_ITEM);
        // The Cane Press after the Oil Press, which a windmill turns the same way, and its molasses at the end. The tea and
        // coffee cuttings and what they make at the end with the other crops and drinks.
        items.addAll(items.indexOf(OilPressing.OIL_PRESS_ITEM) + 1, CanePressing.BLOCK_ITEMS);
        items.addAll(CanePressing.GOODS);
        items.addAll(TeaAndCoffee.CROPS);
        items.addAll(TeaAndCoffee.GOODS);
        // The Brew Kettle and Ale Cask right after the Fermentation Crock, the other block that ferments, and the hops,
        // malt and ale at the end.
        items.addAll(items.indexOf(Fermentation.CROCK_ITEM) + 1, Brewing.BLOCK_ITEMS);
        items.addAll(Brewing.GOODS);
        // The Copper Still and Spirit Cask right after the Ale Cask, and the mash and spirits right after the ale.
        items.addAll(items.indexOf(Brewing.ALE_CASK_ITEM) + 1, Distilling.BLOCK_ITEMS);
        items.addAll(items.indexOf(Brewing.AGED_ALE) + 1, Distilling.GOODS);
        // The rum, vodka, gin and tequila and their washes right after the Whiskey, and the juniper, agave and gin botanicals
        // at the end with the other crops.
        items.addAll(items.indexOf(Distilling.WHISKEY) + 1, Spirits.GOODS);
        items.addAll(Spirits.CROPS);
        // The Turning Bin and the Manure that heats it right after the Compost Bin it upgrades, and the Farm Bell right
        // after the Farm Dog: it sends the golems and dogs out to work and calls them home.
        items.addAll(items.indexOf(COMPOST_BIN_ITEM) + 1, Composting.ITEMS);
        items.add(items.indexOf(FarmDogs.SPAWN_EGG) + 1, FarmBells.FARM_BELL_ITEM);
        // The spice cuttings, what they give and the spices ground from it at the end with the other crops and food. The
        // Drying Hook right after the Drying Rack, and what hung herbs make right after the rack's Herbal Tea.
        items.addAll(SpiceGarden.CROPS);
        items.addAll(SpiceGarden.GOODS);
        items.addAll(items.indexOf(Drying.DRYING_RACK_ITEM) + 1, HerbDrying.BLOCK_ITEMS);
        items.addAll(items.indexOf(Drying.HERBAL_TEA) + 1, HerbDrying.GOODS);
        // The Duck House right after the Incubator, with the other blocks for farm animals, and the duck's spawn egg after the
        // Farm Bell. The Grooming Brush and Animal Tonic right after the Animal Feed, and the duck's eggs and meat at the end.
        items.add(items.indexOf(ChickenCoop.INCUBATOR_ITEM) + 1, Ducks.DUCK_HOUSE_ITEM);
        items.add(items.indexOf(FarmBells.FARM_BELL_ITEM) + 1, Ducks.SPAWN_EGG);
        items.addAll(items.indexOf(ANIMAL_FEED) + 1, AnimalCare.ITEMS);
        items.addAll(Ducks.GOODS);
        // The Blue and Brown Eggs some breeds of hen lay right before the Duck Egg, with the other eggs.
        items.addAll(items.indexOf(Ducks.DUCK_EGG), Breeds.EGGS);
        // The Cat Basket right after the Duck House, with the other homes for farm animals, the turkey's and the mouse's spawn
        // eggs right after the duck's, and the turkey's eggs and meat right after the duck's.
        items.addAll(items.indexOf(Ducks.DUCK_HOUSE_ITEM) + 1, BarnCats.BLOCK_ITEMS);
        items.addAll(items.indexOf(Ducks.SPAWN_EGG) + 1, List.of(Turkeys.SPAWN_EGG, Mice.SPAWN_EGG));
        items.addAll(items.indexOf(Ducks.ROAST_DUCK) + 1, Turkeys.GOODS);
        // The goose's spawn egg right after the turkey's, and its eggs, down and meat right after the turkey's.
        items.add(items.indexOf(Turkeys.SPAWN_EGG) + 1, Geese.SPAWN_EGG);
        items.addAll(items.indexOf(Turkeys.TURKEY_DINNER) + 1, Geese.GOODS);
        // The Farm Wagon right after the Farm Trailer: the horse-drawn way to haul crates before there's a tractor.
        items.add(items.indexOf(FarmTrailers.ITEM) + 1, FarmWagons.ITEM);
        // Hive Frames, Honey Frames, Royal Jelly and the Bee Queen right after the Beeswax Candle, with the other things
        // from the Apiary. The Rabbit Hutch right after the Duck House, with the other homes for farm animals, and its
        // fur at the end with the other goods.
        items.addAll(items.indexOf(BeeProducts.BEESWAX_CANDLE_ITEM) + 1, BeeQueens.ITEMS);
        items.addAll(items.indexOf(Ducks.DUCK_HOUSE_ITEM) + 1, RabbitHutches.BLOCK_ITEMS);
        items.addAll(RabbitHutches.GOODS);
        // The Ice Saw with the other hand tools, after the Spore Jar. The Ice Box and Ice Cream Maker right after the Cheese
        // Press, with the other dairy machines, and the ice creams at the end with the other food.
        items.addAll(items.indexOf(MushroomFarm.SPORE_JAR) + 1, IceHouse.TOOLS);
        items.addAll(items.indexOf(Dairy.CHEESE_PRESS_ITEM) + 1, IceHouse.BLOCK_ITEMS);
        items.addAll(IceHouse.GOODS);
        // The Fish Trap right after the Fish Feeder, the other block for fish, and the crayfish at the end.
        items.addAll(items.indexOf(FishPonds.FISH_FEEDER_ITEM) + 1, FishTraps.BLOCK_ITEMS);
        items.addAll(FishTraps.GOODS);
        // The Pasta Maker right after the Cane Press (a windmill turns it the same way), and the Bakery Oven right after the
        // Smokehouse. The pasta, dough and batter and what they cook and bake into at the end with the other food.
        items.addAll(items.indexOf(CanePressing.CANE_PRESS_ITEM) + 1, PastaMaking.BLOCK_ITEMS);
        items.addAll(items.indexOf(Smokehouse.SMOKEHOUSE_ITEM) + 1, Bakery.BLOCK_ITEMS);
        items.addAll(PastaMaking.GOODS);
        items.addAll(Bakery.GOODS);
        // The Seed Drill right before the tractor's Plow and Seeder: the hand-pushed way to sow rows before there's a
        // tractor. The Farm Ledger right after the Farmer's Almanac and its Cornucopia, the other books.
        items.add(items.indexOf(PLOW), SeedDrills.ITEM);
        items.add(items.indexOf(SeedCatalog.CORNUCOPIA) + 1, FarmLedger.ITEM);
        // The Hay Baler right after the Harvester, the other attachment that picks the field, and the Horse Stall right after
        // the Rabbit Hutch, with the other homes for farm animals.
        items.add(items.indexOf(HARVESTER) + 1, HayBaling.BALER);
        items.addAll(items.indexOf(RabbitHutches.RABBIT_HUTCH_ITEM) + 1, Stables.BLOCK_ITEMS);
        // The Silkworm Tray right after the Rabbit Hutch, with the other homes for farm animals. The mulberry cutting and what
        // it gives at the end with the other crops, and the silkworm eggs, cocoons, thread and Silk Cloth right after the
        // cloth the loom weaves.
        items.addAll(items.indexOf(RabbitHutches.RABBIT_HUTCH_ITEM) + 1, Sericulture.BLOCK_ITEMS);
        items.addAll(Sericulture.CROPS);
        // The Wheelbarrow right before the Seed Drill: the first thing to haul a harvest in, long before a wagon or a
        // trailer. The Front Loader right after the tractor's Cab, with its other upgrades.
        items.add(items.indexOf(SeedDrills.ITEM), Wheelbarrows.ITEM);
        items.add(items.indexOf(TractorUpgrades.CAB) + 1, FrontLoaders.ITEM);
        items.addAll(items.indexOf(Textiles.WOOLEN_CLOTH) + 1, Sericulture.GOODS);
        // The Tofu Press right after the Pasta Maker (a windmill turns it the same way), and the soybeans and what they make
        // at the end with the other food.
        items.addAll(items.indexOf(PastaMaking.PASTA_MAKER_ITEM) + 1, SoyFoods.BLOCK_ITEMS);
        items.addAll(SoyFoods.GOODS);
        // The Canning Stove right after the Bakery Oven, the other kitchen block with a firebox, and the Pantry Shelves right
        // after the Cellar Shelf, the other shelf for keeping what the farm puts by. The jars and preserves at the end with
        // the other food.
        items.addAll(items.indexOf(Bakery.BAKERY_OVEN_ITEM) + 1, Canning.BLOCK_ITEMS);
        items.addAll(items.indexOf(RootCellars.SHELF_ITEM) + 1, Pantry.BLOCK_ITEMS);
        items.addAll(Canning.GOODS);
        // The Corn Crib right after the Silo, the other block that keeps a harvest for the animals, and the corn and what it
        // makes at the end with the other crops and food. The Cold Frame right after the Greenhouse Glass, the other glass that
        // shelters crops.
        items.addAll(items.indexOf(Livestock.SILO_ITEM) + 1, CornDrying.BLOCK_ITEMS);
        items.addAll(CornDrying.GOODS);
        items.addAll(items.indexOf(GREENHOUSE_GLASS_ITEM) + 1, ColdFrames.ITEMS);
        // The Milking Machine right after the Shearing Station: both look after a pen of animals by themselves. The milk
        // bottles right after the Goat Milk Bucket, and the Llama Fiber and Llama Cloth right after the Silk Cloth.
        items.addAll(items.indexOf(Shearing.SHEARING_STATION_ITEM) + 1, MilkingParlor.BLOCK_ITEMS);
        items.addAll(items.indexOf(Dairy.GOAT_MILK_BUCKET) + 1, MilkingParlor.GOODS);
        items.addAll(items.indexOf(Sericulture.SILK_CLOTH) + 1, LlamaFleece.GOODS);
        // The Chocolate Grinder right after the Tofu Press (a windmill turns it the same way), and the mead right after the Aged
        // Ale it ages beside. The cocoa and chocolate at the end with the other food.
        items.addAll(items.indexOf(SoyFoods.TOFU_PRESS_ITEM) + 1, ChocolateMaking.BLOCK_ITEMS);
        items.addAll(items.indexOf(Brewing.AGED_ALE) + 1, Brewing.MEAD_GOODS);
        items.addAll(ChocolateMaking.GOODS);
        // The Bottle Rack, Infusion Jar and Bar Counter right after the Spirit Cask, and the liqueurs, the Cocktail Glass and the
        // cocktails right after the spirits.
        items.addAll(items.indexOf(Distilling.SPIRIT_CASK_ITEM) + 1, Cocktails.BLOCK_ITEMS);
        items.addAll(items.indexOf(Distilling.SPIRIT_CASK_ITEM) + 1, Liqueurs.BLOCK_ITEMS);
        items.addAll(items.indexOf(Distilling.SPIRIT_CASK_ITEM) + 1, Drinks.BLOCK_ITEMS);
        items.addAll(items.indexOf(Distilling.WHISKEY) + 1, Cocktails.GOODS);
        items.addAll(items.indexOf(Distilling.WHISKEY) + 1, Liqueurs.GOODS);
        // The Spirit Casks of the other woods right after the oak one, absinthe, the fortified wines and vermouth right after the
        // tequila, and the wormwood at the end with the crops.
        items.addAll(items.indexOf(Distilling.SPIRIT_CASK_ITEM) + 1, CaskWoods.BLOCK_ITEMS);
        items.addAll(items.indexOf(Spirits.TEQUILA_ANEJO) + 1, FortifiedWines.GOODS);
        items.addAll(FortifiedWines.CROPS);
        // The other malts after the Malt, the yeasts after the Spent Grain, the other worts after the Bucket of Wort and the other
        // beers right after the Aged Ale. The Koji Tray right after the Ale Cask, where its rice wine settles into sake, and the
        // rice, koji and sake right after the Aged Mead.
        items.addAll(items.indexOf(Brewing.MALT) + 1, Brewing.MALTS);
        items.addAll(items.indexOf(Brewing.SPENT_GRAIN) + 1, Brewing.YEASTS);
        items.addAll(items.indexOf(Brewing.WORT_BUCKET) + 1, Brewing.WORT_BUCKETS);
        items.addAll(items.indexOf(Brewing.AGED_ALE) + 1, Brewing.BEERS);
        items.addAll(items.indexOf(Brewing.ALE_CASK_ITEM) + 1, SakeBrewing.BLOCK_ITEMS);
        items.addAll(items.indexOf(Brewing.AGED_MEAD) + 1, SakeBrewing.GOODS);
        // The winery's juices right after the Green Grape Juice, and its wines, cider and perry right after the White Wine.
        // Fruit wines of HarvestCraft 2 fruit stay out without that module, and perry without its pears.
        items.addAll(items.indexOf(Vineyard.GREEN_GRAPE_JUICE) + 1, Winery.JUICES);
        items.addAll(items.indexOf(Fermentation.WHITE_WINE) + 1, Winery.CIDER_GOODS);
        items.addAll(items.indexOf(Fermentation.WHITE_WINE) + 1, Winery.WINES);
        // The Keg and Keg Tap right after the Bar Counter, and the Mug, Wine Glass and Shot Glass (empty, then full) right after
        // the Cocktail Glass.
        items.addAll(items.indexOf(Cocktails.BAR_COUNTER_ITEM) + 1, Kegs.BLOCK_ITEMS);
        items.addAll(items.indexOf(Cocktails.COCKTAIL_GLASS) + 1, Drinkware.FILLED);
        items.addAll(items.indexOf(Cocktails.COCKTAIL_GLASS) + 1, Drinkware.GLASSES);
        // The Barkeep's rare yeasts right after the Lager Yeast.
        items.addAll(items.indexOf(Brewing.LAGER_YEAST) + 1, Tavern.RARE_YEASTS);
        // The Qu Cake, Sorghum Mash, soju, baijiu and fruit sojus right after the Tequila Añejo, and sorghum at the end with the
        // other crops. The Kombucha Mother, the kombuchas and kvass right after the Aged Sake, the other drinks the crock starts.
        items.addAll(items.indexOf(Spirits.TEQUILA_ANEJO) + 1, GrainSpirits.GOODS);
        items.addAll(GrainSpirits.CROPS);
        items.addAll(items.indexOf(SakeBrewing.AGED_SAKE) + 1, KombuchaAndKvass.GOODS);
        // The Spinning Wheel right after the Weaving Loom, and the yarn, the Knitting Needles and the knitted clothes right after
        // the Llama Cloth, the last of the cloth.
        items.addAll(items.indexOf(Textiles.WEAVING_LOOM_ITEM) + 1, Knitting.BLOCK_ITEMS);
        items.addAll(items.indexOf(LlamaFleece.LLAMA_CLOTH) + 1, Knitting.GOODS);
        // The Shiitake and Oyster Logs right after the Mushroom Bed, and their mushrooms and dishes right after the Truffle
        // Mushroom Stew. Sunflower Seeds and Peanuts at the end with the other crops, and what's made of them after.
        items.addAll(items.indexOf(MushroomFarm.MUSHROOM_BED_ITEM) + 1, LogMushrooms.BLOCK_ITEMS);
        items.addAll(items.indexOf(MushroomFarm.TRUFFLE_MUSHROOM_STEW) + 1, LogMushrooms.GOODS);
        items.addAll(Sunflowers.CROPS);
        items.addAll(Peanuts.CROPS);
        items.addAll(Sunflowers.GOODS);
        items.addAll(Peanuts.GOODS);
        // The scythes right after the sickles, and the Snow Plow right after the Front Loader, the other tool for the tractor's
        // nose.
        items.addAll(items.indexOf(NETHERITE_SICKLE) + 1, Scythes.ALL);
        items.add(items.indexOf(FrontLoaders.ITEM) + 1, SnowPlows.ITEM);
        // The flavoured honeys, the seed mixes and the wildflowers right after the Bee Queen, with the other things for the
        // Apiary. The Citrus Pot right after the Cold Frame, with the other ways of growing under glass, and the strawberries,
        // cantaloupes and citrus at the end with the other crops.
        items.addAll(items.indexOf(BeeQueens.BEE_QUEEN) + 1, Meadows.ITEMS);
        items.addAll(items.indexOf(BeeQueens.BEE_QUEEN) + 1, Meadows.HONEY_ITEMS);
        // The Bee Smoker and the beekeeper's suit right after the Bee Queen, before the honeys and seed mixes: the gear for
        // working the hives.
        items.addAll(items.indexOf(BeeQueens.BEE_QUEEN) + 1, Beekeeping.ITEMS);
        items.addAll(items.indexOf(ColdFrames.COLD_FRAME_ITEM) + 1, GreenhouseFruits.BLOCK_ITEMS);
        items.addAll(GreenhouseFruits.CROPS);
        // The buckets of carp and trout fry, the grown fish's buckets and Fish Food right after the Fish Feeder whose pond they
        // stock, the carp's and trout's spawn eggs right after the mouse's, and their meat right after the crayfish. The Butchery
        // Block right before the Smokehouse, where its bacon, ribs and sausages smoke, the Cleaver with the other hand tools
        // after the Ice Saw, and the cuts right after the smoked fish.
        items.addAll(items.indexOf(FishPonds.FISH_FEEDER_ITEM) + 1, FishFarming.STOCK);
        items.addAll(items.indexOf(Mice.SPAWN_EGG) + 1, FishFarming.SPAWN_EGGS);
        items.addAll(items.indexOf(FishTraps.CRAYFISH_BOIL) + 1, FishFarming.GOODS);
        items.add(items.indexOf(Smokehouse.SMOKEHOUSE_ITEM), Butchery.BUTCHERY_BLOCK_ITEM);
        items.add(items.indexOf(IceHouse.ICE_SAW) + 1, Butchery.CLEAVER);
        items.addAll(items.indexOf(Smokehouse.SMOKED_FISH) + 1, Butchery.GOODS);
        // The Water Tower's tank and stand right after the Irrigation Pipe that carries its water, and the tractor's Sprayer
        // Boom right after the Hay Baler, with the other attachments on its tow ball.
        items.addAll(items.indexOf(IRRIGATION_PIPE_ITEM) + 1, WaterTowers.ITEMS);
        items.add(items.indexOf(HayBaling.BALER) + 1, SprayerBooms.ITEM);
        // The Sewing Table right after the Spinning Wheel, and the quilts, curtains, rugs and overalls right after the knitted
        // clothes. The hedge whips and hedges at the end with the other crops, then what hedges give, and Sloe Gin after the
        // other liqueurs.
        items.addAll(items.indexOf(Knitting.SPINNING_WHEEL_ITEM) + 1, Sewing.BLOCK_ITEMS);
        items.addAll(items.indexOf(Knitting.SOCKS) + 1, Sewing.GOODS);
        items.addAll(Hedgerows.blockItems());
        items.addAll(Hedgerows.GOODS.subList(0, Hedgerows.GOODS.size() - 1));
        items.add(items.indexOf(Liqueurs.CREAM_LIQUEUR) + 1, Hedgerows.SLOE_GIN);
        // The tractor's Rotary Tiller right after the Plow, the other attachment that tills.
        items.add(items.indexOf(PLOW) + 1, RotaryTillers.ITEM);
        // The tractor's combine and its Grain Sacks right after the Hay Baler, the other attachment that takes in the grain; the
        // Blacksmith's Forge, steel and horseshoes right after the Horse Stall, and the forged tractor parts right after the Snow
        // Plow, the last of the tractor's upgrades.
        items.addAll(items.indexOf(HayBaling.BALER) + 1, io.github.reiko45.reikosfarming.tractor.Combines.ITEMS);
        items.addAll(items.indexOf(Stables.HORSE_STALL_ITEM) + 1, io.github.reiko45.reikosfarming.smithy.Smithy.BLOCK_ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.smithy.Smithy.FORGE_ITEM) + 1, io.github.reiko45.reikosfarming.smithy.Smithy.GOODS);
        items.addAll(items.indexOf(SnowPlows.ITEM) + 1, io.github.reiko45.reikosfarming.smithy.Smithy.TRACTOR_PARTS);
        // The tractor's Mower and Tedder right before the Hay Baler, in the order hay is made.
        items.addAll(items.indexOf(HayBaling.BALER), io.github.reiko45.reikosfarming.tractor.HayMaking.ITEMS);
        // The Paper Press right after the Chocolate Grinder, the last machine a windmill turns; the Seed Packet right after the
        // Seed Bag, the other way to carry seeds; Labels right after the Produce Crate and Farm Sign, the other ways to mark what's
        // stored; Canvas right after the Llama Cloth, the last of the cloth; and Hemp Seeds and hemp at the end with the crops.
        items.addAll(items.indexOf(ChocolateMaking.CHOCOLATE_GRINDER_ITEM) + 1, Papermaking.BLOCK_ITEMS);
        items.add(items.indexOf(SEED_BAG) + 1, Papermaking.SEED_PACKET);
        items.add(items.indexOf(FarmSigns.FARM_SIGN_ITEM) + 1, Papermaking.LABEL_ITEM);
        items.add(items.indexOf(LlamaFleece.LLAMA_CLOTH) + 1, Papermaking.CANVAS);
        items.addAll(Papermaking.CROPS);
        // The Bamboo Pole, Bamboo Trellis, Garden Stake and pole fence right after the wooden Trellis, the Bamboo Shoot at the end
        // with the crops, and the roasted and pickled shoots at the end with the food.
        items.addAll(items.indexOf(Vineyard.GRAPE_TRELLIS_ITEM) + 1, BambooGrove.POLE_ITEMS);
        items.addAll(BambooGrove.CROPS);
        items.addAll(BambooGrove.GOODS);
        // The Florist's Bench, Flower Vase, Flower Press and Flower Frame right after the Sewing Table. The pepper and cut flower
        // seeds with what they grow at the end with the other crops, then the pepper mashes and hot sauces, and the bouquet, wreath
        // and pressed flower.
        items.addAll(items.indexOf(Sewing.SEWING_TABLE_ITEM) + 1, Floristry.BLOCK_ITEMS);
        items.addAll(HotPeppers.CROPS);
        items.addAll(Floristry.CROPS);
        items.addAll(HotPeppers.GOODS);
        items.addAll(Floristry.GOODS);
        // The Charcoal Kiln and Charcoal Brazier right after the Smokehouse the brazier heats, and the coppice stools, Firewood and
        // Wood Ash at the end with the other things that grow.
        items.addAll(items.indexOf(Smokehouse.SMOKEHOUSE_ITEM) + 1, Woodlot.BLOCK_ITEMS);
        items.addAll(Woodlot.woodlotItems());
        // The Quail Cage right after the Incubator, the quail's spawn egg right after the goose's, and the live quail, its eggs and
        // its meat right after the goose's. The window boxes and planters right after the Florist's things; the herb seeds and herbs
        // at the end with the other crops, then what they make. (The Mint Julep and Mojito come with the other cocktails.)
        items.addAll(items.indexOf(ChickenCoop.INCUBATOR_ITEM) + 1, Quails.BLOCK_ITEMS);
        items.add(items.indexOf(Geese.SPAWN_EGG) + 1, Quails.SPAWN_EGG);
        items.addAll(items.indexOf(Geese.GOODS.get(Geese.GOODS.size() - 1)) + 1, Quails.GOODS);
        items.addAll(items.indexOf(Floristry.BLOCK_ITEMS.get(Floristry.BLOCK_ITEMS.size() - 1)) + 1, Planters.BLOCK_ITEMS);
        items.addAll(KitchenHerbs.CROPS);
        items.addAll(KitchenHerbs.GOODS);
        // Buttermilk, kefir, yogurt and sour cream (and what they make) right after the Goat Cheese, the last of the dairy. The
        // Sourdough Starter right after the Bakery Oven, and its levain, loaves, bagels and pretzels right after the oven's pies.
        items.addAll(items.indexOf(Dairy.GOAT_CHEESE) + 1, CulturedDairy.GOODS);
        items.addAll(items.indexOf(Bakery.BAKERY_OVEN_ITEM) + 1, Sourdough.BLOCK_ITEMS);
        items.addAll(items.indexOf(Bakery.SWEET_BERRY_PIE) + 1, Sourdough.GOODS);
        // The Proofing Basket right after the Sourdough Starter: the levain and dough rise in it before they're baked.
        items.addAll(items.indexOf(Sourdough.STARTER_ITEM) + 1, Proofing.BLOCK_ITEMS);
        // The tractor's Manure Spreader right after the Rotary Tiller, the other attachment that feeds the soil, and the Drip Valve
        // and Drip Line right after the Water Tower, with the rest of the irrigation.
        items.add(items.indexOf(RotaryTillers.ITEM) + 1, ManureSpreaders.ITEM);
        items.addAll(items.indexOf(WaterTowers.STAND_ITEM) + 1, DripIrrigation.ITEMS);
        // The Stone Hearth Oven and its Bread Peel right after the Bakery Oven, the Bread Boxes right after the Pantry Shelves, and
        // the hearth's doughs, loaves and pizzas, then stale bread and what it makes, right after the sourdough goods.
        items.addAll(items.indexOf(Bakery.BAKERY_OVEN_ITEM) + 1, Hearth.BLOCK_ITEMS);
        items.addAll(items.indexOf(Pantry.BLOCK_ITEMS.get(Pantry.BLOCK_ITEMS.size() - 1)) + 1, BreadBoxes.BLOCK_ITEMS);
        items.addAll(items.indexOf(Sourdough.GOODS.get(Sourdough.GOODS.size() - 1)) + 1, Hearth.goods());
        items.addAll(items.indexOf(Hearth.goods().get(Hearth.goods().size() - 1)) + 1, BreadBoxes.GOODS);
        // Rye, Barley, Oat and Spelt Flour right after the mill's Flour, the grains at the end with the other crops, and the grain
        // breads and the other styles of bread right after the sourdough goods: all from the Bakery Oven.
        items.addAll(items.indexOf(Milling.FLOUR) + 1, Grains.FLOURS);
        items.addAll(Grains.CROPS);
        items.addAll(items.indexOf(Sourdough.GOODS.get(Sourdough.GOODS.size() - 1)) + 1, BreadStyles.GOODS);
        // The Toaster Rack and Sandwich Board right after the Sourdough Starter, with the other kitchen things by the Bakery Oven, and
        // the pastries, toast and sandwiches right after the hearth breads and Bread Box goods.
        items.addAll(items.indexOf(Sourdough.STARTER_ITEM) + 1, Toasting.BLOCK_ITEMS);
        items.addAll(items.indexOf(Toasting.TOASTER_RACK_ITEM) + 1, Sandwiches.BLOCK_ITEMS);
        int afterSourdough = items.indexOf(BreadBoxes.GOODS.get(BreadBoxes.GOODS.size() - 1)) + 1;
        items.addAll(afterSourdough, Pastries.GOODS);
        items.addAll(afterSourdough + Pastries.GOODS.size(), Toasting.GOODS);
        items.add(afterSourdough + Pastries.GOODS.size() + Toasting.GOODS.size(), Sandwiches.SANDWICH);
        // Chickpeas and garlic at the end with the other crops, and the spreads and what's made with them right after the sandwich.
        items.addAll(Spreads.CROPS);
        items.addAll(items.indexOf(Sandwiches.SANDWICH) + 1, Spreads.GOODS);
        // The Bread Shelves and Bakery Counters right after the Bread Boxes, the other furniture for bread.
        items.addAll(items.indexOf(BreadBoxes.BLOCK_ITEMS.get(BreadBoxes.BLOCK_ITEMS.size() - 1)) + 1, BakeShop.BLOCK_ITEMS);
        // The Griddle and the Bamboo Steamer right after the Toaster Rack, the breads from around the world right after the other
        // styles of bread, and the pies and quiches right after the pastries.
        items.addAll(items.indexOf(Toasting.TOASTER_RACK_ITEM) + 1, io.github.reiko45.reikosfarming.worldbread.WorldBreads.BLOCK_ITEMS);
        items.addAll(items.indexOf(BreadStyles.GOODS.get(BreadStyles.GOODS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.worldbread.WorldBreads.GOODS);
        items.addAll(items.indexOf(Pastries.GOODS.get(Pastries.GOODS.size() - 1)) + 1, io.github.reiko45.reikosfarming.pie.Pies.goods());
        // The Cake Stand right after the Bread Shelves and Bakery Counters, the other things to show baking off on, and the sponges,
        // frosting, cakes and slices, then the cookies and the Gingerbread House, right after the Honey Cake, the other cake.
        items.addAll(items.indexOf(BakeShop.BLOCK_ITEMS.get(BakeShop.BLOCK_ITEMS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.cake.Cakes.BLOCK_ITEMS);
        items.addAll(items.indexOf(Pastries.HONEY_CAKE_ITEM) + 1, io.github.reiko45.reikosfarming.cake.Cakes.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.cake.Cakes.CAKE_SLICE) + 1,
                io.github.reiko45.reikosfarming.cookie.Cookies.GOODS);
        // The Fryer right after the Bamboo Steamer, and what it fries right after the breads from around the world; the holiday
        // breads right after the pies, and the garlands right after the Wreath.
        var worldBreadGoods = io.github.reiko45.reikosfarming.worldbread.WorldBreads.GOODS;
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.worldbread.WorldBreads.BAMBOO_STEAMER_ITEM) + 1,
                io.github.reiko45.reikosfarming.fryer.Frying.BLOCK_ITEMS);
        items.addAll(items.indexOf(worldBreadGoods.get(worldBreadGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.fryer.Frying.GOODS);
        var pies = io.github.reiko45.reikosfarming.pie.Pies.goods();
        items.addAll(items.indexOf(pies.get(pies.size() - 1)) + 1, io.github.reiko45.reikosfarming.holiday.HolidayBreads.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.florist.Floristry.WREATH_ITEM) + 1,
                io.github.reiko45.reikosfarming.holiday.HolidayBreads.BLOCK_ITEMS);
        // The Salt Pan right after the Infusion Jar, where the herb oils and vinegars steep, and the salt, oils, vinegars, salts
        // and pickles right after what the kitchen herbs make. The Tea Kettle, Teapot and Teacups, the herbal blends and the teas
        // right after the Coffee, the last of the tea and coffee.
        items.addAll(items.indexOf(Liqueurs.INFUSION_JAR_ITEM) + 1, io.github.reiko45.reikosfarming.preserve.HerbPreserves.BLOCK_ITEMS);
        items.addAll(items.indexOf(KitchenHerbs.HERB_BUTTER) + 1, io.github.reiko45.reikosfarming.preserve.HerbPreserves.GOODS);
        items.addAll(items.indexOf(TeaAndCoffee.COFFEE) + 1, io.github.reiko45.reikosfarming.teahouse.TeaHouse.tabItems());
        // The Market Stall right after the Cake Stand, the last of the furniture to sell baking from.
        var cakeBlocks = io.github.reiko45.reikosfarming.cake.Cakes.BLOCK_ITEMS;
        items.addAll(items.indexOf(cakeBlocks.get(cakeBlocks.size() - 1)) + 1, io.github.reiko45.reikosfarming.market.Market.BLOCK_ITEMS);
        // The Grow Light right after the Greenhouse Controller, the other thing that runs a greenhouse; the Kitchen Sink, Wash Tub,
        // greywater, Mulch Basin, Compost Toilet and Humus right after drip irrigation, the last of the watering.
        items.addAll(items.indexOf(IndoorFarming.GREENHOUSE_CONTROLLER_ITEM) + 1, io.github.reiko45.reikosfarming.growlight.GrowLights.ITEMS);
        items.addAll(items.indexOf(DripIrrigation.ITEMS.get(DripIrrigation.ITEMS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.greywater.Greywater.ITEMS);
        // The Bug Net, the butterflies and fireflies it catches and the Firefly Jar right after the wildflower seed mixes, which
        // sow the flower beds they come to; their spawn eggs right after the quail's.
        var meadowItems = Meadows.ITEMS;
        items.addAll(items.indexOf(meadowItems.get(meadowItems.size() - 1)) + 1, io.github.reiko45.reikosfarming.insect.GardenInsects.tabItems());
        items.addAll(items.indexOf(Quails.SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.insect.GardenInsects.SPAWN_EGGS);
        // The Soil Test Kit, Garden Lime and Garden Sulfur right after Vermicompost, the other things that look after the soil. The
        // Potter's Wheel and Pottery Kiln right after the Charcoal Kiln, then the Clay Jug and the greenware they make.
        items.addAll(items.indexOf(Soils.VERMICOMPOST) + 1, io.github.reiko45.reikosfarming.soil.SoilAcidity.ITEMS);
        items.addAll(items.indexOf(Woodlot.CHARCOAL_KILN_ITEM) + 1, io.github.reiko45.reikosfarming.pottery.Pottery.ITEMS);
        // The Candy Pot, Candy Tray and Cotton Candy Spinner right after the Chocolate Grinder, and the sweets right after the hot
        // cocoa. The Carving Knife, carved pumpkins, gourds, corn shocks and straw bales right after the Scarecrow, the other thing
        // that stands in an autumn field.
        items.addAll(items.indexOf(ChocolateMaking.CHOCOLATE_GRINDER_ITEM) + 1, io.github.reiko45.reikosfarming.candy.Candy.BLOCK_ITEMS);
        items.addAll(items.indexOf(ChocolateMaking.HOT_COCOA) + 1, io.github.reiko45.reikosfarming.candy.Candy.GOODS);
        items.addAll(items.indexOf(SCARECROW_ITEM) + 1, io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.tabItems());
        // The Well Pipe, Hand Pump, Windpump and Water Trough right after the greywater things, the last of the watering; willow
        // and the wicker woven from it right after the woodlot's Wood Ash, the other things cut from coppiced wood.
        var greywaterItems = io.github.reiko45.reikosfarming.greywater.Greywater.ITEMS;
        items.addAll(items.indexOf(greywaterItems.get(greywaterItems.size() - 1)) + 1, io.github.reiko45.reikosfarming.well.Wells.ITEMS);
        items.addAll(items.indexOf(Woodlot.WOOD_ASH) + 1, io.github.reiko45.reikosfarming.basketry.Basketry.ITEMS);
        // The Mill Sweep right after the Water Wheel, the other thing that turns a mill, and the Saddlebags right after the Farm
        // Wagon, the other thing a donkey carries a load in. The Pasture Gate and Grazing Plan right after the Feeding Trough.
        items.add(items.indexOf(Milling.WATER_WHEEL_ITEM) + 1, io.github.reiko45.reikosfarming.pack.MillSweeps.MILL_SWEEP_ITEM);
        items.add(items.indexOf(FarmWagons.ITEM) + 1, io.github.reiko45.reikosfarming.pack.PackAnimals.SADDLEBAGS_ITEM);
        items.addAll(items.indexOf(Livestock.FEEDING_TROUGH_ITEM) + 1, io.github.reiko45.reikosfarming.grazing.RotationalGrazing.ITEMS);
        // The Shellfish Raft and Shucking Knife right after the Fish Trap, the other thing set in the water, and the shellfish
        // right after the farmed fish. The water buffalo's spawn egg after the other animals', its plough, the Paddy Field and
        // the Cheese Kettle right after the Milking Machine, and its milk and cheeses right after the goat milk bottle.
        items.addAll(items.indexOf(FishTraps.FISH_TRAP_ITEM) + 1, io.github.reiko45.reikosfarming.shellfish.Shellfish.TOOLS);
        items.addAll(items.indexOf(FishFarming.GOODS.get(FishFarming.GOODS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.shellfish.Shellfish.GOODS);
        var insectEggs = io.github.reiko45.reikosfarming.insect.GardenInsects.SPAWN_EGGS;
        items.addAll(items.indexOf(insectEggs.get(insectEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.SPAWN_EGGS);
        // The Bumblebee Box, the Mason Bee House and their bees, tubes and cocoons right after the beekeeper's smoker and suit; the
        // bumblebee's and mason bee's spawn eggs right after the firefly's.
        items.addAll(items.indexOf(Beekeeping.ITEMS.get(Beekeeping.ITEMS.size() - 1)) + 1, io.github.reiko45.reikosfarming.wildbee.WildBees.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.insect.GardenInsects.FIREFLY_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.wildbee.WildBees.SPAWN_EGGS);
        items.addAll(items.indexOf(MilkingParlor.MILKING_MACHINE_ITEM) + 1, io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.TOOLS);
        items.addAll(items.indexOf(MilkingParlor.GOAT_MILK_BOTTLE) + 1, io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.GOODS);
        // The Tanning Rack, Tanning Vat and Hide Rug right after the Butchery Block, then the knife, bark and hides; the Harness,
        // Leather Apron and Tool Belt right after the Saddlebags. The tractor's Stone Picker right after the Rotary Tiller, the
        // other attachment for new ground, and the Field Stone and fieldstone blocks right after it.
        items.addAll(items.indexOf(Butchery.BUTCHERY_BLOCK_ITEM) + 1, io.github.reiko45.reikosfarming.leather.Tanning.GOODS);
        items.addAll(items.indexOf(Butchery.BUTCHERY_BLOCK_ITEM) + 1, io.github.reiko45.reikosfarming.leather.Tanning.BLOCK_ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.pack.PackAnimals.SADDLEBAGS_ITEM) + 1,
                io.github.reiko45.reikosfarming.leather.Leatherwork.GOODS);
        items.add(items.indexOf(RotaryTillers.ITEM) + 1, io.github.reiko45.reikosfarming.tractor.StonePickers.STONE_PICKER);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.tractor.StonePickers.STONE_PICKER) + 1,
                io.github.reiko45.reikosfarming.fieldstone.FieldStones.ITEMS);
        // Ginger, turmeric, wasabi, saffron and sugar beets at the end with the other crops; the root spices' goods right after
        // the spice garden's, and the beet syrup, sugar and pulp right after the molasses from the same press.
        items.addAll(io.github.reiko45.reikosfarming.rootcrop.RootSpices.CROPS);
        items.addAll(io.github.reiko45.reikosfarming.rootcrop.SugarBeets.CROPS);
        items.addAll(items.indexOf(SpiceGarden.GOODS.get(SpiceGarden.GOODS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.rootcrop.RootSpices.GOODS);
        items.addAll(items.indexOf(CanePressing.MOLASSES) + 1, io.github.reiko45.reikosfarming.rootcrop.SugarBeets.GOODS);
        // The Cotton Gin right before the Weaving Loom, which weaves its lint; Cotton Lint, Cotton Thread and Denim right after
        // Cotton Cloth; Jeans and the Work Jacket right after the Farm Overalls. The Seed Cleaner and its screenings right after the
        // Seed Maker.
        items.addAll(items.indexOf(Textiles.WEAVING_LOOM_ITEM), io.github.reiko45.reikosfarming.denim.Denim.BLOCK_ITEMS);
        items.addAll(items.indexOf(Textiles.COTTON_CLOTH) + 1, io.github.reiko45.reikosfarming.denim.Denim.GOODS);
        items.addAll(items.indexOf(Sewing.FARM_OVERALLS) + 1, io.github.reiko45.reikosfarming.denim.Denim.CLOTHES);
        items.addAll(items.indexOf(SEED_MAKER_ITEM) + 1, io.github.reiko45.reikosfarming.seedgrade.SeedGrading.ITEMS);
        // The tractor's Hedge Cutter right after the Tedder, the last of the attachments that cut what grows; Kindling right after
        // Firewood, and Mulch right after Vermicompost, the other thing spread on farmland.
        items.add(items.indexOf(io.github.reiko45.reikosfarming.tractor.HayMaking.TEDDER) + 1,
                io.github.reiko45.reikosfarming.tractor.HedgeCutters.HEDGE_CUTTER);
        items.add(items.indexOf(Woodlot.FIREWOOD) + 1, io.github.reiko45.reikosfarming.clippings.Clippings.KINDLING);
        items.add(items.indexOf(Soils.VERMICOMPOST) + 1, io.github.reiko45.reikosfarming.clippings.Clippings.MULCH);
        // The ostrich's, emu's and fallow deer's spawn eggs right after the water buffalo's; their eggs, plumes, meat and antlers
        // right after the goose's goods, the other big farm birds'. The Game Fence and its gate right after the Pasture Gate, the
        // other fencing for stock, and the Antler Mount and Antler Chandelier right after them.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.ratite.Ratites.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.deer.Deer.SPAWN_EGGS);
        var gooseGoods = io.github.reiko45.reikosfarming.goose.Geese.GOODS;
        items.addAll(items.indexOf(gooseGoods.get(gooseGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.ratite.Ratites.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_STEAK) + 1,
                io.github.reiko45.reikosfarming.deer.Deer.GOODS);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.OSTRICH_PLUME) + 1,
                io.github.reiko45.reikosfarming.ratite.Ratites.FEATHER_DUSTER);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.grazing.RotationalGrazing.PASTURE_GATE_ITEM) + 1,
                io.github.reiko45.reikosfarming.gamefence.GameFences.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.gamefence.GameFences.GAME_FENCE_GATE_ITEM) + 1,
                io.github.reiko45.reikosfarming.deer.Deer.BLOCK_ITEMS);
        // The yak's spawn egg right after the fallow deer's; its milk and butter right after the water buffalo's cheeses, its
        // fiber right after the Llama Cloth, and the Tea Churn and its Butter Tea right after the teas.
        var deerEggs = io.github.reiko45.reikosfarming.deer.Deer.SPAWN_EGGS;
        items.addAll(items.indexOf(deerEggs.get(deerEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.yak.Yaks.SPAWN_EGGS);
        var buffaloGoods = io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.GOODS;
        items.addAll(items.indexOf(buffaloGoods.get(buffaloGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.yak.Yaks.DAIRY);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.llama.LlamaFleece.LLAMA_CLOTH) + 1,
                io.github.reiko45.reikosfarming.yak.Yaks.YAK_FIBER);
        var teas = io.github.reiko45.reikosfarming.teahouse.TeaHouse.TEAS;
        items.addAll(items.indexOf(teas.get(teas.size() - 1)) + 1, io.github.reiko45.reikosfarming.yak.Yaks.TEA_THINGS);
        // The bison's spawn egg right after the yak's, and its meat, wool and robe right after the fallow deer's goods; the barn
        // owl's spawn egg right after the mouse's, and the Owl Box and its pellets right after the Cat Basket.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.yak.Yaks.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.bison.Bison.SPAWN_EGGS);
        var deerGoods = io.github.reiko45.reikosfarming.deer.Deer.GOODS;
        items.addAll(items.indexOf(deerGoods.get(deerGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.bison.Bison.GOODS);
        items.addAll(items.indexOf(Mice.SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.owl.BarnOwls.SPAWN_EGGS);
        items.addAll(items.indexOf(BarnCats.CAT_BASKET_ITEM) + 1, io.github.reiko45.reikosfarming.owl.BarnOwls.ITEMS);
        // The guinea fowl's spawn egg right after the quail's, and its eggs and meat right after the quail's goods; camel milk and
        // Shubat right after the yak's butter, and Camel Hair right after the Yak Fiber.
        items.addAll(items.indexOf(Quails.SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.guinea.GuineaFowl.SPAWN_EGGS);
        items.addAll(items.indexOf(Quails.GOODS.get(Quails.GOODS.size() - 1)) + 1, io.github.reiko45.reikosfarming.guinea.GuineaFowl.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.yak.Yaks.YAK_BUTTER) + 1, io.github.reiko45.reikosfarming.camel.Camels.DAIRY);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.yak.Yaks.YAK_FIBER) + 1, io.github.reiko45.reikosfarming.camel.Camels.CAMEL_HAIR);
        // The Grain Auger and Conveyor Belt right after the Silo, which they fill and empty.
        items.addAll(items.indexOf(Livestock.SILO_ITEM) + 1, io.github.reiko45.reikosfarming.conveying.Conveying.ITEMS);
        // The Grain Cart right after the Farm Trailer, the other cart the tractor tows.
        items.add(items.indexOf(FarmTrailers.ITEM) + 1, io.github.reiko45.reikosfarming.tractor.GrainCarts.ITEM);
        // The Bale Wrapper and Bale Stacker, Bale Wrap and the wrapped bales right after the Hay Baler that makes the bales.
        items.addAll(items.indexOf(HayBaling.BALER) + 1, io.github.reiko45.reikosfarming.tractor.BaleWrapping.ITEMS);
        // The Felting Table right after the Spinning Wheel, and felt and felt goods right after the knitwear.
        items.addAll(items.indexOf(Knitting.SPINNING_WHEEL_ITEM) + 1, io.github.reiko45.reikosfarming.felt.Felting.BLOCK_ITEMS);
        items.addAll(items.indexOf(Knitting.SOCKS) + 1, io.github.reiko45.reikosfarming.felt.Felting.GOODS);
        // Curds, molds and the soft cheeses right after the goat cheese.
        items.addAll(items.indexOf(Dairy.GOAT_CHEESE) + 1, io.github.reiko45.reikosfarming.softcheese.SoftCheeses.GOODS);
        // The Curing Rack right after the Cellar Shelf, and the hams and sausages right after the Butchery Block's meat.
        items.addAll(items.indexOf(RootCellars.SHELF_ITEM) + 1, io.github.reiko45.reikosfarming.curing.Curing.BLOCK_ITEMS);
        items.addAll(items.indexOf(Butchery.SMOKED_SAUSAGE) + 1, io.github.reiko45.reikosfarming.curing.Curing.GOODS);
        // The reindeer's spawn egg right after the camel's place among the animals (the bison's), its milk and cheese right after
        // camel milk, its antlers right after the fallow deer's, and the Reindeer Sled and Sleigh Bells right after the Farm Wagon.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.bison.Bison.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.reindeer.Reindeer.SPAWN_EGGS);
        var camelDairy = io.github.reiko45.reikosfarming.camel.Camels.DAIRY;
        items.addAll(items.indexOf(camelDairy.get(camelDairy.size() - 1)) + 1, io.github.reiko45.reikosfarming.reindeer.Reindeer.DAIRY);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.deer.Deer.SHED_ANTLER) + 1,
                io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_ANTLER);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.wagon.FarmWagons.ITEM) + 1,
                io.github.reiko45.reikosfarming.reindeer.Reindeer.SLEDDING);
        // The Horse Plough right after the Farm Wagon: the other thing a horse pulls about the farm before there's a tractor.
        items.add(items.indexOf(io.github.reiko45.reikosfarming.wagon.FarmWagons.ITEM) + 1,
                io.github.reiko45.reikosfarming.plough.HorsePloughs.ITEM);
        // Russet, red and purple potatoes, the chitted seed potatoes and the Chitting Tray at the end with the other crops; the
        // potato dishes right after the Fryer's goods. The peafowl's spawn egg right after the guinea fowl's, its feathers and fans
        // right after the ostrich's plume and the Feather Duster.
        items.addAll(io.github.reiko45.reikosfarming.potato.Potatoes.POTATOES);
        items.addAll(io.github.reiko45.reikosfarming.potato.Potatoes.CHITTED);
        items.add(io.github.reiko45.reikosfarming.potato.Potatoes.CHITTING_TRAY_ITEM);
        var fryerGoods = io.github.reiko45.reikosfarming.fryer.Frying.GOODS;
        items.addAll(items.indexOf(fryerGoods.get(fryerGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.potato.PotatoDishes.DISHES);
        var guineaEggs = io.github.reiko45.reikosfarming.guinea.GuineaFowl.SPAWN_EGGS;
        items.addAll(items.indexOf(guineaEggs.get(guineaEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.peafowl.Peafowl.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.FEATHER_DUSTER) + 1,
                io.github.reiko45.reikosfarming.peafowl.Peafowl.GOODS);
        // The pigeon's and then the pheasant's and partridge's spawn eggs right after the peafowl's; the Dovecote and the Release
        // Pen right after the Quail Cage; their eggs, meat, guano and feathers right after the peafowl's goods.
        var peafowlEggs = io.github.reiko45.reikosfarming.peafowl.Peafowl.SPAWN_EGGS;
        items.addAll(items.indexOf(peafowlEggs.get(peafowlEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.pigeon.Pigeons.SPAWN_EGGS);
        items.addAll(items.indexOf(Quails.BLOCK_ITEMS.get(Quails.BLOCK_ITEMS.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.pigeon.Pigeons.BLOCK_ITEMS);
        var peafowlGoods = io.github.reiko45.reikosfarming.peafowl.Peafowl.GOODS;
        items.addAll(items.indexOf(peafowlGoods.get(peafowlGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.pigeon.Pigeons.GOODS);
        var pigeonEggs = io.github.reiko45.reikosfarming.pigeon.Pigeons.SPAWN_EGGS;
        items.addAll(items.indexOf(pigeonEggs.get(pigeonEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.gamebird.GameBirds.SPAWN_EGGS);
        var pigeonBlocks = io.github.reiko45.reikosfarming.pigeon.Pigeons.BLOCK_ITEMS;
        items.addAll(items.indexOf(pigeonBlocks.get(pigeonBlocks.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.gamebird.GameBirds.BLOCK_ITEMS);
        var pigeonGoods = io.github.reiko45.reikosfarming.pigeon.Pigeons.GOODS;
        items.addAll(items.indexOf(pigeonGoods.get(pigeonGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.gamebird.GameBirds.GOODS);
        // The Horse Harrow and Horse Seeder right after the plough: what follows it over the field.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.plough.HorsePloughs.ITEM) + 1,
                List.of(io.github.reiko45.reikosfarming.plough.HorseHarrows.ITEM, io.github.reiko45.reikosfarming.plough.HorseSeeders.ITEM));
        // The mini cow, goat and pig's spawn eggs and then the alpaca's right after the reindeer's; the Wicker Carrier that carries a
        // mini about right after the Live Quail; Alpaca Fiber right after the Camel Hair.
        var reindeerEggs = io.github.reiko45.reikosfarming.reindeer.Reindeer.SPAWN_EGGS;
        items.addAll(items.indexOf(reindeerEggs.get(reindeerEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.mini.MiniAnimals.SPAWN_EGGS);
        var miniEggs = io.github.reiko45.reikosfarming.mini.MiniAnimals.SPAWN_EGGS;
        items.addAll(items.indexOf(miniEggs.get(miniEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.alpaca.Alpacas.SPAWN_EGGS);
        items.add(items.indexOf(Quails.LIVE_QUAIL) + 1, io.github.reiko45.reikosfarming.mini.MiniAnimals.WICKER_CARRIER);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_HAIR) + 1,
                io.github.reiko45.reikosfarming.alpaca.Alpacas.ALPACA_FIBER);
        // The Swill Trough and the Pigsty right after the Feeding Trough and the Silo; Mohair right after Camel Hair, with the
        // other fibers.
        items.addAll(items.indexOf(Livestock.SILO_ITEM) + 1, io.github.reiko45.reikosfarming.pigfarm.PigFarming.ITEMS);
        items.add(items.indexOf(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_HAIR) + 1,
                io.github.reiko45.reikosfarming.breed.Mohair.MOHAIR);
        // The Herd Book, Ear Tags and Name Collars right after the Farm Ledger: the herd's own book, and what goes in it.
        items.addAll(items.indexOf(FarmLedger.ITEM) + 1, io.github.reiko45.reikosfarming.herd.HerdBooks.ITEMS);
        // The Stethoscope and the vet's supplies right after the Animal Tonic, and the Vet Bench right after the Horse Stall, with
        // the other blocks for farm animals.
        items.addAll(items.indexOf(AnimalCare.ANIMAL_TONIC) + 1, io.github.reiko45.reikosfarming.vet.Vet.ITEMS);
        items.addAll(items.indexOf(Stables.HORSE_STALL_ITEM) + 1, io.github.reiko45.reikosfarming.vet.Vet.BLOCK_ITEMS);
        // The Feed Bunk and Finishing Ration right after the Swill Trough and the Pigsty: the beef cattle's own trough, and its feed.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.pigfarm.PigFarming.PIGSTY_ITEM) + 1,
                io.github.reiko45.reikosfarming.beef.Feedlots.ITEMS);
        // The ox's and musk ox's spawn eggs right after the alpaca's, the Ox Halter right after the Harness, and Qiviut and the
        // Qiviut Comb right after the Alpaca Fiber, with the other fibers.
        var alpacaEggs = io.github.reiko45.reikosfarming.alpaca.Alpacas.SPAWN_EGGS;
        items.addAll(items.indexOf(alpacaEggs.get(alpacaEggs.size() - 1)) + 1,
                List.of(io.github.reiko45.reikosfarming.ox.Oxen.SPAWN_EGG, io.github.reiko45.reikosfarming.muskox.MuskOxen.SPAWN_EGG));
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.leather.Leatherwork.HARNESS) + 1,
                io.github.reiko45.reikosfarming.ox.Oxen.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.alpaca.Alpacas.ALPACA_FIBER) + 1,
                io.github.reiko45.reikosfarming.muskox.MuskOxen.GOODS);
        // The elk's and moose's spawn eggs right after the fallow deer's, their antlers right after the Reindeer Antler, and their
        // Antler Mounts right after the fallow deer's; the ferret's spawn egg right after the barn owl's, and the Ferret Box right
        // after the Wicker Carrier, the other box to carry a small animal in.
        var fallowEggs = io.github.reiko45.reikosfarming.deer.Deer.SPAWN_EGGS;
        items.addAll(items.indexOf(fallowEggs.get(fallowEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.elk.ElkMoose.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.reindeer.Reindeer.REINDEER_ANTLER) + 1,
                io.github.reiko45.reikosfarming.elk.ElkMoose.ANTLERS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.deer.Deer.ANTLER_MOUNT_ITEM) + 1,
                io.github.reiko45.reikosfarming.elk.ElkMoose.BLOCK_ITEMS);
        var owlEggs = io.github.reiko45.reikosfarming.owl.BarnOwls.SPAWN_EGGS;
        items.addAll(items.indexOf(owlEggs.get(owlEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.ferret.Ferrets.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.mini.MiniAnimals.WICKER_CARRIER) + 1,
                io.github.reiko45.reikosfarming.ferret.Ferrets.ITEMS);
        // Sheep milk right after the reindeer's, and the sheep's milk cheeses and their dishes right after the soft cheeses.
        var reindeerDairy = io.github.reiko45.reikosfarming.reindeer.Reindeer.DAIRY;
        items.addAll(items.indexOf(reindeerDairy.get(reindeerDairy.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.dairysheep.DairySheep.MILK);
        var softCheeses = io.github.reiko45.reikosfarming.softcheese.SoftCheeses.GOODS;
        items.addAll(items.indexOf(softCheeses.get(softCheeses.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.dairysheep.DairySheep.CHEESES);
        // The guinea pig's and capybara's spawn eggs right after the ferret's, the Guinea Pig Hutch right after the Rabbit Hutch,
        // and Guinea Pig Manure right after Manure.
        var ferretEggs = io.github.reiko45.reikosfarming.ferret.Ferrets.SPAWN_EGGS;
        items.addAll(items.indexOf(ferretEggs.get(ferretEggs.size() - 1)) + 1,
                List.of(io.github.reiko45.reikosfarming.guineapig.GuineaPigs.SPAWN_EGG, io.github.reiko45.reikosfarming.capybara.Capybaras.SPAWN_EGG));
        items.addAll(items.indexOf(RabbitHutches.RABBIT_HUTCH_ITEM) + 1, io.github.reiko45.reikosfarming.guineapig.GuineaPigs.BLOCK_ITEMS);
        items.add(items.indexOf(Composting.MANURE) + 1, io.github.reiko45.reikosfarming.guineapig.GuineaPigs.MANURE);
        // The pony's spawn egg right after the musk ox's, and the Pony Cart right after the Reindeer Sled and its bells, the other
        // small thing an animal pulls.
        items.add(items.indexOf(io.github.reiko45.reikosfarming.muskox.MuskOxen.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.pony.Ponies.SPAWN_EGG);
        var sledding = io.github.reiko45.reikosfarming.reindeer.Reindeer.SLEDDING;
        items.addAll(items.indexOf(sledding.get(sledding.size() - 1)) + 1, io.github.reiko45.reikosfarming.pony.Ponies.ITEMS);
        // The mule deer's and pronghorn's spawn eggs right after the moose's, their antler and horn right after the Moose Antler,
        // and their mounts and the Salt Lick right after the Moose Antler Mount.
        var bigDeerEggs = io.github.reiko45.reikosfarming.elk.ElkMoose.SPAWN_EGGS;
        items.addAll(items.indexOf(bigDeerEggs.get(bigDeerEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.ranch.RangeGame.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE_ANTLER) + 1,
                io.github.reiko45.reikosfarming.ranch.RangeGame.ANTLERS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.elk.ElkMoose.MOOSE_ANTLER_MOUNT_ITEM) + 1,
                io.github.reiko45.reikosfarming.ranch.RangeGame.BLOCK_ITEMS);
        // The Crayfish Hide and the Pond Lamp right after the Fish Trap, the other blocks set in or by a pond; the Bucket of Crayfish
        // right after the buckets of trout, and its spawn egg after the trout's; the Crayfish Étouffée right after the Crayfish
        // Boil, and frog legs right after the shellfish.
        items.addAll(items.indexOf(FishTraps.FISH_TRAP_ITEM) + 1, io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.BLOCK_ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.CRAYFISH_HIDE_ITEM) + 1,
                io.github.reiko45.reikosfarming.frog.FrogPonds.BLOCK_ITEMS);
        items.addAll(items.indexOf(FishFarming.TROUT_BUCKET) + 1, io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.STOCK);
        items.addAll(items.indexOf(FishFarming.TROUT_SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.SPAWN_EGGS);
        items.addAll(items.indexOf(FishTraps.CRAYFISH_BOIL) + 1, io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.GOODS);
        var shellfishGoods = io.github.reiko45.reikosfarming.shellfish.Shellfish.GOODS;
        items.addAll(items.indexOf(shellfishGoods.get(shellfishGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.frog.FrogPonds.GOODS);
        // The swan's spawn egg right after the goose's, and Pond Algae right after the Fish Feeder, whose ponds it grows on.
        items.addAll(items.indexOf(Geese.SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.swan.Swans.SPAWN_EGGS);
        items.add(items.indexOf(FishPonds.FISH_FEEDER_ITEM) + 1, io.github.reiko45.reikosfarming.swan.Swans.POND_ALGAE_ITEM);
        // The rhea's spawn egg right after the emu's, and its egg, feather and meat right after the emu steak. The alligator's spawn
        // egg right after the capybara's, the other warm-swamp animal; the Nest Mound right after the Pond Lamp, alligator eggs and
        // meat right after the frog legs, and the alligator hide and leather right after the tanned pelt, its boots last.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.ratite.Rheas.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ratite.Ratites.EMU_STEAK) + 1,
                io.github.reiko45.reikosfarming.ratite.Rheas.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.capybara.Capybaras.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.alligator.Alligators.SPAWN_EGGS);
        var pondLamps = io.github.reiko45.reikosfarming.frog.FrogPonds.BLOCK_ITEMS;
        items.addAll(items.indexOf(pondLamps.get(pondLamps.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.alligator.Alligators.BLOCK_ITEMS);
        var frogLegs = io.github.reiko45.reikosfarming.frog.FrogPonds.GOODS;
        items.addAll(items.indexOf(frogLegs.get(frogLegs.size() - 1)) + 1, io.github.reiko45.reikosfarming.alligator.Alligators.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.leather.Tanning.TANNED_PELT) + 1,
                io.github.reiko45.reikosfarming.alligator.Alligators.LEATHER_GOODS);
        // The Border Collie's and Corgi's spawn eggs right after the Farm Dog's.
        items.addAll(items.indexOf(FarmDogs.SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.dog.HerdingDogs.SPAWN_EGGS);
        // The working dogs' right after those, and what they work with right after the Farm Bell.
        var herdingDogEggs = io.github.reiko45.reikosfarming.dog.HerdingDogs.SPAWN_EGGS;
        items.addAll(items.indexOf(herdingDogEggs.get(herdingDogEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.dog.WorkingDogs.SPAWN_EGGS);
        items.addAll(items.indexOf(FarmBells.FARM_BELL_ITEM) + 1, io.github.reiko45.reikosfarming.dog.WorkingDogs.GOODS);
        // Then the pet breeds' of dog and of cat; the Ball and the Dog Sled after what the working dogs work with; the cats' after the Cat Basket.
        var workingDogEggs = io.github.reiko45.reikosfarming.dog.WorkingDogs.SPAWN_EGGS;
        var petEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.petdog.PetDogs.SPAWN_EGGS);
        petEggs.addAll(io.github.reiko45.reikosfarming.petcat.PetCats.SPAWN_EGGS);
        items.addAll(items.indexOf(workingDogEggs.get(workingDogEggs.size() - 1)) + 1, petEggs);
        var workingDogGoods = io.github.reiko45.reikosfarming.dog.WorkingDogs.GOODS;
        items.addAll(items.indexOf(workingDogGoods.get(workingDogGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.petdog.PetDogs.GOODS);
        items.addAll(items.indexOf(BarnCats.CAT_BASKET_ITEM) + 1, io.github.reiko45.reikosfarming.petcat.PetCats.GOODS);
        // The brown bat's and barn swallow's spawn eggs right after the barn owl's, and the Bat House, its guano and the Swallow
        // Nest right after the Owl Box and its pellets: the farm's other wild helpers that you put up a home for.
        var barnOwlEggs = io.github.reiko45.reikosfarming.owl.BarnOwls.SPAWN_EGGS;
        items.addAll(items.indexOf(barnOwlEggs.get(barnOwlEggs.size() - 1)) + 1, List.of(
                io.github.reiko45.reikosfarming.bat.BatHouses.SPAWN_EGG, io.github.reiko45.reikosfarming.swallow.BarnSwallows.SPAWN_EGG));
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_PELLET) + 1, io.github.reiko45.reikosfarming.bat.BatHouses.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.bat.BatHouses.BAT_GUANO) + 1,
                io.github.reiko45.reikosfarming.swallow.BarnSwallows.ITEMS);
        // The hedgehog's spawn egg right after the barn owl's, the other night hunter, and the Hedgehog House right after the Owl Box.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.owl.BarnOwls.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_BOX_ITEM) + 1,
                io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.BLOCK_ITEMS);
        // The badger's, mole's and wild boar's spawn eggs right after the hedgehog's, the Badger Sett and the mole's things right
        // after the Hedgehog House, and the wild boar's meat, bristles and tusks right after the bison's goods.
        var hedgehogEggs = io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWN_EGGS;
        items.addAll(items.indexOf(hedgehogEggs.get(hedgehogEggs.size() - 1)) + 1, List.of(
                io.github.reiko45.reikosfarming.badger.Badgers.SPAWN_EGG, io.github.reiko45.reikosfarming.mole.Moles.SPAWN_EGG,
                io.github.reiko45.reikosfarming.boar.WildBoars.SPAWN_EGG));
        var hedgehogHouse = io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.BLOCK_ITEMS;
        items.addAll(items.indexOf(hedgehogHouse.get(hedgehogHouse.size() - 1)) + 1, io.github.reiko45.reikosfarming.badger.Badgers.BLOCK_ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.badger.Badgers.SETT_ITEM) + 1, io.github.reiko45.reikosfarming.mole.Moles.ITEMS);
        var bisonGoods = io.github.reiko45.reikosfarming.bison.Bison.GOODS;
        items.addAll(items.indexOf(bisonGoods.get(bisonGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.boar.WildBoars.GOODS);
        // The raccoon's, skunk's and opossum's spawn eggs right after the hedgehog's, the other wild animals about at night, and
        // the Live Trap and Skunk Wash right after the Hedgehog House.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.critter.NightCritters.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.HOUSE_ITEM) + 1,
                io.github.reiko45.reikosfarming.critter.NightCritters.ITEMS);
        // The bears' spawn eggs right after the wild boar's, the other big animal of the woods, and the coyote's and bobcat's after
        // them; the bears' meat, Bear Spray, Bear Bell and den right after the wild boar's goods.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.boar.WildBoars.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.predator.Predators.SPAWN_EGGS);
        // The big cats' after those, then the savanna's herds', and the rest of the plains' animals'.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.plains.Plains.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.savanna.Savanna.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.predator.Predators.BOBCAT_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.bigcat.BigCats.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.boar.WildBoars.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.bear.Bears.SPAWN_EGGS);
        var boarGoods = io.github.reiko45.reikosfarming.boar.WildBoars.GOODS;
        items.addAll(items.indexOf(boarGoods.get(boarGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.bear.Bears.GOODS);
        // The mountain animals' spawn eggs right after the bobcat's, and the desert animals' after them; the Marmot and Meerkat
        // Burrows, the Shepherd's Horn, the Snake Rattle and the rest right after the bears' things.
        var predatorEggs = io.github.reiko45.reikosfarming.predator.Predators.SPAWN_EGGS;
        var highAndDryEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.crag.CragAnimals.SPAWN_EGGS);
        highAndDryEggs.addAll(io.github.reiko45.reikosfarming.desert.DesertAnimals.SPAWN_EGGS);
        items.addAll(items.indexOf(predatorEggs.get(predatorEggs.size() - 1)) + 1, highAndDryEggs);
        var highAndDryGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.crag.CragAnimals.ITEMS);
        highAndDryGoods.addAll(io.github.reiko45.reikosfarming.desert.DesertAnimals.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.bear.Bears.DEN_ITEM) + 1, highAndDryGoods);
        // Big Cat Dung and the Scent Post right after the bears'.
        var bearGoods = io.github.reiko45.reikosfarming.bear.Bears.GOODS;
        items.addAll(items.indexOf(bearGoods.get(bearGoods.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.bigcat.BigCats.GOODS);
        // The Warthog Burrow, the Termite Mound and its soil after those.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.bigcat.BigCats.SCENT_POST_ITEM) + 1,
                io.github.reiko45.reikosfarming.plains.Plains.GOODS);
        // The high mountains' and the steppe's animals right after the plains'.
        var plainsEggs = io.github.reiko45.reikosfarming.plains.Plains.SPAWN_EGGS;
        var highlandSteppeEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.highland.Highlands.SPAWN_EGGS);
        highlandSteppeEggs.addAll(io.github.reiko45.reikosfarming.steppe.Steppes.SPAWN_EGGS);
        items.addAll(items.indexOf(plainsEggs.get(plainsEggs.size() - 1)) + 1, highlandSteppeEggs);
        var plainsGoods = io.github.reiko45.reikosfarming.plains.Plains.GOODS;
        var highlandSteppeGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.highland.Highlands.GOODS);
        highlandSteppeGoods.addAll(io.github.reiko45.reikosfarming.steppe.Steppes.GOODS);
        items.addAll(items.indexOf(plainsGoods.get(plainsGoods.size() - 1)) + 1, highlandSteppeGoods);
        // The wild dogs right after the predators, and their Wolf Apples after the Termite Mound and its soil.
        items.addAll(items.indexOf(predatorEggs.get(predatorEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.wilddog.WildDogs.SPAWN_EGGS);
        items.addAll(items.indexOf(plainsGoods.get(plainsGoods.size() - 1)) + 1, io.github.reiko45.reikosfarming.wilddog.WildDogs.GOODS);
        // The squirrel's, beaver's and otter's spawn eggs right after the hedgehog's, and the Squirrel Feeder (with acorns), Beaver
        // Lodge, Beaver Dam, Gnawed Stump and Otter Holt right after the Hedgehog House: wild neighbours you put up a home for.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.SPAWN_EGG) + 1, List.of(
                io.github.reiko45.reikosfarming.squirrel.Squirrels.SPAWN_EGG, io.github.reiko45.reikosfarming.beaver.Beavers.SPAWN_EGG,
                io.github.reiko45.reikosfarming.otter.Otters.SPAWN_EGG));
        var wildHomes = new ArrayList<DeferredItem<? extends Item>>();
        wildHomes.addAll(io.github.reiko45.reikosfarming.squirrel.Squirrels.ITEMS);
        wildHomes.addAll(io.github.reiko45.reikosfarming.beaver.Beavers.BLOCK_ITEMS);
        wildHomes.addAll(io.github.reiko45.reikosfarming.otter.Otters.BLOCK_ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.HOUSE_ITEM) + 1, wildHomes);
        // The porcupine's, chipmunk's, prairie dog's, lizard's and garden snake's spawn eggs right after the squirrel's, and their
        // quills, burrows, Rock Pile and Shed Snakeskin right after the Squirrel Feeder.
        var smallWildEggs = new ArrayList<DeferredItem<? extends Item>>();
        smallWildEggs.addAll(io.github.reiko45.reikosfarming.porcupine.Porcupines.SPAWN_EGGS);
        smallWildEggs.addAll(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.SPAWN_EGGS);
        smallWildEggs.addAll(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.SPAWN_EGGS);
        smallWildEggs.addAll(io.github.reiko45.reikosfarming.reptile.Reptiles.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.squirrel.Squirrels.SPAWN_EGG) + 1, smallWildEggs);
        var smallWildHomes = new ArrayList<DeferredItem<? extends Item>>();
        smallWildHomes.addAll(io.github.reiko45.reikosfarming.porcupine.Porcupines.ITEMS);
        smallWildHomes.addAll(io.github.reiko45.reikosfarming.chipmunk.Chipmunks.ITEMS);
        smallWildHomes.addAll(io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.ITEMS);
        smallWildHomes.addAll(io.github.reiko45.reikosfarming.reptile.Reptiles.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.squirrel.Squirrels.FEEDER_ITEM) + 1, smallWildHomes);
        // The heron's, kingfisher's, seal's and penguin's spawn eggs right after the otter's, and the Heron Decoy, Kingfisher Perch,
        // Seal Raft and Penguin Nest Box right after the Otter Holt: more wild neighbours that live off fish.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.otter.Otters.SPAWN_EGG) + 1, List.of(
                io.github.reiko45.reikosfarming.heron.Herons.SPAWN_EGG, io.github.reiko45.reikosfarming.kingfisher.Kingfishers.SPAWN_EGG,
                io.github.reiko45.reikosfarming.seal.Seals.SPAWN_EGG, io.github.reiko45.reikosfarming.penguin.Penguins.SPAWN_EGG));
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.otter.Otters.HOLT_ITEM) + 1, List.of(
                io.github.reiko45.reikosfarming.heron.Herons.DECOY_ITEM, io.github.reiko45.reikosfarming.kingfisher.Kingfishers.PERCH_ITEM,
                io.github.reiko45.reikosfarming.seal.Seals.RAFT_ITEM, io.github.reiko45.reikosfarming.penguin.Penguins.NEST_BOX_ITEM,
                io.github.reiko45.reikosfarming.penguin.Penguins.GUANO));
        // The rest of the coast right after them: whales, sharks, manta rays and seahorses, then the shorebirds.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.shorebird.Shorebirds.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.sealife.SeaLife.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO) + 1,
                io.github.reiko45.reikosfarming.shorebird.Shorebirds.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO) + 1,
                io.github.reiko45.reikosfarming.sealife.SeaLife.GOODS);
        // The animals of the far north, and of the reef and the tide pools, come before the whales and the shorebirds.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.reef.ReefLife.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.arctic.ArcticLife.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO) + 1,
                io.github.reiko45.reikosfarming.reef.ReefLife.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO) + 1,
                io.github.reiko45.reikosfarming.arctic.ArcticLife.GOODS);
        // Catfish, tilapia and koi with the carp and trout: their buckets right after the buckets of trout, their spawn eggs right
        // after the trout's, and the catfish and tilapia to eat right after Smoked Trout.
        items.addAll(items.indexOf(FishFarming.TROUT_BUCKET) + 1, io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.STOCK);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA_BUCKET) + 1,
                io.github.reiko45.reikosfarming.koi.KoiPonds.STOCK);
        items.addAll(items.indexOf(FishFarming.TROUT_SPAWN_EGG) + 1, io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.TILAPIA_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.koi.KoiPonds.SPAWN_EGGS);
        items.addAll(items.indexOf(FishFarming.SMOKED_TROUT) + 1, io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.GOODS);
        // The robin's, cardinal's and blue jay's spawn eggs right after the barn swallow's, and the Bird Feeder and Bird Seed right
        // after the Swallow Nest: the garden birds you put food out for.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.swallow.BarnSwallows.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.songbird.Songbirds.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.swallow.BarnSwallows.SWALLOW_NEST_ITEM) + 1,
                io.github.reiko45.reikosfarming.songbird.Songbirds.ITEMS);
        // The pond turtle's spawn egg right after the alligator's, the other basking reptile; its bucket right after the Bucket of
        // Crayfish, and the Basking Log right after the Crayfish Hide, the other block a pond's animals use.
        var alligatorEggs = io.github.reiko45.reikosfarming.alligator.Alligators.SPAWN_EGGS;
        items.addAll(items.indexOf(alligatorEggs.get(alligatorEggs.size() - 1)) + 1,
                io.github.reiko45.reikosfarming.pondturtle.PondTurtles.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.CRAYFISH_BUCKET) + 1,
                io.github.reiko45.reikosfarming.pondturtle.PondTurtles.STOCK);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.CRAYFISH_HIDE_ITEM) + 1,
                io.github.reiko45.reikosfarming.pondturtle.PondTurtles.BLOCK_ITEMS);
        // The hummingbird's and woodpecker's spawn eggs right after the songbirds', and their feeders right after the Bird Feeder and
        // Bird Seed: more birds you put food out for. The hawk's and eagle's spawn eggs right after the barn owl's, and the Nesting
        // Platform and its feathers right after the Owl Box's pellets: the farm's other mousers.
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.songbird.Songbirds.BLUE_JAY_SPAWN_EGG) + 1, List.of(
                io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.SPAWN_EGG, io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SPAWN_EGG));
        var feeders = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.ITEMS);
        feeders.addAll(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.ITEMS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.songbird.Songbirds.BIRD_SEED) + 1, feeders);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.owl.BarnOwls.SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.raptor.Raptors.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.owl.BarnOwls.OWL_PELLET) + 1,
                io.github.reiko45.reikosfarming.raptor.Raptors.ITEMS);
        // The jungle's animals (monkey, toucan, macaw, sloth) right after the woodpecker's spawn egg, and the weasel, wolverine and red
        // panda after them; the Fruit Table and macaw feathers right after the Suet Feeder: one more thing to put food out on.
        var jungleEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_EGGS);
        jungleEggs.addAll(io.github.reiko45.reikosfarming.smallhunter.SmallHunters.SPAWN_EGGS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.SPAWN_EGG) + 1, jungleEggs);
        var suetFeeder = io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.ITEMS;
        items.addAll(items.indexOf(suetFeeder.get(suetFeeder.size() - 1)) + 1, io.github.reiko45.reikosfarming.jungle.Jungles.GOODS);
        // The apes', lemur's and rainforest floor's spawn eggs right after the sloth's and the rest of the jungle's; the Termite Mound,
        // termites, Bromeliad and Ape Nest right after the macaw feathers.
        var jungleAnimals = io.github.reiko45.reikosfarming.jungle.Jungles.SPAWN_EGGS;
        var rainforestEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.ape.Apes.SPAWN_EGGS);
        rainforestEggs.addAll(io.github.reiko45.reikosfarming.rainforest.Rainforest.SPAWN_EGGS);
        items.addAll(items.indexOf(jungleAnimals.get(jungleAnimals.size() - 1)) + 1, rainforestEggs);
        var jungleGoods = io.github.reiko45.reikosfarming.jungle.Jungles.GOODS;
        var rainforestGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.rainforest.Rainforest.GOODS);
        rainforestGoods.add(io.github.reiko45.reikosfarming.ape.Apes.NEST_ITEM);
        items.addAll(items.indexOf(jungleGoods.get(jungleGoods.size() - 1)) + 1, rainforestGoods);
        // The kangaroo's, koala's, wombat's and platypus's spawn eggs right after the prairie dog's and the rest of the small wild
        // animals', and the kangaroo's meat, the wombat's and platypus's burrows and the eucalyptus right after the Rock Pile.
        var australianEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.SPAWN_EGGS);
        australianEggs.addAll(io.github.reiko45.reikosfarming.koala.Koalas.SPAWN_EGGS);
        australianEggs.addAll(io.github.reiko45.reikosfarming.wombat.Wombats.SPAWN_EGGS);
        australianEggs.addAll(io.github.reiko45.reikosfarming.platypus.Platypuses.SPAWN_EGGS);
        // Then the devil's, echidna's, cassowary's, kiwi's and dingo's, and the big reptiles'.
        australianEggs.addAll(io.github.reiko45.reikosfarming.downunder.DownUnder.SPAWN_EGGS);
        australianEggs.addAll(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.SPAWN_EGGS);
        var reptileEggs = io.github.reiko45.reikosfarming.reptile.Reptiles.SPAWN_EGGS;
        items.addAll(items.indexOf(reptileEggs.get(reptileEggs.size() - 1)) + 1, australianEggs);
        var australianGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.kangaroo.Kangaroos.ITEMS);
        australianGoods.addAll(io.github.reiko45.reikosfarming.wombat.Wombats.ITEMS);
        australianGoods.addAll(io.github.reiko45.reikosfarming.platypus.Platypuses.ITEMS);
        australianGoods.addAll(io.github.reiko45.reikosfarming.downunder.DownUnder.ITEMS);
        australianGoods.addAll(io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.ITEMS);
        australianGoods.addAll(io.github.reiko45.reikosfarming.bigreptile.BigReptiles.ITEMS);
        var reptileGoods = io.github.reiko45.reikosfarming.reptile.Reptiles.ITEMS;
        items.addAll(items.indexOf(reptileGoods.get(reptileGoods.size() - 1)) + 1, australianGoods);
        // The ladybugs, dragonflies, praying mantises and crickets a Bug Net catches right after the butterflies, fireflies and
        // Firefly Jar, with the Bug Hotel and Cricket Cage, and their spawn eggs right after the firefly's.
        var insectItems = io.github.reiko45.reikosfarming.insect.GardenInsects.tabItems();
        items.addAll(items.indexOf(insectItems.get(insectItems.size() - 1)) + 1, io.github.reiko45.reikosfarming.gardenbug.GardenBugs.tabItems());
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.insect.GardenInsects.FIREFLY_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.gardenbug.GardenBugs.SPAWN_EGGS);
        // The cranes, storks, shoebill, cormorants and loons right after the shorebirds, then the salamanders, olms, blind cave fish and
        // glowworms out of the caves.
        var shorebirdEggs = io.github.reiko45.reikosfarming.shorebird.Shorebirds.SPAWN_EGGS;
        var wetlandCaveEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.wetland.WetlandBirds.SPAWN_EGGS);
        wetlandCaveEggs.addAll(io.github.reiko45.reikosfarming.cave.CaveAnimals.SPAWN_EGGS);
        items.addAll(items.indexOf(shorebirdEggs.get(shorebirdEggs.size() - 1)) + 1, wetlandCaveEggs);
        var shorebirdGoods = io.github.reiko45.reikosfarming.shorebird.Shorebirds.GOODS;
        var wetlandCaveGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.wetland.WetlandBirds.GOODS);
        wetlandCaveGoods.addAll(io.github.reiko45.reikosfarming.cave.CaveAnimals.GOODS);
        items.addAll(items.indexOf(shorebirdGoods.get(shorebirdGoods.size() - 1)) + 1, wetlandCaveGoods);
        // The night's animals and the forest's grazers right after the rainforest floor's, and what they leave right after the Ape Nest.
        var forestEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.forest.ForestGrazers.SPAWN_EGGS);
        forestEggs.addAll(io.github.reiko45.reikosfarming.nocturnal.Nocturnals.SPAWN_EGGS);
        items.addAll(items.indexOf(rainforestEggs.get(rainforestEggs.size() - 1)) + 1, forestEggs);
        var forestGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.forest.ForestGrazers.GOODS);
        forestGoods.addAll(io.github.reiko45.reikosfarming.nocturnal.Nocturnals.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.ape.Apes.NEST_ITEM) + 1, forestGoods);
        // The showy birds and the cleanup crew right after the wetland birds and the cave animals.
        var showyEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.showybird.ShowyBirds.SPAWN_EGGS);
        showyEggs.addAll(io.github.reiko45.reikosfarming.cleanup.CleanupCrew.SPAWN_EGGS);
        items.addAll(items.indexOf(wetlandCaveEggs.get(wetlandCaveEggs.size() - 1)) + 1, showyEggs);
        var showyGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.showybird.ShowyBirds.GOODS);
        showyGoods.addAll(io.github.reiko45.reikosfarming.cleanup.CleanupCrew.GOODS);
        items.addAll(items.indexOf(wetlandCaveGoods.get(wetlandCaveGoods.size() - 1)) + 1, showyGoods);
        // The tarantulas, scorpions, leafcutter ants and stick insects right after the crickets and the rest of the garden bugs.
        var bugHomes = io.github.reiko45.reikosfarming.gardenbug.GardenBugs.tabItems();
        items.addAll(items.indexOf(bugHomes.get(bugHomes.size() - 1)) + 1, io.github.reiko45.reikosfarming.crawly.Crawlies.GOODS);
        items.addAll(items.indexOf(io.github.reiko45.reikosfarming.gardenbug.GardenBugs.CRICKET_SPAWN_EGG) + 1,
                io.github.reiko45.reikosfarming.crawly.Crawlies.SPAWN_EGGS);
        // Then the manatees, river dolphins, piranhas, electric eels and sturgeon of the rivers, and what's down in the deep: anglerfish,
        // giant squid, morays and lobsters, with their pots.
        var riverDeepEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.river.RiverLife.SPAWN_EGGS);
        riverDeepEggs.addAll(io.github.reiko45.reikosfarming.deepsea.DeepSea.SPAWN_EGGS);
        items.addAll(items.indexOf(wetlandCaveEggs.get(wetlandCaveEggs.size() - 1)) + 1, riverDeepEggs);
        var riverDeepGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.river.RiverLife.GOODS);
        riverDeepGoods.add(io.github.reiko45.reikosfarming.deepsea.DeepSea.LOBSTER_ITEM);
        riverDeepGoods.addAll(io.github.reiko45.reikosfarming.deepsea.DeepSea.GOODS);
        items.addAll(items.indexOf(wetlandCaveGoods.get(wetlandCaveGoods.size() - 1)) + 1, riverDeepGoods);
        // Then what lives in the kelp and out past it (sea otters, sea lions, cuttlefish, sea urchins, sunfish), and on the coral reef.
        var kelpReefEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.kelpcoast.KelpCoast.SPAWN_EGGS);
        kelpReefEggs.addAll(io.github.reiko45.reikosfarming.coralreef.CoralReef.SPAWN_EGGS);
        items.addAll(items.indexOf(riverDeepEggs.get(riverDeepEggs.size() - 1)) + 1, kelpReefEggs);
        var kelpReefGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.kelpcoast.KelpCoast.GOODS);
        kelpReefGoods.addAll(io.github.reiko45.reikosfarming.coralreef.CoralReef.GOODS);
        items.addAll(items.indexOf(riverDeepGoods.get(riverDeepGoods.size() - 1)) + 1, kelpReefGoods);
        // Then the roe deer, dormice, pine martens, cuckoos and nightingales of the woods, with their boxes, and the hamsters, budgies and
        // canaries, with their cages and the aviary.
        var woodAndPetEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.woodland.Woodlands.SPAWN_EGGS);
        woodAndPetEggs.addAll(io.github.reiko45.reikosfarming.smallpet.SmallPets.SPAWN_EGGS);
        items.addAll(items.indexOf(kelpReefEggs.get(kelpReefEggs.size() - 1)) + 1, woodAndPetEggs);
        var woodAndPetGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.woodland.Woodlands.GOODS);
        woodAndPetGoods.addAll(io.github.reiko45.reikosfarming.smallpet.SmallPets.GOODS);
        items.addAll(items.indexOf(kelpReefGoods.get(kelpReefGoods.size() - 1)) + 1, woodAndPetGoods);
        // The fennec foxes, jerboas, oryx and sidewinders of the dunes, and the small wild cats, right after the desert's other animals.
        var desertEggs = io.github.reiko45.reikosfarming.desert.DesertAnimals.SPAWN_EGGS;
        var duneCatEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.dune.Dunes.SPAWN_EGGS);
        duneCatEggs.addAll(io.github.reiko45.reikosfarming.wildcat.WildCats.SPAWN_EGGS);
        items.addAll(items.indexOf(desertEggs.get(desertEggs.size() - 1)) + 1, duneCatEggs);
        var desertGoods = io.github.reiko45.reikosfarming.desert.DesertAnimals.ITEMS;
        var duneCatGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.dune.Dunes.GOODS);
        duneCatGoods.addAll(io.github.reiko45.reikosfarming.wildcat.WildCats.GOODS);
        items.addAll(items.indexOf(desertGoods.get(desertGoods.size() - 1)) + 1, duneCatGoods);
        // Then the Asian forests' animals with what a hot spring is made of, and those of the South American wilds.
        var forestWildsEggs = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.asianforest.AsianForests.SPAWN_EGGS);
        forestWildsEggs.addAll(io.github.reiko45.reikosfarming.southwilds.SouthWilds.SPAWN_EGGS);
        items.addAll(items.indexOf(riverDeepEggs.get(riverDeepEggs.size() - 1)) + 1, forestWildsEggs);
        var forestWildsGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.hotspring.HotSprings.GOODS);
        forestWildsGoods.addAll(io.github.reiko45.reikosfarming.southwilds.SouthWilds.GOODS);
        items.addAll(items.indexOf(riverDeepGoods.get(riverDeepGoods.size() - 1)) + 1, forestWildsGoods);
        // The game fish after the sturgeon and the rest of the river, and the board and the mount for them.
        items.addAll(items.indexOf(riverDeepEggs.get(riverDeepEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.gamefish.GameFish.SPAWN_EGGS);
        var gameFishGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.gamefish.GameFish.BLOCK_ITEMS);
        gameFishGoods.addAll(io.github.reiko45.reikosfarming.gamefish.GameFish.STOCK);
        gameFishGoods.addAll(io.github.reiko45.reikosfarming.gamefish.GameFish.FOODS);
        items.addAll(items.indexOf(riverDeepGoods.get(riverDeepGoods.size() - 1)) + 1, gameFishGoods);
        // Then those of the tropical islands, with the palms that grow there.
        items.addAll(items.indexOf(forestWildsEggs.get(forestWildsEggs.size() - 1)) + 1, io.github.reiko45.reikosfarming.island.Islands.SPAWN_EGGS);
        var islandGoods = new ArrayList<DeferredItem<? extends Item>>(io.github.reiko45.reikosfarming.island.CoconutPalms.GOODS);
        islandGoods.addAll(io.github.reiko45.reikosfarming.island.Islands.GOODS);
        items.addAll(items.indexOf(forestWildsGoods.get(forestWildsGoods.size() - 1)) + 1, islandGoods);
        items.removeIf(item -> Winery.hiddenFromTab(item.get()));
        return items;
    }

    /**
     * What the tab shows for {@code item}: a filled glass as an example drink, Frosting in every colour, a layer cake of every
     * flavour, cookies in every shape, a Bucket of Koi of every variety, a lobster of every colour, and
     * everything else as itself.
     */
    private static List<ItemStack> tabStacks(Item item) {
        if (item == io.github.reiko45.reikosfarming.deepsea.DeepSea.LOBSTER_ITEM.get()) {
            return io.github.reiko45.reikosfarming.deepsea.LobsterItem.everyColour();
        }
        List<ItemStack> koi = io.github.reiko45.reikosfarming.koi.KoiPonds.tabStacks(item);
        if (koi.size() > 1) {
            return koi;
        }
        List<ItemStack> cakes = io.github.reiko45.reikosfarming.cake.Cakes.tabStacks(item);
        if (cakes.size() > 1) {
            return cakes;
        }
        List<ItemStack> cookies = io.github.reiko45.reikosfarming.cookie.Cookies.tabStacks(item);
        if (cookies.size() > 1) {
            return cookies;
        }
        return List.of(Drinkware.example(item));
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FARMING_TAB = CREATIVE_TABS.register("reikos_farming",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.reikosfarming"))
                    .icon(() -> new ItemStack(IRON_SICKLE.get()))
                    .withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
                    .displayItems((parameters, output) -> creativeTabItems().forEach(item -> tabStacks(item.get()).forEach(output::accept)))
                    .build());

    public static void register(IEventBus modEventBus) {
        HybridCrops.bootstrap();
        HybridDishes.bootstrap();
        Bees.bootstrap();
        BeeProducts.bootstrap();
        Fertilizers.bootstrap();
        MushroomFarm.bootstrap();
        ScarecrowOutfits.bootstrap();
        SeedVaults.register(modEventBus);
        Grocer.register(modEventBus);
        TractorUpgrades.register(modEventBus);
        FarmTrailers.register(modEventBus);
        FarmWagons.register(modEventBus);
        FarmGolems.register(modEventBus);
        FarmDogs.register(modEventBus);
        FarmSigns.bootstrap();
        SeedCatalog.bootstrap();
        AnimalChecklist.bootstrap();
        Wildlife.register(modEventBus);
        Livestock.register(modEventBus);
        io.github.reiko45.reikosfarming.chute.LoadingChutes.register(modEventBus);
        Drying.register(modEventBus);
        Dairy.register(modEventBus);
        FishPonds.register(modEventBus);
        IndoorFarming.register(modEventBus);
        CompostTea.register(modEventBus);
        Vineyard.register(modEventBus);
        Smokehouse.register(modEventBus);
        ChickenCoop.register(modEventBus);
        Milling.register(modEventBus);
        Fermentation.register(modEventBus);
        Textiles.register(modEventBus);
        Dyeing.register(modEventBus);
        RootCellars.register(modEventBus);
        Soils.register(modEventBus);
        MapleTapping.register(modEventBus);
        OilPressing.register(modEventBus);
        Shearing.register(modEventBus);
        TeaAndCoffee.register(modEventBus);
        CanePressing.register(modEventBus);
        Brewing.register(modEventBus);
        Distilling.register(modEventBus);
        Spirits.register(modEventBus);
        CaskWoods.register(modEventBus);
        FortifiedWines.register(modEventBus);
        Composting.register(modEventBus);
        FarmBells.bootstrap();
        SpiceGarden.register(modEventBus);
        HerbDrying.register(modEventBus);
        Ducks.register(modEventBus);
        Turkeys.register(modEventBus);
        Geese.register(modEventBus);
        Beekeeping.register(modEventBus);
        Mice.register(modEventBus);
        AnimalCare.register(modEventBus);
        Breeds.register(modEventBus);
        BeeQueens.register(modEventBus);
        RabbitHutches.register(modEventBus);
        IceHouse.register(modEventBus);
        FishTraps.register(modEventBus);
        PastaMaking.register(modEventBus);
        Bakery.register(modEventBus);
        SeedDrills.register(modEventBus);
        Wheelbarrows.register(modEventBus);
        FrontLoaders.register(modEventBus);
        FarmLedger.register(modEventBus);
        HayBaling.register(modEventBus);
        Stables.register(modEventBus);
        Sericulture.register(modEventBus);
        SoyFoods.register(modEventBus);
        Canning.register(modEventBus);
        ChocolateMaking.register(modEventBus);
        Pantry.register(modEventBus);
        CornDrying.register(modEventBus);
        ColdFrames.register(modEventBus);
        MilkingParlor.register(modEventBus);
        LlamaFleece.register(modEventBus);
        Drinks.register(modEventBus);
        Liqueurs.register(modEventBus);
        Cocktails.register(modEventBus);
        SakeBrewing.register(modEventBus);
        Winery.bootstrap();
        Kegs.register(modEventBus);
        Drinkware.register(modEventBus);
        Tavern.register(modEventBus);
        GrainSpirits.register(modEventBus);
        KombuchaAndKvass.register(modEventBus);
        Knitting.register(modEventBus);
        LogMushrooms.register(modEventBus);
        Sunflowers.register(modEventBus);
        Peanuts.register(modEventBus);
        Scythes.register(modEventBus);
        SnowPlows.register(modEventBus);
        Meadows.register(modEventBus);
        GreenhouseFruits.register(modEventBus);
        FishFarming.register(modEventBus);
        Butchery.register(modEventBus);
        WaterTowers.register(modEventBus);
        SprayerBooms.register(modEventBus);
        Sewing.register(modEventBus);
        Hedgerows.register(modEventBus);
        RotaryTillers.register(modEventBus);
        ManureSpreaders.register(modEventBus);
        io.github.reiko45.reikosfarming.tractor.Combines.register(modEventBus);
        io.github.reiko45.reikosfarming.tractor.HayMaking.register(modEventBus);
        io.github.reiko45.reikosfarming.smithy.Smithy.register(modEventBus);
        DripIrrigation.register(modEventBus);
        Papermaking.register(modEventBus);
        BambooGrove.register(modEventBus);
        HotPeppers.register(modEventBus);
        Floristry.register(modEventBus);
        Woodlot.register(modEventBus);
        Quails.register(modEventBus);
        Planters.register(modEventBus);
        io.github.reiko45.reikosfarming.pack.PackAnimals.register(modEventBus);
        io.github.reiko45.reikosfarming.grazing.RotationalGrazing.register(modEventBus);
        CulturedDairy.register(modEventBus);
        Sourdough.register(modEventBus);
        Grains.register(modEventBus);
        BreadStyles.bootstrap();
        Proofing.register(modEventBus);
        Hearth.register(modEventBus);
        BreadBoxes.register(modEventBus);
        Pastries.bootstrap();
        Toasting.register(modEventBus);
        Sandwiches.bootstrap();
        Spreads.register(modEventBus);
        Baker.register(modEventBus);
        BakeShop.register(modEventBus);
        io.github.reiko45.reikosfarming.worldbread.WorldBreads.register(modEventBus);
        io.github.reiko45.reikosfarming.pie.Pies.bootstrap();
        io.github.reiko45.reikosfarming.cake.Cakes.bootstrap();
        io.github.reiko45.reikosfarming.cookie.Cookies.bootstrap();
        io.github.reiko45.reikosfarming.fryer.Frying.register(modEventBus);
        io.github.reiko45.reikosfarming.holiday.HolidayBreads.register(modEventBus);
        io.github.reiko45.reikosfarming.preserve.HerbPreserves.register(modEventBus);
        io.github.reiko45.reikosfarming.teahouse.TeaHouse.register(modEventBus);
        io.github.reiko45.reikosfarming.market.Market.register(modEventBus);
        io.github.reiko45.reikosfarming.growlight.GrowLights.register(modEventBus);
        io.github.reiko45.reikosfarming.greywater.Greywater.register(modEventBus);
        io.github.reiko45.reikosfarming.heirloom.Heirlooms.register(modEventBus);
        io.github.reiko45.reikosfarming.insect.GardenInsects.register(modEventBus);
        io.github.reiko45.reikosfarming.wildbee.WildBees.register(modEventBus);
        io.github.reiko45.reikosfarming.soil.SoilAcidity.register(modEventBus);
        io.github.reiko45.reikosfarming.pottery.Pottery.register(modEventBus);
        io.github.reiko45.reikosfarming.candy.Candy.register(modEventBus);
        io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor.register(modEventBus);
        io.github.reiko45.reikosfarming.well.Wells.register(modEventBus);
        io.github.reiko45.reikosfarming.basketry.Basketry.register(modEventBus);
        io.github.reiko45.reikosfarming.shellfish.Shellfish.register(modEventBus);
        io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes.register(modEventBus);
        io.github.reiko45.reikosfarming.leather.Leatherwork.register(modEventBus);
        io.github.reiko45.reikosfarming.fieldstone.FieldStones.register(modEventBus);
        io.github.reiko45.reikosfarming.rootcrop.RootCrops.register(modEventBus);
        io.github.reiko45.reikosfarming.rootcrop.RootSpices.register(modEventBus);
        io.github.reiko45.reikosfarming.rootcrop.SugarBeets.register(modEventBus);
        io.github.reiko45.reikosfarming.denim.Denim.register(modEventBus);
        io.github.reiko45.reikosfarming.seedgrade.SeedGrading.register(modEventBus);
        io.github.reiko45.reikosfarming.clippings.Clippings.register(modEventBus);
        io.github.reiko45.reikosfarming.gamefence.GameFences.register();
        io.github.reiko45.reikosfarming.ratite.Ratites.register(modEventBus);
        io.github.reiko45.reikosfarming.deer.Deer.register(modEventBus);
        io.github.reiko45.reikosfarming.yak.Yaks.register(modEventBus);
        io.github.reiko45.reikosfarming.reindeer.Reindeer.register(modEventBus);
        io.github.reiko45.reikosfarming.plough.HorsePloughs.register(modEventBus);
        io.github.reiko45.reikosfarming.bison.Bison.register(modEventBus);
        io.github.reiko45.reikosfarming.owl.BarnOwls.register(modEventBus);
        io.github.reiko45.reikosfarming.guinea.GuineaFowl.register(modEventBus);
        io.github.reiko45.reikosfarming.camel.Camels.register(modEventBus);
        io.github.reiko45.reikosfarming.conveying.Conveying.register(modEventBus);
        io.github.reiko45.reikosfarming.tractor.GrainCarts.register(modEventBus);
        io.github.reiko45.reikosfarming.tractor.BaleWrapping.register(modEventBus);
        io.github.reiko45.reikosfarming.felt.Felting.register(modEventBus);
        io.github.reiko45.reikosfarming.softcheese.SoftCheeses.register(modEventBus);
        io.github.reiko45.reikosfarming.curing.Curing.register(modEventBus);
        io.github.reiko45.reikosfarming.potato.Potatoes.register(modEventBus);
        io.github.reiko45.reikosfarming.peafowl.Peafowl.register(modEventBus);
        io.github.reiko45.reikosfarming.pigeon.Pigeons.register(modEventBus);
        io.github.reiko45.reikosfarming.gamebird.GameBirds.register(modEventBus);
        io.github.reiko45.reikosfarming.mini.MiniAnimals.register(modEventBus);
        io.github.reiko45.reikosfarming.alpaca.Alpacas.register(modEventBus);
        io.github.reiko45.reikosfarming.pigfarm.PigFarming.register(modEventBus);
        io.github.reiko45.reikosfarming.breed.Mohair.register(modEventBus);
        io.github.reiko45.reikosfarming.genetics.Genetics.register(modEventBus);
        io.github.reiko45.reikosfarming.herd.HerdBooks.register(modEventBus);
        io.github.reiko45.reikosfarming.vet.Vet.register(modEventBus);
        io.github.reiko45.reikosfarming.beef.Feedlots.register(modEventBus);
        io.github.reiko45.reikosfarming.ox.Oxen.register(modEventBus);
        io.github.reiko45.reikosfarming.muskox.MuskOxen.register(modEventBus);
        io.github.reiko45.reikosfarming.elk.ElkMoose.register(modEventBus);
        io.github.reiko45.reikosfarming.ferret.Ferrets.register(modEventBus);
        io.github.reiko45.reikosfarming.dairysheep.DairySheep.register(modEventBus);
        io.github.reiko45.reikosfarming.guineapig.GuineaPigs.register(modEventBus);
        io.github.reiko45.reikosfarming.capybara.Capybaras.register(modEventBus);
        io.github.reiko45.reikosfarming.pony.Ponies.register(modEventBus);
        io.github.reiko45.reikosfarming.ranch.RangeGame.register(modEventBus);
        io.github.reiko45.reikosfarming.crayfish.CrayfishPonds.register(modEventBus);
        io.github.reiko45.reikosfarming.frog.FrogPonds.register(modEventBus);
        io.github.reiko45.reikosfarming.swan.Swans.register(modEventBus);
        io.github.reiko45.reikosfarming.ratite.Rheas.register(modEventBus);
        io.github.reiko45.reikosfarming.alligator.Alligators.register(modEventBus);
        io.github.reiko45.reikosfarming.voice.Voices.register(modEventBus);
        io.github.reiko45.reikosfarming.dog.HerdingDogs.register(modEventBus);
        io.github.reiko45.reikosfarming.dog.WorkingDogs.register(modEventBus);
        io.github.reiko45.reikosfarming.petdog.PetDogs.register(modEventBus);
        io.github.reiko45.reikosfarming.petcat.PetCats.register(modEventBus);
        io.github.reiko45.reikosfarming.bat.BatHouses.register(modEventBus);
        io.github.reiko45.reikosfarming.swallow.BarnSwallows.register(modEventBus);
        io.github.reiko45.reikosfarming.hedgehog.Hedgehogs.register(modEventBus);
        io.github.reiko45.reikosfarming.badger.Badgers.register(modEventBus);
        io.github.reiko45.reikosfarming.mole.Moles.register(modEventBus);
        io.github.reiko45.reikosfarming.boar.WildBoars.register(modEventBus);
        io.github.reiko45.reikosfarming.critter.NightCritters.register(modEventBus);
        io.github.reiko45.reikosfarming.bear.Bears.register(modEventBus);
        io.github.reiko45.reikosfarming.predator.Predators.register(modEventBus);
        io.github.reiko45.reikosfarming.crag.CragAnimals.register(modEventBus);
        io.github.reiko45.reikosfarming.desert.DesertAnimals.register(modEventBus);
        io.github.reiko45.reikosfarming.dune.Dunes.register(modEventBus);
        io.github.reiko45.reikosfarming.wildcat.WildCats.register(modEventBus);
        io.github.reiko45.reikosfarming.savanna.Savanna.register(modEventBus);
        io.github.reiko45.reikosfarming.bigcat.BigCats.register(modEventBus);
        io.github.reiko45.reikosfarming.plains.Plains.register(modEventBus);
        io.github.reiko45.reikosfarming.highland.Highlands.register(modEventBus);
        io.github.reiko45.reikosfarming.steppe.Steppes.register(modEventBus);
        io.github.reiko45.reikosfarming.wilddog.WildDogs.register(modEventBus);
        io.github.reiko45.reikosfarming.squirrel.Squirrels.register(modEventBus);
        io.github.reiko45.reikosfarming.den.Dens.register();
        io.github.reiko45.reikosfarming.porcupine.Porcupines.register(modEventBus);
        io.github.reiko45.reikosfarming.chipmunk.Chipmunks.register(modEventBus);
        io.github.reiko45.reikosfarming.prairiedog.PrairieDogs.register(modEventBus);
        io.github.reiko45.reikosfarming.reptile.Reptiles.register(modEventBus);
        io.github.reiko45.reikosfarming.beaver.Beavers.register(modEventBus);
        io.github.reiko45.reikosfarming.otter.Otters.register(modEventBus);
        io.github.reiko45.reikosfarming.heron.Herons.register(modEventBus);
        io.github.reiko45.reikosfarming.kingfisher.Kingfishers.register(modEventBus);
        io.github.reiko45.reikosfarming.seal.Seals.register(modEventBus);
        io.github.reiko45.reikosfarming.penguin.Penguins.register(modEventBus);
        io.github.reiko45.reikosfarming.sealife.SeaLife.register(modEventBus);
        io.github.reiko45.reikosfarming.shorebird.Shorebirds.register(modEventBus);
        io.github.reiko45.reikosfarming.arctic.ArcticLife.register(modEventBus);
        io.github.reiko45.reikosfarming.reef.ReefLife.register(modEventBus);
        io.github.reiko45.reikosfarming.river.RiverLife.register(modEventBus);
        io.github.reiko45.reikosfarming.deepsea.DeepSea.register(modEventBus);
        io.github.reiko45.reikosfarming.kelpcoast.KelpCoast.register(modEventBus);
        io.github.reiko45.reikosfarming.gamefish.GameFish.register(modEventBus);
        io.github.reiko45.reikosfarming.coralreef.CoralReef.register(modEventBus);
        io.github.reiko45.reikosfarming.woodland.Woodlands.register(modEventBus);
        io.github.reiko45.reikosfarming.smallpet.SmallPets.register(modEventBus);
        io.github.reiko45.reikosfarming.hotspring.HotSprings.register(modEventBus);
        io.github.reiko45.reikosfarming.asianforest.AsianForests.register(modEventBus);
        io.github.reiko45.reikosfarming.southwilds.SouthWilds.register(modEventBus);
        io.github.reiko45.reikosfarming.island.Islands.register(modEventBus);
        io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.register(modEventBus);
        io.github.reiko45.reikosfarming.koi.KoiPonds.register(modEventBus);
        io.github.reiko45.reikosfarming.songbird.Songbirds.register(modEventBus);
        io.github.reiko45.reikosfarming.pondturtle.PondTurtles.register(modEventBus);
        io.github.reiko45.reikosfarming.raptor.Raptors.register(modEventBus);
        io.github.reiko45.reikosfarming.hummingbird.Hummingbirds.register(modEventBus);
        io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.register(modEventBus);
        io.github.reiko45.reikosfarming.jungle.Jungles.register(modEventBus);
        io.github.reiko45.reikosfarming.smallhunter.SmallHunters.register(modEventBus);
        io.github.reiko45.reikosfarming.ape.Apes.register(modEventBus);
        io.github.reiko45.reikosfarming.rainforest.Rainforest.register(modEventBus);
        io.github.reiko45.reikosfarming.nocturnal.Nocturnals.register(modEventBus);
        io.github.reiko45.reikosfarming.forest.ForestGrazers.register(modEventBus);
        io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees.register(modEventBus);
        io.github.reiko45.reikosfarming.kangaroo.Kangaroos.register(modEventBus);
        io.github.reiko45.reikosfarming.koala.Koalas.register(modEventBus);
        io.github.reiko45.reikosfarming.wombat.Wombats.register(modEventBus);
        io.github.reiko45.reikosfarming.platypus.Platypuses.register(modEventBus);
        io.github.reiko45.reikosfarming.gardenbug.GardenBugs.register(modEventBus);
        io.github.reiko45.reikosfarming.wetland.WetlandBirds.register(modEventBus);
        io.github.reiko45.reikosfarming.cave.CaveAnimals.register(modEventBus);
        io.github.reiko45.reikosfarming.bigreptile.BigReptiles.register(modEventBus);
        io.github.reiko45.reikosfarming.downunder.DownUnder.register(modEventBus);
        io.github.reiko45.reikosfarming.showybird.ShowyBirds.register(modEventBus);
        io.github.reiko45.reikosfarming.cleanup.CleanupCrew.register(modEventBus);
        io.github.reiko45.reikosfarming.crawly.Crawlies.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        POI_TYPES.register(modEventBus);
        DATA_COMPONENTS.register(modEventBus);
        LOOT_MODIFIERS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        ATTACHMENT_TYPES.register(modEventBus);
        PARTICLE_TYPES.register(modEventBus);
        ENTITY_TYPES.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        MENU_TYPES.register(modEventBus);
        modEventBus.addListener(ModRegistries::registerCapabilities);
    }

    /** Lets hoppers, pipes and other mods' machines put crops into crates and take them out. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PRODUCE_CRATE_BLOCK_ENTITY.get(),
                (crate, side) -> crate.getItemHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SEED_MAKER_BLOCK_ENTITY.get(),
                (maker, side) -> maker.getAutomationHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, AUTO_HARVESTER_BLOCK_ENTITY.get(),
                (harvester, side) -> harvester.getOutputHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, RAIN_COLLECTOR_BLOCK_ENTITY.get(),
                (collector, side) -> collector.getFluidHandler());
        // Pipes hand out the water of the tanks they lead to, so sprinklers (and other mods' machines) can drink through them.
        event.registerBlock(Capabilities.FluidHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> IrrigationNetwork.handler(level, pos), IRRIGATION_PIPE.get());
        event.registerBlock(Capabilities.ItemHandler.BLOCK,
                (level, pos, state, blockEntity, side) -> CompostBinBlock.itemHandler(level, pos, state, side), COMPOST_BIN.get());
    }
}
