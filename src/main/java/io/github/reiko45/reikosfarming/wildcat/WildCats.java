package io.github.reiko45.reikosfarming.wildcat;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The small wild cats: servals ({@link ServalEntity}) and caracals ({@link CaracalEntity}) of the savanna, lynx ({@link LynxEntity}) of the
 * northern woods, Pallas's cats ({@link PallasCatEntity}) of the cold heights and sand cats ({@link SandCatEntity}) of the desert.
 *
 * <ul>
 *   <li>Four of the five can be won over with raw meat or fish, crouching ({@code wildCatTrustChance}), sooner after a game with a
 *       {@link FeatherLureItem Feather Lure}. A wild serval, caracal or lynx takes poultry now and then ({@code wildCatsTakePoultry}).</li>
 *   <li>With any grown one about at night, no mouse moves in within {@code wildCatRadius} blocks.</li>
 *   <li>A caracal swats phantoms out of the air ({@code caracalLeapHeight}); a lynx keeps foxes and other hunters off
 *       ({@code lynxGuardRadius}); a sand cat hunts snakes; a Pallas's cat leaves its fluff ({@code pallasFluffTime}).</li>
 * </ul>
 */
public final class WildCats {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_HISS = sound("entity.small_cat.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_YOWL = sound("entity.small_cat.yowl");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAT_PURR = sound("entity.small_cat.purr");
    /** A serval's high, short cry, over and over. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SERVAL_CHIRP = sound("entity.serval.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> CARACAL_GROWL = sound("entity.caracal.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> LYNX_CALL = sound("entity.lynx.call");
    /** Like a small dog that has been trodden on. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PALLAS_CAT_YIP = sound("entity.pallas_cat.yip");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAND_CAT_BARK = sound("entity.sand_cat.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> LURE_SWISH = sound("item.feather_lure.swish");

    // --- The cats

    public static final DeferredHolder<EntityType<?>, EntityType<ServalEntity>> SERVAL = ModRegistries.ENTITY_TYPES.register("serval",
            () -> EntityType.Builder.of(ServalEntity::new, MobCategory.CREATURE).sized(0.65F, 0.95F).eyeHeight(0.85F).clientTrackingRange(10).build("serval"));
    public static final DeferredHolder<EntityType<?>, EntityType<CaracalEntity>> CARACAL = ModRegistries.ENTITY_TYPES.register("caracal",
            () -> EntityType.Builder.of(CaracalEntity::new, MobCategory.CREATURE).sized(0.65F, 0.8F).eyeHeight(0.7F).clientTrackingRange(10).build("caracal"));
    public static final DeferredHolder<EntityType<?>, EntityType<LynxEntity>> LYNX = ModRegistries.ENTITY_TYPES.register("lynx",
            () -> EntityType.Builder.of(LynxEntity::new, MobCategory.CREATURE).sized(0.75F, 0.95F).eyeHeight(0.8F).clientTrackingRange(10).build("lynx"));
    public static final DeferredHolder<EntityType<?>, EntityType<PallasCatEntity>> PALLAS_CAT = ModRegistries.ENTITY_TYPES.register("pallas_cat",
            () -> EntityType.Builder.of(PallasCatEntity::new, MobCategory.CREATURE).sized(0.6F, 0.5F).eyeHeight(0.4F).clientTrackingRange(8).build("pallas_cat"));
    public static final DeferredHolder<EntityType<?>, EntityType<SandCatEntity>> SAND_CAT = ModRegistries.ENTITY_TYPES.register("sand_cat",
            () -> EntityType.Builder.of(SandCatEntity::new, MobCategory.CREATURE).sized(0.55F, 0.5F).eyeHeight(0.42F).clientTrackingRange(8).build("sand_cat"));

    public static final DeferredItem<DeferredSpawnEggItem> SERVAL_SPAWN_EGG = egg("serval", SERVAL, 0xD9A24A, 0x241A12);
    public static final DeferredItem<DeferredSpawnEggItem> CARACAL_SPAWN_EGG = egg("caracal", CARACAL, 0xB4683A, 0x1E1613);
    public static final DeferredItem<DeferredSpawnEggItem> LYNX_SPAWN_EGG = egg("lynx", LYNX, 0xB3AA9E, 0x3B322C);
    public static final DeferredItem<DeferredSpawnEggItem> PALLAS_CAT_SPAWN_EGG = egg("pallas_cat", PALLAS_CAT, 0x9C9484, 0xF0EADC);
    public static final DeferredItem<DeferredSpawnEggItem> SAND_CAT_SPAWN_EGG = egg("sand_cat", SAND_CAT, 0xDDBF8C, 0xA8602F);

    // --- What's made for them, and what they leave

    public static final DeferredItem<FeatherLureItem> FEATHER_LURE = ModRegistries.ITEMS.register("feather_lure",
            () -> new FeatherLureItem(new Item.Properties().durability(96)));
    /** The thickest fur there is on any cat: it stuffs quilts and pillows as well as down does. */
    public static final DeferredItem<Item> PALLAS_FLUFF = ModRegistries.ITEMS.registerSimpleItem("pallas_fluff");

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SERVAL_SPAWN_EGG, CARACAL_SPAWN_EGG, LYNX_SPAWN_EGG, PALLAS_CAT_SPAWN_EGG, SAND_CAT_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(FEATHER_LURE, PALLAS_FLUFF);

    // --- Tags

    /** What wins a small wild cat over: raw meat and fish. */
    public static final TagKey<Item> CAT_FOOD = ItemTags.create(ReikosFarming.id("wild_cat_food"));
    public static final TagKey<EntityType<?>> SERVAL_PREY = entities("serval_prey");
    public static final TagKey<EntityType<?>> CARACAL_PREY = entities("caracal_prey");
    public static final TagKey<EntityType<?>> LYNX_PREY = entities("lynx_prey");
    public static final TagKey<EntityType<?>> PALLAS_CAT_PREY = entities("pallas_cat_prey");
    public static final TagKey<EntityType<?>> SAND_CAT_PREY = entities("sand_cat_prey");
    /** What a caracal swats out of the air. */
    public static final TagKey<EntityType<?>> CARACAL_SWATS = entities("caracal_swats");
    /** The hunters a lynx won't have on its patch. */
    public static final TagKey<EntityType<?>> LYNX_RIVALS = entities("lynx_rivals");
    /** The other cats that come running for a Feather Lure. */
    public static final TagKey<EntityType<?>> PLAYS_WITH_LURE = entities("plays_with_feather_lure");
    public static final TagKey<Block> SPAWNABLE_ON = BlockTags.create(ReikosFarming.id("wild_cats_spawnable_on"));
    public static final TagKey<Biome> SERVALS_SPAWN_IN = biomes("spawns_servals");
    public static final TagKey<Biome> CARACALS_SPAWN_IN = biomes("spawns_caracals");
    public static final TagKey<Biome> LYNX_SPAWN_IN = biomes("spawns_lynx");
    public static final TagKey<Biome> PALLAS_CATS_SPAWN_IN = biomes("spawns_pallas_cats");
    public static final TagKey<Biome> SAND_CATS_SPAWN_IN = biomes("spawns_sand_cats");

    private WildCats() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static TagKey<EntityType<?>> entities(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id(name));
    }

    private static TagKey<Biome> biomes(String name) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id(name));
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, Supplier<? extends EntityType<? extends Mob>> type, int back, int spots) {
        return ModRegistries.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, back, spots, new Item.Properties()));
    }

    // --- Config

    public static double trustChance() {
        return Config.SPEC.isLoaded() ? Config.WILD_CAT_TRUST_CHANCE.get() : Config.WILD_CAT_TRUST_CHANCE.getDefault();
    }

    public static boolean takePoultry() {
        return Config.SPEC.isLoaded() ? Config.WILD_CATS_TAKE_POULTRY.get() : Config.WILD_CATS_TAKE_POULTRY.getDefault();
    }

    public static int watchRadius() {
        return Config.SPEC.isLoaded() ? Config.WILD_CAT_RADIUS.get() : Config.WILD_CAT_RADIUS.getDefault();
    }

    public static int caracalLeapHeight() {
        return Config.SPEC.isLoaded() ? Config.CARACAL_LEAP_HEIGHT.get() : Config.CARACAL_LEAP_HEIGHT.getDefault();
    }

    public static int lynxGuardRadius() {
        return Config.SPEC.isLoaded() ? Config.LYNX_GUARD_RADIUS.get() : Config.LYNX_GUARD_RADIUS.getDefault();
    }

    public static int pallasFluffTime() {
        return Config.SPEC.isLoaded() ? Config.PALLAS_FLUFF_TIME.get() : Config.PALLAS_FLUFF_TIME.getDefault();
    }

    // --- Cats and mice

    /** Whether a grown small wild cat's about near {@code pos}, and it's night: no mouse moves in then. */
    public static boolean catWatches(Level level, BlockPos pos) {
        int radius = watchRadius();
        return radius > 0 && level.isNight() && !level.getEntitiesOfClass(SmallCatEntity.class, new AABB(pos).inflate(radius, 6.0, radius),
                cat -> cat.isAlive() && !cat.isBaby()).isEmpty();
    }

    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(SPAWNABLE_ON) && (MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(SERVAL.get(), ServalEntity.createAttributes().build());
            event.put(CARACAL.get(), CaracalEntity.createAttributes().build());
            event.put(LYNX.get(), LynxEntity.createAttributes().build());
            event.put(PALLAS_CAT.get(), PallasCatEntity.createAttributes().build());
            event.put(SAND_CAT.get(), SandCatEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(SERVAL.get(), CARACAL.get(), LYNX.get(), PALLAS_CAT.get(), SAND_CAT.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildCats::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
        });
    }
}
