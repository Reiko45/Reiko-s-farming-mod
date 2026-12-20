package io.github.reiko45.reikosfarming.pigeon;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.item.HintedItem;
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
import net.minecraft.world.food.FoodProperties;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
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
 * Pigeons and the Dovecote.
 *
 * <ul>
 *   <li>Pigeons ({@link PigeonEntity}) live wild on cliffs, stony shores and windswept hills, and round villages on the plains:
 *       blue-barred grey like the wild rock dove, chequered, red and now and then white. They walk about pecking, bobbing their
 *       heads, and take wing with a clatter. They breed on seeds and corn kernels.</li>
 *   <li>A {@link DovecoteBlock Dovecote} is a home for up to {@code dovecoteCapacity} pigeons. Pigeons from a spawn egg or bred
 *       nearby, and pigeons without a home, move into one with room; an empty place near a player draws a wild pigeon in now and
 *       then by day ({@code pigeonArrivalChance}).</li>
 *   <li>By day its pigeons fly out to forage within {@code dovecoteRadius} blocks of it, and peck up seeds spilled on the
 *       ground. At dusk, and when it rains, they fly home and roost inside. One carried off further than that flies home by
 *       itself, however far: they're homing pigeons.</li>
 *   <li>Every pigeon that roosts the night leaves Pigeon Guano in the dovecote, and may lay a Pigeon Egg there
 *       ({@code pigeonLayChance}). Eggs left in a dovecote with room hatch into squabs ({@code dovecoteHatchChance}), which stay
 *       in the nest until they're grown. Take the eggs out with an empty hand, and scrape out the guano with a shovel (or let a
 *       hopper underneath take both).</li>
 *   <li>Pigeon Guano is a rich fertilizer: use it on farmland (or a crop) to work Growth fertilizer into the 3x3 round it. It
 *       composts, too. Pigeon Eggs cook and bake like eggs and hatch in an Incubator; Raw Squab roasts.</li>
 * </ul>
 */
public final class Pigeons {
    /** How often wild pigeons may come to a dovecote with room, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player dovecotes are looked over for a wild pigeon to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a pigeon with no home looks for a dovecote with room. */
    public static final int DOVECOTE_SEARCH = 32;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** The soft, throaty "coo-roo-coo". */
    public static final DeferredHolder<SoundEvent, SoundEvent> PIGEON_COO = sound("entity.pigeon.ambient");
    /** The clatter of wings as it takes off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PIGEON_TAKEOFF = sound("entity.pigeon.takeoff");
    public static final DeferredHolder<SoundEvent, SoundEvent> PIGEON_HURT = sound("entity.pigeon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PIGEON_DEATH = sound("entity.pigeon.death");

    public static final DeferredHolder<EntityType<?>, EntityType<PigeonEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("pigeon", () -> EntityType.Builder.of(PigeonEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.5F)
                    .eyeHeight(0.42F)
                    .clientTrackingRange(10)
                    .build("pigeon"));

    /** A blue bar's slate grey and its green neck. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("pigeon_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8C93A3, 0x4E8068, new Item.Properties()));

    // --- The Dovecote

    public static final DeferredBlock<DovecoteBlock> DOVECOTE = ModRegistries.BLOCKS.register("dovecote",
            () -> new DovecoteBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DOVECOTE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DOVECOTE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DovecoteBlockEntity>> DOVECOTE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("dovecote",
                    () -> BlockEntityType.Builder.of(DovecoteBlockEntity::new, DOVECOTE.get()).build(null));
    /** So pigeons find the dovecotes round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> DOVECOTE_POI = ModRegistries.POI_TYPES.register("dovecote",
            () -> new PoiType(ImmutableSet.copyOf(DOVECOTE.get().getStateDefinition().getPossibleStates()), 0, 1));

    // --- Items

    /** A small, glossy white egg. */
    public static final DeferredItem<Item> PIGEON_EGG = ModRegistries.ITEMS.register("pigeon_egg",
            () -> new HintedItem(new Item.Properties().stacksTo(16)));
    /** A young pigeon's tender, dark meat. */
    public static final DeferredItem<Item> RAW_SQUAB = ModRegistries.ITEMS.registerSimpleItem("raw_squab",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> ROAST_SQUAB = ModRegistries.ITEMS.registerSimpleItem("roast_squab",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.75F).build()));
    /** What collects under the roosts: a rich fertilizer (see {@link GuanoItem}). */
    public static final DeferredItem<GuanoItem> PIGEON_GUANO = ModRegistries.ITEMS.register("pigeon_guano",
            () -> new GuanoItem(new Item.Properties()));

    // --- Tags

    /** What pigeons eat, breed on and follow, and peck up off the ground: seeds and corn. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("pigeon_food"));
    /** Biomes pigeons live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_pigeons"));
    /** What wild pigeons spawn on: grass, as other animals do, and the bare rock and gravel of the cliffs they nest on. */
    public static final TagKey<Block> SPAWNS_ON = BlockTags.create(ReikosFarming.id("pigeons_spawnable_on"));

    /** The spawn egg goes with the other animals'; the dovecote with the coop's blocks; the eggs, meat and guano with the goods. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(DOVECOTE_ITEM);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(PIGEON_EGG, RAW_SQUAB, ROAST_SQUAB, PIGEON_GUANO);

    private Pigeons() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int capacity() {
        return Config.SPEC.isLoaded() ? Config.DOVECOTE_CAPACITY.get() : Config.DOVECOTE_CAPACITY.getDefault();
    }

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.DOVECOTE_RADIUS.get() : Config.DOVECOTE_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.PIGEON_ARRIVAL_CHANCE.get() : Config.PIGEON_ARRIVAL_CHANCE.getDefault();
    }

    public static double layChance() {
        return Config.SPEC.isLoaded() ? Config.PIGEON_LAY_CHANCE.get() : Config.PIGEON_LAY_CHANCE.getDefault();
    }

    public static double hatchChance() {
        return Config.SPEC.isLoaded() ? Config.DOVECOTE_HATCH_CHANCE.get() : Config.DOVECOTE_HATCH_CHANCE.getDefault();
    }

    // --- Day and night

    /** Whether it's night in {@code level}: pigeons roost then, and roosting the night is what fills a dovecote. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    /** Whether pigeons stay home now: through the night, and while it rains. */
    public static boolean isRoostTime(Level level) {
        return isNight(level) || level.isRaining();
    }

    // --- Dovecotes

    /** The Dovecotes within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<DovecoteBlockEntity> dovecotesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(DOVECOTE_POI.getKey()), at -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(at -> level.getBlockEntity(at) instanceof DovecoteBlockEntity dovecote ? dovecote : null)
                .filter(dovecote -> dovecote != null)
                .toList();
    }

    /** The nearest Dovecote within {@code radius} blocks of {@code pos} with room for another pigeon, if any. */
    public static Optional<DovecoteBlockEntity> dovecoteWithRoom(ServerLevel level, BlockPos pos, int radius) {
        return dovecotesNear(level, pos, radius).stream().filter(DovecoteBlockEntity::hasRoom).findFirst();
    }

    /** Where a pigeon comes out of (and goes into) {@code dovecote} on its {@code side}: just off the hole, on the ledge. */
    public static Vec3 doorOf(BlockPos dovecote, Direction side) {
        return Vec3.atCenterOf(dovecote).add(side.getStepX() * 0.85, -0.1, side.getStepZ() * 0.85);
    }

    // --- Wild pigeons moving in

    /**
     * Once a minute by day in each level: with {@code pigeonArrivalChance}, a wild pigeon comes to each Dovecote with room within
     * {@value #ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || isRoostTime(level)) {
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
            for (DovecoteBlockEntity dovecote : dovecotesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(dovecote.getBlockPos().asLong()) && dovecote.hasRoom() && level.getRandom().nextDouble() < chance) {
                    arrive(level, dovecote, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild pigeon flies in from off over the fields to live in {@code dovecote}: it appears up in the air 12 to 20 blocks away
     * and comes down to forage round it. Returns the pigeon, or null if the dovecote is full or there's no open sky to come from.
     */
    @Nullable
    public static PigeonEntity arrive(ServerLevel level, DovecoteBlockEntity dovecote, RandomSource random) {
        if (!dovecote.hasRoom()) {
            return null;
        }
        BlockPos at = dovecote.getBlockPos();
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 12 + random.nextInt(9);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = Math.max(at.getY() + 3, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3);
            BlockPos spot = new BlockPos(x, y, z);
            PigeonEntity pigeon = ENTITY.get().create(level);
            if (pigeon == null) {
                return null;
            }
            pigeon.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(pigeon) || !level.getFluidState(spot).isEmpty()) {
                pigeon.discard();
                continue;
            }
            pigeon.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(pigeon);
            dovecote.takeIn(pigeon);
            return pigeon;
        }
        return null;
    }

    // --- Events

    /** A pigeon that dies leaves its place in the dovecote for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof PigeonEntity pigeon && pigeon.level() instanceof ServerLevel) {
            DovecoteBlockEntity dovecote = pigeon.homeDovecote();
            if (dovecote != null) {
                dovecote.forget(pigeon.getUUID());
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PigeonEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        PigeonEntity::checkPigeonSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Pigeons::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Pigeons::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Pigeons::onLivingDeath);
    }

    /** Hoppers and pipes take the eggs and the guano out of a dovecote. */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, DOVECOTE_BLOCK_ENTITY.get(), (dovecote, side) -> dovecote.getItemHandler());
    }
}
