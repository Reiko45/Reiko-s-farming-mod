package io.github.reiko45.reikosfarming.swallow;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Barn swallows: the fly catchers of the farmyard.
 *
 * <ul>
 *   <li>A {@link SwallowNestBlock Swallow Nest} is a little cup of mud and straw stuck to a wall. Under a roof (the eaves, a
 *       porch, a barn's rafters), an empty or half-taken one near a player draws a wild swallow in now and then on a fine day
 *       ({@code swallowArrivalChance} a minute); a swallow from a spawn egg, or one whose nest is gone, moves into the nearest
 *       one with room by itself. A nest holds a pair.</li>
 *   <li>By day, in fine weather, swallows are out over the yard and the pastures within {@code swallowRadius} blocks of their
 *       nest, skimming low and fast. They swoop on animals pestered by {@link Flies flies} and catch them, and round a
 *       lived-in nest animals pick up flies only a quarter as often. At dusk, and when it rains, they go in to roost.</li>
 *   <li>A pair now and then lays a clutch of eggs; they hatch the next morning, and the parents feed the chicks on what they
 *       catch (flies off the animals most of all) until they fledge. The young leave the nest and look for an empty one of
 *       their own nearby; with none, they fly off to find a barn elsewhere.</li>
 * </ul>
 */
public final class BarnSwallows {
    /** How often a wild swallow may come to a nest with room, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player nests are looked over for a swallow to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a swallow with no nest looks for one with room to move into. */
    public static final int NEST_SEARCH = 32;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> SWALLOW_TWITTER = sound("entity.barn_swallow.twitter");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWALLOW_HURT = sound("entity.barn_swallow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWALLOW_DEATH = sound("entity.barn_swallow.death");

    public static final DeferredHolder<EntityType<?>, EntityType<BarnSwallowEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("barn_swallow", () -> EntityType.Builder.of(BarnSwallowEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.4F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(8)
                    .build("barn_swallow"));

    /** A glossy steel-blue back and a rusty throat. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("barn_swallow_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x23345E, 0xC46A3C, new Item.Properties()));

    public static final DeferredBlock<SwallowNestBlock> SWALLOW_NEST = ModRegistries.BLOCKS.register("swallow_nest",
            () -> new SwallowNestBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.5F)
                    .sound(SoundType.MUD)
                    .noOcclusion()
                    .noCollission()));
    public static final DeferredItem<BlockItem> SWALLOW_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SWALLOW_NEST);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SwallowNestBlockEntity>> SWALLOW_NEST_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("swallow_nest",
                    () -> BlockEntityType.Builder.of(SwallowNestBlockEntity::new, SWALLOW_NEST.get()).build(null));
    /** So swallows and animals find the nests round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> SWALLOW_NEST_POI = ModRegistries.POI_TYPES.register("swallow_nest",
            () -> new PoiType(ImmutableSet.copyOf(SWALLOW_NEST.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** Flies buzzing round a pestered animal. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FLY =
            ModRegistries.PARTICLE_TYPES.register("fly", () -> new SimpleParticleType(false));

    /** The spawn egg, after the brown bat's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Swallow Nest, after the Bat House and its guano. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(SWALLOW_NEST_ITEM);

    private BarnSwallows() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int nestRadius() {
        return Config.SPEC.isLoaded() ? Config.SWALLOW_RADIUS.get() : Config.SWALLOW_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SWALLOW_ARRIVAL_CHANCE.get() : Config.SWALLOW_ARRIVAL_CHANCE.getDefault();
    }

    // --- Weather

    /** Whether swallows are out now: by day, and not in the rain. Never in a dimension without days. */
    public static boolean isOutTime(Level level) {
        return !level.isNight() && !level.isRaining() && level.dimensionType().hasSkyLight();
    }

    // --- Nests

    /** The Swallow Nests within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<SwallowNestBlockEntity> nestsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(SWALLOW_NEST_POI.getKey()), nestPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(nestPos -> level.getBlockEntity(nestPos) instanceof SwallowNestBlockEntity nest ? nest : null)
                .filter(nest -> nest != null)
                .toList();
    }

    /** The nearest Swallow Nest within {@code radius} blocks of {@code pos} with room for a swallow and a roof over it, if any. */
    public static Optional<SwallowNestBlockEntity> nestWithRoomNear(ServerLevel level, BlockPos pos, int radius) {
        return nestsNear(level, pos, radius).stream().filter(nest -> nest.hasRoom() && nest.hasRoof(level)).findFirst();
    }

    /** Whether swallows live in a Swallow Nest within {@code swallowRadius} blocks of {@code pos}: they hunt flies round there. */
    public static boolean livedInNestNear(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        int radius = nestRadius();
        return server.getPoiManager()
                .findAll(type -> type.is(SWALLOW_NEST_POI.getKey()), nestPos -> nestPos.distSqr(pos) <= (double) radius * radius,
                        pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(nestPos -> server.getBlockEntity(nestPos) instanceof SwallowNestBlockEntity nest && nest.residentCount() > 0);
    }

    /** Where swallows fly into (and out of) the nest at {@code nest}, facing {@code facing}: just in front of its rim. */
    public static Vec3 doorOf(BlockPos nest, Direction facing) {
        return Vec3.atCenterOf(nest).add(facing.getStepX() * 0.6, 0.05, facing.getStepZ() * 0.6);
    }

    // --- Swallows coming to live in nests with room

    /**
     * Once a minute on fine days in each level: with {@code swallowArrivalChance}, a wild swallow comes to each Swallow Nest with
     * room and a roof within {@value #ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !isOutTime(level)) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        LongSet seen = new LongOpenHashSet();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) {
                continue;
            }
            for (SwallowNestBlockEntity nest : nestsNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(nest.getBlockPos().asLong()) && nest.hasRoom() && nest.hasRoof(level)
                        && level.getRandom().nextDouble() < chance) {
                    arrive(level, nest, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild swallow sweeps in from over the fields to nest at {@code nest}: it appears up in the air 12 to 20 blocks away and
     * hunts round it until dusk. Returns the swallow, or null if the nest is taken or there's no open sky for it to come from.
     */
    @Nullable
    public static BarnSwallowEntity arrive(ServerLevel level, SwallowNestBlockEntity nest, RandomSource random) {
        if (!nest.hasRoom()) {
            return null;
        }
        BlockPos at = nest.getBlockPos();
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 12 + random.nextInt(9);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 2;
            BlockPos spot = new BlockPos(x, y, z);
            BarnSwallowEntity swallow = ENTITY.get().create(level);
            if (swallow == null) {
                return null;
            }
            swallow.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(swallow) || !level.getFluidState(spot).isEmpty()) {
                swallow.discard();
                continue;
            }
            swallow.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(swallow);
            nest.takeIn(swallow);
            return swallow;
        }
        return null;
    }

    // --- Events

    /** A swallow that dies leaves room in its nest for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BarnSwallowEntity swallow && swallow.level() instanceof ServerLevel) {
            SwallowNestBlockEntity nest = swallow.homeNest();
            if (nest != null) {
                nest.forget(swallow.getUUID());
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), BarnSwallowEntity.createAttributes().build()));
        NeoForge.EVENT_BUS.addListener(BarnSwallows::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BarnSwallows::onLivingDeath);
        Flies.register(modEventBus);
    }
}
