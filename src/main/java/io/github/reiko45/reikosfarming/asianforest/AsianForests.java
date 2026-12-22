package io.github.reiko45.reikosfarming.asianforest;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.hotspring.HotSprings;
import io.github.reiko45.reikosfarming.plains.Plains;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The animals of the Asian forests: gibbons ({@link GibbonEntity}), sun bears ({@link SunBearEntity}), gharials ({@link GharialEntity}) and
 * snow monkeys ({@link SnowMonkeyEntity}), who have the {@linkplain HotSprings hot springs} to themselves in winter.
 *
 * <ul>
 *   <li>Gibbons sing at dawn, and where a family that trusts you does, monkeys stay off the crops ({@code gibbonSongRadius}). They bring
 *       fruit down from the treetops ({@code gibbonFruitTime}).</li>
 *   <li>Sun bears lick out wild bees' nests ({@code sunBearsRaidNests}), lead you to them, and claw hollows for birds to nest in
 *       ({@code sunBearHollowChance}).</li>
 *   <li>Gharials drive fish into Fish Traps ({@code gharialTrapRadius}), and bury their eggs in sandbanks ({@code gharialHatchChance}).</li>
 *   <li>Snow monkeys wash the earth off your roots ({@code snowMonkeyWashChance}).</li>
 * </ul>
 */
public final class AsianForests {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> GIBBON_HOOT = sound("entity.gibbon.hoot");
    /** A string of whoops that climbs and climbs, and bubbles over at the top. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GIBBON_SONG = sound("entity.gibbon.song");
    /** The same with a boom from the throat sac before each. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SIAMANG_SONG = sound("entity.gibbon.siamang_song");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIBBON_SQUEAL = sound("entity.gibbon.squeal");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUN_BEAR_GRUNT = sound("entity.sun_bear.grunt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUN_BEAR_BARK = sound("entity.sun_bear.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SUN_BEAR_SLURP = sound("entity.sun_bear.slurp");
    public static final DeferredHolder<SoundEvent, SoundEvent> GHARIAL_HISS = sound("entity.gharial.hiss");
    /** An old male calling through the pot on his nose. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GHARIAL_BUZZ = sound("entity.gharial.buzz");
    public static final DeferredHolder<SoundEvent, SoundEvent> GHARIAL_SNAP = sound("entity.gharial.snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_MONKEY_COO = sound("entity.snow_monkey.coo");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_MONKEY_BARK = sound("entity.snow_monkey.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNOW_MONKEY_SQUEAL = sound("entity.snow_monkey.squeal");

    // --- The animals

    /** It's drawn every other tick: swinging from branch to branch, it moves fast. */
    public static final DeferredHolder<EntityType<?>, EntityType<GibbonEntity>> GIBBON = ModRegistries.ENTITY_TYPES.register("gibbon",
            () -> EntityType.Builder.of(GibbonEntity::new, MobCategory.CREATURE).sized(0.55F, 0.95F).eyeHeight(0.8F).passengerAttachments(0.7F)
                    .clientTrackingRange(10).updateInterval(2).build("gibbon"));
    public static final DeferredHolder<EntityType<?>, EntityType<SunBearEntity>> SUN_BEAR = ModRegistries.ENTITY_TYPES.register("sun_bear",
            () -> EntityType.Builder.of(SunBearEntity::new, MobCategory.CREATURE).sized(0.95F, 0.95F).eyeHeight(0.8F).clientTrackingRange(10).build("sun_bear"));
    public static final DeferredHolder<EntityType<?>, EntityType<GharialEntity>> GHARIAL = ModRegistries.ENTITY_TYPES.register("gharial",
            () -> EntityType.Builder.of(GharialEntity::new, MobCategory.CREATURE).sized(1.25F, 0.6F).eyeHeight(0.5F).clientTrackingRange(10).build("gharial"));
    public static final DeferredHolder<EntityType<?>, EntityType<SnowMonkeyEntity>> SNOW_MONKEY = ModRegistries.ENTITY_TYPES.register("snow_monkey",
            () -> EntityType.Builder.of(SnowMonkeyEntity::new, MobCategory.CREATURE).sized(0.6F, 0.75F).eyeHeight(0.62F).passengerAttachments(0.55F)
                    .immuneTo(Blocks.POWDER_SNOW).clientTrackingRange(10).build("snow_monkey"));

    public static final DeferredItem<DeferredSpawnEggItem> GIBBON_SPAWN_EGG = egg("gibbon", GIBBON, 0x2A2524, 0xE9DDC8);
    public static final DeferredItem<DeferredSpawnEggItem> SUN_BEAR_SPAWN_EGG = egg("sun_bear", SUN_BEAR, 0x1F1B1B, 0xF0A634);
    public static final DeferredItem<DeferredSpawnEggItem> GHARIAL_SPAWN_EGG = egg("gharial", GHARIAL, 0x7D8056, 0xCFC79A);
    public static final DeferredItem<DeferredSpawnEggItem> SNOW_MONKEY_SPAWN_EGG = egg("snow_monkey", SNOW_MONKEY, 0xA79A8B, 0xD8584E);
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(GIBBON_SPAWN_EGG, SUN_BEAR_SPAWN_EGG, GHARIAL_SPAWN_EGG, SNOW_MONKEY_SPAWN_EGG);

    /** Where a gharial has buried her eggs. */
    public static final DeferredBlock<GharialNestBlock> GHARIAL_NEST = ModRegistries.BLOCKS.register("gharial_nest",
            () -> new GharialNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.SAND).randomTicks().noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    // --- Tags and loot

    public static final TagKey<Item> GIBBON_FOOD = ItemTags.create(ReikosFarming.id("gibbon_food"));
    public static final TagKey<Item> SUN_BEAR_FOOD = ItemTags.create(ReikosFarming.id("sun_bear_food"));
    /** What sets a tame sun bear off to look for more of it. */
    public static final TagKey<Item> SUN_BEAR_HONEY = ItemTags.create(ReikosFarming.id("sun_bear_honey"));
    public static final TagKey<Item> GHARIAL_FOOD = ItemTags.create(ReikosFarming.id("gharial_food"));
    public static final TagKey<Item> SNOW_MONKEY_FOOD = ItemTags.create(ReikosFarming.id("snow_monkey_food"));
    /** The roots a snow monkey washes. */
    public static final TagKey<Item> SNOW_MONKEY_WASHES = ItemTags.create(ReikosFarming.id("snow_monkey_washes"));
    /** What a gibbon can hang from: branches, leaves and beams. */
    public static final TagKey<Block> GIBBON_HOLDS = BlockTags.create(ReikosFarming.id("gibbon_holds"));
    /** What a gharial buries her eggs in. */
    public static final TagKey<Block> GHARIAL_NEST_GROUND = BlockTags.create(ReikosFarming.id("gharial_nest_ground"));
    /** What sends a sun bear up a tree. */
    public static final TagKey<EntityType<?>> SUN_BEAR_THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("sun_bear_threats"));
    public static final TagKey<Biome> GIBBONS_SPAWN_IN = biomes("spawns_gibbons");
    public static final TagKey<Biome> SUN_BEARS_SPAWN_IN = biomes("spawns_sun_bears");
    public static final TagKey<Biome> GHARIALS_SPAWN_IN = biomes("spawns_gharials");
    public static final TagKey<Biome> SNOW_MONKEYS_SPAWN_IN = biomes("spawns_snow_monkeys");

    /** What a gibbon brings down from the treetops. */
    public static final ResourceKey<LootTable> GIBBON_FRUIT_LOOT = ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/gibbon_treetop_fruit"));

    private AsianForests() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static int gibbonSongRadius() {
        return Config.SPEC.isLoaded() ? Config.GIBBON_SONG_RADIUS.get() : Config.GIBBON_SONG_RADIUS.getDefault();
    }

    public static int gibbonFruitTime() {
        return Config.SPEC.isLoaded() ? Config.GIBBON_FRUIT_TIME.get() : Config.GIBBON_FRUIT_TIME.getDefault();
    }

    public static boolean sunBearsRaidNests() {
        return Config.SPEC.isLoaded() ? Config.SUN_BEARS_RAID_NESTS.get() : Config.SUN_BEARS_RAID_NESTS.getDefault();
    }

    public static double sunBearHollowChance() {
        return Config.SPEC.isLoaded() ? Config.SUN_BEAR_HOLLOW_CHANCE.get() : Config.SUN_BEAR_HOLLOW_CHANCE.getDefault();
    }

    public static int gharialTrapRadius() {
        return Config.SPEC.isLoaded() ? Config.GHARIAL_TRAP_RADIUS.get() : Config.GHARIAL_TRAP_RADIUS.getDefault();
    }

    public static double gharialHatchChance() {
        return Config.SPEC.isLoaded() ? Config.GHARIAL_HATCH_CHANCE.get() : Config.GHARIAL_HATCH_CHANCE.getDefault();
    }

    public static double snowMonkeyWashChance() {
        return Config.SPEC.isLoaded() ? Config.SNOW_MONKEY_WASH_CHANCE.get() : Config.SNOW_MONKEY_WASH_CHANCE.getDefault();
    }

    // --- What they do

    /** Whether a family of gibbons that trusts people has sung near {@code pos} in the last day: monkeys don't come raiding there. */
    public static boolean isGibbonGround(ServerLevel level, BlockPos pos) {
        int radius = gibbonSongRadius();
        return radius > 0 && !level.getEntitiesOfClass(GibbonEntity.class, new AABB(pos).inflate(radius, 24.0, radius), GibbonEntity::holdsGround).isEmpty();
    }

    /** One roll of {@code table}, where {@code finder} is. */
    public static List<ItemStack> forage(ServerLevel level, Entity finder, ResourceKey<LootTable> table) {
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, finder.position())
                .withParameter(LootContextParams.THIS_ENTITY, finder)
                .create(LootContextParamSets.GIFT));
    }

    /** On soft ground or the snow, in the light; a gharial only by the water. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        var ground = level.getBlockState(pos.below());
        boolean stands = ground.is(BlockTags.DIRT) || ground.is(BlockTags.SAND) && type == GHARIAL.get()
                || (ground.is(BlockTags.SNOW) || ground.is(BlockTags.BASE_STONE_OVERWORLD)) && type == SNOW_MONKEY.get();
        return stands && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8)
                && (type != GHARIAL.get() || MobSpawnType.isSpawner(spawnType) || Plains.isByWater(level, pos));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(GIBBON.get(), GibbonEntity.createAttributes().build());
            event.put(SUN_BEAR.get(), SunBearEntity.createAttributes().build());
            event.put(GHARIAL.get(), GharialEntity.createAttributes().build());
            event.put(SNOW_MONKEY.get(), SnowMonkeyEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(GIBBON.get(), SUN_BEAR.get(), GHARIAL.get(), SNOW_MONKEY.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AsianForests::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
