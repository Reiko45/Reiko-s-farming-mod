package io.github.reiko45.reikosfarming.heron;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity;
import io.github.reiko45.reikosfarming.pond.FishPonds;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Herons: tall grey and white fishers that wade in rivers, swamps and ponds.
 *
 * <ul>
 *   <li>A heron ({@link HeronEntity}) stands in the shallows and spears cod, salmon and other fish that swim past. It takes mice
 *       on land, too. It never touches a fish with a name, fry or koi.</li>
 *   <li>A Fish Feeder's pond is an easy meal: now and then by day one flies in to a well-stocked pond near a player
 *       ({@code heronVisitChance} a minute) and helps itself to a fish every few minutes, but never leaves fewer than
 *       {@value #POND_KEEPS} grown fish of a kind. Turn it off with {@code heronRaidFishPonds}.</li>
 *   <li>A {@link HeronDecoyBlock Heron Decoy} keeps herons {@code heronDecoyRadius} blocks off.</li>
 *   <li>Herons are wary: one flies off when you come within {@code heronFlushRadius} blocks, unless you crouch or hold a fish.
 *       Hand-fed, it trusts you. They breed on raw fish.</li>
 * </ul>
 */
public final class Herons {
    /** How often a heron may come to a fish pond, in ticks. */
    public static final int VISIT_INTERVAL = 1200;
    /** How far round each player fish ponds are looked over for a heron to come to. */
    public static final int VISIT_REACH = 48;
    /** A heron never leaves a Fish Feeder's pond with fewer grown fish of a kind than this. */
    public static final int POND_KEEPS = 4;
    /** One heron at a time: none comes to a pond with another this near. */
    public static final double HERON_SPACING = 32.0;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A harsh, rasping "fraaank". */
    public static final DeferredHolder<SoundEvent, SoundEvent> CROAK = sound("entity.heron.croak");
    /** Its bill snapping shut in the water. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BILL_SNAP = sound("entity.heron.bill_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.heron.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.heron.death");

    // --- The bird

    public static final DeferredHolder<EntityType<?>, EntityType<HeronEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("heron", () -> EntityType.Builder.of(HeronEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.5F)
                    .eyeHeight(1.35F)
                    .clientTrackingRange(10)
                    .build("heron"));

    /** A great blue heron's slate blue, and its yellow bill. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("heron_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x6C7F94, 0xD9A441, new Item.Properties()));

    // --- The decoy

    public static final DeferredBlock<HeronDecoyBlock> DECOY = ModRegistries.BLOCKS.register("heron_decoy",
            () -> new HeronDecoyBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DECOY_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DECOY);
    /** So herons see the decoys round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> DECOY_POI = ModRegistries.POI_TYPES.register("heron_decoy",
            () -> new PoiType(ImmutableSet.copyOf(DECOY.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(DECOY_ITEM);

    // --- Tags

    /** What a heron spears: fish (but not koi), and mice. */
    public static final TagKey<EntityType<?>> PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("heron_prey"));
    /** Biomes herons live wild in: rivers and swamps. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_herons"));

    private Herons() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static boolean raidFishPonds() {
        return Config.SPEC.isLoaded() ? Config.HERON_RAID_FISH_PONDS.get() : Config.HERON_RAID_FISH_PONDS.getDefault();
    }

    public static int decoyRadius() {
        return Config.SPEC.isLoaded() ? Config.HERON_DECOY_RADIUS.get() : Config.HERON_DECOY_RADIUS.getDefault();
    }

    public static int flushRadius() {
        return Config.SPEC.isLoaded() ? Config.HERON_FLUSH_RADIUS.get() : Config.HERON_FLUSH_RADIUS.getDefault();
    }

    public static double visitChance() {
        return Config.SPEC.isLoaded() ? Config.HERON_VISIT_CHANCE.get() : Config.HERON_VISIT_CHANCE.getDefault();
    }

    // --- Fish, and mice

    /**
     * Whether a heron may spear {@code prey} ({@link #PREY}): never one with a name, never fry, and from a Fish Feeder's pond only
     * while {@code heronRaidFishPonds} is on and more than {@value #POND_KEEPS} grown fish of its kind are in it.
     */
    public static boolean isPrey(Entity prey) {
        if (!prey.isAlive() || !prey.getType().is(PREY) || prey.hasCustomName() || !(prey.level() instanceof ServerLevel level)
                || !(prey instanceof Mob mob)) {
            return false;
        }
        if (!prey.isInWater()) {
            return prey.getType() == Mice.ENTITY.get();
        }
        if (PondFishing.isFry(mob)) {
            return false;
        }
        Optional<FishFeederBlockEntity> feeder = PondFishing.feederCovering(level, prey.position());
        return feeder.isEmpty() || raidFishPonds() && grownOfKind(level, feeder.get().reach(), prey.getType()) > POND_KEEPS;
    }

    private static int grownOfKind(ServerLevel level, AABB pond, EntityType<?> kind) {
        return (int) PondFishing.fishIn(level, pond).stream().filter(fish -> fish.getType() == kind && !PondFishing.isFry(fish)).count();
    }

    /** What a heron has in its bill once it spears {@code prey}. Nothing to show for a mouse: it's gone in a gulp. */
    public static ItemStack catchOf(Entity prey) {
        return prey.getType() == Mice.ENTITY.get() ? ItemStack.EMPTY : Otters.catchOf(prey);
    }

    public static boolean isHoldingFish(Player player) {
        return player.getMainHandItem().is(Shores.FISH) || player.getOffhandItem().is(Shores.FISH);
    }

    // --- Decoys

    /** The nearest Heron Decoy keeping herons off {@code pos}, or null. */
    @Nullable
    public static BlockPos decoyNear(ServerLevel level, BlockPos pos) {
        List<BlockPos> decoys = Shores.blocksNear(level, DECOY_POI.getKey(), pos, decoyRadius());
        return decoys.isEmpty() ? null : decoys.getFirst();
    }

    public static boolean isDecoyNear(ServerLevel level, BlockPos pos) {
        return decoyNear(level, pos) != null;
    }

    // --- Herons coming to fish ponds

    /** Once a minute by day: with {@code heronVisitChance}, a heron flies in to each well-stocked fish pond near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % VISIT_INTERVAL != 0 || level.isNight()
                || !raidFishPonds() || visitChance() <= 0.0) {
            return;
        }
        Shores.eachNearPlayers(level, FishPonds.FISH_FEEDER_POI.getKey(), VISIT_REACH, feeder -> {
            if (level.getRandom().nextDouble() < visitChance()) {
                visit(level, feeder, level.getRandom());
            }
        });
    }

    /**
     * A heron flies in to the pond of the Fish Feeder at {@code feederPos}: it appears high up 14 to 20 blocks off and glides down into the
     * shallows. Returns it, or null if there's nothing there for it to take, a decoy keeps it off, another heron's about, or
     * there's nowhere for it to stand.
     */
    @Nullable
    public static HeronEntity visit(ServerLevel level, BlockPos feederPos, RandomSource random) {
        if (!raidFishPonds() || !(level.getBlockEntity(feederPos) instanceof FishFeederBlockEntity feeder)) {
            return null;
        }
        AABB pond = feeder.reach();
        boolean stocked = PondFishing.fishIn(level, pond).stream().anyMatch(Herons::isPrey);
        if (!stocked || !level.getEntitiesOfClass(HeronEntity.class, pond.inflate(HERON_SPACING)).isEmpty()) {
            return null;
        }
        BlockPos spot = Shores.nearest(level, feederPos, 8, 4, at -> pond.contains(Vec3.atCenterOf(at)) && HeronEntity.isFishingSpot(level, at));
        if (spot == null) {
            return null;
        }
        for (int tries = 0; tries < 24; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = 14.0 + random.nextDouble() * 6.0;
            BlockPos from = BlockPos.containing(spot.getX() + Mth.cos(angle) * distance, spot.getY() + 8, spot.getZ() + Mth.sin(angle) * distance);
            if (!level.isPositionEntityTicking(from) || level.getHeight(Heightmap.Types.MOTION_BLOCKING, from.getX(), from.getZ()) >= from.getY()) {
                continue;
            }
            HeronEntity heron = ENTITY.get().create(level);
            if (heron == null) {
                return null;
            }
            heron.moveTo(from.getX() + 0.5, from.getY(), from.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            heron.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(heron);
            heron.visitFor(HeronEntity.VISIT_TIME);
            heron.flyTo(Vec3.atBottomCenterOf(spot), 0.0);
            return heron;
        }
        return null;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), HeronEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        HeronEntity::checkHeronSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Herons::onLevelTick);
    }
}
