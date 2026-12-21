package io.github.reiko45.reikosfarming.hedgehog;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigfarm.Litters;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Hedgehogs: the garden's night shift, out after dark eating the slugs and beetles off the vegetable beds.
 *
 * <ul>
 *   <li>A few hedgehogs ({@link HedgehogEntity}) live wild in plains, meadows and woods, most of them brown, some darker, and
 *       now and then a pale, cream-spined blonde one. By day they sleep, curled up under a hedge, a bush or the leaves; at dusk
 *       they wake and go snuffling about.</li>
 *   <li>At night a hedgehog looks for crops with pests on them within {@code hedgehogRadius} blocks of its home (or of itself,
 *       with none), trundles over and eats the bugs off them, up to {@code hedgehogAppetite} crops a night. It leaves the crop,
 *       and blight, alone.</li>
 *   <li>A {@link HedgehogHouseBlock Hedgehog House}, bedded with leaves or straw, is a home for one. Its hedgehog sleeps inside
 *       by day (it isn't in the world then), comes out at dusk to forage round the house and goes back in at dawn, using up a
 *       little bedding each day. An empty, bedded house near a player draws in a wild hedgehog now and then at night
 *       ({@code hedgehogArrivalChance} a minute) where it rains; a homeless hedgehog moves into one by itself. While a hedgehog
 *       lives there, pests about to settle on crops within {@code hedgehogRadius} of the house at night are eaten first
 *       {@code hedgehogGuardChance} of the time.</li>
 *   <li>Startled, by a dog, cat, fox or wolf close by, a player sprinting past or a blow, a hedgehog huffs and rolls up into
 *       a ball of spines: it can't be moved to uncurl, takes a quarter of the harm from a blow, and pricks whoever hits it.</li>
 *   <li>They breed on earthworms and eggs, and have a litter of two or three hoglets (three or four with a bedded house),
 *       who sleep in their mother's house until they're grown and go off to find their own. Never give one milk.</li>
 * </ul>
 */
public final class Hedgehogs {
    /** How often a wild hedgehog may come to an empty house, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player empty houses are looked over for a hedgehog to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless hedgehog looks for an empty, bedded house to move into. */
    public static final int HOUSE_SEARCH = 24;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its snuffling and little grunts as it noses about. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNUFFLE = sound("entity.hedgehog.snuffle");
    /** The sharp huff and pop it gives as it rolls up. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HUFF = sound("entity.hedgehog.huff");
    /** A beetle going down: a quick, wet crunching. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CRUNCH = sound("entity.hedgehog.crunch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.hedgehog.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.hedgehog.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<HedgehogEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("hedgehog", () -> EntityType.Builder.of(HedgehogEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.4F)
                    .eyeHeight(0.25F)
                    .clientTrackingRange(8)
                    .build("hedgehog"));

    /** A brown hedgehog's dark, cream-tipped spines. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("hedgehog_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x5A4331, 0xD9C6A2, new Item.Properties()));

    // --- The house

    public static final DeferredBlock<HedgehogHouseBlock> HOUSE = ModRegistries.BLOCKS.register("hedgehog_house",
            () -> new HedgehogHouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.PODZOL)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> HOUSE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HOUSE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HedgehogHouseBlockEntity>> HOUSE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("hedgehog_house",
                    () -> BlockEntityType.Builder.of(HedgehogHouseBlockEntity::new, HOUSE.get()).build(null));
    /** So hedgehogs and crops find the houses round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> HOUSE_POI = ModRegistries.POI_TYPES.register("hedgehog_house",
            () -> new PoiType(ImmutableSet.copyOf(HOUSE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The spawn egg, after the barn owl's: the other night hunter. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Hedgehog House, after the Owl Box. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(HOUSE_ITEM);

    // --- Tags

    /** What hedgehogs eat and breed on: earthworms and eggs. (Never milk or bread.) */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("hedgehog_food"));
    /** What beds a Hedgehog House: leaves, and straw (wheat, and bales worth nine). */
    public static final TagKey<Item> BEDDING = ItemTags.create(ReikosFarming.id("hedgehog_bedding"));
    /** What a homeless hedgehog beds down under, or beside, by day: leaves, hedges, bushes, ferns and long grass, bales. */
    public static final TagKey<Block> COVER = BlockTags.create(ReikosFarming.id("hedgehog_cover"));
    /** What makes a hedgehog roll up when it comes close: dogs, cats, foxes, wolves, ferrets, bears. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("hedgehog_threats"));
    /** Biomes hedgehogs live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_hedgehogs"));

    /** True while this class adds a hoglet to a litter, so that hoglet doesn't bring a litter of its own. */
    private static boolean addingHoglet;

    private Hedgehogs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.HEDGEHOG_RADIUS.get() : Config.HEDGEHOG_RADIUS.getDefault();
    }

    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.HEDGEHOG_APPETITE.get() : Config.HEDGEHOG_APPETITE.getDefault();
    }

    public static double guardChance() {
        return Config.SPEC.isLoaded() ? Config.HEDGEHOG_GUARD_CHANCE.get() : Config.HEDGEHOG_GUARD_CHANCE.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.HEDGEHOG_ARRIVAL_CHANCE.get() : Config.HEDGEHOG_ARRIVAL_CHANCE.getDefault();
    }

    // --- Night and day

    /** Whether it's night in {@code level}: when hedgehogs are out. Never in a dimension without days. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    /**
     * Which night it is, counting from the world's first: the count moves on at each dusk, so the day after a night still
     * counts as that night. A hedgehog's appetite starts afresh each night, and its house's bedding goes down once a night.
     */
    public static long nightOf(Level level) {
        return Math.floorDiv(level.getDayTime() + 12000L, 24000L);
    }

    // --- Houses

    /** The Hedgehog Houses within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<HedgehogHouseBlockEntity> housesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(HOUSE_POI.getKey()), housePos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(housePos -> level.getBlockEntity(housePos) instanceof HedgehogHouseBlockEntity house ? house : null)
                .filter(house -> house != null)
                .toList();
    }

    /** The nearest bedded Hedgehog House within {@code radius} blocks of {@code pos} that no hedgehog lives in, if any. */
    public static Optional<HedgehogHouseBlockEntity> emptyHouseNear(ServerLevel level, BlockPos pos, int radius) {
        return housesNear(level, pos, radius).stream().filter(HedgehogHouseBlockEntity::isVacant).findFirst();
    }

    /** Whether a hedgehog lives in a Hedgehog House within {@code hedgehogRadius} blocks of {@code pos}. */
    public static boolean livedInHouseNear(ServerLevel level, BlockPos pos) {
        int radius = radius();
        return housesNear(level, pos, radius).stream().anyMatch(house -> house.hasResident()
                && house.getBlockPos().distSqr(pos) <= (double) radius * radius);
    }

    /**
     * Whether, at night, a hedgehog from a house nearby eats the slugs and beetles about to settle on the crop at {@code pos}
     * this time. Only rolls when there's a lived-in house in reach, so crops far from any see the same luck as before.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = guardChance();
        return chance > 0.0 && isNight(level) && livedInHouseNear(level, pos) && random.nextDouble() < chance;
    }

    /** Where a hedgehog comes out of (and goes into) {@code house}: on the ground just in front of its tunnel. */
    public static Vec3 doorOf(BlockPos house, Direction facing) {
        return Vec3.atBottomCenterOf(house).add(facing.getStepX() * 0.9, 0.0, facing.getStepZ() * 0.9);
    }

    // --- Hedgehogs coming to live in empty houses

    /**
     * Once a minute at night in each level: with {@code hedgehogArrivalChance}, a wild hedgehog comes to each empty, bedded
     * house within {@value #ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !isNight(level)) {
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
            for (HedgehogHouseBlockEntity house : housesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(house.getBlockPos().asLong()) && house.isVacant() && level.getRandom().nextDouble() < chance) {
                    arrive(level, house, level.getRandom());
                }
            }
        }
    }

    /** Whether hedgehogs live round {@code pos}: somewhere it rains, not in the desert or the snow. */
    public static boolean suitsHedgehogs(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).value().getPrecipitationAt(pos) == Biome.Precipitation.RAIN;
    }

    /**
     * A wild hedgehog wanders in from the hedges to live in {@code house}: it appears on the ground 8 to 14 blocks away and
     * makes for the house. Returns it, or null if the house is taken or unbedded, the climate's wrong, or there's no ground
     * for it to come from.
     */
    @Nullable
    public static HedgehogEntity arrive(ServerLevel level, HedgehogHouseBlockEntity house, RandomSource random) {
        BlockPos at = house.getBlockPos();
        if (!house.isVacant() || !suitsHedgehogs(level, at)) {
            return null;
        }
        for (int tries = 0; tries < 10; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 8 + random.nextInt(7);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (Math.abs(y - at.getY()) > 6 || !level.getFluidState(spot).isEmpty()
                    || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) {
                continue;
            }
            HedgehogEntity hedgehog = ENTITY.get().create(level);
            if (hedgehog == null) {
                return null;
            }
            hedgehog.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(hedgehog)) {
                hedgehog.discard();
                continue;
            }
            hedgehog.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(hedgehog);
            house.takeIn(hedgehog);
            return hedgehog;
        }
        return null;
    }

    // --- Litters

    /**
     * How many more hoglets than the one come with it: one or two, and one more when either parent lives in a bedded house.
     * So a litter is two to four.
     */
    public static int extraHoglets(HedgehogEntity mother, HedgehogEntity father, RandomSource random) {
        int extra = 1 + random.nextInt(2);
        if (mother.hasBeddedHouse() || father.hasBeddedHouse()) {
            extra++;
        }
        return extra;
    }

    /** When two hedgehogs have a hoglet, the rest of the litter comes with it, each through its own event. */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (addingHoglet || event.isCanceled() || !(event.getChild() instanceof HedgehogEntity)
                || !(event.getParentA() instanceof HedgehogEntity mother) || !(event.getParentB() instanceof HedgehogEntity father)
                || !(mother.level() instanceof ServerLevel level)) {
            return;
        }
        int extra = extraHoglets(mother, father, level.getRandom());
        addingHoglet = true;
        try {
            for (int i = 0; i < extra; i++) {
                Litters.addBaby(level, mother, father);
            }
        } finally {
            addingHoglet = false;
        }
    }

    // --- Events

    /** A hedgehog that dies leaves its house empty for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof HedgehogEntity hedgehog && hedgehog.level() instanceof ServerLevel) {
            HedgehogHouseBlockEntity house = hedgehog.homeHouse();
            if (house != null && house.isHomeOf(hedgehog)) {
                house.forgetResident();
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), HedgehogEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Hedgehogs::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Hedgehogs::onLivingDeath);
        // Last, once the first hoglet has had everything else's say: then the rest of the litter goes through the same.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Hedgehogs::onBabySpawn);
    }
}
