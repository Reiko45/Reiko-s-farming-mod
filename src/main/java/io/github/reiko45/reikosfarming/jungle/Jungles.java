package io.github.reiko45.reikosfarming.jungle;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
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
 * The jungle's animals: monkeys that steal fruit, toucans, macaws and sloths, and the {@link FruitTableBlock Fruit Table} that feeds
 * them.
 *
 * <ul>
 *   <li>{@link MonkeyEntity Monkeys} (capuchins, spider monkeys, howlers and squirrel monkeys) go about in troops, and help themselves
 *       to one fruit at a time: off a ripe plant, off the ground, or out of your hand.</li>
 *   <li>{@link ToucanEntity Toucans} toss fruit back whole, and plant its tree somewhere near.</li>
 *   <li>{@link MacawEntity Macaws} can be won over with nuts, ride on your shoulder, and tell you what they've seen.</li>
 *   <li>{@link SlothEntity Sloths} hang about upside down, growing moss.</li>
 *   <li>All of them live wild in the jungle ({@link #SPAWN_IN}). A Fruit Table with something on it brings monkeys, toucans and macaws
 *       to a farm in or near one ({@code jungleArrivalChance} a minute by day), and monkeys that find enough there leave the crops
 *       alone.</li>
 * </ul>
 */
public final class Jungles {
    /** How many of the jungle's animals about a Fruit Table (within {@value #CROWD_RANGE} blocks) are enough: no more come. */
    public static final int CROWD = 7;
    public static final int CROWD_RANGE = 28;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A monkey's chatter: hoots and squeaks. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MONKEY_CHATTER = sound("entity.monkey.chatter");
    /** A monkey's alarm: a harsh screech. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MONKEY_SCREECH = sound("entity.monkey.screech");
    /** A howler at dawn: a hoarse, rolling roar. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MONKEY_HOWL = sound("entity.monkey.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> MONKEY_DEATH = sound("entity.monkey.death");
    /** A toucan's croak, like a big frog's. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TOUCAN_CROAK = sound("entity.toucan.croak");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOUCAN_HURT = sound("entity.toucan.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOUCAN_DEATH = sound("entity.toucan.death");
    /** A macaw's squawk: loud and rasping. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MACAW_SQUAWK = sound("entity.macaw.squawk");
    /** A macaw talking: a creaky little voice. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MACAW_TALK = sound("entity.macaw.talk");
    public static final DeferredHolder<SoundEvent, SoundEvent> MACAW_HURT = sound("entity.macaw.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MACAW_DEATH = sound("entity.macaw.death");
    /** A sloth's call: a thin, high whistle. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SLOTH_CALL = sound("entity.sloth.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLOTH_HURT = sound("entity.sloth.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SLOTH_DEATH = sound("entity.sloth.death");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<MonkeyEntity>> MONKEY =
            ModRegistries.ENTITY_TYPES.register("monkey", () -> EntityType.Builder.of(MonkeyEntity::new, MobCategory.CREATURE)
                    .sized(0.55F, 0.75F)
                    .eyeHeight(0.6F)
                    .passengerAttachments(0.55F)
                    .clientTrackingRange(10)
                    .build("monkey"));
    public static final DeferredHolder<EntityType<?>, EntityType<ToucanEntity>> TOUCAN =
            ModRegistries.ENTITY_TYPES.register("toucan", () -> EntityType.Builder.of(ToucanEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.65F)
                    .eyeHeight(0.55F)
                    .clientTrackingRange(10)
                    .build("toucan"));
    public static final DeferredHolder<EntityType<?>, EntityType<MacawEntity>> MACAW =
            ModRegistries.ENTITY_TYPES.register("macaw", () -> EntityType.Builder.of(MacawEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.75F)
                    .eyeHeight(0.62F)
                    .clientTrackingRange(10)
                    .build("macaw"));
    public static final DeferredHolder<EntityType<?>, EntityType<SlothEntity>> SLOTH =
            ModRegistries.ENTITY_TYPES.register("sloth", () -> EntityType.Builder.of(SlothEntity::new, MobCategory.CREATURE)
                    .sized(0.65F, 0.8F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(10)
                    .build("sloth"));

    /** A capuchin's black coat and white face. */
    public static final DeferredItem<DeferredSpawnEggItem> MONKEY_SPAWN_EGG = ModRegistries.ITEMS.register("monkey_spawn_egg",
            () -> new DeferredSpawnEggItem(MONKEY, 0x231F20, 0xEFE5CF, new Item.Properties()));
    /** A toco toucan's black and orange. */
    public static final DeferredItem<DeferredSpawnEggItem> TOUCAN_SPAWN_EGG = ModRegistries.ITEMS.register("toucan_spawn_egg",
            () -> new DeferredSpawnEggItem(TOUCAN, 0x1A1A1E, 0xF08A1C, new Item.Properties()));
    /** A scarlet macaw's red and blue. */
    public static final DeferredItem<DeferredSpawnEggItem> MACAW_SPAWN_EGG = ModRegistries.ITEMS.register("macaw_spawn_egg",
            () -> new DeferredSpawnEggItem(MACAW, 0xD42420, 0x2360C4, new Item.Properties()));
    /** A sloth's shaggy grey-brown, and the moss in it. */
    public static final DeferredItem<DeferredSpawnEggItem> SLOTH_SPAWN_EGG = ModRegistries.ITEMS.register("sloth_spawn_egg",
            () -> new DeferredSpawnEggItem(SLOTH, 0x978B72, 0x6FA043, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(MONKEY_SPAWN_EGG, TOUCAN_SPAWN_EGG, MACAW_SPAWN_EGG,
            SLOTH_SPAWN_EGG);

    // --- The Fruit Table, and feathers

    public static final DeferredBlock<FruitTableBlock> FRUIT_TABLE = ModRegistries.BLOCKS.register("fruit_table",
            () -> new FruitTableBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .strength(1.5F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FRUIT_TABLE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FRUIT_TABLE);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FruitTableBlockEntity>> FRUIT_TABLE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("fruit_table",
                    () -> BlockEntityType.Builder.of(FruitTableBlockEntity::new, FRUIT_TABLE.get()).build(null));
    /** So the jungle's animals find the tables round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> FRUIT_TABLE_POI = ModRegistries.POI_TYPES.register("fruit_table",
            () -> new PoiType(ImmutableSet.copyOf(FRUIT_TABLE.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The long tail feather each kind of macaw moults. */
    public static final Map<MacawEntity.Kind, DeferredItem<Item>> MACAW_FEATHERS = new EnumMap<>(MacawEntity.Kind.class);

    static {
        for (MacawEntity.Kind kind : MacawEntity.Kind.values()) {
            MACAW_FEATHERS.put(kind, ModRegistries.ITEMS.registerSimpleItem(kind.getSerializedName() + "_macaw_feather"));
        }
    }

    /** The Fruit Table and the feathers, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = goods();

    private static List<DeferredItem<? extends Item>> goods() {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>();
        goods.add(FRUIT_TABLE_ITEM);
        goods.addAll(MACAW_FEATHERS.values());
        return List.copyOf(goods);
    }

    // --- Tags

    /** The fruit monkeys and toucans eat (and steal). */
    public static final TagKey<Item> FRUIT = ItemTags.create(ReikosFarming.id("jungle_fruit"));
    /** What can be laid out on a Fruit Table: fruit, and nuts for the macaws. */
    public static final TagKey<Item> FRUIT_TABLE_FOOD = ItemTags.create(ReikosFarming.id("fruit_table_food"));
    /** Every macaw feather. */
    public static final TagKey<Item> MACAW_FEATHER = ItemTags.create(ReikosFarming.id("macaw_feathers"));
    /** What sloths eat: leaves. */
    public static final TagKey<Item> SLOTH_FOOD = ItemTags.create(ReikosFarming.id("sloth_food"));
    /** The plants monkeys take ripe fruit from. */
    public static final TagKey<Block> FRUIT_PLANTS = BlockTags.create(ReikosFarming.id("monkey_raids"));
    /** What a sloth hangs from: leaves and logs. */
    public static final TagKey<Block> SLOTH_PERCHES = BlockTags.create(ReikosFarming.id("sloth_perches"));
    /** The clay banks macaws come down to of a morning. */
    public static final TagKey<Block> CLAY_LICKS = BlockTags.create(ReikosFarming.id("macaw_clay_licks"));
    /** What sends the jungle's animals up a tree: dogs, wolves, ocelots and the like. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("jungle_animal_threats"));
    /** What a tame macaw warns its owner of: the farm's thieves. */
    public static final TagKey<EntityType<?>> MACAW_ALARMS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("macaw_alarms"));
    /** Biomes they live wild in: the jungles. */
    public static final TagKey<Biome> SPAWN_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_jungle_animals"));

    private Jungles() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** Whether monkeys take fruit off plants. */
    public static boolean monkeysRaid() {
        return Config.SPEC.isLoaded() ? Config.MONKEYS_RAID.get() : Config.MONKEYS_RAID.getDefault();
    }

    public static int monkeyRaidRadius() {
        return Config.SPEC.isLoaded() ? Config.MONKEY_RAID_RADIUS.get() : Config.MONKEY_RAID_RADIUS.getDefault();
    }

    /** How many pieces of fruit a monkey wants in a day. */
    public static int monkeyAppetite() {
        return Config.SPEC.isLoaded() ? Config.MONKEY_APPETITE.get() : Config.MONKEY_APPETITE.getDefault();
    }

    /** Whether monkeys take fruit out of people's hands. */
    public static boolean monkeysSnatch() {
        return Config.SPEC.isLoaded() ? Config.MONKEYS_SNATCH.get() : Config.MONKEYS_SNATCH.getDefault();
    }

    public static double monkeySeedChance() {
        return Config.SPEC.isLoaded() ? Config.MONKEY_SEED_CHANCE.get() : Config.MONKEY_SEED_CHANCE.getDefault();
    }

    public static double toucanSproutChance() {
        return Config.SPEC.isLoaded() ? Config.TOUCAN_SPROUT_CHANCE.get() : Config.TOUCAN_SPROUT_CHANCE.getDefault();
    }

    public static boolean macawsTalk() {
        return Config.SPEC.isLoaded() ? Config.MACAWS_TALK.get() : Config.MACAWS_TALK.getDefault();
    }

    /** About how long between the feathers a macaw moults, in ticks. 0 for never. */
    public static int macawFeatherTime() {
        return Config.SPEC.isLoaded() ? Config.MACAW_FEATHER_TIME.get() : Config.MACAW_FEATHER_TIME.getDefault();
    }

    /** About how long moss takes to grow on a sloth, in ticks. 0 for never. */
    public static int slothMossTime() {
        return Config.SPEC.isLoaded() ? Config.SLOTH_MOSS_TIME.get() : Config.SLOTH_MOSS_TIME.getDefault();
    }

    public static boolean slothManure() {
        return Config.SPEC.isLoaded() ? Config.SLOTH_MANURE.get() : Config.SLOTH_MANURE.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.JUNGLE_ARRIVAL_CHANCE.get() : Config.JUNGLE_ARRIVAL_CHANCE.getDefault();
    }

    // --- Fruit Tables

    /** The Fruit Tables within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<FruitTableBlockEntity> tablesNear(ServerLevel level, BlockPos pos, int radius) {
        return WildBirds.homesNear(level, FRUIT_TABLE_POI.getKey(), FruitTableBlockEntity.class, pos, radius);
    }

    /** Whether the jungle's animals could find their way to {@code pos}: it's in one, or there are jungle trees within 10 blocks. */
    public static boolean isJungle(ServerLevel level, BlockPos pos) {
        if (level.getBiome(pos).is(SPAWN_IN)) {
            return true;
        }
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-10, -3, -10), pos.offset(10, 5, 10))) {
            if (level.getBlockState(at).is(BlockTags.JUNGLE_LOGS)) {
                return true;
            }
        }
        return false;
    }

    /** Once a minute by day: with {@code jungleArrivalChance}, somebody comes to each stocked Fruit Table near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !WildBirds.isArrivalTick(level)) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        RandomSource random = level.getRandom();
        for (FruitTableBlockEntity table : WildBirds.homesNearPlayers(level, FRUIT_TABLE_POI.getKey(), FruitTableBlockEntity.class)) {
            if (table.count() > 0 && random.nextDouble() < chance) {
                arrive(level, table, random);
            }
        }
    }

    /**
     * Somebody comes to {@code table} out of the jungle: a little troop of monkeys, a toucan, or a pair of macaws, whoever has something
     * to eat on it. Returns who, or nobody if there's no jungle near, or enough of them about already.
     */
    public static List<Mob> arrive(ServerLevel level, FruitTableBlockEntity table, RandomSource random) {
        BlockPos pos = table.getBlockPos();
        if (!isJungle(level, pos) || crowd(level, pos) >= CROWD) {
            return List.of();
        }
        boolean fruit = table.has(FruitPicking::isFruit);
        int pick = fruit ? random.nextInt(3) : 2;
        return switch (pick) {
            case 0 -> arrive(level, MONKEY.get(), pos, 2 + random.nextInt(2), random);
            case 1 -> arrive(level, TOUCAN.get(), pos, 1, random);
            default -> arrive(level, MACAW.get(), pos, 2, random);
        };
    }

    private static int crowd(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(CROWD_RANGE),
                entity -> entity instanceof MonkeyEntity || entity instanceof ToucanEntity || entity instanceof MacawEntity).size();
    }

    /**
     * {@code count} of {@code type} come to {@code table} together, from open ground 8 to 14 blocks off; the birds drop in from a few
     * blocks up. Returns those that found somewhere to come from.
     */
    public static <T extends Mob> List<Mob> arrive(ServerLevel level, EntityType<T> type, BlockPos table, int count, RandomSource random) {
        List<Mob> came = new ArrayList<>();
        SpawnGroupData group = null;
        for (int tries = 0; tries < 24 && came.size() < count; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 8 + random.nextInt(7);
            int x = table.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = table.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, table.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (Math.abs(y - table.getY()) > 8 || !level.getFluidState(spot).isEmpty()
                    || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) {
                continue;
            }
            T animal = type.create(level);
            if (animal == null) {
                return came;
            }
            animal.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(animal)) {
                animal.discard();
                continue;
            }
            group = animal.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, group);
            level.addFreshEntity(animal);
            came.add(animal);
        }
        return came;
    }

    // --- Spawning

    /** Whether one may come with the world at {@code pos}: in the light, on the ground or up in the leaves. */
    private static <T extends Mob> boolean canSpawn(EntityType<T> type, ServerLevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8
                && (level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) || level.getBlockState(pos.below()).is(SLOTH_PERCHES));
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FRUIT_TABLE_BLOCK_ENTITY.get(), (table, side) -> table.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(MONKEY.get(), MonkeyEntity.createAttributes().build());
            event.put(TOUCAN.get(), ToucanEntity.createAttributes().build());
            event.put(MACAW.get(), MacawEntity.createAttributes().build());
            event.put(SLOTH.get(), SlothEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            event.register(MONKEY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Jungles::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(SLOTH.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Jungles::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(TOUCAN.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Jungles::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
            event.register(MACAW.get(), SpawnPlacementTypes.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING, Jungles::canSpawn,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        modEventBus.addListener(Jungles::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Jungles::onLevelTick);
        NeoForge.EVENT_BUS.addListener(MacawTalk::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SlothEntity::onRightClickBlock);
    }
}
