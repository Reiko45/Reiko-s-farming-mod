package io.github.reiko45.reikosfarming.showybird;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The showy birds: hornbills ({@link HornbillEntity}), cockatoos ({@link CockatooEntity}), kookaburras ({@link KookaburraEntity}),
 * lyrebirds ({@link LyrebirdEntity}) and birds of paradise ({@link ParadiseBirdEntity}).
 *
 * <ul>
 *   <li>A pair of hornbills, cockatoos or kookaburras moves into a {@link NestHollowBlock Nest Hollow} up high
 *       ({@code nestHollowArrivalChance}). A hen hornbill walls herself up in hers, and her mate feeds her through the slit.</li>
 *   <li>Lyrebirds, or in the jungle birds of paradise, come to a {@link BirdStageBlock Bird Stage} under trees
 *       ({@code birdStageArrivalChance}), and the cock dances on it.</li>
 *   <li>Cockatoos dance to music, kookaburras laugh when rain is coming, and lyrebirds copy whatever they hear.</li>
 * </ul>
 */
public final class ShowyBirds {
    /** How many come to live in a Nest Hollow together. */
    public static final int PAIR = 2;
    /** How often kookaburras look at the sky, in ticks, and how often they laugh about it. */
    public static final int SKY_INTERVAL = 100;
    public static final int RAIN_LAUGH_INTERVAL = 1200;
    /** How far off a player hears that rain is coming, in blocks. */
    public static final int RAIN_REACH = 32;
    /** Of all the voices round a lyrebird, one in this many catches its ear. */
    public static final int OVERHEARD = 8;
    /** How near a crop a kookaburra has to be to eat its grubs, in blocks. */
    public static final double PEST_RANGE = 10.0;
    /** How much of a tree there has to be about for a Bird Stage: this many blocks of leaves. */
    private static final int TREES = 12;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A hornbill's honk, like a rusty trumpet, and the whoosh of its wings, as loud as a steam train. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HORNBILL_HONK = sound("entity.hornbill.honk");
    public static final DeferredHolder<SoundEvent, SoundEvent> HORNBILL_WHOOSH = sound("entity.hornbill.whoosh");
    public static final DeferredHolder<SoundEvent, SoundEvent> COCKATOO_SCREECH = sound("entity.cockatoo.screech");
    public static final DeferredHolder<SoundEvent, SoundEvent> COCKATOO_CHATTER = sound("entity.cockatoo.chatter");
    /** The whole laugh, from a chuckle to a roar and back. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KOOKABURRA_LAUGH = sound("entity.kookaburra.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> KOOKABURRA_CHUCKLE = sound("entity.kookaburra.chuckle");
    /** Dinner against a branch. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KOOKABURRA_THWACK = sound("entity.kookaburra.thwack");
    public static final DeferredHolder<SoundEvent, SoundEvent> LYREBIRD_SONG = sound("entity.lyrebird.song");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARADISE_BIRD_CALL = sound("entity.paradise_bird.call");
    /** The click of a superb bird of paradise's feathers. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PARADISE_BIRD_SNAP = sound("entity.paradise_bird.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> LYRE_TUNE = sound("item.lyre.tune");

    // --- The birds

    public static final DeferredHolder<EntityType<?>, EntityType<HornbillEntity>> HORNBILL = ModRegistries.ENTITY_TYPES.register("hornbill",
            () -> EntityType.Builder.of(HornbillEntity::new, MobCategory.CREATURE).sized(0.6F, 0.95F).eyeHeight(0.82F).clientTrackingRange(10).build("hornbill"));
    public static final DeferredHolder<EntityType<?>, EntityType<CockatooEntity>> COCKATOO = ModRegistries.ENTITY_TYPES.register("cockatoo",
            () -> EntityType.Builder.of(CockatooEntity::new, MobCategory.CREATURE).sized(0.45F, 0.75F).eyeHeight(0.65F).clientTrackingRange(10).build("cockatoo"));
    public static final DeferredHolder<EntityType<?>, EntityType<KookaburraEntity>> KOOKABURRA = ModRegistries.ENTITY_TYPES.register("kookaburra",
            () -> EntityType.Builder.of(KookaburraEntity::new, MobCategory.CREATURE).sized(0.45F, 0.65F).eyeHeight(0.55F).clientTrackingRange(10).build("kookaburra"));
    public static final DeferredHolder<EntityType<?>, EntityType<LyrebirdEntity>> LYREBIRD = ModRegistries.ENTITY_TYPES.register("lyrebird",
            () -> EntityType.Builder.of(LyrebirdEntity::new, MobCategory.CREATURE).sized(0.55F, 0.8F).eyeHeight(0.7F).clientTrackingRange(10).build("lyrebird"));
    public static final DeferredHolder<EntityType<?>, EntityType<ParadiseBirdEntity>> PARADISE_BIRD = ModRegistries.ENTITY_TYPES.register("paradise_bird",
            () -> EntityType.Builder.of(ParadiseBirdEntity::new, MobCategory.CREATURE).sized(0.45F, 0.65F).eyeHeight(0.55F).clientTrackingRange(10).build("paradise_bird"));

    public static final DeferredItem<DeferredSpawnEggItem> HORNBILL_SPAWN_EGG = egg("hornbill", HORNBILL, 0x17191C, 0xF2B63A);
    public static final DeferredItem<DeferredSpawnEggItem> COCKATOO_SPAWN_EGG = egg("cockatoo", COCKATOO, 0xF6F5EF, 0xF4D13A);
    public static final DeferredItem<DeferredSpawnEggItem> KOOKABURRA_SPAWN_EGG = egg("kookaburra", KOOKABURRA, 0xE9E2D2, 0x6B4A32);
    public static final DeferredItem<DeferredSpawnEggItem> LYREBIRD_SPAWN_EGG = egg("lyrebird", LYREBIRD, 0x6E5138, 0xD9D2C4);
    public static final DeferredItem<DeferredSpawnEggItem> PARADISE_BIRD_SPAWN_EGG = egg("paradise_bird", PARADISE_BIRD, 0x6B2F22, 0xF6C64A);

    // --- What's put up for them, and what they leave

    public static final DeferredBlock<NestHollowBlock> NEST_HOLLOW = ModRegistries.BLOCKS.register("nest_hollow",
            () -> new NestHollowBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PODZOL).strength(1.5F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));
    public static final DeferredBlock<BirdStageBlock> BIRD_STAGE = ModRegistries.BLOCKS.register("bird_stage",
            () -> new BirdStageBlock(BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.6F).sound(SoundType.ROOTED_DIRT).noOcclusion()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NestHollowBlockEntity>> NEST_HOLLOW_BLOCK_ENTITY = ModRegistries.BLOCK_ENTITY_TYPES
            .register("nest_hollow", () -> BlockEntityType.Builder.of(NestHollowBlockEntity::new, NEST_HOLLOW.get()).build(null));

    public static final DeferredItem<BlockItem> NEST_HOLLOW_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NEST_HOLLOW);
    public static final DeferredItem<BlockItem> BIRD_STAGE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BIRD_STAGE);
    public static final DeferredItem<ShowyPlumeItem> LYRE_PLUME = ModRegistries.ITEMS.register("lyre_plume", () -> new ShowyPlumeItem(new Item.Properties()));
    public static final DeferredItem<ShowyPlumeItem> PARADISE_PLUME = ModRegistries.ITEMS.register("paradise_plume", () -> new ShowyPlumeItem(new Item.Properties()));
    public static final DeferredItem<LyreItem> LYRE = ModRegistries.ITEMS.register("lyre", () -> new LyreItem(new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<PoiType, PoiType> NEST_HOLLOW_POI = poi("nest_hollow", NEST_HOLLOW);
    public static final DeferredHolder<PoiType, PoiType> BIRD_STAGE_POI = poi("bird_stage", BIRD_STAGE);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HORNBILL_SPAWN_EGG, COCKATOO_SPAWN_EGG, KOOKABURRA_SPAWN_EGG, LYREBIRD_SPAWN_EGG,
            PARADISE_BIRD_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(NEST_HOLLOW_ITEM, BIRD_STAGE_ITEM, LYRE_PLUME, PARADISE_PLUME, LYRE);

    // --- Tags and loot

    /** What land birds sit on: logs, leaves, fences, walls, and what's put up for them. */
    public static final TagKey<Block> PERCHES = TagKey.create(Registries.BLOCK, ReikosFarming.id("bird_perches"));
    /** What hornbills eat from the hand: fruit and berries. */
    public static final TagKey<Item> HORNBILL_FOOD = ItemTags.create(ReikosFarming.id("hornbill_food"));
    /** What cockatoos eat from the hand: seeds and nuts. */
    public static final TagKey<Item> COCKATOO_FOOD = ItemTags.create(ReikosFarming.id("cockatoo_food"));
    /** What kookaburras eat from the hand, and off a campfire: raw meat, and Earthworms. */
    public static final TagKey<Item> KOOKABURRA_FOOD = ItemTags.create(ReikosFarming.id("kookaburra_food"));
    /** What lyrebirds eat from the hand: Earthworms and other small things. */
    public static final TagKey<Item> LYREBIRD_FOOD = ItemTags.create(ReikosFarming.id("lyrebird_food"));
    /** What birds of paradise eat from the hand: fruit and berries. */
    public static final TagKey<Item> PARADISE_BIRD_FOOD = ItemTags.create(ReikosFarming.id("paradise_bird_food"));
    /** What kookaburras drop on from above: mice, silverfish and endermites. */
    public static final TagKey<EntityType<?>> KOOKABURRA_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("kookaburra_prey"));
    public static final TagKey<Biome> HORNBILLS_SPAWN_IN = biomes("spawns_hornbills");
    public static final TagKey<Biome> COCKATOOS_SPAWN_IN = biomes("spawns_cockatoos");
    public static final TagKey<Biome> KOOKABURRAS_SPAWN_IN = biomes("spawns_kookaburras");
    public static final TagKey<Biome> LYREBIRDS_SPAWN_IN = biomes("spawns_lyrebirds");
    public static final TagKey<Biome> PARADISE_BIRDS_SPAWN_IN = biomes("spawns_paradise_birds");

    /** What a cock hornbill finds for his hen, and the seeds she has thrown out by the time she's done. */
    public static final ResourceKey<LootTable> HORNBILL_FORAGING = loot("gameplay/hornbill_foraging");
    public static final ResourceKey<LootTable> HORNBILL_MIDDEN = loot("gameplay/hornbill_midden");
    public static final ResourceKey<LootTable> COCKATOO_TWIGS = loot("gameplay/cockatoo_twigs");
    public static final ResourceKey<LootTable> LYREBIRD_RAKING = loot("gameplay/lyrebird_raking");

    /** Set while a lyrebird is doing one of its voices, so that no other learns it from there. */
    static boolean imitating;

    private ShowyBirds() {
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

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends ShoreBird>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    /** One roll of the loot table {@code table} for {@code finder} at {@code where}. */
    public static List<ItemStack> roll(ServerLevel level, ResourceKey<LootTable> table, Vec3 where, Entity finder) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, where)
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT));
    }

    // --- Config

    public static double nestHollowArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.NEST_HOLLOW_ARRIVAL_CHANCE.get() : Config.NEST_HOLLOW_ARRIVAL_CHANCE.getDefault();
    }

    public static int hornbillBroodMeals() {
        return Config.SPEC.isLoaded() ? Config.HORNBILL_BROOD_MEALS.get() : Config.HORNBILL_BROOD_MEALS.getDefault();
    }

    public static int hornbillBroodTime() {
        return Config.SPEC.isLoaded() ? Config.HORNBILL_BROOD_TIME.get() : Config.HORNBILL_BROOD_TIME.getDefault();
    }

    public static int hornbillForageTime() {
        return Config.SPEC.isLoaded() ? Config.HORNBILL_FORAGE_TIME.get() : Config.HORNBILL_FORAGE_TIME.getDefault();
    }

    public static int cockatooTwigTime() {
        return Config.SPEC.isLoaded() ? Config.COCKATOO_TWIG_TIME.get() : Config.COCKATOO_TWIG_TIME.getDefault();
    }

    public static boolean cockatoosCheerAnimals() {
        return Config.SPEC.isLoaded() ? Config.COCKATOOS_CHEER_ANIMALS.get() : Config.COCKATOOS_CHEER_ANIMALS.getDefault();
    }

    public static int kookaburraRainWarning() {
        return Config.SPEC.isLoaded() ? Config.KOOKABURRA_RAIN_WARNING.get() : Config.KOOKABURRA_RAIN_WARNING.getDefault();
    }

    public static boolean kookaburrasStealMeat() {
        return Config.SPEC.isLoaded() ? Config.KOOKABURRAS_STEAL_MEAT.get() : Config.KOOKABURRAS_STEAL_MEAT.getDefault();
    }

    public static double kookaburraPestChance() {
        return Config.SPEC.isLoaded() ? Config.KOOKABURRA_PEST_CHANCE.get() : Config.KOOKABURRA_PEST_CHANCE.getDefault();
    }

    public static double birdStageArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.BIRD_STAGE_ARRIVAL_CHANCE.get() : Config.BIRD_STAGE_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean lyrebirdsMimic() {
        return Config.SPEC.isLoaded() ? Config.LYREBIRDS_MIMIC.get() : Config.LYREBIRDS_MIMIC.getDefault();
    }

    public static int lyrebirdRakeTime() {
        return Config.SPEC.isLoaded() ? Config.LYREBIRD_RAKE_TIME.get() : Config.LYREBIRD_RAKE_TIME.getDefault();
    }

    public static double lyrePlumeChance() {
        return Config.SPEC.isLoaded() ? Config.LYRE_PLUME_CHANCE.get() : Config.LYRE_PLUME_CHANCE.getDefault();
    }

    public static int lyreCalmRadius() {
        return Config.SPEC.isLoaded() ? Config.LYRE_CALM_RADIUS.get() : Config.LYRE_CALM_RADIUS.getDefault();
    }

    public static int paradiseLuckTime() {
        return Config.SPEC.isLoaded() ? Config.PARADISE_LUCK_TIME.get() : Config.PARADISE_LUCK_TIME.getDefault();
    }

    public static double paradisePlumeChance() {
        return Config.SPEC.isLoaded() ? Config.PARADISE_PLUME_CHANCE.get() : Config.PARADISE_PLUME_CHANCE.getDefault();
    }

    // --- What they hear

    /** Cockatoos dance to a jukebox, note blocks, and anything played on a horn or a lyre. */
    private static void onGameEvent(VanillaGameEvent event) {
        Holder<GameEvent> what = event.getVanillaEvent();
        if (event.getLevel() instanceof ServerLevel level && (what.is(GameEvent.JUKEBOX_PLAY) || what.is(GameEvent.NOTE_BLOCK_PLAY) || what.is(GameEvent.INSTRUMENT_PLAY))) {
            Vec3 where = event.getEventPosition();
            double range = CockatooEntity.EARSHOT;
            level.getEntitiesOfClass(CockatooEntity.class, AABB.ofSize(where, range * 2.0, range * 2.0, range * 2.0)).forEach(bird -> bird.hear(where));
        }
    }

    private static void onSoundAtEntity(PlayLevelSoundEvent.AtEntity event) {
        if (event.getLevel() instanceof ServerLevel level) {
            overhear(level, event.getSound(), event.getEntity().position());
        }
    }

    private static void onSoundAtPosition(PlayLevelSoundEvent.AtPosition event) {
        if (event.getLevel() instanceof ServerLevel level) {
            overhear(level, event.getSound(), event.getPosition());
        }
    }

    /** One voice in {@value #OVERHEARD} catches a lyrebird's ear. */
    private static void overhear(ServerLevel level, @Nullable Holder<SoundEvent> sound, Vec3 where) {
        if (sound == null || imitating || level.getRandom().nextInt(OVERHEARD) != 0 || !lyrebirdsMimic() || !LyrebirdEntity.isWorthCopying(sound.value().getLocation())) {
            return;
        }
        double range = LyrebirdEntity.EARSHOT * 2.0;
        level.getEntitiesOfClass(LyrebirdEntity.class, AABB.ofSize(where, range, range, range)).forEach(bird -> bird.overhear(sound.value().getLocation()));
    }

    // --- Rain on its way

    /** How long till it rains, in ticks, or -1 if that can't be told or it's raining already. */
    public static int ticksToRain(ServerLevel level) {
        if (level.isRaining() || !level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling() || !level.getGameRules().getBoolean(GameRules.RULE_WEATHER_CYCLE)) {
            return -1;
        }
        ServerLevelData weather = level.getServer().getWorldData().overworldData();
        return weather.isRaining() ? -1 : weather.getClearWeatherTime() > 0 ? weather.getClearWeatherTime() : weather.getRainTime();
    }

    /** With rain on its way, kookaburras laugh about it once a minute, and whoever hears them knows. */
    private static void lookAtTheSky(ServerLevel level) {
        int time = ticksToRain(level);
        if (time > 0 && time <= kookaburraRainWarning() && (kookaburraRainWarning() - time) % RAIN_LAUGH_INTERVAL < SKY_INTERVAL) {
            warnOfRain(level);
        }
    }

    /** Every kookaburra near a player laughs, and the player is told what it means. */
    public static void warnOfRain(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            List<KookaburraEntity> birds = level.getEntitiesOfClass(KookaburraEntity.class, player.getBoundingBox().inflate(RAIN_REACH), bird -> bird.isAlive() && !bird.isBaby());
            birds.forEach(KookaburraEntity::laugh);
            if (!birds.isEmpty()) {
                player.displayClientMessage(Component.translatable("entity.reikosfarming.kookaburra.rain"), true);
            }
        }
    }

    /** Whether a kookaburra near {@code pos} has the grub that was about to settle on the crop there. */
    public static boolean kookaburraEats(ServerLevel level, BlockPos pos) {
        return level.isDay() && level.getRandom().nextDouble() < kookaburraPestChance() && !level.getEntitiesOfClass(KookaburraEntity.class,
                new AABB(pos).inflate(PEST_RANGE, 8.0, PEST_RANGE), bird -> bird.isAlive() && !bird.isBaby()).isEmpty();
    }

    // --- Coming to what's been put up for them

    /** The birds that could move into a Nest Hollow at {@code pos}; none if it's too cold there. */
    public static List<EntityType<? extends HollowBird>> hollowGuests(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        List<EntityType<? extends HollowBird>> guests = new ArrayList<>();
        if (biome.is(HORNBILLS_SPAWN_IN)) {
            guests.add(HORNBILL.get());
        }
        if (biome.is(COCKATOOS_SPAWN_IN)) {
            guests.add(COCKATOO.get());
        }
        if (biome.is(KOOKABURRAS_SPAWN_IN)) {
            guests.add(KOOKABURRA.get());
        }
        if (guests.isEmpty() && biome.value().getBaseTemperature() >= 0.5F) {
            guests.add(COCKATOO.get());
            guests.add(KOOKABURRA.get());
        }
        return guests;
    }

    /** The birds that would dance on a Bird Stage at {@code pos}, or null if there aren't any trees about, or it's too cold. */
    @Nullable
    public static EntityType<? extends StageBird> stageGuest(ServerLevel level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        boolean paradise = biome.is(PARADISE_BIRDS_SPAWN_IN);
        if (!paradise && !biome.is(LYREBIRDS_SPAWN_IN) && biome.value().getBaseTemperature() < 0.3F || !hasTrees(level, pos)) {
            return null;
        }
        // In the jungle one stage in four is an Albert's lyrebird's.
        return paradise && Math.floorMod(pos.getX() * 31 + pos.getZ() * 17, 4) != 0 ? PARADISE_BIRD.get() : LYREBIRD.get();
    }

    private static boolean hasTrees(ServerLevel level, BlockPos pos) {
        int leaves = 0;
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-7, 0, -7), pos.offset(7, 12, 7))) {
            if (level.getBlockState(at).is(BlockTags.LEAVES) && ++leaves >= TREES) {
                return true;
            }
        }
        return false;
    }

    /** Once a minute by day, birds may come to each empty home near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % SKY_INTERVAL != 0) {
            return;
        }
        lookAtTheSky(level);
        if (level.getGameTime() % Shorebirds.CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, NEST_HOLLOW_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < nestHollowArrivalChance()) {
                moveIn(level, pos, random);
            }
        });
        Shores.eachNearPlayers(level, BIRD_STAGE_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < birdStageArrivalChance()) {
                comeToStage(level, pos, random);
            }
        });
    }

    /** A pair of wild birds moves into the Nest Hollow at {@code pos}, if it's high enough and no one lives there. Returns them. */
    public static List<HollowBird> moveIn(ServerLevel level, BlockPos pos, RandomSource random) {
        List<EntityType<? extends HollowBird>> guests = hollowGuests(level, pos);
        BlockState hollow = level.getBlockState(pos);
        if (guests.isEmpty() || !NestHollowBlock.isHigh(level, pos) || hollow.getValue(NestHollowBlock.SEALED) || !NestHollowBlock.residents(level, pos).isEmpty()) {
            return List.of();
        }
        return arrive(level, guests.get(random.nextInt(guests.size())), pos, PAIR, random, i -> NestHollowBlock.perch(pos));
    }

    /** A cock and two hens come to the Bird Stage at {@code pos}, if there are trees and no one dances there. Returns them. */
    public static List<StageBird> comeToStage(ServerLevel level, BlockPos pos, RandomSource random) {
        EntityType<? extends StageBird> guest = stageGuest(level, pos);
        if (guest == null || !BirdStageBlock.isClear(level, pos) || !BirdStageBlock.residents(level, pos).isEmpty()) {
            return List.of();
        }
        return arrive(level, guest, pos, BirdStageBlock.PARTY, random, i -> {
            BlockPos beside = i == 0 ? null : Shores.nearest(level, pos, 5, 2, at -> !at.equals(pos) && !level.getBlockState(at.below()).getCollisionShape(level, at.below()).isEmpty()
                    && Shores.isOpen(level, at) && Shores.isOpen(level, at.above()) && random.nextInt(4) == 0);
            return beside == null ? BirdStageBlock.perch(pos) : Vec3.atBottomCenterOf(beside);
        });
    }

    /** {@code count} wild birds fly in to make their home at {@code home}. {@code to} says where each comes down. */
    public static <T extends TrustingBird> List<T> arrive(ServerLevel level, EntityType<? extends T> type, BlockPos home, int count, RandomSource random, IntFunction<Vec3> to) {
        List<T> birds = new ArrayList<>();
        SpawnGroupData group = null;
        for (int i = 0; i < count; i++) {
            T bird = type.create(level);
            if (bird == null) {
                break;
            }
            group = Shorebirds.flyIn(level, bird, to.apply(i), group, random);
            if (group == null) {
                break;
            }
            bird.setAge(0); // none of them a chick
            bird.setHome(home);
            birds.add(bird);
        }
        return birds;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HORNBILL.get(), ShoreBird.createAttributes(14.0, 0.17).build());
            event.put(COCKATOO.get(), ShoreBird.createAttributes(8.0, 0.18).build());
            event.put(KOOKABURRA.get(), ShoreBird.createAttributes(8.0, 0.16).build());
            event.put(LYREBIRD.get(), ShoreBird.createAttributes(10.0, 0.24).build()); // it would rather run than fly
            event.put(PARADISE_BIRD.get(), ShoreBird.createAttributes(8.0, 0.18).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            placement(event, HORNBILL.get(), true);
            placement(event, COCKATOO.get(), true);
            placement(event, KOOKABURRA.get(), true);
            placement(event, LYREBIRD.get(), false);
            placement(event, PARADISE_BIRD.get(), false);
        });
        NeoForge.EVENT_BUS.addListener(ShowyBirds::onLevelTick);
        NeoForge.EVENT_BUS.addListener(ShowyBirds::onGameEvent);
        NeoForge.EVENT_BUS.addListener(ShowyBirds::onSoundAtEntity);
        NeoForge.EVENT_BUS.addListener(ShowyBirds::onSoundAtPosition);
    }

    /** Has {@code type} spawn in the treetops, or if {@code high} is false on the ground under them. */
    public static <T extends LandBird> void placement(RegisterSpawnPlacementsEvent event, EntityType<T> type, boolean high) {
        event.register(type, SpawnPlacementTypes.NO_RESTRICTIONS, high ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                LandBird::checkLandBirdSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
