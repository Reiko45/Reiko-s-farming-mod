package io.github.reiko45.reikosfarming.kingfisher;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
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
 * Kingfishers: bright little birds that dive for minnows.
 *
 * <ul>
 *   <li>They live wild along rivers and in swamps ({@link KingfisherEntity}), belted ones and common ones.</li>
 *   <li>A {@link KingfisherPerchBlock Kingfisher Perch} by the water near a player draws one in now and then by day
 *       ({@code kingfisherArrivalChance} a minute), up to {@value #MAX_BIRDS} to a perch.</li>
 *   <li>They only take minnows, never the fish in your pond. They show you where the fish are: with a bobber in the water within
 *       {@value #FISHING_REACH} blocks of a perch with a kingfisher, fish come to it faster ({@code kingfisherFishingBonus}).</li>
 * </ul>
 */
public final class Kingfishers {
    /** How often a kingfisher may come to a perch, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player perches are looked over for one to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a kingfisher without a perch looks for one, and how far one with a perch goes from it. */
    public static final int PERCH_SEARCH = 24;
    public static final int RANGE = 16;
    /** Kingfishers to a perch: a pair. */
    public static final int MAX_BIRDS = 2;
    /** How much open water there has to be near a perch, and how near. */
    public static final int WATER_NEEDED = 6;
    public static final int WATER_REACH = 4;
    /** How close to a lived-in perch a bobber gets bites faster, in blocks. */
    public static final int FISHING_REACH = 8;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A belted kingfisher's long, dry rattle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RATTLE = sound("entity.kingfisher.rattle");
    /** A common kingfisher's thin, high whistle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WHISTLE = sound("entity.kingfisher.whistle");
    /** A small, sharp splash. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DIVE = sound("entity.kingfisher.dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.kingfisher.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.kingfisher.death");

    // --- The bird

    public static final DeferredHolder<EntityType<?>, EntityType<KingfisherEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("kingfisher", () -> EntityType.Builder.of(KingfisherEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.45F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8)
                    .build("kingfisher"));

    /** A common kingfisher's bright blue and orange. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("kingfisher_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x1F7FB8, 0xE8842C, new Item.Properties()));

    // --- The perch

    public static final DeferredBlock<KingfisherPerchBlock> PERCH = ModRegistries.BLOCKS.register("kingfisher_perch",
            () -> new KingfisherPerchBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> PERCH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(PERCH);
    /** So kingfishers (and bobbers) find the perches round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> PERCH_POI = ModRegistries.POI_TYPES.register("kingfisher_perch",
            () -> new PoiType(ImmutableSet.copyOf(PERCH.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(PERCH_ITEM);

    /** Biomes kingfishers live wild in: rivers and swamps. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_kingfishers"));

    private Kingfishers() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.KINGFISHER_ARRIVAL_CHANCE.get() : Config.KINGFISHER_ARRIVAL_CHANCE.getDefault();
    }

    public static double catchChance() {
        return Config.SPEC.isLoaded() ? Config.KINGFISHER_CATCH_CHANCE.get() : Config.KINGFISHER_CATCH_CHANCE.getDefault();
    }

    public static double fishingBonus() {
        return Config.SPEC.isLoaded() ? Config.KINGFISHER_FISHING_BONUS.get() : Config.KINGFISHER_FISHING_BONUS.getDefault();
    }

    // --- Perches

    /** Whether the perch at {@code pos} has water to fish: {@value #WATER_NEEDED} blocks of it within {@value #WATER_REACH}, level with it or below. */
    public static boolean isOverWater(ServerLevel level, BlockPos pos) {
        return Shores.openWaterNear(level, pos, WATER_REACH, WATER_REACH) >= WATER_NEEDED;
    }

    /** The kingfishers that live at the perch at {@code perch}. */
    public static List<KingfisherEntity> residents(ServerLevel level, BlockPos perch) {
        return level.getEntitiesOfClass(KingfisherEntity.class, new AABB(perch).inflate(RANGE + 8.0),
                bird -> bird.isAlive() && perch.equals(bird.getHome()));
    }

    /** {@code bird} makes its home at {@code perch}, if there's room and water to fish. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos perch, KingfisherEntity bird) {
        List<KingfisherEntity> residents = residents(level, perch);
        if (residents.size() >= MAX_BIRDS || !isOverWater(level, perch)) {
            return false;
        }
        bird.setHome(perch, residents.stream().anyMatch(other -> other.getSeat() == 0) ? 1 : 0);
        return true;
    }

    /** Once a minute by day: with {@code kingfisherArrivalChance}, a wild kingfisher comes to each perch with room near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || level.isNight()
                || arrivalChance() <= 0.0) {
            return;
        }
        Shores.eachNearPlayers(level, PERCH_POI.getKey(), ARRIVAL_REACH, perch -> {
            if (level.getRandom().nextDouble() < arrivalChance()) {
                arrive(level, perch, level.getRandom());
            }
        });
    }

    /**
     * A wild kingfisher flies in to live at the perch at {@code perch}, from 8 to 14 blocks off. A second one is of the first's kind,
     * and makes a pair with it. Returns it, or null if there's no room or no water there, or nowhere for it to come from.
     */
    @Nullable
    public static KingfisherEntity arrive(ServerLevel level, BlockPos perch, RandomSource random) {
        List<KingfisherEntity> residents = residents(level, perch);
        if (residents.size() >= MAX_BIRDS || !isOverWater(level, perch)) {
            return null;
        }
        for (int tries = 0; tries < 12; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 8.0 + random.nextDouble() * 6.0;
            Vec3 from = Vec3.atCenterOf(perch).add(Mth.cos(angle) * distance, 3.0 + random.nextInt(3), Mth.sin(angle) * distance);
            KingfisherEntity bird = ENTITY.get().create(level);
            if (bird == null) {
                return null;
            }
            bird.moveTo(from.x, from.y, from.z, random.nextFloat() * 360.0F, 0.0F);
            if (!level.isLoaded(BlockPos.containing(from)) || !level.noCollision(bird) || level.containsAnyLiquid(bird.getBoundingBox())) {
                bird.discard();
                continue;
            }
            bird.finalizeSpawn(level, level.getCurrentDifficultyAt(perch), MobSpawnType.EVENT, null);
            if (!residents.isEmpty()) {
                bird.setKind(residents.getFirst().getKind());
                bird.setFemale(!residents.getFirst().isFemale());
            }
            level.addFreshEntity(bird);
            takeIn(level, perch, bird);
            return bird;
        }
        return null;
    }

    // --- Fishing by a kingfisher's perch

    /** Whether a kingfisher shows the fish to a bobber at {@code pos}: there's a perch with one living at it within {@value #FISHING_REACH} blocks. */
    public static boolean isGoodFishing(ServerLevel level, BlockPos pos) {
        for (BlockPos perch : Shores.blocksNear(level, PERCH_POI.getKey(), pos, FISHING_REACH)) {
            if (!residents(level, perch).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** Whether the wait for a fish at {@code hook} is a tick shorter this time ({@code kingfisherFishingBonus} of the ticks, by a perch). */
    public static boolean hurriesBite(FishingHook hook) {
        double bonus = fishingBonus();
        return bonus > 0.0 && hook.level() instanceof ServerLevel level && level.getRandom().nextDouble() < bonus
                && isGoodFishing(level, hook.blockPosition());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), KingfisherEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING,
                        KingfisherEntity::checkKingfisherSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Kingfishers::onLevelTick);
    }
}
