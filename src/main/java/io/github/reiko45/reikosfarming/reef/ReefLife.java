package io.github.reiko45.reikosfarming.reef;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Life on the reef and in tide pools: octopuses ({@link OctopusEntity}), jellyfish ({@link JellyfishEntity}), stingrays
 * ({@link StingrayEntity}), starfish ({@link StarfishEntity}) and hermit crabs ({@link HermitCrabEntity}).
 *
 * <ul>
 *   <li>An octopus moves into an {@link OctopusPotBlock Octopus Pot} on the sea bed ({@code octopusPotChance}) and brings home what it
 *       finds.</li>
 *   <li>Jellyfish, scooped up in a Bucket, light a {@link JellyfishLampBlock Jellyfish Lamp}.</li>
 *   <li>Stingrays shed Stingray Spines, which poison arrows, and turn up seashells.</li>
 *   <li>Starfish stick wherever you put them.</li>
 *   <li>Hermit crabs live in seashells, and swap them for bigger ones. The biggest is a {@link ConchItem Conch}: blow it, and the sea
 *       animals that trust you come. Seashells also make a {@link ShellWindChimeBlock Shell Wind Chime}, that tells when it'll rain.</li>
 *   <li>{@link TidePoolBlock Tide Pools} are found along the shore ({@link TidePoolFeature}), and can be built.</li>
 * </ul>
 */
public final class ReefLife {
    /** How often animals may come to what's been put out for them, in ticks, and how far round each player that's looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, ReikosFarming.MOD_ID);
    /** A sharp fizz. */
    public static final DeferredHolder<SoundEvent, SoundEvent> JELLYFISH_STING = sound("entity.jellyfish.sting");
    /** A whip, and a jab. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STINGRAY_STING = sound("entity.stingray.sting");
    /** Flat teeth on a shell. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STINGRAY_CRUNCH = sound("entity.stingray.crunch");
    /** A shell knocked against something hard. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SHELL_CLACK = sound("entity.hermit_crab.shell_clack");
    /** The creaky chirp of a hermit crab that is picked on. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAB_CHIRP = sound("entity.hermit_crab.chirp");
    /** A long, low, hollow note. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CONCH_CALL = sound("item.conch_shell.call");
    /** Shells tinkling together. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIME = sound("block.shell_wind_chime.chime");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<OctopusEntity>> OCTOPUS = ModRegistries.ENTITY_TYPES.register("octopus",
            () -> EntityType.Builder.of(OctopusEntity::new, MobCategory.WATER_AMBIENT).sized(0.7F, 0.55F).eyeHeight(0.4F).clientTrackingRange(8).build("octopus"));
    public static final DeferredHolder<EntityType<?>, EntityType<JellyfishEntity>> JELLYFISH = ModRegistries.ENTITY_TYPES.register("jellyfish",
            () -> EntityType.Builder.of(JellyfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.6F, 0.8F).eyeHeight(0.6F).clientTrackingRange(8).build("jellyfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<StingrayEntity>> STINGRAY = ModRegistries.ENTITY_TYPES.register("stingray",
            () -> EntityType.Builder.of(StingrayEntity::new, MobCategory.WATER_AMBIENT).sized(1.0F, 0.3F).eyeHeight(0.22F).clientTrackingRange(8).build("stingray"));
    public static final DeferredHolder<EntityType<?>, EntityType<StarfishEntity>> STARFISH = ModRegistries.ENTITY_TYPES.register("starfish",
            () -> EntityType.Builder.of(StarfishEntity::new, MobCategory.WATER_AMBIENT).sized(0.48F, 0.16F).eyeHeight(0.1F).clientTrackingRange(6).build("starfish"));
    public static final DeferredHolder<EntityType<?>, EntityType<HermitCrabEntity>> HERMIT_CRAB = ModRegistries.ENTITY_TYPES.register("hermit_crab",
            () -> EntityType.Builder.of(HermitCrabEntity::new, MobCategory.CREATURE).sized(0.5F, 0.45F).eyeHeight(0.25F).clientTrackingRange(6).build("hermit_crab"));

    public static final DeferredItem<DeferredSpawnEggItem> OCTOPUS_SPAWN_EGG = egg("octopus", OCTOPUS, 0xC0694A, 0xF1D9B8);
    public static final DeferredItem<DeferredSpawnEggItem> JELLYFISH_SPAWN_EGG = egg("jellyfish", JELLYFISH, 0xBFE3F2, 0xE79AC6);
    public static final DeferredItem<DeferredSpawnEggItem> STINGRAY_SPAWN_EGG = egg("stingray", STINGRAY, 0xA98D5F, 0x2F8FE0);
    public static final DeferredItem<DeferredSpawnEggItem> STARFISH_SPAWN_EGG = egg("starfish", STARFISH, 0xEE7A2B, 0xF9C98B);
    public static final DeferredItem<DeferredSpawnEggItem> HERMIT_CRAB_SPAWN_EGG = egg("hermit_crab", HERMIT_CRAB, 0xD9542F, 0xF4E2C2);

    // --- Seashells and the rest

    public static final DeferredItem<Item> TURBAN_SHELL = ModRegistries.ITEMS.registerSimpleItem("turban_shell", new Item.Properties());
    public static final DeferredItem<Item> WHELK_SHELL = ModRegistries.ITEMS.registerSimpleItem("whelk_shell", new Item.Properties());
    public static final DeferredItem<Item> MOON_SHELL = ModRegistries.ITEMS.registerSimpleItem("moon_shell", new Item.Properties());
    public static final DeferredItem<ConchItem> CONCH = ModRegistries.ITEMS.register("conch_shell", () -> new ConchItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> STINGRAY_SPINE = ModRegistries.ITEMS.registerSimpleItem("stingray_spine", new Item.Properties());
    public static final DeferredItem<JellyfishBucketItem> JELLYFISH_BUCKET = ModRegistries.ITEMS.register("jellyfish_bucket",
            () -> new JellyfishBucketItem(JellyfishBucketItem.properties()));
    /** One of each colour, in the order of {@link StarfishEntity.Colour}. */
    public static final List<DeferredItem<StarfishItem>> STARFISH_ITEMS = starfishItems();

    public static final DeferredBlock<OctopusPotBlock> OCTOPUS_POT = ModRegistries.BLOCKS.register("octopus_pot",
            () -> new OctopusPotBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE).strength(0.8F).sound(SoundType.DECORATED_POT).noOcclusion()));
    public static final DeferredBlock<JellyfishLampBlock> JELLYFISH_LAMP = ModRegistries.BLOCKS.register("jellyfish_lamp",
            () -> new JellyfishLampBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WATER).strength(0.5F).sound(SoundType.GLASS).noOcclusion()
                    .lightLevel(state -> state.getValue(JellyfishLampBlock.GUEST).light())));
    public static final DeferredBlock<TidePoolBlock> TIDE_POOL = ModRegistries.BLOCKS.register("tide_pool",
            () -> new TidePoolBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.2F).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<ShellWindChimeBlock> SHELL_WIND_CHIME = ModRegistries.BLOCKS.register("shell_wind_chime",
            () -> new ShellWindChimeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.BAMBOO_WOOD).noOcclusion().noCollission()
                    .pushReaction(PushReaction.DESTROY)));

    public static final DeferredItem<BlockItem> OCTOPUS_POT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(OCTOPUS_POT);
    public static final DeferredItem<BlockItem> JELLYFISH_LAMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(JELLYFISH_LAMP);
    public static final DeferredItem<BlockItem> TIDE_POOL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(TIDE_POOL);
    public static final DeferredItem<BlockItem> SHELL_WIND_CHIME_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SHELL_WIND_CHIME);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FindsBlockEntity>> FINDS_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES.register("sea_finds",
            () -> BlockEntityType.Builder.of(FindsBlockEntity::new, OCTOPUS_POT.get(), TIDE_POOL.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<JellyfishLampBlockEntity>> LAMP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("jellyfish_lamp", () -> BlockEntityType.Builder.of(JellyfishLampBlockEntity::new, JELLYFISH_LAMP.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ShellWindChimeBlockEntity>> CHIME_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("shell_wind_chime", () -> BlockEntityType.Builder.of(ShellWindChimeBlockEntity::new, SHELL_WIND_CHIME.get()).build(null));

    public static final DeferredHolder<PoiType, PoiType> OCTOPUS_POT_POI = poi("octopus_pot", OCTOPUS_POT::get);
    public static final DeferredHolder<PoiType, PoiType> TIDE_POOL_POI = poi("tide_pool", TIDE_POOL::get);

    public static final DeferredHolder<Feature<?>, TidePoolFeature> TIDE_POOL_FEATURE = FEATURES.register("tide_pool", () -> new TidePoolFeature(NoneFeatureConfiguration.CODEC));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(OCTOPUS_SPAWN_EGG, JELLYFISH_SPAWN_EGG, STINGRAY_SPAWN_EGG, STARFISH_SPAWN_EGG,
            HERMIT_CRAB_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = goods();

    // --- Tags and loot

    public static final TagKey<Item> OCTOPUS_FOOD = ItemTags.create(ReikosFarming.id("octopus_food"));
    public static final TagKey<Item> STINGRAY_FOOD = ItemTags.create(ReikosFarming.id("stingray_food"));
    /** What a hermit crab eats: whatever there is. */
    public static final TagKey<Item> HERMIT_CRAB_FOOD = ItemTags.create(ReikosFarming.id("hermit_crab_food"));
    public static final TagKey<Item> SEA_SHELLS = ItemTags.create(ReikosFarming.id("sea_shells"));
    public static final TagKey<Item> STARFISHES = ItemTags.create(ReikosFarming.id("starfish"));
    /** Sand and the like: what a stingray buries itself in, and hermit crabs dig in. */
    public static final TagKey<Block> STINGRAY_DIGS = BlockTags.create(ReikosFarming.id("stingray_digs"));
    /** What tide pools are let into. */
    public static final TagKey<Block> TIDE_POOLS_IN = BlockTags.create(ReikosFarming.id("tide_pools_replace"));
    /** What jellyfish and stingrays can't sting. */
    public static final TagKey<EntityType<?>> STING_PROOF = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("sting_proof"));
    public static final TagKey<Biome> WARM_WATERS = biomes("warm_waters");
    public static final TagKey<Biome> COLD_WATERS = biomes("cold_waters");
    /** Where the tide comes in and out of a Tide Pool. */
    public static final TagKey<Biome> TIDAL = biomes("tide_pool_shores");
    /** Where there are tide pools to be found. */
    public static final TagKey<Biome> HAS_TIDE_POOLS = biomes("has_tide_pools");
    public static final TagKey<Biome> JELLYFISH_SPAWN_IN = biomes("spawns_jellyfish");
    public static final TagKey<Biome> STARFISH_SPAWN_IN = biomes("spawns_starfish");
    public static final TagKey<Biome> HERMIT_CRABS_SPAWN_IN = biomes("spawns_hermit_crabs");

    public static final ResourceKey<LootTable> OCTOPUS_FIND_LOOT = loot("gameplay/octopus_find");
    public static final ResourceKey<LootTable> STINGRAY_DIG_LOOT = loot("gameplay/stingray_dig");
    public static final ResourceKey<LootTable> HERMIT_CRAB_DIG_LOOT = loot("gameplay/hermit_crab_dig");
    public static final ResourceKey<LootTable> TIDE_POOL_LOOT = loot("gameplay/tide_pool");

    public static final SeaLife.Species OCTOPUSES = new SeaLife.Species(OCTOPUS, biomes("spawns_octopuses"), 3, 1, null);
    public static final SeaLife.Species STINGRAYS = new SeaLife.Species(STINGRAY, biomes("spawns_stingrays"), 3, 2, null);

    private ReefLife() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id(name));
    }

    private static DeferredHolder<PoiType, PoiType> poi(String name, Supplier<? extends Block> block) {
        return ModRegistries.POI_TYPES.register(name, () -> new PoiType(ImmutableSet.copyOf(block.get().getStateDefinition().getPossibleStates()), 0, 1));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static List<DeferredItem<StarfishItem>> starfishItems() {
        List<DeferredItem<StarfishItem>> items = new ArrayList<>();
        for (StarfishEntity.Colour colour : StarfishEntity.Colour.values()) {
            items.add(ModRegistries.ITEMS.register(colour.getSerializedName() + "_starfish", () -> new StarfishItem(colour, new Item.Properties().stacksTo(16))));
        }
        return List.copyOf(items);
    }

    private static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>(List.of(OCTOPUS_POT_ITEM, TIDE_POOL_ITEM, JELLYFISH_BUCKET, JELLYFISH_LAMP_ITEM));
        goods.addAll(STARFISH_ITEMS);
        goods.addAll(List.of(TURBAN_SHELL, WHELK_SHELL, MOON_SHELL, CONCH, SHELL_WIND_CHIME_ITEM, STINGRAY_SPINE));
        return List.copyOf(goods);
    }

    public static Item starfishItem(StarfishEntity.Colour colour) {
        return STARFISH_ITEMS.get(colour.ordinal()).get();
    }

    // --- Config

    public static double octopusPotChance() {
        return Config.SPEC.isLoaded() ? Config.OCTOPUS_POT_CHANCE.get() : Config.OCTOPUS_POT_CHANCE.getDefault();
    }

    public static double octopusFindChance() {
        return Config.SPEC.isLoaded() ? Config.OCTOPUS_FIND_CHANCE.get() : Config.OCTOPUS_FIND_CHANCE.getDefault();
    }

    public static boolean inkBlinds() {
        return Config.SPEC.isLoaded() ? Config.OCTOPUS_INK.get() : Config.OCTOPUS_INK.getDefault();
    }

    public static boolean jellyfishSting() {
        return Config.SPEC.isLoaded() ? Config.JELLYFISH_STING.get() : Config.JELLYFISH_STING.getDefault();
    }

    public static boolean stingraysSting() {
        return Config.SPEC.isLoaded() ? Config.STINGRAYS_STING.get() : Config.STINGRAYS_STING.getDefault();
    }

    public static double spineChance() {
        return Config.SPEC.isLoaded() ? Config.STINGRAY_SPINE_CHANCE.get() : Config.STINGRAY_SPINE_CHANCE.getDefault();
    }

    public static int starfishArmTime() {
        return Config.SPEC.isLoaded() ? Config.STARFISH_ARM_TIME.get() : Config.STARFISH_ARM_TIME.getDefault();
    }

    public static int conchRadius() {
        return Config.SPEC.isLoaded() ? Config.CONCH_CALL_RADIUS.get() : Config.CONCH_CALL_RADIUS.getDefault();
    }

    public static double tidePoolArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.TIDE_POOL_ARRIVAL_CHANCE.get() : Config.TIDE_POOL_ARRIVAL_CHANCE.getDefault();
    }

    public static double tidePoolFindChance() {
        return Config.SPEC.isLoaded() ? Config.TIDE_POOL_FIND_CHANCE.get() : Config.TIDE_POOL_FIND_CHANCE.getDefault();
    }

    // --- Coming to what's been put out for them

    /** What the tide leaves at {@code pos}. */
    static List<ItemStack> washedUp(ServerLevel level, BlockPos pos) {
        return new ArrayList<>(level.getServer().reloadableRegistries().getLootTable(TIDE_POOL_LOOT).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
                .create(LootContextParamSets.CHEST)));
    }

    /** Whether the tide's just going out: twice a day, at first light and at dusk. */
    static boolean isTide(ServerLevel level) {
        long time = level.getDayTime() % 24000L;
        return time < CHECK_INTERVAL || time >= 12000L && time < 12000L + CHECK_INTERVAL;
    }

    /** Once a minute: an octopus may move into each empty pot, and something may come to each tide pool; and twice a day the tide's in. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, OCTOPUS_POT_POI.getKey(), CHECK_REACH, pot -> {
            if (random.nextDouble() < octopusPotChance() && OctopusPotBlock.isGoodSpot(level, pot)) {
                octopusArrives(level, pot, random);
            }
        });
        boolean tide = isTide(level);
        Shores.eachNearPlayers(level, TIDE_POOL_POI.getKey(), CHECK_REACH, pool -> {
            if (!TidePoolBlock.isGoodSpot(level, pool)) {
                return;
            }
            if (tide) {
                TidePoolBlock.tide(level, pool, random);
            }
            if (random.nextDouble() < tidePoolArrivalChance()) {
                TidePoolBlock.arrive(level, pool, random);
            }
        });
    }

    /** A wild octopus comes to the pot at {@code pot}, if no one lives there. Returns it, or null. */
    @Nullable
    public static OctopusEntity octopusArrives(ServerLevel level, BlockPos pot, RandomSource random) {
        if (!OctopusPotBlock.residents(level, pot).isEmpty()) {
            return null;
        }
        for (int tries = 0; tries < 20; tries++) {
            BlockPos spot = pot.offset(random.nextInt(11) - 5, random.nextInt(3), random.nextInt(11) - 5);
            OctopusEntity octopus = OCTOPUS.get().create(level);
            if (octopus == null) {
                return null;
            }
            octopus.moveTo(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!Shores.isWater(level, spot) || !level.noCollision(octopus)) {
                octopus.discard();
                continue;
            }
            octopus.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            octopus.setBaby(false);
            octopus.setHome(pot);
            level.addFreshEntity(octopus);
            return octopus;
        }
        return null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        FEATURES.register(modEventBus);
        SeaLife.addSpecies(OCTOPUSES);
        SeaLife.addSpecies(STINGRAYS);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(OCTOPUS.get(), OctopusEntity.createAttributes().build());
            event.put(JELLYFISH.get(), JellyfishEntity.createAttributes().build());
            event.put(STINGRAY.get(), StingrayEntity.createAttributes().build());
            event.put(STARFISH.get(), StarfishEntity.createAttributes().build());
            event.put(HERMIT_CRAB.get(), HermitCrabEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(OCTOPUS.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(JELLYFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, JellyfishEntity::checkJellyfishSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(STINGRAY.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(STARFISH.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.OCEAN_FLOOR, ClingingAnimal::checkClingingSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(HERMIT_CRAB.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, HermitCrabEntity::checkHermitCrabSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FINDS_BLOCK_ENTITY.get(), (finds, side) -> finds.handler()));
        NeoForge.EVENT_BUS.addListener(ReefLife::onLevelTick);
    }
}
