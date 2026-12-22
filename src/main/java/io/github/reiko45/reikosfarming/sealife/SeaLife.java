package io.github.reiko45.reikosfarming.sealife;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shellfish.ShellfishRaftBlock;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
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
 * The big and the small of the sea: humpback whales, sperm whales and orcas ({@link WhaleEntity}), great whites, hammerheads and reef
 * sharks ({@link SharkEntity}), manta rays ({@link MantaRayEntity}) and seahorses ({@link SeahorseEntity}).
 *
 * <ul>
 *   <li>They live wild in the oceans, not many of them. Krill (from Fish Traps in the sea) or chum scattered on the water out at sea
 *       draws them in ({@link #lure}, {@code seaBaitLureChance}).</li>
 *   <li>A humpback that's fed leaves the sea round it richer ({@link #feedSea}, {@code whaleFeedsSeaRadius}).</li>
 *   <li>Sperm whales leave ambergris ({@code ambergrisChance}), for Perfume. Sharks shed teeth ({@code sharkToothChance}), for a Shark
 *       Tooth Necklace, and leave whoever carries one be ({@link #hasNecklace}).</li>
 *   <li>A pair of seahorses comes to a {@link SeahorseHotelBlock Seahorse Hotel} in the sea ({@code seahorseArrivalChance}). Where
 *       seahorses do well so does everything else: Fish Traps close by fill sooner ({@link #trapPace}).</li>
 * </ul>
 */
public final class SeaLife {
    /** How often a pair may come to an empty hotel, in ticks, and how far round each player hotels are looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;
    /** How far off a drawn animal turns up, in blocks, and how many there can be about already. */
    public static final int LURE_NEAR = 16;
    public static final int LURE_FAR = 28;
    public static final int LURE_CROWD = 3;
    /** How far a hotel helps Fish Traps, in blocks. */
    public static final int TRAP_REACH = 8;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A humpback's long, rising and falling moans. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_SONG = sound("entity.whale.song");
    /** A sperm whale's slow clicks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_CLICKS = sound("entity.whale.clicks");
    /** An orca's squeals and whistles. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ORCA_CALL = sound("entity.whale.orca_call");
    /** A whale breathing out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLOW = sound("entity.whale.blow");
    /** The great splash of something that has leapt out of the water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BREACH = sound("entity.whale.breach");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_HURT = sound("entity.whale.hurt");
    /** A big mouth shutting on a lot of water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GULP = sound("entity.whale.gulp");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHARK_BITE = sound("entity.shark.bite");
    /** A puff from a perfume bottle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRITZ = sound("item.perfume.spritz");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<WhaleEntity>> HUMPBACK_WHALE =
            ModRegistries.ENTITY_TYPES.register("humpback_whale", () -> whale("humpback_whale", 2.6F, 2.2F));
    public static final DeferredHolder<EntityType<?>, EntityType<WhaleEntity>> SPERM_WHALE =
            ModRegistries.ENTITY_TYPES.register("sperm_whale", () -> whale("sperm_whale", 2.6F, 2.4F));
    public static final DeferredHolder<EntityType<?>, EntityType<WhaleEntity>> ORCA =
            ModRegistries.ENTITY_TYPES.register("orca", () -> whale("orca", 1.7F, 1.5F));
    public static final DeferredHolder<EntityType<?>, EntityType<SharkEntity>> GREAT_WHITE_SHARK =
            ModRegistries.ENTITY_TYPES.register("great_white_shark", () -> shark("great_white_shark", 1.2F, 1.0F));
    public static final DeferredHolder<EntityType<?>, EntityType<SharkEntity>> HAMMERHEAD_SHARK =
            ModRegistries.ENTITY_TYPES.register("hammerhead_shark", () -> shark("hammerhead_shark", 1.0F, 0.85F));
    public static final DeferredHolder<EntityType<?>, EntityType<SharkEntity>> REEF_SHARK =
            ModRegistries.ENTITY_TYPES.register("reef_shark", () -> shark("reef_shark", 0.7F, 0.55F));
    public static final DeferredHolder<EntityType<?>, EntityType<MantaRayEntity>> MANTA_RAY =
            ModRegistries.ENTITY_TYPES.register("manta_ray", () -> EntityType.Builder.of(MantaRayEntity::new, MobCategory.WATER_CREATURE)
                    .sized(1.7F, 0.6F)
                    .eyeHeight(0.35F)
                    .passengerAttachments(0.55F)
                    .clientTrackingRange(10)
                    .build("manta_ray"));
    public static final DeferredHolder<EntityType<?>, EntityType<SeahorseEntity>> SEAHORSE =
            ModRegistries.ENTITY_TYPES.register("seahorse", () -> EntityType.Builder.of(SeahorseEntity::new, MobCategory.WATER_AMBIENT)
                    .sized(0.35F, 0.7F)
                    .eyeHeight(0.6F)
                    .clientTrackingRange(6)
                    .build("seahorse"));
    /** Krill or chum on the water. */
    public static final DeferredHolder<EntityType<?>, EntityType<SeaBaitEntity>> BAIT =
            ModRegistries.ENTITY_TYPES.register("sea_bait", () -> EntityType.Builder.<SeaBaitEntity>of(SeaBaitEntity::new, MobCategory.MISC)
                    .sized(1.5F, 0.3F)
                    .clientTrackingRange(6)
                    .updateInterval(20)
                    .build("sea_bait"));

    public static final DeferredItem<DeferredSpawnEggItem> HUMPBACK_WHALE_SPAWN_EGG = egg("humpback_whale", HUMPBACK_WHALE, 0x2B333C, 0xDDE3E4);
    public static final DeferredItem<DeferredSpawnEggItem> SPERM_WHALE_SPAWN_EGG = egg("sperm_whale", SPERM_WHALE, 0x5B5753, 0x8E8A85);
    public static final DeferredItem<DeferredSpawnEggItem> ORCA_SPAWN_EGG = egg("orca", ORCA, 0x14161A, 0xF4F6F6);
    public static final DeferredItem<DeferredSpawnEggItem> GREAT_WHITE_SHARK_SPAWN_EGG = egg("great_white_shark", GREAT_WHITE_SHARK, 0x6D7982, 0xF1F2EE);
    public static final DeferredItem<DeferredSpawnEggItem> HAMMERHEAD_SHARK_SPAWN_EGG = egg("hammerhead_shark", HAMMERHEAD_SHARK, 0x8A8468, 0xE9E3CD);
    public static final DeferredItem<DeferredSpawnEggItem> REEF_SHARK_SPAWN_EGG = egg("reef_shark", REEF_SHARK, 0xA79A85, 0x17181B);
    public static final DeferredItem<DeferredSpawnEggItem> MANTA_RAY_SPAWN_EGG = egg("manta_ray", MANTA_RAY, 0x1D222A, 0xE6EBEB);
    public static final DeferredItem<DeferredSpawnEggItem> SEAHORSE_SPAWN_EGG = egg("seahorse", SEAHORSE, 0xF2C22E, 0xC98F17);

    // --- What they're given, and what they give

    /** Tiny shrimp by the handful: from Fish Traps in the sea. */
    public static final DeferredItem<SeaBaitItem> KRILL = ModRegistries.ITEMS.register("krill",
            () -> new SeaBaitItem(SeaBaitEntity.Kind.KRILL, new Item.Properties()));
    /** Fish scraps and bone meal. */
    public static final DeferredItem<SeaBaitItem> CHUM = ModRegistries.ITEMS.register("chum",
            () -> new SeaBaitItem(SeaBaitEntity.Kind.CHUM, new Item.Properties()));
    public static final DeferredItem<Item> SHARK_TOOTH = ModRegistries.ITEMS.registerSimpleItem("shark_tooth", new Item.Properties());
    /** Carry it anywhere in your pack, and no shark will bite you. */
    public static final DeferredItem<HintItem> SHARK_TOOTH_NECKLACE = ModRegistries.ITEMS.register("shark_tooth_necklace",
            () -> new HintItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    /** Worth its weight in gold to a perfumer. */
    public static final DeferredItem<HintItem> AMBERGRIS = ModRegistries.ITEMS.register("ambergris",
            () -> new HintItem(new Item.Properties().rarity(Rarity.RARE)));
    public static final DeferredItem<PerfumeItem> PERFUME = ModRegistries.ITEMS.register("perfume",
            () -> new PerfumeItem(new Item.Properties().durability(PerfumeItem.USES).rarity(Rarity.RARE)));
    public static final DeferredItem<SeahorseBucketItem> SEAHORSE_BUCKET = ModRegistries.ITEMS.register("seahorse_bucket",
            () -> new SeahorseBucketItem(SeahorseBucketItem.properties()));

    public static final DeferredBlock<SeahorseHotelBlock> HOTEL = ModRegistries.BLOCKS.register("seahorse_hotel",
            () -> new SeahorseHotelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> HOTEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HOTEL);
    /** So seahorses and Fish Traps find the hotels round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> HOTEL_POI = ModRegistries.POI_TYPES.register("seahorse_hotel",
            () -> new PoiType(ImmutableSet.copyOf(HOTEL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HUMPBACK_WHALE_SPAWN_EGG, SPERM_WHALE_SPAWN_EGG, ORCA_SPAWN_EGG,
            GREAT_WHITE_SHARK_SPAWN_EGG, HAMMERHEAD_SHARK_SPAWN_EGG, REEF_SHARK_SPAWN_EGG, MANTA_RAY_SPAWN_EGG, SEAHORSE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(KRILL, CHUM, HOTEL_ITEM, SEAHORSE_BUCKET, SHARK_TOOTH,
            SHARK_TOOTH_NECKLACE, AMBERGRIS, PERFUME);

    // --- Tags

    /** What a seahorse wraps its tail round: weed, coral and the Seahorse Hotel. */
    public static final TagKey<Block> HOLDS = BlockTags.create(ReikosFarming.id("seahorse_holds"));
    /** What grows better for a whale's visit: kelp and seagrass. */
    public static final TagKey<Block> FED_BY_WHALES = BlockTags.create(ReikosFarming.id("fed_by_whales"));
    /** Where a pair of seahorses may come to a hotel: any sea, and the shores and river mouths along it. */
    public static final TagKey<Biome> HOTEL_WATERS = biomes("seahorse_hotel_waters");

    /**
     * A kind of animal of the open sea: where it lives wild ({@code reikosfarming:spawns_<name>s}), how deep the water has to be and
     * how much of it there has to be round it, and the bait that draws it (or null, if none does).
     */
    public record Species(Supplier<? extends EntityType<? extends SeaAnimal>> type, TagKey<Biome> biomes, int depth, int room,
            @Nullable SeaBaitEntity.Kind bait) {
    }

    public static final Species HUMPBACK = new Species(HUMPBACK_WHALE, biomes("spawns_humpback_whales"), 9, 4, SeaBaitEntity.Kind.KRILL);
    public static final Species SPERM = new Species(SPERM_WHALE, biomes("spawns_sperm_whales"), 14, 4, SeaBaitEntity.Kind.CHUM);
    public static final Species ORCAS = new Species(ORCA, biomes("spawns_orcas"), 7, 3, SeaBaitEntity.Kind.CHUM);
    public static final Species GREAT_WHITES = new Species(GREAT_WHITE_SHARK, biomes("spawns_great_white_sharks"), 6, 3, SeaBaitEntity.Kind.CHUM);
    public static final Species HAMMERHEADS = new Species(HAMMERHEAD_SHARK, biomes("spawns_hammerhead_sharks"), 5, 3, SeaBaitEntity.Kind.CHUM);
    public static final Species REEF_SHARKS = new Species(REEF_SHARK, biomes("spawns_reef_sharks"), 4, 2, SeaBaitEntity.Kind.CHUM);
    public static final Species MANTAS = new Species(MANTA_RAY, biomes("spawns_manta_rays"), 5, 3, SeaBaitEntity.Kind.KRILL);
    public static final Species SEAHORSES = new Species(SEAHORSE, biomes("spawns_seahorses"), 2, 0, SeaBaitEntity.Kind.KRILL);
    public static final List<Species> SPECIES = List.of(HUMPBACK, SPERM, ORCAS, GREAT_WHITES, HAMMERHEADS, REEF_SHARKS, MANTAS, SEAHORSES);

    /** The animals of the sea that live elsewhere in the mod: {@link #addSpecies}. */
    private static final List<Species> MORE = new CopyOnWriteArrayList<>();

    private SeaLife() {
    }

    /** Makes {@code species} known here too, so that it spawns by the rules of the sea and comes to bait. */
    public static void addSpecies(Species species) {
        MORE.add(species);
    }

    private static List<Species> allSpecies() {
        List<Species> all = new ArrayList<>(SPECIES);
        all.addAll(MORE);
        return all;
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static EntityType<WhaleEntity> whale(String name, float width, float height) {
        return EntityType.Builder.of(WhaleEntity::new, MobCategory.WATER_CREATURE)
                .sized(width, height)
                .eyeHeight(height * 0.5F)
                .clientTrackingRange(10)
                .build(name);
    }

    private static EntityType<SharkEntity> shark(String name, float width, float height) {
        return EntityType.Builder.of(SharkEntity::new, MobCategory.WATER_CREATURE)
                .sized(width, height)
                .eyeHeight(height * 0.55F)
                .clientTrackingRange(10)
                .build(name);
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends SeaAnimal>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    /** What's known of {@code type}, or null if it's no animal of ours. */
    @Nullable
    public static Species speciesOf(EntityType<?> type) {
        for (Species species : allSpecies()) {
            if (species.type().get() == type) {
                return species;
            }
        }
        return null;
    }

    // --- Config

    public static double lureChance() {
        return Config.SPEC.isLoaded() ? Config.SEA_BAIT_LURE_CHANCE.get() : Config.SEA_BAIT_LURE_CHANCE.getDefault();
    }

    public static double breachChance() {
        return Config.SPEC.isLoaded() ? Config.WHALE_BREACH_CHANCE.get() : Config.WHALE_BREACH_CHANCE.getDefault();
    }

    public static int feedsSeaRadius() {
        return Config.SPEC.isLoaded() ? Config.WHALE_FEEDS_SEA_RADIUS.get() : Config.WHALE_FEEDS_SEA_RADIUS.getDefault();
    }

    public static double ambergrisChance() {
        return Config.SPEC.isLoaded() ? Config.AMBERGRIS_CHANCE.get() : Config.AMBERGRIS_CHANCE.getDefault();
    }

    public static boolean sharksBite() {
        return Config.SPEC.isLoaded() ? Config.SHARKS_BITE.get() : Config.SHARKS_BITE.getDefault();
    }

    public static double toothChance() {
        return Config.SPEC.isLoaded() ? Config.SHARK_TOOTH_CHANCE.get() : Config.SHARK_TOOTH_CHANCE.getDefault();
    }

    public static double seahorseArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SEAHORSE_ARRIVAL_CHANCE.get() : Config.SEAHORSE_ARRIVAL_CHANCE.getDefault();
    }

    public static int seahorseBroodTime() {
        return Config.SPEC.isLoaded() ? Config.SEAHORSE_BROOD_TIME.get() : Config.SEAHORSE_BROOD_TIME.getDefault();
    }

    public static double seahorseBroodChance() {
        return Config.SPEC.isLoaded() ? Config.SEAHORSE_BROOD_CHANCE.get() : Config.SEAHORSE_BROOD_CHANCE.getDefault();
    }

    public static double trapBonus() {
        return Config.SPEC.isLoaded() ? Config.SEAHORSE_TRAP_BONUS.get() : Config.SEAHORSE_TRAP_BONUS.getDefault();
    }

    // --- Rules of the sea

    /** Whether it's first light, when seahorses dance. */
    public static boolean isDawn(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 23000L || time < 1500L;
    }

    /** Whether {@code player} has a Shark Tooth Necklace on them. */
    public static boolean hasNecklace(Player player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(SHARK_TOOTH_NECKLACE.get()));
    }

    /**
     * Something comes to {@code bait} from afar: one of the animals that like it and live in that sea, {@value #LURE_NEAR} to
     * {@value #LURE_FAR} blocks off. Returns it, or null if there are enough about already, or nothing that would fit.
     */
    @Nullable
    public static SeaAnimal lure(ServerLevel level, SeaBaitEntity bait, RandomSource random) {
        AABB about = bait.getBoundingBox().inflate(48.0);
        if (level.getEntitiesOfClass(SeaAnimal.class, about, animal -> animal.isAlive() && animal.eats(bait.getKind())).size() >= LURE_CROWD) {
            return null;
        }
        for (int tries = 0; tries < 24; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = Mth.lerp(random.nextDouble(), LURE_NEAR, LURE_FAR);
            BlockPos spot = BlockPos.containing(bait.getX() + Mth.cos(angle) * distance, bait.getY() - 2.5, bait.getZ() + Mth.sin(angle) * distance);
            if (!level.isPositionEntityTicking(spot) || !Shores.isWater(level, spot)) {
                continue;
            }
            List<Species> choice = new ArrayList<>();
            for (Species species : allSpecies()) {
                if (species.bait() == bait.getKind() && species != SEAHORSES && level.getBiome(spot).is(species.biomes())
                        && SeaAnimal.hasRoom(level, spot, species.depth(), species.room())) {
                    choice.add(species);
                }
            }
            if (choice.isEmpty()) {
                continue;
            }
            SeaAnimal animal = choice.get(random.nextInt(choice.size())).type().get().create(level);
            if (animal == null) {
                return null;
            }
            animal.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, angle * Mth.RAD_TO_DEG + 90.0F, 0.0F);
            if (!level.noCollision(animal)) {
                animal.discard();
                continue;
            }
            animal.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            animal.setBaby(false);
            level.addFreshEntity(animal);
            return animal;
        }
        return null;
    }

    /**
     * What a whale leaves behind feeds the sea: within {@code whaleFeedsSeaRadius} blocks, some of the kelp and seagrass grows, and the
     * shellfish on Shellfish Rafts come on a stage. Returns how many of them did.
     */
    public static int feedSea(ServerLevel level, BlockPos pos, RandomSource random) {
        int radius = feedsSeaRadius();
        int grown = 0;
        if (radius <= 0) {
            return 0;
        }
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -14, -radius), pos.offset(radius, 5, radius))) {
            if (!level.isLoaded(at)) {
                continue;
            }
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof ShellfishRaftBlock) {
                if (state.getValue(ShellfishRaftBlock.KIND) != io.github.reiko45.reikosfarming.shellfish.RaftKind.EMPTY
                        && state.getValue(ShellfishRaftBlock.STAGE) < ShellfishRaftBlock.RIPE) {
                    level.setBlock(at, state.setValue(ShellfishRaftBlock.STAGE, state.getValue(ShellfishRaftBlock.STAGE) + 1), Block.UPDATE_CLIENTS);
                    level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, 6, 0.4, 0.1, 0.4, 0.0);
                    grown++;
                }
            } else if (state.is(FED_BY_WHALES) && state.getBlock() instanceof BonemealableBlock plant && random.nextInt(5) < 2
                    && plant.isValidBonemealTarget(level, at, state)) {
                plant.performBonemeal(level, random, at.immutable(), state);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.getX() + 0.5, at.getY() + 0.6, at.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.0);
                grown++;
            }
        }
        return grown;
    }

    /** How long a Fish Trap at {@code pos} waits, against how long it would without a lived-in Seahorse Hotel close by. */
    public static double trapPace(@Nullable Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || trapBonus() <= 0.0) {
            return 1.0;
        }
        for (BlockPos hotel : Shores.blocksNear(server, HOTEL_POI.getKey(), pos, TRAP_REACH)) {
            if (!SeahorseHotelBlock.residents(server, hotel).isEmpty()) {
                return 1.0 - trapBonus();
            }
        }
        return 1.0;
    }

    /** Once a minute: a pair of seahorses may come to each empty hotel near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        Shores.eachNearPlayers(level, HOTEL_POI.getKey(), CHECK_REACH, hotel -> {
            if (level.getRandom().nextDouble() < seahorseArrivalChance() && SeahorseHotelBlock.isGoodSpot(level, hotel)) {
                arrive(level, hotel, level.getRandom());
            }
        });
    }

    /** A pair of wild seahorses comes to the hotel at {@code hotel}, if no one lives there yet. Returns them. */
    public static List<SeahorseEntity> arrive(ServerLevel level, BlockPos hotel, RandomSource random) {
        List<SeahorseEntity> pair = new ArrayList<>();
        if (!SeahorseHotelBlock.residents(level, hotel).isEmpty()) {
            return pair;
        }
        SpawnGroupData group = null;
        for (int tries = 0; tries < 40 && pair.size() < 2; tries++) {
            BlockPos spot = hotel.offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
            if (!Shores.isWater(level, spot) || !level.getBlockState(spot).getCollisionShape(level, spot).isEmpty()) {
                continue;
            }
            SeahorseEntity seahorse = SEAHORSE.get().create(level);
            if (seahorse == null) {
                return pair;
            }
            seahorse.moveTo(spot.getX() + 0.5, spot.getY() + 0.1, spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            group = seahorse.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, group);
            seahorse.setBaby(false);
            level.addFreshEntity(seahorse);
            seahorse.setHome(hotel);
            pair.add(seahorse);
        }
        return pair;
    }

    private static void attributes(EntityAttributeCreationEvent event, Supplier<? extends EntityType<? extends SeaAnimal>> type, AttributeSupplier.Builder attributes) {
        event.put(type.get(), attributes.build());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            attributes(event, HUMPBACK_WHALE, WhaleEntity.createAttributes(WhaleEntity.Kind.HUMPBACK));
            attributes(event, SPERM_WHALE, WhaleEntity.createAttributes(WhaleEntity.Kind.SPERM));
            attributes(event, ORCA, WhaleEntity.createAttributes(WhaleEntity.Kind.ORCA));
            attributes(event, GREAT_WHITE_SHARK, SharkEntity.createAttributes(SharkEntity.Kind.GREAT_WHITE));
            attributes(event, HAMMERHEAD_SHARK, SharkEntity.createAttributes(SharkEntity.Kind.HAMMERHEAD));
            attributes(event, REEF_SHARK, SharkEntity.createAttributes(SharkEntity.Kind.REEF));
            attributes(event, MANTA_RAY, MantaRayEntity.createAttributes());
            attributes(event, SEAHORSE, SeahorseEntity.createAttributes());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            placement(event, HUMPBACK_WHALE.get());
            placement(event, SPERM_WHALE.get());
            placement(event, ORCA.get());
            placement(event, GREAT_WHITE_SHARK.get());
            placement(event, HAMMERHEAD_SHARK.get());
            placement(event, REEF_SHARK.get());
            placement(event, MANTA_RAY.get());
            placement(event, SEAHORSE.get());
        });
        NeoForge.EVENT_BUS.addListener(SeaLife::onLevelTick);
    }

    private static <T extends SeaAnimal> void placement(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SeaAnimal::checkSeaSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
