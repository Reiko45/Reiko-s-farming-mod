package io.github.reiko45.reikosfarming.gardenbug;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The garden's bugs: ladybugs, dragonflies, praying mantises and crickets.
 *
 * <ul>
 *   <li>{@link LadybugEntity Ladybugs} and {@link MantisEntity mantises} eat the pests off crops, and while they're about fewer
 *       pests settle at all ({@code gardenBugPestChance}). {@link DragonflyEntity Dragonflies} catch the flies off livestock.
 *       {@link CricketEntity Crickets} sing at night, and stop when something's coming.</li>
 *   <li>A Bug Net catches any of them, to let go where you want it. A {@link BugHotelBlock Bug Hotel} gives ladybugs and mantises
 *       somewhere to live, and a cricket goes in a {@link CricketCageBlock Cricket Cage}.</li>
 * </ul>
 *
 * <p>They're "misc" mobs like butterflies, and come and go by {@link GardenBugSpawning}.
 */
public final class GardenBugs {
    /** How far a wild bug finds a Bug Hotel from, in blocks. */
    public static final int HOTEL_REACH = 12;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A cricket's chirp: three quick trills. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRP = sound("entity.cricket.chirp");
    /** A rattle of dry wings. */
    public static final DeferredHolder<SoundEvent, SoundEvent> WINGS = sound("entity.garden_bug.wings");

    // --- The four families

    /** A sort of bug: its kinds, in order, what catching each gives, the plants it comes to, and how many wild ones there can be about. */
    public record Family(String name, List<String> kinds, DeferredHolder<EntityType<?>, ? extends EntityType<? extends GardenBug>> type,
            Class<? extends GardenBug> bug, TagKey<Block> plants, IntSupplier limit, List<DeferredItem<CaughtBugItem>> items) {
        /** The caught bug of kind {@code kind}. */
        public Item item(int kind) {
            return items.get(kind).get();
        }

        /** One of its bugs, wild, over {@code spot}. */
        @Nullable
        GardenBug spawn(ServerLevel level, BlockPos spot, MobSpawnType spawnType) {
            GardenBug made = type.get().create(level);
            if (made == null) {
                return null;
            }
            made.moveTo(spot.getX() + 0.5, spot.getY() + 0.8, spot.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
            made.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), spawnType, null);
            level.addFreshEntity(made);
            return made;
        }
    }

    public static final DeferredHolder<EntityType<?>, EntityType<LadybugEntity>> LADYBUG = ModRegistries.ENTITY_TYPES.register("ladybug",
            () -> EntityType.Builder.of(LadybugEntity::new, MobCategory.MISC).sized(0.3F, 0.2F).eyeHeight(0.1F).clientTrackingRange(6).build("ladybug"));
    public static final DeferredHolder<EntityType<?>, EntityType<DragonflyEntity>> DRAGONFLY = ModRegistries.ENTITY_TYPES.register("dragonfly",
            () -> EntityType.Builder.of(DragonflyEntity::new, MobCategory.MISC).sized(0.5F, 0.25F).eyeHeight(0.15F).clientTrackingRange(8).build("dragonfly"));
    public static final DeferredHolder<EntityType<?>, EntityType<MantisEntity>> MANTIS = ModRegistries.ENTITY_TYPES.register("mantis",
            () -> EntityType.Builder.of(MantisEntity::new, MobCategory.MISC).sized(0.4F, 0.45F).eyeHeight(0.38F).clientTrackingRange(8).build("mantis"));
    public static final DeferredHolder<EntityType<?>, EntityType<CricketEntity>> CRICKET = ModRegistries.ENTITY_TYPES.register("cricket",
            () -> EntityType.Builder.of(CricketEntity::new, MobCategory.MISC).sized(0.3F, 0.2F).eyeHeight(0.12F).clientTrackingRange(6).build("cricket"));

    public static final DeferredItem<DeferredSpawnEggItem> LADYBUG_SPAWN_EGG = egg("ladybug", LADYBUG, 0xC8281E, 0x1C1615);
    public static final DeferredItem<DeferredSpawnEggItem> DRAGONFLY_SPAWN_EGG = egg("dragonfly", DRAGONFLY, 0x2F7FC4, 0x6FC24A);
    public static final DeferredItem<DeferredSpawnEggItem> MANTIS_SPAWN_EGG = egg("mantis", MANTIS, 0x6FA83A, 0xB8D67A);
    public static final DeferredItem<DeferredSpawnEggItem> CRICKET_SPAWN_EGG = egg("cricket", CRICKET, 0x4A3322, 0xB98A4E);
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(LADYBUG_SPAWN_EGG, DRAGONFLY_SPAWN_EGG, MANTIS_SPAWN_EGG, CRICKET_SPAWN_EGG);

    // --- Tags

    /** What ladybugs sit on: crops, flowers and grass. */
    public static final TagKey<Block> LADYBUG_PLANTS = blockTag("ladybug_plants");
    /** What dragonflies perch on: reeds, lily pads and the like. */
    public static final TagKey<Block> DRAGONFLY_PERCHES = blockTag("dragonfly_perches");
    /** What mantises sit on: tall plants, bushes, crops and flowers. */
    public static final TagKey<Block> MANTIS_PLANTS = blockTag("mantis_plants");
    /** Grass crickets sing in. */
    public static final TagKey<Block> CRICKET_PLANTS = blockTag("cricket_plants");
    /** Biomes where most mantises are orchid mantises. */
    public static final TagKey<Biome> ORCHID_MANTISES_LIVE_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("orchid_mantises_live_in"));
    /** Crickets of any kind, for a Cricket Cage. */
    public static final TagKey<Item> CRICKET_ITEMS = ItemTags.create(ReikosFarming.id("crickets"));

    public static final Family LADYBUGS = family("ladybug", List.of("seven_spot", "harlequin", "yellow", "pine"), LADYBUG, LadybugEntity.class,
            LADYBUG_PLANTS, () -> Config.LADYBUG_LIMIT.get());
    public static final Family DRAGONFLIES = family("dragonfly", List.of("emperor", "scarlet", "gold_ringed", "emerald"), DRAGONFLY,
            DragonflyEntity.class, DRAGONFLY_PERCHES, () -> Config.DRAGONFLY_LIMIT.get());
    public static final Family MANTISES = family("mantis", List.of("green", "brown", "orchid"), MANTIS, MantisEntity.class, MANTIS_PLANTS,
            () -> Config.MANTIS_LIMIT.get());
    public static final Family CRICKETS = family("cricket", List.of("field", "house", "bush"), CRICKET, CricketEntity.class, CRICKET_PLANTS,
            () -> Config.CRICKET_LIMIT.get());
    public static final List<Family> FAMILIES = List.of(LADYBUGS, DRAGONFLIES, MANTISES, CRICKETS);

    // --- Their homes

    public static final DeferredBlock<BugHotelBlock> BUG_HOTEL = ModRegistries.BLOCKS.register("bug_hotel",
            () -> new BugHotelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F, 2.0F)
                    .sound(SoundType.BAMBOO_WOOD)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BUG_HOTEL_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BUG_HOTEL);
    /** So bugs find the hotels round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> HOTEL_POI = ModRegistries.POI_TYPES.register("bug_hotel",
            () -> new PoiType(ImmutableSet.copyOf(BUG_HOTEL.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final DeferredBlock<CricketCageBlock> CRICKET_CAGE = ModRegistries.BLOCKS.register("cricket_cage",
            () -> new CricketCageBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.3F)
                    .sound(SoundType.BAMBOO)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> CRICKET_CAGE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(CRICKET_CAGE);

    private GardenBugs() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Block> blockTag(String name) {
        return BlockTags.create(ReikosFarming.id(name));
    }

    private static <T extends GardenBug> DeferredItem<DeferredSpawnEggItem> egg(String name, DeferredHolder<EntityType<?>, EntityType<T>> type,
            int shell, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties()));
    }

    private static <T extends GardenBug> Family family(String name, List<String> kinds, DeferredHolder<EntityType<?>, EntityType<T>> type,
            Class<T> bug, TagKey<Block> plants, IntSupplier limit) {
        List<DeferredItem<CaughtBugItem>> items = new ArrayList<>();
        for (int i = 0; i < kinds.size(); i++) {
            int kind = i;
            items.add(ModRegistries.ITEMS.register(kinds.get(i) + "_" + name,
                    () -> new CaughtBugItem(type, kind, new Item.Properties().stacksTo(16))));
        }
        return new Family(name, kinds, type, bug, plants, limit, List.copyOf(items));
    }

    /** The caught bugs, then their homes, in the order they go in the creative tab. */
    public static List<DeferredItem<? extends Item>> tabItems() {
        List<DeferredItem<? extends Item>> items = new ArrayList<>();
        FAMILIES.forEach(family -> items.addAll(family.items()));
        items.add(BUG_HOTEL_ITEM);
        items.add(CRICKET_CAGE_ITEM);
        return items;
    }

    // --- Config

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.GARDEN_BUGS.get() : Config.GARDEN_BUGS.getDefault();
    }

    /** How far a ladybug or a mantis goes after pests, in blocks. */
    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.GARDEN_BUG_RADIUS.get() : Config.GARDEN_BUG_RADIUS.getDefault();
    }

    /** How many crops one clears of pests in a day. */
    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.GARDEN_BUG_APPETITE.get() : Config.GARDEN_BUG_APPETITE.getDefault();
    }

    public static double pestChance() {
        return Config.SPEC.isLoaded() ? Config.GARDEN_BUG_PEST_CHANCE.get() : Config.GARDEN_BUG_PEST_CHANCE.getDefault();
    }

    /** The chance someone checks in at a Bug Hotel with room, each minute of the day. */
    public static double hotelChance() {
        return Config.SPEC.isLoaded() ? Config.BUG_HOTEL_ARRIVAL_CHANCE.get() : Config.BUG_HOTEL_ARRIVAL_CHANCE.getDefault();
    }

    public static int cageRadius() {
        return Config.SPEC.isLoaded() ? Config.CRICKET_CAGE_RADIUS.get() : Config.CRICKET_CAGE_RADIUS.getDefault();
    }

    // --- Hotels, and keeping pests off

    /** The Bug Hotels within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BlockPos> hotelsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager().findAll(type -> type.is(HOTEL_POI.getKey()), at -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos))).toList();
    }

    /** The bugs that live in the Bug Hotel at {@code hotel}. */
    public static List<GardenBug> guestsOf(ServerLevel level, BlockPos hotel) {
        return level.getEntitiesOfClass(GardenBug.class, new AABB(hotel).inflate(24.0),
                bug -> bug.isAlive() && bug.eatsPests() && bug.isReleased() && bug.getHome().equals(hotel));
    }

    /**
     * Whether a ladybug or a mantis about in the crops near {@code pos} snaps up the pests before they settle there: each one within
     * {@code gardenBugRadius} has a {@code gardenBugPestChance} chance of it, by day.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = pestChance();
        if (chance <= 0.0 || !level.isDay()) {
            return false;
        }
        for (GardenBug bug : level.getEntitiesOfClass(GardenBug.class, new AABB(pos).inflate(radius(), 4.0, radius()))) {
            if (bug.isAlive() && bug.eatsPests() && random.nextDouble() < chance) {
                return true;
            }
        }
        return false;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            for (Family family : FAMILIES) {
                event.put(family.type().get(), GardenBug.createAttributes().add(Attributes.STEP_HEIGHT, 1.0).build());
            }
        });
        NeoForge.EVENT_BUS.addListener(GardenBugSpawning::onLevelTick);
    }
}
