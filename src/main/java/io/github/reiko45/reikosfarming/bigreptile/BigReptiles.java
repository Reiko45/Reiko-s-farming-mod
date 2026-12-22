package io.github.reiko45.reikosfarming.bigreptile;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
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
import net.minecraft.world.level.block.state.BlockState;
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
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The big reptiles: pythons, iguanas, chameleons and Komodo dragons. What they share is cold blood. They warm up in the sun, or under a
 * {@link HeatLampBlock Heat Lamp} when there isn't any, and lay eggs that only hatch in the warm
 * ({@link ReptileEggsBlock}).
 */
public final class BigReptiles {
    /** How far out from under it a Heat Lamp warms, and how far down, in blocks. */
    public static final int LAMP_REACH = 2;
    public static final int LAMP_DROP = 5;
    /** How far off a python lying about in a barn keeps mice from its stores, in blocks. */
    public static final int PYTHON_WATCH = 10;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A long, low hiss from a deep chest. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYTHON_HISS = sound("entity.python.hiss");
    /** Coils drawing tight. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYTHON_SQUEEZE = sound("entity.python.squeeze");
    /** Down in one. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PYTHON_SWALLOW = sound("entity.python.swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> PYTHON_HURT = sound("entity.python.hurt");
    /** A huff through the nose. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IGUANA_HUFF = sound("entity.iguana.huff");
    /** A marine iguana sneezing out the salt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IGUANA_SNEEZE = sound("entity.iguana.sneeze");
    /** The crack of a long tail. */
    public static final DeferredHolder<SoundEvent, SoundEvent> IGUANA_WHIP = sound("entity.iguana.whip");
    public static final DeferredHolder<SoundEvent, SoundEvent> IGUANA_HURT = sound("entity.iguana.hurt");
    /** Out and back before you've seen it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAMELEON_TONGUE = sound("entity.chameleon.tongue");
    public static final DeferredHolder<SoundEvent, SoundEvent> CHAMELEON_HISS = sound("entity.chameleon.hiss");
    /** Slow, heavy breath. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KOMODO_BREATH = sound("entity.komodo_dragon.breath");
    /** The hiss it gives with its throat blown up, before it comes for you. */
    public static final DeferredHolder<SoundEvent, SoundEvent> KOMODO_WARN = sound("entity.komodo_dragon.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> KOMODO_BITE = sound("entity.komodo_dragon.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> KOMODO_HURT = sound("entity.komodo_dragon.hurt");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<PythonEntity>> PYTHON =
            ModRegistries.ENTITY_TYPES.register("python", () -> EntityType.Builder.of(PythonEntity::new, MobCategory.CREATURE)
                    .sized(0.9F, 0.45F)
                    .eyeHeight(0.3F)
                    .clientTrackingRange(10)
                    .build("python"));
    public static final DeferredHolder<EntityType<?>, EntityType<IguanaEntity>> IGUANA =
            ModRegistries.ENTITY_TYPES.register("iguana", () -> EntityType.Builder.of(IguanaEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.5F)
                    .eyeHeight(0.38F)
                    .clientTrackingRange(8)
                    .build("iguana"));
    public static final DeferredHolder<EntityType<?>, EntityType<ChameleonEntity>> CHAMELEON =
            ModRegistries.ENTITY_TYPES.register("chameleon", () -> EntityType.Builder.of(ChameleonEntity::new, MobCategory.CREATURE)
                    .sized(0.45F, 0.45F)
                    .eyeHeight(0.32F)
                    .clientTrackingRange(8)
                    .build("chameleon"));
    public static final DeferredHolder<EntityType<?>, EntityType<KomodoDragonEntity>> KOMODO_DRAGON =
            ModRegistries.ENTITY_TYPES.register("komodo_dragon", () -> EntityType.Builder.of(KomodoDragonEntity::new, MobCategory.CREATURE)
                    .sized(1.3F, 0.95F)
                    .eyeHeight(0.75F)
                    .clientTrackingRange(10)
                    .build("komodo_dragon"));

    public static final DeferredItem<DeferredSpawnEggItem> PYTHON_SPAWN_EGG = spawnEgg("python", PYTHON, 0x2B1D16, 0xC99C5C);
    public static final DeferredItem<DeferredSpawnEggItem> IGUANA_SPAWN_EGG = spawnEgg("iguana", IGUANA, 0x62A646, 0x34402A);
    public static final DeferredItem<DeferredSpawnEggItem> CHAMELEON_SPAWN_EGG = spawnEgg("chameleon", CHAMELEON, 0x7FBF4A, 0xF0D24A);
    public static final DeferredItem<DeferredSpawnEggItem> KOMODO_DRAGON_SPAWN_EGG = spawnEgg("komodo_dragon", KOMODO_DRAGON, 0x625C50, 0xE0C23A);

    // --- The Heat Lamp

    public static final DeferredBlock<HeatLampBlock> HEAT_LAMP = ModRegistries.BLOCKS.register("heat_lamp",
            () -> new HeatLampBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()
                    .lightLevel(state -> state.getValue(HeatLampBlock.LIT) ? 12 : 0)
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> HEAT_LAMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HEAT_LAMP);
    /** Only the ones that are lit. */
    public static final DeferredHolder<PoiType, PoiType> HEAT_LAMP_POI = ModRegistries.POI_TYPES.register("heat_lamp",
            () -> new PoiType(HEAT_LAMP.get().getStateDefinition().getPossibleStates().stream().filter(state -> state.getValue(HeatLampBlock.LIT))
                    .collect(Collectors.toUnmodifiableSet()), 0, 1));

    // --- Their eggs

    public static final DeferredBlock<ReptileEggsBlock> PYTHON_EGGS = eggs("python_eggs", PYTHON);
    public static final DeferredBlock<ReptileEggsBlock> IGUANA_EGGS = eggs("iguana_eggs", IGUANA);
    public static final DeferredBlock<ReptileEggsBlock> CHAMELEON_EGGS = eggs("chameleon_eggs", CHAMELEON);
    public static final DeferredBlock<ReptileEggsBlock> KOMODO_DRAGON_EGGS = eggs("komodo_dragon_eggs", KOMODO_DRAGON);
    public static final List<DeferredBlock<ReptileEggsBlock>> EGGS = List.of(PYTHON_EGGS, IGUANA_EGGS, CHAMELEON_EGGS, KOMODO_DRAGON_EGGS);
    public static final DeferredItem<BlockItem> PYTHON_EGGS_ITEM = eggsItem(PYTHON_EGGS);
    public static final DeferredItem<BlockItem> IGUANA_EGGS_ITEM = eggsItem(IGUANA_EGGS);
    public static final DeferredItem<BlockItem> CHAMELEON_EGGS_ITEM = eggsItem(CHAMELEON_EGGS);
    public static final DeferredItem<BlockItem> KOMODO_DRAGON_EGGS_ITEM = eggsItem(KOMODO_DRAGON_EGGS);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReptileEggsBlockEntity>> EGGS_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("reptile_eggs", () -> BlockEntityType.Builder.of(ReptileEggsBlockEntity::new,
                    EGGS.stream().map(Supplier::get).toArray(Block[]::new)).build(null));
    /** The coats of the young in a clutch, one for each egg, kept when it's dug up and moved. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<Integer>>> CLUTCH =
            ModRegistries.DATA_COMPONENTS.registerComponentType("reptile_clutch", builder -> builder
                    .persistent(Codec.INT.listOf()).networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())));
    /** How long it had been kept warm, in ticks. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CLUTCH_WARMED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("reptile_clutch_warmed", builder -> builder
                    .persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS =
            List.of(PYTHON_SPAWN_EGG, IGUANA_SPAWN_EGG, CHAMELEON_SPAWN_EGG, KOMODO_DRAGON_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS =
            List.of(HEAT_LAMP_ITEM, PYTHON_EGGS_ITEM, IGUANA_EGGS_ITEM, CHAMELEON_EGGS_ITEM, KOMODO_DRAGON_EGGS_ITEM);

    // --- Tags

    public static final TagKey<Item> PYTHON_FOOD = food("python");
    public static final TagKey<Item> IGUANA_FOOD = food("iguana");
    public static final TagKey<Item> CHAMELEON_FOOD = food("chameleon");
    /** What a Komodo dragon eats, out of your hand or off the ground, fresh or not. */
    public static final TagKey<Item> KOMODO_DRAGON_FOOD = food("komodo_dragon");
    /** The small wild animals a python hunts. */
    public static final TagKey<EntityType<?>> PYTHON_PREY = entities("python_prey");
    /** The wild animals a Komodo dragon hunts. */
    public static final TagKey<EntityType<?>> KOMODO_DRAGON_PREY = entities("komodo_dragon_prey");
    /** What a chameleon and an iguana are afraid of. */
    public static final TagKey<EntityType<?>> THREATS = entities("big_reptile_threats");
    /** The ground they bury their eggs in. */
    public static final TagKey<Block> NESTING_GROUND = BlockTags.create(ReikosFarming.id("reptile_nesting_ground"));
    /** The weed a marine iguana dives for. */
    public static final TagKey<Block> SEAWEED = BlockTags.create(ReikosFarming.id("iguana_seaweed"));
    public static final TagKey<Biome> PYTHONS_SPAWN_IN = biomes("spawns_pythons");
    public static final TagKey<Biome> IGUANAS_SPAWN_IN = biomes("spawns_iguanas");
    public static final TagKey<Biome> MARINE_IGUANAS_SPAWN_IN = biomes("spawns_marine_iguanas");
    public static final TagKey<Biome> CHAMELEONS_SPAWN_IN = biomes("spawns_chameleons");
    public static final TagKey<Biome> KOMODO_DRAGONS_SPAWN_IN = biomes("spawns_komodo_dragons");
    /** What the shore animals and these stand on where they turn up wild: grass, sand and bare rock. */
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("big_reptiles_spawnable_on"));

    private BigReptiles() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static DeferredItem<DeferredSpawnEggItem> spawnEgg(String name, Supplier<? extends EntityType<? extends Animal>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    private static DeferredBlock<ReptileEggsBlock> eggs(String name, Supplier<? extends EntityType<? extends BigReptileEntity>> layer) {
        return ModRegistries.BLOCKS.register(name, () -> new ReptileEggsBlock(layer, BlockBehaviour.Properties.of()
                .mapColor(MapColor.SAND)
                .strength(0.3F)
                .sound(SoundType.METAL)
                .noOcclusion()
                .pushReaction(PushReaction.DESTROY)));
    }

    private static DeferredItem<BlockItem> eggsItem(DeferredBlock<ReptileEggsBlock> eggs) {
        return ModRegistries.ITEMS.registerSimpleBlockItem(eggs, new Item.Properties().stacksTo(16));
    }

    private static TagKey<Item> food(String name) {
        return ItemTags.create(ReikosFarming.id(name + "_food"));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    /** The clutch {@code type} lays, or null if it's no big reptile. */
    @Nullable
    public static ReptileEggsBlock eggsOf(EntityType<?> type) {
        return EGGS.stream().map(Supplier::get).filter(eggs -> eggs.layer() == type).findFirst().orElse(null);
    }

    // --- Warmth

    /** Whether it's warm at {@code pos}: the sun's on it, or a lit Heat Lamp hangs over it. */
    public static boolean isWarmAt(ServerLevel level, BlockPos pos) {
        return PondTurtles.sunOn(level, pos) || isUnderLamp(level, pos);
    }

    /** Whether a lit Heat Lamp warms {@code pos}. */
    public static boolean isUnderLamp(ServerLevel level, BlockPos pos) {
        return lampsNear(level, pos, LAMP_REACH + LAMP_DROP).anyMatch(lamp -> warms(lamp, pos));
    }

    private static boolean warms(BlockPos lamp, BlockPos pos) {
        int drop = lamp.getY() - pos.getY();
        return Math.abs(lamp.getX() - pos.getX()) <= LAMP_REACH && Math.abs(lamp.getZ() - pos.getZ()) <= LAMP_REACH && drop >= 0 && drop <= LAMP_DROP;
    }

    private static Stream<BlockPos> lampsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager().getInSquare(type -> type.is(HEAT_LAMP_POI.getKey()), pos, radius, PoiManager.Occupancy.ANY).map(PoiRecord::getPos);
    }

    /**
     * Somewhere within {@code radius} blocks of {@code pos} for a cold reptile to lie and get warm: the floor under a lit Heat Lamp, or
     * else open ground (or rock) in the sun. Null if there's nowhere.
     */
    @Nullable
    public static Vec3 warmSpot(ServerLevel level, BlockPos pos, int radius, RandomSource random) {
        for (BlockPos lamp : lampsNear(level, pos, radius).sorted(Comparator.comparingDouble(lamp -> lamp.distSqr(pos))).toList()) {
            for (int down = 1; down <= LAMP_DROP; down++) {
                BlockPos floor = lamp.below(down);
                if (canLieAt(level, floor)) {
                    return Vec3.atBottomCenterOf(floor);
                }
            }
        }
        if (!PondTurtles.fineDay(level)) {
            return null;
        }
        if (PondTurtles.sunOn(level, pos) && canLieAt(level, pos)) {
            return Vec3.atBottomCenterOf(pos);
        }
        for (int tries = 0; tries < 16; tries++) {
            int x = pos.getX() + random.nextInt(2 * radius + 1) - radius;
            int z = pos.getZ() + random.nextInt(2 * radius + 1) - radius;
            BlockPos at = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            if (Math.abs(at.getY() - pos.getY()) <= 4 && PondTurtles.sunOn(level, at) && canLieAt(level, at)) {
                return Vec3.atBottomCenterOf(at);
            }
        }
        return null;
    }

    private static boolean canLieAt(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getCollisionShape(level, pos).isEmpty() && state.getFluidState().isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    // --- Keeping mice off

    /** Whether a python that's used to people lies near enough to {@code pos} (or goes by on someone's shoulders) to keep mice away. */
    public static boolean pythonWatches(Level level, BlockPos pos) {
        return !level.getEntitiesOfClass(PythonEntity.class, new AABB(pos).inflate(PYTHON_WATCH, 4.0, PYTHON_WATCH),
                python -> python.isAlive() && !python.isBaby() && python.isTrusting()).isEmpty();
    }

    // --- Config

    /** How long a clutch has to be kept warm before it hatches, in ticks. */
    public static int eggTime() {
        return Config.SPEC.isLoaded() ? Config.REPTILE_EGG_TIME.get() : Config.REPTILE_EGG_TIME.getDefault();
    }

    /** Whether wild pythons and Komodo dragons hunt other animals. */
    public static boolean bigReptilesHunt() {
        return Config.SPEC.isLoaded() ? Config.BIG_REPTILES_HUNT.get() : Config.BIG_REPTILES_HUNT.getDefault();
    }

    /** The chance a python sheds its skin once a meal's gone down. */
    public static double pythonShedChance() {
        return Config.SPEC.isLoaded() ? Config.PYTHON_SHED_CHANCE.get() : Config.PYTHON_SHED_CHANCE.getDefault();
    }

    /** Whether iguanas go stiff with cold. */
    public static boolean iguanasStiffen() {
        return Config.SPEC.isLoaded() ? Config.IGUANAS_STIFFEN.get() : Config.IGUANAS_STIFFEN.getDefault();
    }

    /** The chance a marine iguana sneezes out a pinch of salt after a dive. */
    public static double iguanaSaltChance() {
        return Config.SPEC.isLoaded() ? Config.IGUANA_SALT_CHANCE.get() : Config.IGUANA_SALT_CHANCE.getDefault();
    }

    /** How far round it a chameleon looks for pests on crops, and how many it eats in a day. */
    public static int chameleonRadius() {
        return Config.SPEC.isLoaded() ? Config.CHAMELEON_RADIUS.get() : Config.CHAMELEON_RADIUS.getDefault();
    }

    public static int chameleonAppetite() {
        return Config.SPEC.isLoaded() ? Config.CHAMELEON_APPETITE.get() : Config.CHAMELEON_APPETITE.getDefault();
    }

    /** Whether Komodo dragons bite people who come too close. */
    public static boolean komodoDragonsBite() {
        return Config.SPEC.isLoaded() ? Config.KOMODO_DRAGONS_BITE.get() : Config.KOMODO_DRAGONS_BITE.getDefault();
    }

    /** How many meals it takes to win one over. */
    public static int komodoTrustMeals() {
        return Config.SPEC.isLoaded() ? Config.KOMODO_TRUST_MEALS.get() : Config.KOMODO_TRUST_MEALS.getDefault();
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(PYTHON.get(), PythonEntity.createAttributes().build());
            event.put(IGUANA.get(), IguanaEntity.createAttributes().build());
            event.put(CHAMELEON.get(), ChameleonEntity.createAttributes().build());
            event.put(KOMODO_DRAGON.get(), KomodoDragonEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends BigReptileEntity> type : List.of(PYTHON.get(), IGUANA.get(), CHAMELEON.get(), KOMODO_DRAGON.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        (kind, level, spawnType, pos, random) -> level.getBlockState(pos.below()).is(SPAWNABLE_ON) && level.getRawBrightness(pos, 0) > 8,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
        NeoForge.EVENT_BUS.addListener(BigReptileEntity::onRightClickBlock);
    }
}
