package io.github.reiko45.reikosfarming.bat;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Bat houses: a colony of little brown bats to keep the bugs off the crops at night.
 *
 * <ul>
 *   <li>A {@link BatHouseBlock Bat House} is a tall, flat wooden box with an open bottom, for a colony of up to
 *       {@value BatHouseBlockEntity#MAX_BATS} {@link BrownBatEntity brown bats}. Hung up high with open air under it (two blocks
 *       clear below), an empty or half-empty one near a player draws a wild bat in now and then at night
 *       ({@code batArrivalChance} a minute); a bat from a spawn egg, or one whose house is gone, moves into the nearest one with
 *       room by itself.</li>
 *   <li>By day the bats roost inside, out of the world. At dusk they drop out of the bottom one after another and hunt over
 *       the fields within {@code batHouseRadius} blocks: each flies to crops with pests on them and eats the bugs. Bugs that
 *       would settle on a crop within reach at night are eaten first {@code batPestChance} of the time. At dawn they go back
 *       in.</li>
 *   <li>Each bat that comes home from a night's hunting leaves Bat Guano in the house, and one that ate crop pests leaves more.
 *       Bat Guano is a strong fertilizer: Yield fertilizer, worked into the 5×5 of farmland round where it's used.</li>
 *   <li>Now and then, in the morning, a house with two or more bats has a pup, and the colony grows.</li>
 * </ul>
 */
public final class BatHouses {
    /** How often a wild bat may come to a house with room, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player houses are looked over for a bat to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless bat looks for a house with room to move into. */
    public static final int HOUSE_SEARCH = 32;
    /** How many blocks of open air a Bat House needs under it for bats to move in: bats like their house hung up high. */
    public static final int CLEAR_DROP = 2;

    public static final DeferredHolder<EntityType<?>, EntityType<BrownBatEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("brown_bat", () -> EntityType.Builder.of(BrownBatEntity::new, MobCategory.CREATURE)
                    .sized(0.5F, 0.9F)
                    .eyeHeight(0.45F)
                    .clientTrackingRange(8)
                    .build("brown_bat"));

    /** Warm brown fur and dark wings. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("brown_bat_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8A5A36, 0x2E2220, new Item.Properties()));

    public static final DeferredBlock<BatHouseBlock> BAT_HOUSE = ModRegistries.BLOCKS.register("bat_house",
            () -> new BatHouseBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> BAT_HOUSE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAT_HOUSE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BatHouseBlockEntity>> BAT_HOUSE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bat_house",
                    () -> BlockEntityType.Builder.of(BatHouseBlockEntity::new, BAT_HOUSE.get()).build(null));
    /** So bats and crops find the houses round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> BAT_HOUSE_POI = ModRegistries.POI_TYPES.register("bat_house",
            () -> new PoiType(ImmutableSet.copyOf(BAT_HOUSE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** What a colony of bats leaves under its roost: a strong fertilizer. */
    public static final DeferredItem<BatGuanoItem> BAT_GUANO = ModRegistries.ITEMS.register("bat_guano",
            () -> new BatGuanoItem(new Item.Properties()));

    /** The spawn egg, after the barn owl's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Bat House and its guano, after the Owl Box and its pellets. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BAT_HOUSE_ITEM, BAT_GUANO);

    private BatHouses() {
    }

    // --- Config

    public static int houseRadius() {
        return Config.SPEC.isLoaded() ? Config.BAT_HOUSE_RADIUS.get() : Config.BAT_HOUSE_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.BAT_ARRIVAL_CHANCE.get() : Config.BAT_ARRIVAL_CHANCE.getDefault();
    }

    public static double pestChance() {
        return Config.SPEC.isLoaded() ? Config.BAT_PEST_CHANCE.get() : Config.BAT_PEST_CHANCE.getDefault();
    }

    // --- Night and day

    /** Whether it's night in {@code level}: when bats are out hunting. Never in a dimension without days. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    // --- Houses

    /** The Bat Houses within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BatHouseBlockEntity> housesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(BAT_HOUSE_POI.getKey()), housePos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(housePos -> level.getBlockEntity(housePos) instanceof BatHouseBlockEntity house ? house : null)
                .filter(house -> house != null)
                .toList();
    }

    /** The nearest Bat House within {@code radius} blocks of {@code pos} that has room for another bat and is hung well, if any. */
    public static Optional<BatHouseBlockEntity> houseWithRoomNear(ServerLevel level, BlockPos pos, int radius) {
        return housesNear(level, pos, radius).stream().filter(house -> house.hasRoom() && house.isHungHigh(level)).findFirst();
    }

    /** Whether bats live in a Bat House within {@code batHouseRadius} blocks of {@code pos}: they hunt round there at night. */
    public static boolean livedInHouseNear(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        int radius = houseRadius();
        return server.getPoiManager()
                .findAll(type -> type.is(BAT_HOUSE_POI.getKey()), housePos -> housePos.distSqr(pos) <= (double) radius * radius,
                        pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(housePos -> server.getBlockEntity(housePos) instanceof BatHouseBlockEntity house && house.colonySize() > 0);
    }

    /** Whether bats keep watch over the crops at {@code pos} now: at night, with a colony living in a house within reach. */
    public static boolean watchOver(Level level, BlockPos pos) {
        return isNight(level) && livedInHouseNear(level, pos);
    }

    /**
     * Whether bats from a Bat House nearby eat the bugs at {@code pos} this time: at night, within reach of a lived-in house,
     * {@code batPestChance} of the time.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = pestChance();
        // Only roll when there are bats about, so crops far from any house see the same luck as before.
        return chance > 0 && watchOver(level, pos) && random.nextDouble() < chance;
    }

    /** Where bats come out of (and go into) the house at {@code house}: the open air just under its open bottom. */
    public static Vec3 doorOf(BlockPos house) {
        return Vec3.atCenterOf(house.below());
    }

    // --- Bats coming to live in houses with room

    /**
     * Once a minute at night in each level: with {@code batArrivalChance}, a wild bat comes to each Bat House with room within
     * {@value #ARRIVAL_REACH} blocks of a player.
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
            for (BatHouseBlockEntity house : housesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(house.getBlockPos().asLong()) && house.hasRoom() && house.isHungHigh(level)
                        && level.getRandom().nextDouble() < chance) {
                    arrive(level, house, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild bat flutters in from the dark to live in {@code house}: it appears up in the air 12 to 20 blocks away, joins the
     * colony and hunts round it until dawn. Returns the bat, or null if the house is full or there's no open air for it to come
     * from.
     */
    @Nullable
    public static BrownBatEntity arrive(ServerLevel level, BatHouseBlockEntity house, RandomSource random) {
        if (!house.hasRoom()) {
            return null;
        }
        BlockPos at = house.getBlockPos();
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 12 + random.nextInt(9);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = Math.max(at.getY(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3);
            BlockPos spot = new BlockPos(x, y, z);
            BrownBatEntity bat = ENTITY.get().create(level);
            if (bat == null) {
                return null;
            }
            bat.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(bat) || !level.getFluidState(spot).isEmpty()) {
                bat.discard();
                continue;
            }
            bat.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            bat.setResting(false);
            level.addFreshEntity(bat);
            house.takeIn(bat);
            return bat;
        }
        return null;
    }

    // --- Events

    /** A bat that dies leaves room in its house for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BrownBatEntity bat && bat.level() instanceof ServerLevel) {
            BatHouseBlockEntity house = bat.homeHouse();
            if (house != null) {
                house.forget(bat.getUUID());
            }
        }
    }

    /** Hoppers and pipes take the guano out of a house. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BAT_HOUSE_BLOCK_ENTITY.get(), (house, side) -> house.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), Bat.createAttributes().build()));
        modEventBus.addListener(BatHouses::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(BatHouses::onLevelTick);
        NeoForge.EVENT_BUS.addListener(BatHouses::onLivingDeath);
    }
}
