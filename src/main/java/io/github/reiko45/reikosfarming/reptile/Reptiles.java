package io.github.reiko45.reikosfarming.reptile;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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
 * Lizards and garden snakes: the cold-blooded help. They need the sun to get going, and then they're about all day.
 *
 * <ul>
 *   <li>A {@link RockPileBlock Rock Pile} in the sun draws them ({@code reptileArrivalChance} a minute on a fine day, but not where
 *       it's cold enough to snow): up to {@value RockPileBlockEntity#LIZARDS} lizards and {@value RockPileBlockEntity#SNAKES} snakes
 *       live in it. They go in at night, in the rain and when they're frightened. First thing, they bask on it, or on any stone in
 *       the sun, till they're warm; a cold one doesn't hunt.</li>
 *   <li>Lizards ({@link LizardEntity}) snap the pests off crops within {@code lizardRadius} blocks, and a pile with lizards in it
 *       keeps some from settling at all ({@code lizardPestChance}). Grabbed, one drops its tail and is gone; it grows another.</li>
 *   <li>Garden snakes ({@link GardenSnakeEntity}) are quite harmless, unless you're a mouse. One living in a pile keeps mice from
 *       moving into the stores within {@code snakeGuardRadius} blocks. Now and then one sheds its skin: hang the
 *       {@link SnakeskinBlock Shed Snakeskin} by a store and the mice think there's a snake about.</li>
 * </ul>
 */
public final class Reptiles {
    public static final int ARRIVAL_INTERVAL = 1200;
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless one looks for a Rock Pile with room, and any one for somewhere to bask. */
    public static final int PILE_SEARCH = 24;
    public static final int BASK_SEARCH = 10;
    /** How near a store a Shed Snakeskin must hang to scare its mice, in blocks. */
    public static final int SNAKESKIN_REACH = 5;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Tiny feet scuttling over stone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SCUTTLE = sound("entity.lizard.scuttle");
    /** A quick little snap of the jaws. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNAP = sound("entity.lizard.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIZARD_HURT = sound("entity.lizard.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HISS = sound("entity.garden_snake.hiss");
    /** Scales sliding through dry grass. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLITHER = sound("entity.garden_snake.slither");
    public static final DeferredHolder<SoundEvent, SoundEvent> STRIKE = sound("entity.garden_snake.strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNAKE_HURT = sound("entity.garden_snake.hurt");

    public static final DeferredHolder<EntityType<?>, EntityType<LizardEntity>> LIZARD =
            ModRegistries.ENTITY_TYPES.register("lizard", () -> EntityType.Builder.of(LizardEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.2F)
                    .eyeHeight(0.13F)
                    .clientTrackingRange(8)
                    .build("lizard"));
    public static final DeferredHolder<EntityType<?>, EntityType<GardenSnakeEntity>> GARDEN_SNAKE =
            ModRegistries.ENTITY_TYPES.register("garden_snake", () -> EntityType.Builder.of(GardenSnakeEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.2F)
                    .eyeHeight(0.12F)
                    .clientTrackingRange(8)
                    .build("garden_snake"));

    public static final DeferredItem<DeferredSpawnEggItem> LIZARD_SPAWN_EGG = ModRegistries.ITEMS.register("lizard_spawn_egg",
            () -> new DeferredSpawnEggItem(LIZARD, 0x8A7A5C, 0x3F8FD0, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GARDEN_SNAKE_SPAWN_EGG = ModRegistries.ITEMS.register("garden_snake_spawn_egg",
            () -> new DeferredSpawnEggItem(GARDEN_SNAKE, 0x3E4A2E, 0xE2C64A, new Item.Properties()));

    public static final DeferredBlock<RockPileBlock> ROCK_PILE = ModRegistries.BLOCKS.register("rock_pile",
            () -> new RockPileBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.2F, 4.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> ROCK_PILE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(ROCK_PILE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<RockPileBlockEntity>> ROCK_PILE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("rock_pile",
                    () -> BlockEntityType.Builder.of(RockPileBlockEntity::new, ROCK_PILE.get()).build(null));
    public static final DeferredHolder<PoiType, PoiType> ROCK_PILE_POI = ModRegistries.POI_TYPES.register("rock_pile",
            () -> new PoiType(ImmutableSet.copyOf(ROCK_PILE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** A garden snake's cast-off skin, all in one papery piece. */
    public static final DeferredBlock<SnakeskinBlock> SNAKESKIN = ModRegistries.BLOCKS.register("shed_snakeskin",
            () -> new SnakeskinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .instabreak()
                    .noCollission()
                    .noOcclusion()
                    .sound(SoundType.AZALEA_LEAVES)
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> SNAKESKIN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SNAKESKIN);
    public static final DeferredHolder<PoiType, PoiType> SNAKESKIN_POI = ModRegistries.POI_TYPES.register("shed_snakeskin",
            () -> new PoiType(ImmutableSet.copyOf(SNAKESKIN.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(LIZARD_SPAWN_EGG, GARDEN_SNAKE_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(ROCK_PILE_ITEM, SNAKESKIN_ITEM);

    // --- Tags

    /** What lizards breed on: worms and other small crawling things. */
    public static final TagKey<Item> LIZARD_FOOD = ItemTags.create(ReikosFarming.id("lizard_food"));
    /** What garden snakes breed on: worms, eggs and raw fish. */
    public static final TagKey<Item> SNAKE_FOOD = ItemTags.create(ReikosFarming.id("garden_snake_food"));
    /** What they bask on, besides a Rock Pile: bare stone, brick, terracotta and the like, with the sun on it. */
    public static final TagKey<Block> BASKING_SPOTS = BlockTags.create(ReikosFarming.id("reptile_basking_spots"));
    /** Ground they live wild on. */
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("reptiles_spawnable_on"));
    /** What sends them under a stone: cats, ferrets, foxes, owls, hedgehogs, badgers. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("reptile_threats"));
    public static final TagKey<Biome> LIZARDS_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_lizards"));
    public static final TagKey<Biome> SNAKES_SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_garden_snakes"));
    /** Desert and badlands, where the lizards are collared lizards. */
    public static final TagKey<Biome> COLLARED_LIZARD_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("collared_lizard_biomes"));
    /** Jungles and swamps, where they're green anoles. */
    public static final TagKey<Biome> ANOLE_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("anole_biomes"));

    private Reptiles() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** How far from its Rock Pile a lizard looks for pests, and a pile with lizards guards crops from them. */
    public static int lizardRadius() {
        return Config.SPEC.isLoaded() ? Config.LIZARD_RADIUS.get() : Config.LIZARD_RADIUS.getDefault();
    }

    /** How many crops a lizard clears of pests in a day. */
    public static int lizardAppetite() {
        return Config.SPEC.isLoaded() ? Config.LIZARD_APPETITE.get() : Config.LIZARD_APPETITE.getDefault();
    }

    public static double lizardPestChance() {
        return Config.SPEC.isLoaded() ? Config.LIZARD_PEST_CHANCE.get() : Config.LIZARD_PEST_CHANCE.getDefault();
    }

    public static int snakeGuardRadius() {
        return Config.SPEC.isLoaded() ? Config.SNAKE_GUARD_RADIUS.get() : Config.SNAKE_GUARD_RADIUS.getDefault();
    }

    /** How long a snake goes between sheddings, in ticks. */
    public static int snakeShedTime() {
        return Config.SPEC.isLoaded() ? Config.SNAKE_SHED_TIME.get() : Config.SNAKE_SHED_TIME.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.REPTILE_ARRIVAL_CHANCE.get() : Config.REPTILE_ARRIVAL_CHANCE.getDefault();
    }

    // --- Rock piles and other warm stones

    /** The Rock Piles within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<RockPileBlockEntity> pilesNear(ServerLevel level, BlockPos pos, int radius) {
        return Dens.near(level, ROCK_PILE_POI.getKey(), pos, radius).stream()
                .filter(RockPileBlockEntity.class::isInstance).map(RockPileBlockEntity.class::cast).toList();
    }

    /**
     * Where to lie to bask at {@code pos}, on a Rock Pile there or on a stone (tag {@link #BASKING_SPOTS}) under it, if the sun's on it
     * now; or null.
     */
    @Nullable
    public static Vec3 baskingSpot(Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof RockPileBlockEntity pile) {
            return PondTurtles.sunOn(level, pos) ? pile.doorway() : null;
        }
        BlockState state = level.getBlockState(pos);
        BlockState below = level.getBlockState(pos.below());
        if (!below.is(BASKING_SPOTS) || !below.isFaceSturdy(level, pos.below(), Direction.UP) || !state.getCollisionShape(level, pos).isEmpty()
                || !state.getFluidState().isEmpty() || !PondTurtles.sunOn(level, pos)) {
            return null;
        }
        return Vec3.atBottomCenterOf(pos);
    }

    /** The nearest place to bask within {@code radius} blocks of {@code pos}: a Rock Pile if there's one in the sun, or else a stone. */
    @Nullable
    public static Vec3 findBaskingSpot(ServerLevel level, BlockPos pos, int radius) {
        for (RockPileBlockEntity pile : pilesNear(level, pos, radius)) {
            Vec3 spot = baskingSpot(level, pile.getBlockPos());
            if (spot != null) {
                return spot;
            }
        }
        List<Vec3> spots = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -2, -radius), pos.offset(radius, 2, radius))) {
            Vec3 spot = level.getBlockState(at.below()).is(BASKING_SPOTS) ? baskingSpot(level, at) : null;
            if (spot != null) {
                spots.add(spot);
            }
        }
        Vec3 from = Vec3.atBottomCenterOf(pos);
        return spots.stream().min(Comparator.comparingDouble(from::distanceToSqr)).orElse(null);
    }

    // --- Help on the farm

    /**
     * Whether lizards living near the crop at {@code pos} snap up the bugs about to settle on it: on a fine day, with
     * {@code lizardPestChance}, if a Rock Pile with lizards is within {@code lizardRadius} blocks.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = lizardPestChance();
        // Only roll when there are lizards about, so crops far from any see the same luck as before.
        return chance > 0.0 && PondTurtles.fineDay(level)
                && pilesNear(level, pos, lizardRadius()).stream().anyMatch(pile -> pile.residentCount(LIZARD.get()) > 0)
                && random.nextDouble() < chance;
    }

    /** Whether a garden snake living near the store at {@code pos} keeps mice from moving in. */
    public static boolean snakeWatches(Level level, BlockPos pos) {
        int radius = snakeGuardRadius();
        return radius > 0 && level instanceof ServerLevel server
                && pilesNear(server, pos, radius).stream().anyMatch(pile -> pile.residentCount(GARDEN_SNAKE.get()) > 0);
    }

    /** Whether a Shed Snakeskin hangs near enough to the store at {@code pos} to scare mice off. */
    public static boolean snakeskinNear(Level level, BlockPos pos) {
        return level instanceof ServerLevel server && server.getPoiManager().find(type -> type.is(SNAKESKIN_POI.getKey()), at -> true, pos,
                SNAKESKIN_REACH, PoiManager.Occupancy.ANY).isPresent();
    }

    // --- Wild ones moving in

    /** Once a minute on a fine day: a wild lizard or snake may move into each Rock Pile near a player that's in the sun. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !PondTurtles.fineDay(level)) {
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
            for (RockPileBlockEntity pile : pilesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(pile.getBlockPos().asLong()) && level.getRandom().nextDouble() < chance) {
                    arrive(level, pile, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild one moves into the Rock Pile {@code pile}: a lizard while it has fewer than two, then a snake if it has none. Returns it,
     * or null if the pile has wild ones enough, isn't in the sun, or it's too cold here.
     */
    @Nullable
    public static ReptileEntity arrive(ServerLevel level, RockPileBlockEntity pile, RandomSource random) {
        BlockPos pos = pile.getBlockPos();
        if (baskingSpot(level, pos) == null || !pile.doorIsClear(level) || level.getBiome(pos).value().coldEnoughToSnow(pos)) {
            return null;
        }
        int lizards = pile.residentCount(LIZARD.get());
        int snakes = pile.residentCount(GARDEN_SNAKE.get());
        EntityType<? extends ReptileEntity> type;
        if (lizards < 2 && (lizards == 0 || snakes > 0 || random.nextBoolean())) {
            type = LIZARD.get();
        } else if (snakes == 0) {
            type = GARDEN_SNAKE.get();
        } else {
            return null;
        }
        ReptileEntity reptile = type.create(level);
        if (reptile == null) {
            return null;
        }
        Vec3 door = pile.doorway();
        reptile.moveTo(door.x, door.y, door.z, random.nextFloat() * 360.0F, 0.0F);
        reptile.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        level.addFreshEntity(reptile);
        pile.settle(reptile);
        return reptile;
    }

    /** Lizards and snakes live wild on grass, sand and stone, in the light. */
    private static boolean checkSpawnRules(EntityType<? extends ReptileEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNABLE_ON) && (MobSpawnType.ignoresLightRequirements(spawnType) || isBright(level, pos));
    }

    private static boolean isBright(BlockAndTintGetter level, BlockPos pos) {
        return level.getRawBrightness(pos, 0) > 8;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(LIZARD.get(), LizardEntity.createAttributes().build());
            event.put(GARDEN_SNAKE.get(), GardenSnakeEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(LIZARD.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Reptiles::checkSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(GARDEN_SNAKE.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Reptiles::checkSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(Reptiles::onLevelTick);
    }
}
