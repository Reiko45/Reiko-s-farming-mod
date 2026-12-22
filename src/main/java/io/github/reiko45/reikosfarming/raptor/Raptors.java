package io.github.reiko45.reikosfarming.raptor;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity.Kind;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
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
 * Hawks and eagles: birds of prey that come to live on a Nesting Platform and hunt the mice and moles on the farm by day.
 *
 * <ul>
 *   <li>A {@link NestingPlatformBlock Nesting Platform} stands on the top of a tall post under the open sky. How high it is over
 *       the ground round it, and where, says who comes ({@link #siteOf}): from {@value #HAWK_HEIGHT} blocks up a red-tailed hawk;
 *       from {@value #EAGLE_HEIGHT} blocks up a bald eagle where there's water about, or a golden eagle in the mountains. One
 *       flies in now and then by day ({@code raptorArrivalChance} a minute) and later a mate. They keep other raptors off for
 *       {@code raptorRadius} blocks round.</li>
 *   <li>They soar over the fields and stoop on mice and moles (see {@link RaptorEntity}). While they live there no new mouse
 *       dares move in by day at a store standing out in the open within {@code raptorRadius} blocks ({@link #watchesOver}); barn
 *       owls do the same at night, indoors too.</li>
 *   <li>They build the nest up with sticks, lay, feed their chicks with what they catch, and the young fly. They dive at anyone
 *       who climbs up while there are eggs or chicks ({@code raptorsDefendNest}).</li>
 *   <li>The feathers they moult lie in the nest to be taken: they fletch twice the arrows a chicken's do, and go on a hat. A fed
 *       bald eagle leaves a fish there sometimes.</li>
 * </ul>
 */
public final class Raptors {
    /** How high over the ground a platform must be for a hawk, and for an eagle, in blocks. */
    public static final int HAWK_HEIGHT = 4;
    public static final int EAGLE_HEIGHT = 8;
    /** How far off the ground round a platform is measured, in blocks. */
    public static final int GROUND_REACH = 4;
    /** How near a platform there must be water for a bald eagle, in blocks, and how many of the spots looked at must be water. */
    public static final int WATER_REACH = 24;
    public static final int WATER_SPOTS = 4;
    /** How high up counts as in the mountains for a golden eagle, whatever the biome. */
    public static final int MOUNTAIN_HEIGHT = 110;
    /** How far a raptor with no nest looks for a platform. */
    public static final int NEST_SEARCH = 48;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A red-tailed hawk's long, hoarse, falling scream. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HAWK_SCREAM = sound("entity.hawk.scream");
    /** An eagle's high, piping chitter. */
    public static final DeferredHolder<SoundEvent, SoundEvent> EAGLE_CALL = sound("entity.eagle.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPTOR_HURT = sound("entity.raptor.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPTOR_DEATH = sound("entity.raptor.death");
    /** Chicks peeping in the nest. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPTOR_CHICK = sound("entity.raptor.chick");

    public static final DeferredHolder<EntityType<?>, EntityType<RaptorEntity>> HAWK = ModRegistries.ENTITY_TYPES.register("hawk",
            () -> EntityType.Builder.of(RaptorEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.7F)
                    .eyeHeight(0.58F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("hawk"));
    public static final DeferredHolder<EntityType<?>, EntityType<RaptorEntity>> EAGLE = ModRegistries.ENTITY_TYPES.register("eagle",
            () -> EntityType.Builder.of(RaptorEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.95F)
                    .eyeHeight(0.8F)
                    .clientTrackingRange(10)
                    .updateInterval(2)
                    .build("eagle"));

    /** Brown with a brick-red tail. */
    public static final DeferredItem<DeferredSpawnEggItem> HAWK_SPAWN_EGG = ModRegistries.ITEMS.register("hawk_spawn_egg",
            () -> new DeferredSpawnEggItem(HAWK, 0x6B4A2F, 0xB5532A, new Item.Properties()));
    /** Dark brown and white. */
    public static final DeferredItem<DeferredSpawnEggItem> EAGLE_SPAWN_EGG = ModRegistries.ITEMS.register("eagle_spawn_egg",
            () -> new DeferredSpawnEggItem(EAGLE, 0x3A2A1E, 0xF3EFE6, new Item.Properties()));

    // --- The platform

    public static final DeferredBlock<NestingPlatformBlock> NESTING_PLATFORM = ModRegistries.BLOCKS.register("nesting_platform",
            () -> new NestingPlatformBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> NESTING_PLATFORM_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NESTING_PLATFORM);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NestingPlatformBlockEntity>> NESTING_PLATFORM_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("nesting_platform",
                    () -> BlockEntityType.Builder.of(NestingPlatformBlockEntity::new, NESTING_PLATFORM.get()).build(null));
    /** So raptors and stores find the platforms round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> NESTING_PLATFORM_POI = ModRegistries.POI_TYPES.register("nesting_platform",
            () -> new PoiType(ImmutableSet.copyOf(NESTING_PLATFORM.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** Moulted by a red-tailed hawk: barred brown. */
    public static final DeferredItem<Item> HAWK_FEATHER = ModRegistries.ITEMS.registerSimpleItem("hawk_feather");
    /** Moulted by an eagle: long, dark and white. */
    public static final DeferredItem<Item> EAGLE_FEATHER = ModRegistries.ITEMS.registerSimpleItem("eagle_feather");

    /** The spawn eggs, after the barn owl's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(HAWK_SPAWN_EGG, EAGLE_SPAWN_EGG);
    /** The Nesting Platform and the feathers from it, after the Owl Box and its pellets. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(NESTING_PLATFORM_ITEM, HAWK_FEATHER, EAGLE_FEATHER);

    // --- Tags

    /** The animals a hawk hunts: mice and moles. */
    public static final TagKey<EntityType<?>> HAWK_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("hawk_prey"));
    /** The animals an eagle hunts: what a hawk does (and a bald eagle fishes, too). */
    public static final TagKey<EntityType<?>> EAGLE_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("eagle_prey"));
    /** Hawk and Eagle Feathers. */
    public static final TagKey<Item> FEATHERS = ItemTags.create(ReikosFarming.id("raptor_feathers"));
    /** Where wild hawks soar: open country. */
    public static final TagKey<Biome> HAWKS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_hawks"));
    /** Where wild eagles soar: along rivers and in the mountains. */
    public static final TagKey<Biome> EAGLES_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_eagles"));

    /** What a platform's spot is good for. */
    public enum Site implements StringRepresentable {
        /** Something's over it: no bird of prey nests under a roof. */
        COVERED("covered", null),
        /** Too near the ground. */
        TOO_LOW("too_low", null),
        /** High enough for a red-tailed hawk. */
        HAWK("hawk", Kind.RED_TAILED_HAWK),
        /** High up near water. */
        BALD_EAGLE("bald_eagle", Kind.BALD_EAGLE),
        /** High up in the mountains. */
        GOLDEN_EAGLE("golden_eagle", Kind.GOLDEN_EAGLE);

        private final String name;
        @Nullable
        private final Kind kind;

        Site(String name, @Nullable Kind kind) {
            this.name = name;
            this.kind = kind;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** Who'd come to it, or null if no one would. */
        @Nullable
        public Kind kind() {
            return kind;
        }
    }

    private Raptors() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    /** The entity type of a kind of bird of prey. */
    public static EntityType<RaptorEntity> typeOf(Kind kind) {
        return kind.isEagle() ? EAGLE.get() : HAWK.get();
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.RAPTOR_RADIUS.get() : Config.RAPTOR_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.RAPTOR_ARRIVAL_CHANCE.get() : Config.RAPTOR_ARRIVAL_CHANCE.getDefault();
    }

    public static double moleChance() {
        return Config.SPEC.isLoaded() ? Config.RAPTOR_MOLE_CHANCE.get() : Config.RAPTOR_MOLE_CHANCE.getDefault();
    }

    public static boolean defendNest() {
        return Config.SPEC.isLoaded() ? Config.RAPTORS_DEFEND_NEST.get() : Config.RAPTORS_DEFEND_NEST.getDefault();
    }

    public static boolean raidFishPonds() {
        return Config.SPEC.isLoaded() ? Config.EAGLES_RAID_FISH_PONDS.get() : Config.EAGLES_RAID_FISH_PONDS.getDefault();
    }

    public static double shareChance() {
        return Config.SPEC.isLoaded() ? Config.EAGLE_SHARE_CHANCE.get() : Config.EAGLE_SHARE_CHANCE.getDefault();
    }

    // --- The spot a platform's on

    /** Whether raptors are out hunting: by day, but not in a thunderstorm. */
    public static boolean isOutTime(Level level) {
        return WildBirds.isOutTime(level) && !level.isThundering();
    }

    /** Whether there's nothing but sky over the block at {@code pos}. */
    public static boolean isOpenAbove(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) <= pos.getY() + 1;
    }

    /** How high the platform at {@code pos} is over the lowest ground {@value #GROUND_REACH} blocks round it. */
    public static int heightOverGround(Level level, BlockPos pos) {
        int lowest = pos.getY();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    lowest = Math.min(lowest, WildBirds.groundHeight(level, pos.getX() + dx * GROUND_REACH, pos.getZ() + dz * GROUND_REACH));
                }
            }
        }
        return pos.getY() - lowest;
    }

    /** Whether there's a river, a lake or the sea within {@value #WATER_REACH} blocks of {@code pos}. */
    public static boolean isWaterNear(Level level, BlockPos pos) {
        int found = 0;
        for (int dx = -WATER_REACH; dx <= WATER_REACH; dx += 4) {
            for (int dz = -WATER_REACH; dz <= WATER_REACH; dz += 4) {
                BlockPos column = pos.offset(dx, 0, dz);
                if (!level.isLoaded(column)) {
                    continue;
                }
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, column).below();
                if (level.getFluidState(top).is(FluidTags.WATER) && ++found >= WATER_SPOTS) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Whether {@code pos} is in the mountains, by its biome or its height. */
    public static boolean isMountain(LevelReader level, BlockPos pos) {
        return pos.getY() >= MOUNTAIN_HEIGHT || level.getBiome(pos).is(BiomeTags.IS_MOUNTAIN);
    }

    /** What the spot a platform stands on at {@code pos} is good for. */
    public static Site siteOf(Level level, BlockPos pos) {
        if (!isOpenAbove(level, pos)) {
            return Site.COVERED;
        }
        int height = heightOverGround(level, pos);
        if (height < HAWK_HEIGHT) {
            return Site.TOO_LOW;
        }
        if (height >= EAGLE_HEIGHT) {
            if (isMountain(level, pos)) {
                return Site.GOLDEN_EAGLE;
            }
            if (isWaterNear(level, pos)) {
                return Site.BALD_EAGLE;
            }
        }
        return Site.HAWK;
    }

    // --- Platforms

    /** The Nesting Platforms within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<NestingPlatformBlockEntity> nestsNear(ServerLevel level, BlockPos pos, int radius) {
        return WildBirds.homesNear(level, NESTING_PLATFORM_POI.getKey(), NestingPlatformBlockEntity.class, pos, radius);
    }

    /** Whether raptors on another platform within {@code raptorRadius} blocks would drive newcomers off the one at {@code pos}. */
    public static boolean isTaken(ServerLevel level, BlockPos pos) {
        return nestsNear(level, pos, radius()).stream().anyMatch(nest -> nest.residentCount() > 0 && !nest.getBlockPos().equals(pos));
    }

    /**
     * The nearest platform {@code bird} would move in on: one with a lone bird of its own kind, or an empty one that's high enough
     * for it, in the open and not on other raptors' ground.
     */
    public static Optional<NestingPlatformBlockEntity> nestFor(ServerLevel level, RaptorEntity bird) {
        int height = bird.kind().isEagle() ? EAGLE_HEIGHT : HAWK_HEIGHT;
        return nestsNear(level, bird.blockPosition(), NEST_SEARCH).stream()
                .filter(nest -> nest.wouldTake(bird) && isOpenAbove(level, nest.getBlockPos())
                        && heightOverGround(level, nest.getBlockPos()) >= height
                        && (nest.residentCount() > 0 || !isTaken(level, nest.getBlockPos())))
                .findFirst();
    }

    /**
     * Whether raptors keep watch by day over the store at {@code pos}: it stands in the open (there's sky right down beside it on
     * at least two sides) within {@code raptorRadius} blocks of a platform they live on.
     */
    public static boolean livedInNestOver(Level level, BlockPos pos) {
        return level instanceof ServerLevel server && isInTheOpen(level, pos)
                && nestsNear(server, pos, radius()).stream().anyMatch(nest -> nest.residentCount() > 0);
    }

    /** Whether raptors are watching the store at {@code pos} now: by day. */
    public static boolean watchesOver(Level level, BlockPos pos) {
        return isOutTime(level) && livedInNestOver(level, pos);
    }

    /** Whether the block at {@code pos} stands out in the open: there's sky right down beside it on two sides or more. */
    public static boolean isInTheOpen(Level level, BlockPos pos) {
        int open = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = pos.relative(side);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, beside.getX(), beside.getZ()) <= pos.getY() + 1) {
                open++;
            }
        }
        return open >= 2;
    }

    /** Whether an eagle may take a fish at {@code at}: not from a Fish Feeder's pond, unless {@code eaglesRaidFishPonds}. */
    public static boolean mayFishAt(ServerLevel level, Vec3 at) {
        return raidFishPonds() || PondFishing.feederCovering(level, at).isEmpty();
    }

    // --- Birds coming to platforms

    /**
     * Once a minute by day in each level: with {@code raptorArrivalChance}, a wild hawk or eagle comes to each platform with room
     * within {@value WildBirds#ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !WildBirds.isArrivalTick(level) || arrivalChance() <= 0.0) {
            return;
        }
        for (NestingPlatformBlockEntity nest : WildBirds.homesNearPlayers(level, NESTING_PLATFORM_POI.getKey(), NestingPlatformBlockEntity.class)) {
            if (nest.hasRoom() && level.getRandom().nextDouble() < arrivalChance()) {
                arrive(level, nest, level.getRandom());
            }
        }
    }

    /**
     * A wild raptor sails in from 20 to 32 blocks off to live on {@code nest}: of the kind its spot is good for, or a mate for the
     * lone bird there. Returns it, or null if there's no room, the spot's no good, or other raptors hold the ground.
     */
    @Nullable
    public static RaptorEntity arrive(ServerLevel level, NestingPlatformBlockEntity nest, RandomSource random) {
        if (!nest.hasRoom()) {
            return null;
        }
        BlockPos pos = nest.getBlockPos();
        Site site = siteOf(level, pos);
        if (site.kind() == null || nest.residentCount() == 0 && isTaken(level, pos)) {
            return null;
        }
        Kind kind = nest.residentCount() > 0 ? nest.kind() : site.kind();
        RaptorEntity bird = WildBirds.flyIn(level, typeOf(kind), pos, 20, 32, 12, random, arrived -> arrived.setKind(kind));
        if (bird != null) {
            nest.takeIn(bird);
        }
        return bird;
    }

    // --- Events

    /** A raptor that dies leaves room on its platform for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof RaptorEntity bird && bird.level() instanceof ServerLevel) {
            bird.leaveHome();
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(HAWK.get(), RaptorEntity.createHawkAttributes().build());
            event.put(EAGLE.get(), RaptorEntity.createEagleAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(HAWK.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildBirds::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(EAGLE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildBirds::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(Raptors::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Raptors::onLivingDeath);
    }
}
