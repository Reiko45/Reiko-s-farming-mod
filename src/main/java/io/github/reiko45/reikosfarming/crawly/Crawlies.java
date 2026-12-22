package io.github.reiko45.reikosfarming.crawly;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The creepy-crawlies: {@link TarantulaEntity tarantulas}, {@link ScorpionEntity scorpions}, {@link LeafcutterAntEntity leafcutter ants}
 * and {@link StickInsectEntity stick insects}. They look worse than they are.
 *
 * <ul>
 *   <li>Tarantulas and scorpions sit in their {@link TarantulaBurrowBlock burrows} and under {@link FlatStoneBlock Flat Stones} by day,
 *       and hunt mice, silverfish and the pests off the crops by night. Both let you know before they do anything about you.</li>
 *   <li>A tarantula's Molts make {@link ClimbingBootsItem Climbing Boots}; a scorpion's venom goes on arrows, into Antivenom and into
 *       Crop Spray. Spiders leave whoever has a tarantula in their hand alone.</li>
 *   <li>Leafcutter ants live in a {@link LeafcutterNestBlock nest} or an {@link AntFarmBlock Ant Farm}, and make Ant Fungus and Humus
 *       out of leaves.</li>
 *   <li>Stick insects drop Frass, a growth fertilizer, and eggs that the ants look after.</li>
 *   <li>Any of them but the ants will live in a {@link TerrariumBlock Terrarium}.</li>
 * </ul>
 */
public final class Crawlies {
    /** How many pieces the ants cut a leaf into that's brought to them. */
    public static final int PIECES_PER_LEAF = 2;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<MobEffect> MOB_EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ReikosFarming.MOD_ID);

    /** Bristles rubbed together: a dry, rising hiss. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TARANTULA_HISS = sound("entity.tarantula.hiss");
    /** Hind legs scraping hairs off, very fast. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TARANTULA_KICK = sound("entity.tarantula.kick");
    /** Claws and tail: three quick clicks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_CLICK = sound("entity.scorpion.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCORPION_STING = sound("entity.scorpion.sting");
    /** A small, crisp snip. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ANT_SNIP = sound("entity.leafcutter_ant.snip");
    /** A slab of stone tipped up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STONE_TURN = sound("block.flat_stone.turn");

    public static final DeferredHolder<MobEffect, ItchyEffect> ITCHY = MOB_EFFECTS.register("itchy", ItchyEffect::new);

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<TarantulaEntity>> TARANTULA = ModRegistries.ENTITY_TYPES.register("tarantula",
            () -> EntityType.Builder.of(TarantulaEntity::new, MobCategory.CREATURE).sized(0.7F, 0.32F).eyeHeight(0.2F).clientTrackingRange(6).build("tarantula"));
    public static final DeferredHolder<EntityType<?>, EntityType<ScorpionEntity>> SCORPION = ModRegistries.ENTITY_TYPES.register("scorpion",
            () -> EntityType.Builder.of(ScorpionEntity::new, MobCategory.CREATURE).sized(0.6F, 0.3F).eyeHeight(0.16F).clientTrackingRange(6).build("scorpion"));
    public static final DeferredHolder<EntityType<?>, EntityType<StickInsectEntity>> STICK_INSECT = ModRegistries.ENTITY_TYPES.register("stick_insect",
            () -> EntityType.Builder.of(StickInsectEntity::new, MobCategory.CREATURE).sized(0.5F, 0.22F).eyeHeight(0.12F).clientTrackingRange(6).build("stick_insect"));
    /** Only ever sent out by a colony, never saved, and never spawned on its own. */
    public static final DeferredHolder<EntityType<?>, EntityType<LeafcutterAntEntity>> LEAFCUTTER_ANT = ModRegistries.ENTITY_TYPES.register("leafcutter_ant",
            () -> EntityType.Builder.<LeafcutterAntEntity>of(LeafcutterAntEntity::new, MobCategory.MISC).sized(0.2F, 0.16F).eyeHeight(0.08F).clientTrackingRange(3)
                    .updateInterval(2).setShouldReceiveVelocityUpdates(false).noSave().noSummon().build("leafcutter_ant"));

    public static final DeferredItem<DeferredSpawnEggItem> TARANTULA_SPAWN_EGG = egg("tarantula", TARANTULA, 0x2B211D, 0xE07B2E);
    public static final DeferredItem<DeferredSpawnEggItem> SCORPION_SPAWN_EGG = egg("scorpion", SCORPION, 0x1E2024, 0x3FD9C0);
    public static final DeferredItem<DeferredSpawnEggItem> STICK_INSECT_SPAWN_EGG = egg("stick_insect", STICK_INSECT, 0x7A5A38, 0x86B34A);
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(TARANTULA_SPAWN_EGG, SCORPION_SPAWN_EGG, STICK_INSECT_SPAWN_EGG);

    /** One of each kind, in the hand, in the order of its kinds. */
    public static final List<DeferredItem<CrawlyItem>> TARANTULA_ITEMS = crawlyItems("tarantula", TARANTULA, TarantulaEntity.KINDS);
    public static final List<DeferredItem<CrawlyItem>> SCORPION_ITEMS = crawlyItems("scorpion", SCORPION, ScorpionEntity.KINDS);
    public static final List<DeferredItem<CrawlyItem>> STICK_INSECT_ITEMS = crawlyItems("stick_insect", STICK_INSECT, StickInsectEntity.KINDS);

    // --- What they make, and where they live

    public static final DeferredItem<Item> TARANTULA_MOLT = ModRegistries.ITEMS.registerSimpleItem("tarantula_molt", new Item.Properties());
    public static final DeferredItem<Item> SCORPION_VENOM = ModRegistries.ITEMS.registerSimpleItem("scorpion_venom", new Item.Properties());
    /** The ants' own garden: mild, and a bit nutty. */
    public static final DeferredItem<Item> ANT_FUNGUS = ModRegistries.ITEMS.registerSimpleItem("ant_fungus",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).build()));
    public static final DeferredItem<LeafcutterQueenItem> QUEEN = ModRegistries.ITEMS.register("leafcutter_queen", () -> new LeafcutterQueenItem(new Item.Properties().stacksTo(16)));
    /** What goes in as leaves comes out as this: it does what Growth Fertilizer does. */
    public static final DeferredItem<SoilFertilizerItem> FRASS = ModRegistries.ITEMS.register("frass", () -> new SoilFertilizerItem(FertilizerType.GROWTH, new Item.Properties()));
    public static final DeferredItem<StickInsectEggItem> STICK_INSECT_EGG = ModRegistries.ITEMS.register("stick_insect_egg", () -> new StickInsectEggItem(new Item.Properties()));

    /** Leather boots with a tarantula's grip. */
    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> CLIMBING_MATERIAL = ARMOR_MATERIALS.register("climbing",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), defense -> {
                        for (ArmorItem.Type type : ArmorItem.Type.values()) {
                            defense.put(type, 1);
                        }
                    }),
                    12,
                    SoundEvents.ARMOR_EQUIP_LEATHER,
                    () -> Ingredient.of(TARANTULA_MOLT.get()),
                    List.of(new ArmorMaterial.Layer(ReikosFarming.id("climbing"))),
                    0.0F,
                    0.0F));
    public static final DeferredItem<ClimbingBootsItem> CLIMBING_BOOTS = ModRegistries.ITEMS.register("climbing_boots",
            () -> new ClimbingBootsItem(CLIMBING_MATERIAL, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(15))));

    public static final DeferredBlock<TarantulaBurrowBlock> TARANTULA_BURROW = ModRegistries.BLOCKS.register("tarantula_burrow",
            () -> new TarantulaBurrowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.4F).sound(SoundType.ROOTED_DIRT).noOcclusion().noCollission()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<FlatStoneBlock> FLAT_STONE = ModRegistries.BLOCKS.register("flat_stone",
            () -> new FlatStoneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(0.8F).sound(SoundType.STONE).noOcclusion().randomTicks()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredBlock<LeafcutterNestBlock> LEAFCUTTER_NEST = ModRegistries.BLOCKS.register("leafcutter_nest",
            () -> new LeafcutterNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.7F).sound(SoundType.ROOTED_DIRT).noOcclusion()));
    public static final DeferredBlock<AntFarmBlock> ANT_FARM = ModRegistries.BLOCKS.register("ant_farm",
            () -> new AntFarmBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD).noOcclusion()));
    public static final DeferredBlock<TerrariumBlock> TERRARIUM = ModRegistries.BLOCKS.register("terrarium",
            () -> new TerrariumBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.GLASS).noOcclusion()
                    .lightLevel(state -> state.getValue(TerrariumBlock.GLOWING) ? TerrariumBlock.GLOW_LIGHT : 0)));

    public static final DeferredItem<BlockItem> TARANTULA_BURROW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TARANTULA_BURROW);
    public static final DeferredItem<BlockItem> FLAT_STONE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FLAT_STONE);
    public static final DeferredItem<BlockItem> LEAFCUTTER_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(LEAFCUTTER_NEST);
    public static final DeferredItem<BlockItem> ANT_FARM_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ANT_FARM);
    public static final DeferredItem<BlockItem> TERRARIUM_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TERRARIUM);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AntColonyBlockEntity>> COLONY_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES.register("ant_colony",
            () -> BlockEntityType.Builder.of(AntColonyBlockEntity::new, LEAFCUTTER_NEST.get(), ANT_FARM.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TerrariumBlockEntity>> TERRARIUM_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES.register("terrarium",
            () -> BlockEntityType.Builder.of(TerrariumBlockEntity::new, TERRARIUM.get()).build(null));

    /** So they find the empty burrows and stones round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> BURROW_POI = poi("tarantula_burrow", TARANTULA_BURROW::get);
    public static final DeferredHolder<PoiType, PoiType> FLAT_STONE_POI = poi("flat_stone", FLAT_STONE::get);

    /** What goes in the creative tab besides the spawn eggs, in order. */
    public static final List<DeferredItem<? extends Item>> GOODS = goods();

    // --- Tags, loot and the rest

    /** What tarantulas and scorpions eat: crickets of any kind, and other small game. */
    public static final TagKey<Item> CRAWLY_FOOD = ItemTags.create(ReikosFarming.id("crawly_food"));
    public static final TagKey<Item> STICK_INSECT_FOOD = ItemTags.create(ReikosFarming.id("stick_insect_food"));
    /** What leafcutter ants can be given to grow their fungus on. */
    public static final TagKey<Item> LEAFCUTTER_LEAVES = ItemTags.create(ReikosFarming.id("leafcutter_leaves"));
    /** Venom for Antivenom. */
    public static final TagKey<Item> VENOMS = ItemTags.create(ReikosFarming.id("venoms"));
    /** What they take home on their own account, besides leaves: flowers. */
    public static final TagKey<Block> LEAFCUTTERS_CUT = BlockTags.create(ReikosFarming.id("leafcutters_cut"));
    /** What each digs in or builds on, and what they turn up on. */
    public static final TagKey<Block> LEAFCUTTERS_DIG = BlockTags.create(ReikosFarming.id("leafcutters_dig_in"));
    public static final TagKey<Block> TARANTULAS_DIG = BlockTags.create(ReikosFarming.id("tarantulas_dig_in"));
    public static final TagKey<Block> CRAWLIES_SPAWN_ON = BlockTags.create(ReikosFarming.id("crawlies_spawnable_on"));
    /** What tarantulas and scorpions hunt. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("crawly_prey"));
    public static final TagKey<Biome> TARANTULAS_SPAWN_IN = biomes("spawns_tarantulas");
    public static final TagKey<Biome> SCORPIONS_SPAWN_IN = biomes("spawns_scorpions");
    public static final TagKey<Biome> STICK_INSECTS_SPAWN_IN = biomes("spawns_stick_insects");
    public static final TagKey<Biome> HAS_NESTS = biomes("has_leafcutter_nests");
    public static final TagKey<Biome> HAS_FLAT_STONES = biomes("has_flat_stones");

    public static final ResourceKey<LootTable> FLAT_STONE_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/flat_stone"));
    /** A soldier's bite. */
    public static final ResourceKey<DamageType> ANT_BITE = ResourceKey.create(Registries.DAMAGE_TYPE, ReikosFarming.id("ant_bite"));

    private Crawlies() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static List<DeferredItem<CrawlyItem>> crawlyItems(String family, Supplier<? extends EntityType<? extends CrawlyEntity>> type, List<String> kinds) {
        List<DeferredItem<CrawlyItem>> items = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            int kind = i;
            items.add(ModRegistries.ITEMS.register(kinds.get(i) + "_" + family, () -> new CrawlyItem(type, kind, new Item.Properties().stacksTo(16))));
        }
        return List.copyOf(items);
    }

    private static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(TARANTULA_ITEMS);
        goods.addAll(List.of(TARANTULA_BURROW_ITEM, TARANTULA_MOLT, CLIMBING_BOOTS));
        goods.addAll(SCORPION_ITEMS);
        goods.addAll(List.of(FLAT_STONE_ITEM, SCORPION_VENOM));
        goods.addAll(STICK_INSECT_ITEMS);
        goods.addAll(List.of(STICK_INSECT_EGG, FRASS, QUEEN, LEAFCUTTER_NEST_ITEM, ANT_FARM_ITEM, ANT_FUNGUS, TERRARIUM_ITEM));
        return List.copyOf(goods);
    }

    // --- Config

    public static double trustChance() {
        return Config.SPEC.isLoaded() ? Config.CRAWLY_TRUST_CHANCE.get() : Config.CRAWLY_TRUST_CHANCE.getDefault();
    }

    public static int pestRadius() {
        return Config.SPEC.isLoaded() ? Config.CRAWLY_PEST_RADIUS.get() : Config.CRAWLY_PEST_RADIUS.getDefault();
    }

    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.CRAWLY_APPETITE.get() : Config.CRAWLY_APPETITE.getDefault();
    }

    public static boolean tarantulasDig() {
        return Config.SPEC.isLoaded() ? Config.TARANTULAS_DIG.get() : Config.TARANTULAS_DIG.getDefault();
    }

    public static boolean tarantulaHairs() {
        return Config.SPEC.isLoaded() ? Config.TARANTULA_HAIRS.get() : Config.TARANTULA_HAIRS.getDefault();
    }

    public static int tarantulaEggTime() {
        return Config.SPEC.isLoaded() ? Config.TARANTULA_EGG_TIME.get() : Config.TARANTULA_EGG_TIME.getDefault();
    }

    public static boolean scorpionsSting() {
        return Config.SPEC.isLoaded() ? Config.SCORPIONS_STING.get() : Config.SCORPIONS_STING.getDefault();
    }

    public static int venomTime() {
        return Config.SPEC.isLoaded() ? Config.SCORPION_VENOM_TIME.get() : Config.SCORPION_VENOM_TIME.getDefault();
    }

    public static int scorpionYoungTime() {
        return Config.SPEC.isLoaded() ? Config.SCORPION_YOUNG_TIME.get() : Config.SCORPION_YOUNG_TIME.getDefault();
    }

    public static double stoneRestockChance() {
        return Config.SPEC.isLoaded() ? Config.FLAT_STONE_RESTOCK_CHANCE.get() : Config.FLAT_STONE_RESTOCK_CHANCE.getDefault();
    }

    public static double stoneScorpionChance() {
        return Config.SPEC.isLoaded() ? Config.FLAT_STONE_SCORPION_CHANCE.get() : Config.FLAT_STONE_SCORPION_CHANCE.getDefault();
    }

    public static int antReach() {
        return Config.SPEC.isLoaded() ? Config.LEAFCUTTER_REACH.get() : Config.LEAFCUTTER_REACH.getDefault();
    }

    public static int mostWorkers() {
        return Config.SPEC.isLoaded() ? Config.LEAFCUTTER_WORKERS.get() : Config.LEAFCUTTER_WORKERS.getDefault();
    }

    public static boolean antsCutCrops() {
        return Config.SPEC.isLoaded() ? Config.LEAFCUTTERS_CUT_CROPS.get() : Config.LEAFCUTTERS_CUT_CROPS.getDefault();
    }

    public static boolean soldiersBite() {
        return Config.SPEC.isLoaded() ? Config.SOLDIER_ANTS_BITE.get() : Config.SOLDIER_ANTS_BITE.getDefault();
    }

    public static int fungusTime() {
        return Config.SPEC.isLoaded() ? Config.ANT_FUNGUS_TIME.get() : Config.ANT_FUNGUS_TIME.getDefault();
    }

    public static int frassTime() {
        return Config.SPEC.isLoaded() ? Config.STICK_INSECT_FRASS_TIME.get() : Config.STICK_INSECT_FRASS_TIME.getDefault();
    }

    public static int hatchTime() {
        return Config.SPEC.isLoaded() ? Config.STICK_INSECT_HATCH_TIME.get() : Config.STICK_INSECT_HATCH_TIME.getDefault();
    }

    public static int mealTime() {
        return Config.SPEC.isLoaded() ? Config.TERRARIUM_MEAL_TIME.get() : Config.TERRARIUM_MEAL_TIME.getDefault();
    }

    public static int senseRadius() {
        return Config.SPEC.isLoaded() ? Config.TERRARIUM_SENSE_RADIUS.get() : Config.TERRARIUM_SENSE_RADIUS.getDefault();
    }

    // --- Dens

    /** The nearest den of point of interest {@code poi} within {@code radius} blocks of {@code crawly} that's no one else's. Null if there's none. */
    @Nullable
    static BlockPos emptyDen(ServerLevel level, ResourceKey<PoiType> poi, CrawlyEntity crawly, int radius) {
        List<CrawlyEntity> others = level.getEntitiesOfClass(CrawlyEntity.class, new AABB(crawly.blockPosition()).inflate(radius * 2.0),
                other -> other != crawly && other.isAlive() && other.getDen() != null);
        for (BlockPos den : Shores.blocksNear(level, poi, crawly.blockPosition(), radius)) {
            if (crawly.isDen(den) && others.stream().noneMatch(other -> den.equals(other.getDen()))) {
                return den;
            }
        }
        return null;
    }

    /** No spider will have anything to do with someone who keeps company like that. */
    private static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Spider && event.getNewAboutToBeSetTarget() instanceof Player player && holdsTarantula(player)) {
            event.setCanceled(true);
        }
    }

    /** Whether {@code holder} has a live tarantula in either hand. */
    public static boolean holdsTarantula(LivingEntity holder) {
        Function<Item, Boolean> tarantula = item -> item instanceof CrawlyItem crawly && crawly.type() == TARANTULA.get();
        return tarantula.apply(holder.getMainHandItem().getItem()) || tarantula.apply(holder.getOffhandItem().getItem());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        MOB_EFFECTS.register(modEventBus);
        ARMOR_MATERIALS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(TARANTULA.get(), TarantulaEntity.createAttributes().build());
            event.put(SCORPION.get(), ScorpionEntity.createAttributes().build());
            event.put(STICK_INSECT.get(), StickInsectEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(TARANTULA.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CrawlyEntity::checkCrawlySpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SCORPION.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, CrawlyEntity::checkCrawlySpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(STICK_INSECT.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, StickInsectEntity::checkStickInsectSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COLONY_BLOCK_ENTITY.get(), (colony, side) -> colony.handler());
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TERRARIUM_BLOCK_ENTITY.get(), (tank, side) -> tank.handler());
        });
        NeoForge.EVENT_BUS.addListener(Crawlies::onChangeTarget);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> ClimbingBootsItem.climb(event.getEntity()));
    }
}
