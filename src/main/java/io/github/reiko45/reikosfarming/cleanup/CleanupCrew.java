package io.github.reiko45.reikosfarming.cleanup;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.insect.GardenInsect;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.showybird.ShowyBirds;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.vet.Injuries;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The cleanup crew: vultures ({@link VultureEntity}), the secretary bird ({@link SecretaryBirdEntity}) and dung beetles
 * ({@link DungBeetleEntity}).
 *
 * <ul>
 *   <li>Vultures come to a {@link CarrionSlabBlock Carrion Slab} with meat on it ({@code vultureArrivalChance}). They circle over
 *       whoever has died and over ailing farm animals, eat whatever's rotting, and keep sickness down.</li>
 *   <li>A pair of secretary birds comes to a {@link ThornNestBlock Thorn Nest} up high in the open ({@code secretaryBirdArrivalChance})
 *       and stamps on the snakes and the vermin round it.</li>
 *   <li>Dung beetles turn up by themselves where livestock grazes ({@code dungBeetleChance}), and bury dung in poor farmland. A Bug Net
 *       catches them.</li>
 * </ul>
 */
public final class CleanupCrew {
    /** How far a vulture keeps sickness off farm animals, in blocks. */
    public static final double HEALTHY_RANGE = 24.0;
    /** How long vultures remember where someone died, in ticks, and how near there their things have to be. */
    public static final int SITE_TIME = 6000;
    private static final double SITE_RANGE = 8.0;
    /** How far from a player beetles turn up, in blocks. */
    public static final int BEETLE_REACH = 24;
    private static final double BEETLES_COUNTED = 48.0;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A vulture has no voice: it hisses and grunts. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VULTURE_HISS = sound("entity.vulture.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> VULTURE_RETCH = sound("entity.vulture.retch");
    public static final DeferredHolder<SoundEvent, SoundEvent> SECRETARY_BIRD_CROAK = sound("entity.secretary_bird.croak");
    public static final DeferredHolder<SoundEvent, SoundEvent> SECRETARY_BIRD_STOMP = sound("entity.secretary_bird.stomp");

    // --- The crew

    public static final DeferredHolder<EntityType<?>, EntityType<VultureEntity>> VULTURE = ModRegistries.ENTITY_TYPES.register("vulture",
            () -> EntityType.Builder.of(VultureEntity::new, MobCategory.CREATURE).sized(0.75F, 1.15F).eyeHeight(1.0F).clientTrackingRange(12).build("vulture"));
    public static final DeferredHolder<EntityType<?>, EntityType<SecretaryBirdEntity>> SECRETARY_BIRD = ModRegistries.ENTITY_TYPES.register("secretary_bird",
            () -> EntityType.Builder.of(SecretaryBirdEntity::new, MobCategory.CREATURE).sized(0.65F, 1.7F).eyeHeight(1.55F).clientTrackingRange(10).build("secretary_bird"));
    public static final DeferredHolder<EntityType<?>, EntityType<DungBeetleEntity>> DUNG_BEETLE = ModRegistries.ENTITY_TYPES.register("dung_beetle",
            () -> EntityType.Builder.of(DungBeetleEntity::new, MobCategory.MISC).sized(0.35F, 0.25F).eyeHeight(0.15F).clientTrackingRange(6).build("dung_beetle"));

    public static final DeferredItem<DeferredSpawnEggItem> VULTURE_SPAWN_EGG = egg("vulture", VULTURE, 0x2E2622, 0xD0574A);
    public static final DeferredItem<DeferredSpawnEggItem> SECRETARY_BIRD_SPAWN_EGG = egg("secretary_bird", SECRETARY_BIRD, 0xB9BEC2, 0xE8772E);

    public static final DeferredItem<CaughtBeetleItem> CAUGHT_SACRED_SCARAB = beetle(DungBeetleEntity.SACRED_SCARAB);
    public static final DeferredItem<CaughtBeetleItem> CAUGHT_RAINBOW_SCARAB = beetle(DungBeetleEntity.RAINBOW_SCARAB);
    public static final DeferredItem<CaughtBeetleItem> CAUGHT_GAZELLE_BEETLE = beetle(DungBeetleEntity.GAZELLE_BEETLE);

    // --- What's put up for them, and what they leave

    public static final DeferredBlock<CarrionSlabBlock> CARRION_SLAB = ModRegistries.BLOCKS.register("carrion_slab",
            () -> new CarrionSlabBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(1.5F, 4.0F).sound(SoundType.STONE).noOcclusion()));
    public static final DeferredBlock<ThornNestBlock> THORN_NEST = ModRegistries.BLOCKS.register("thorn_nest",
            () -> new ThornNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.8F).sound(SoundType.WOOD).noOcclusion().ignitedByLava()));

    public static final DeferredItem<BlockItem> CARRION_SLAB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CARRION_SLAB);
    public static final DeferredItem<BlockItem> THORN_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(THORN_NEST);
    /** For a Book and Quill, or an arrow. */
    public static final DeferredItem<Item> SECRETARY_QUILL = ModRegistries.ITEMS.registerSimpleItem("secretary_quill");

    public static final DeferredHolder<PoiType, PoiType> CARRION_SLAB_POI = poi("carrion_slab", CARRION_SLAB);
    public static final DeferredHolder<PoiType, PoiType> THORN_NEST_POI = poi("thorn_nest", THORN_NEST);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(VULTURE_SPAWN_EGG, SECRETARY_BIRD_SPAWN_EGG);
    public static final List<DeferredItem<CaughtBeetleItem>> BEETLES = List.of(CAUGHT_SACRED_SCARAB, CAUGHT_RAINBOW_SCARAB, CAUGHT_GAZELLE_BEETLE);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(CARRION_SLAB_ITEM, THORN_NEST_ITEM, SECRETARY_QUILL, CAUGHT_SACRED_SCARAB, CAUGHT_RAINBOW_SCARAB,
            CAUGHT_GAZELLE_BEETLE);

    // --- Tags

    /** What vultures eat, from the hand, off the ground or off a Carrion Slab: rotten flesh and raw meat. */
    public static final TagKey<Item> CARRION = ItemTags.create(ReikosFarming.id("carrion"));
    /** What secretary birds eat from the hand: raw chicken, rabbit, and rabbit's feet. */
    public static final TagKey<Item> SECRETARY_BIRD_FOOD = ItemTags.create(ReikosFarming.id("secretary_bird_food"));
    /** What secretary birds stamp on: snakes, mice, spiders and other vermin. */
    public static final TagKey<EntityType<?>> SECRETARY_BIRD_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("secretary_bird_prey"));
    /** What leaves a Snakeskin when a secretary bird has done with it. */
    public static final TagKey<EntityType<?>> SNAKES = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("snakes"));
    public static final TagKey<Biome> VULTURES_SPAWN_IN = biomes("spawns_vultures");
    public static final TagKey<Biome> SECRETARY_BIRDS_SPAWN_IN = biomes("spawns_secretary_birds");
    /** Where secretary birds move into a Thorn Nest: anywhere open and not cold. */
    public static final TagKey<Biome> SECRETARY_BIRDS_NEST_IN = biomes("secretary_birds_nest_in");

    /** Where someone has died, and when. Forgotten when the level is unloaded. */
    private record Site(BlockPos pos, long time) {
    }

    private static final Map<ServerLevel, List<Site>> SITES = new WeakHashMap<>();

    private CleanupCrew() {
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

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends ShoreBird>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static DeferredItem<CaughtBeetleItem> beetle(String kind) {
        return ModRegistries.ITEMS.register(kind, () -> new CaughtBeetleItem(DUNG_BEETLE, kind, new Item.Properties().stacksTo(16)));
    }

    /** The item a dung beetle of {@code kind} is once it's caught. */
    public static Item caught(String kind) {
        return BEETLES.get(Math.max(0, DungBeetleEntity.KINDS.indexOf(kind))).get();
    }

    // --- Config

    public static double vultureArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.VULTURE_ARRIVAL_CHANCE.get() : Config.VULTURE_ARRIVAL_CHANCE.getDefault();
    }

    public static int vultureWatchRadius() {
        return Config.SPEC.isLoaded() ? Config.VULTURE_WATCH_RADIUS.get() : Config.VULTURE_WATCH_RADIUS.getDefault();
    }

    public static double vultureBoneChance() {
        return Config.SPEC.isLoaded() ? Config.VULTURE_BONE_CHANCE.get() : Config.VULTURE_BONE_CHANCE.getDefault();
    }

    public static double vultureSicknessFactor() {
        return Config.SPEC.isLoaded() ? Config.VULTURE_SICKNESS_FACTOR.get() : Config.VULTURE_SICKNESS_FACTOR.getDefault();
    }

    public static double secretaryBirdArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SECRETARY_BIRD_ARRIVAL_CHANCE.get() : Config.SECRETARY_BIRD_ARRIVAL_CHANCE.getDefault();
    }

    public static int secretaryBirdRadius() {
        return Config.SPEC.isLoaded() ? Config.SECRETARY_BIRD_RADIUS.get() : Config.SECRETARY_BIRD_RADIUS.getDefault();
    }

    public static double secretaryQuillChance() {
        return Config.SPEC.isLoaded() ? Config.SECRETARY_QUILL_CHANCE.get() : Config.SECRETARY_QUILL_CHANCE.getDefault();
    }

    public static boolean dungBeetles() {
        return Config.SPEC.isLoaded() ? Config.DUNG_BEETLES.get() : Config.DUNG_BEETLES.getDefault();
    }

    public static double dungBeetleChance() {
        return Config.SPEC.isLoaded() ? Config.DUNG_BEETLE_CHANCE.get() : Config.DUNG_BEETLE_CHANCE.getDefault();
    }

    public static int dungBeetleLimit() {
        return Config.SPEC.isLoaded() ? Config.DUNG_BEETLE_LIMIT.get() : Config.DUNG_BEETLE_LIMIT.getDefault();
    }

    public static int dungBeetleHarvests() {
        return Config.SPEC.isLoaded() ? Config.DUNG_BEETLE_HARVESTS.get() : Config.DUNG_BEETLE_HARVESTS.getDefault();
    }

    // --- What vultures see

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
            someoneDied(level, player.blockPosition());
        }
    }

    /** Someone has died at {@code pos}: vultures circle there until there's nothing left lying about. */
    public static void someoneDied(ServerLevel level, BlockPos pos) {
        SITES.computeIfAbsent(level, key -> new ArrayList<>()).add(new Site(pos.immutable(), level.getGameTime()));
    }

    /**
     * What there is to circle over within {@code vultureWatchRadius} blocks of {@code pos}: where someone has died and their things are
     * still lying, or else a farm animal that's sick or hurt. Null if all's well.
     */
    @Nullable
    public static BlockPos whatsWrong(ServerLevel level, BlockPos pos) {
        double radius = vultureWatchRadius();
        if (radius <= 0.0) {
            return null;
        }
        List<Site> sites = SITES.computeIfAbsent(level, key -> new ArrayList<>());
        sites.removeIf(site -> level.getGameTime() - site.time > SITE_TIME || level.getGameTime() - site.time > 60 && level.isPositionEntityTicking(site.pos)
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(site.pos).inflate(SITE_RANGE)).isEmpty());
        BlockPos nearest = null;
        for (Site site : sites) {
            if (site.pos.distSqr(pos) < radius * radius && (nearest == null || site.pos.distSqr(pos) < nearest.distSqr(pos))) {
                nearest = site.pos;
            }
        }
        if (nearest != null) {
            return nearest;
        }
        for (Animal animal : level.getEntitiesOfClass(Animal.class, new AABB(pos).inflate(radius, 24.0, radius), CleanupCrew::isAiling)) {
            if (nearest == null || animal.blockPosition().distSqr(pos) < nearest.distSqr(pos)) {
                nearest = animal.blockPosition();
            }
        }
        return nearest;
    }

    /** Whether {@code animal} is a farm animal that's sick or has an open wound. */
    public static boolean isAiling(Animal animal) {
        return animal.isAlive() && !(animal instanceof VultureEntity) && AnimalCare.isCaredFor(animal) && (AnimalCare.isSick(animal) || Injuries.hasOpenWound(animal));
    }

    /** How much of the chance to fall sick is left for {@code animal}: less with a vulture about, who clears up whatever's rotting. */
    public static double sicknessFactor(Animal animal) {
        double factor = vultureSicknessFactor();
        return factor == 1.0 || animal.level().getEntitiesOfClass(VultureEntity.class, animal.getBoundingBox().inflate(HEALTHY_RANGE, 20.0, HEALTHY_RANGE),
                bird -> bird.isAlive() && !bird.isBaby()).isEmpty() ? 1.0 : factor;
    }

    // --- Coming to what's been put up for them, and to the dung

    /** Once a minute by day, birds may come to each empty home near a player, and beetles to the livestock. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % Shorebirds.CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, CARRION_SLAB_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < vultureArrivalChance()) {
                vulturesArrive(level, pos, random);
            }
        });
        Shores.eachNearPlayers(level, THORN_NEST_POI.getKey(), Shorebirds.CHECK_REACH, pos -> {
            if (random.nextDouble() < secretaryBirdArrivalChance()) {
                secretaryBirdsArrive(level, pos, random);
            }
        });
        if (dungBeetles() && !level.isRaining() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) {
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && random.nextDouble() < dungBeetleChance()) {
                    beetleTurnsUp(level, player.blockPosition(), random);
                }
            }
        }
    }

    /** Vultures fly in to the Carrion Slab at {@code pos}, if there's meat on it and it's no one's yet. Returns them. */
    public static List<VultureEntity> vulturesArrive(ServerLevel level, BlockPos pos, RandomSource random) {
        return !CarrionSlabBlock.isGoodSpot(level, pos) || !CarrionSlabBlock.residents(level, pos).isEmpty() ? List.of()
                : ShowyBirds.arrive(level, VULTURE.get(), pos, CarrionSlabBlock.PARTY, random, i -> CarrionSlabBlock.perch(pos));
    }

    /** A pair of secretary birds flies in to the Thorn Nest at {@code pos}, if it's a good spot and no one's yet. Returns them. */
    public static List<SecretaryBirdEntity> secretaryBirdsArrive(ServerLevel level, BlockPos pos, RandomSource random) {
        return !ThornNestBlock.isGoodSpot(level, pos) || !ThornNestBlock.residents(level, pos).isEmpty() ? List.of()
                : ShowyBirds.arrive(level, SECRETARY_BIRD.get(), pos, ThornNestBlock.PAIR, random, i -> ThornNestBlock.bed(pos));
    }

    /** A wild dung beetle turns up beside livestock near {@code player}, out on the ground, unless there are enough about. Returns it, or null. */
    @Nullable
    public static DungBeetleEntity beetleTurnsUp(ServerLevel level, BlockPos player, RandomSource random) {
        List<Animal> herd = level.getEntitiesOfClass(Animal.class, new AABB(player).inflate(BEETLE_REACH, 8.0, BEETLE_REACH),
                animal -> animal.isAlive() && !animal.isBaby() && animal.onGround() && animal.getType().is(Composting.MAKES_MANURE));
        if (herd.isEmpty() || level.getEntitiesOfClass(DungBeetleEntity.class, new AABB(player).inflate(BEETLES_COUNTED), DungBeetleEntity::isAlive).size() >= dungBeetleLimit()) {
            return null;
        }
        BlockPos beside = herd.get(random.nextInt(herd.size())).blockPosition();
        BlockPos spot = Shores.nearest(level, beside, 3, 1, pos -> level.getBlockState(pos.below()).is(BlockTags.DIRT) && Shores.isOpen(level, pos) && level.canSeeSky(pos)
                && !Soils.isFarmland(level.getBlockState(pos.below())) && random.nextInt(3) == 0);
        if (spot == null || level.getBiome(spot).value().getBaseTemperature() < 0.3F) {
            return null;
        }
        DungBeetleEntity beetle = DUNG_BEETLE.get().create(level);
        if (beetle != null) {
            beetle.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            beetle.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.NATURAL, null);
            level.addFreshEntity(beetle);
        }
        return beetle;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(VULTURE.get(), ShoreBird.createAttributes(16.0, 0.18).build());
            event.put(SECRETARY_BIRD.get(), ShoreBird.createAttributes(18.0, 0.22).build());
            event.put(DUNG_BEETLE.get(), GardenInsect.createAttributes().add(Attributes.STEP_HEIGHT, 1.0).build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            ShowyBirds.placement(event, VULTURE.get(), true);
            ShowyBirds.placement(event, SECRETARY_BIRD.get(), false);
        });
        NeoForge.EVENT_BUS.addListener(CleanupCrew::onLevelTick);
        NeoForge.EVENT_BUS.addListener(CleanupCrew::onDeath);
    }
}
