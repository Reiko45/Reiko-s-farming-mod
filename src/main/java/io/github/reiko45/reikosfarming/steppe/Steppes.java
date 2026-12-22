package io.github.reiko45.reikosfarming.steppe;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.dairy.SettlingFoodItem;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.parlor.MilkBottleItem;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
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
 * The animals of the steppe, the sea of grass that never ends: saigas ({@link SaigaEntity}), wild horses ({@link WildHorseEntity}), marbled
 * polecats ({@link MarbledPolecatEntity}) and great bustards ({@link GreatBustardEntity}).
 *
 * <ul>
 *   <li>Saigas wander on every few days ({@code saigaMigrationDays}), have twins as often as not ({@code saigaTwinChance}), and sow
 *       {@link FeatherGrassBlock Feather Grass} as they graze ({@code saigaSowChance}).</li>
 *   <li>Wild horses have to be won over by hand before anyone rides one ({@code wildHorseGentleMeals}). A mare with a foal gives Mare's
 *       Milk ({@code mareMilkTime}), and that sours into Kumis in the crock.</li>
 *   <li>Marbled polecats keep mice from moving in at night ({@code polecatRadius}), and spray ({@code polecatsSpray}).</li>
 *   <li>Great bustards pick bugs off the crops by day ({@code bustardPestRadius}), and a pair may come to a
 *       {@link BustardNestBlock Bustard Nest} ({@code bustardArrivalChance}).</li>
 * </ul>
 */
public final class Steppes {
    /** How often bustards may come to an empty nest, in ticks, and how far round each player nests are looked over. */
    public static final int CHECK_INTERVAL = 1200;
    public static final int CHECK_REACH = 48;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A saiga's bleat, through the whole of its nose. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SAIGA_BLEAT = sound("entity.saiga.bleat");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAIGA_SNORT = sound("entity.saiga.snort");
    public static final DeferredHolder<SoundEvent, SoundEvent> POLECAT_CHATTER = sound("entity.marbled_polecat.chatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> POLECAT_HISS = sound("entity.marbled_polecat.hiss");
    public static final DeferredHolder<SoundEvent, SoundEvent> POLECAT_HURT = sound("entity.marbled_polecat.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSTARD_GRUNT = sound("entity.great_bustard.grunt");
    /** The hollow boom of a cock showing off. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSTARD_BOOM = sound("entity.great_bustard.boom");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUSTARD_PEEP = sound("entity.great_bustard.peep");

    // --- The animals

    public static final DeferredHolder<EntityType<?>, EntityType<SaigaEntity>> SAIGA = ModRegistries.ENTITY_TYPES.register("saiga",
            () -> EntityType.Builder.of(SaigaEntity::new, MobCategory.CREATURE).sized(0.8F, 1.15F).eyeHeight(1.0F).clientTrackingRange(10).build("saiga"));
    public static final DeferredHolder<EntityType<?>, EntityType<WildHorseEntity>> WILD_HORSE = ModRegistries.ENTITY_TYPES.register("wild_horse",
            () -> EntityType.Builder.of(WildHorseEntity::new, MobCategory.CREATURE).sized(1.3F, 1.5F).eyeHeight(1.42F).passengerAttachments(1.24F)
                    .clientTrackingRange(10).build("wild_horse"));
    public static final DeferredHolder<EntityType<?>, EntityType<MarbledPolecatEntity>> MARBLED_POLECAT = ModRegistries.ENTITY_TYPES.register("marbled_polecat",
            () -> EntityType.Builder.of(MarbledPolecatEntity::new, MobCategory.CREATURE).sized(0.5F, 0.4F).eyeHeight(0.3F).clientTrackingRange(8).build("marbled_polecat"));
    public static final DeferredHolder<EntityType<?>, EntityType<GreatBustardEntity>> GREAT_BUSTARD = ModRegistries.ENTITY_TYPES.register("great_bustard",
            () -> EntityType.Builder.of(GreatBustardEntity::new, MobCategory.CREATURE).sized(0.75F, 1.15F).eyeHeight(1.05F).clientTrackingRange(10).build("great_bustard"));

    public static final DeferredItem<DeferredSpawnEggItem> SAIGA_SPAWN_EGG = egg("saiga", SAIGA, 0xC9A66B, 0xF1E7D3);
    public static final DeferredItem<DeferredSpawnEggItem> WILD_HORSE_SPAWN_EGG = egg("wild_horse", WILD_HORSE, 0xB98246, 0x3A2A1E);
    public static final DeferredItem<DeferredSpawnEggItem> MARBLED_POLECAT_SPAWN_EGG = egg("marbled_polecat", MARBLED_POLECAT, 0x2E211B, 0xE4B24A);
    public static final DeferredItem<DeferredSpawnEggItem> GREAT_BUSTARD_SPAWN_EGG = egg("great_bustard", GREAT_BUSTARD, 0xB4662F, 0xC6CBD2);

    // --- What they give, and what's put out for them

    public static final DeferredBlock<FeatherGrassBlock> FEATHER_GRASS = ModRegistries.BLOCKS.register("feather_grass",
            () -> new FeatherGrassBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).noCollission().instabreak().sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XZ).ignitedByLava().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> FEATHER_GRASS_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FEATHER_GRASS);
    public static final DeferredBlock<BustardNestBlock> BUSTARD_NEST = ModRegistries.BLOCKS.register("bustard_nest",
            () -> new BustardNestBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.3F).sound(SoundType.GRASS).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> BUSTARD_NEST_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BUSTARD_NEST);
    public static final DeferredHolder<PoiType, PoiType> BUSTARD_NEST_POI = ModRegistries.POI_TYPES.register("bustard_nest",
            () -> new PoiType(ImmutableSet.copyOf(BUSTARD_NEST.get().getStateDefinition().getPossibleStates()), 0, 1));
    /** A bottle of Mare's Milk: thin and sweet, and it's milk like any other. */
    public static final DeferredItem<MilkBottleItem> MARE_MILK = ModRegistries.ITEMS.register("mare_milk",
            () -> new MilkBottleItem(new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)));
    /** Mare's milk gone sour and fizzy in the crock: the drink of the steppe. It puts the strength back in tired arms. */
    public static final DeferredItem<SettlingFoodItem> KUMIS = ModRegistries.ITEMS.register("kumis", () -> new SettlingFoodItem(
            new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()),
            true, List.of(MobEffects.WEAKNESS, MobEffects.DIG_SLOWDOWN), "item.reikosfarming.kumis.hint"));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SAIGA_SPAWN_EGG, WILD_HORSE_SPAWN_EGG, MARBLED_POLECAT_SPAWN_EGG,
            GREAT_BUSTARD_SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(FEATHER_GRASS_ITEM, BUSTARD_NEST_ITEM, MARE_MILK, KUMIS);

    // --- Tags

    public static final TagKey<Item> SAIGA_FOOD = ItemTags.create(ReikosFarming.id("saiga_food"));
    /** What wins a marbled polecat over: raw meat and eggs. */
    public static final TagKey<Item> POLECAT_FOOD = ItemTags.create(ReikosFarming.id("polecat_food"));
    /** Seeds, grain and grubs. */
    public static final TagKey<Item> BUSTARD_FOOD = ItemTags.create(ReikosFarming.id("bustard_food"));
    /** What starts a batch of Kumis in the crock, and isn't used up: a bottle of Kumis kept back. */
    public static final TagKey<Item> KUMIS_CULTURES = ItemTags.create(ReikosFarming.id("kumis_cultures"));
    /** What marbled polecats hunt. */
    public static final TagKey<EntityType<?>> POLECAT_PREY = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("polecat_prey"));
    public static final TagKey<Biome> SAIGAS_SPAWN_IN = biomes("spawns_saigas");
    public static final TagKey<Biome> WILD_HORSES_SPAWN_IN = biomes("spawns_wild_horses");
    public static final TagKey<Biome> MARBLED_POLECATS_SPAWN_IN = biomes("spawns_marbled_polecats");
    public static final TagKey<Biome> GREAT_BUSTARDS_SPAWN_IN = biomes("spawns_great_bustards");
    public static final TagKey<Biome> HAS_FEATHER_GRASS = biomes("has_feather_grass");

    private Steppes() {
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

    public static int saigaMigrationDays() {
        return Config.SPEC.isLoaded() ? Config.SAIGA_MIGRATION_DAYS.get() : Config.SAIGA_MIGRATION_DAYS.getDefault();
    }

    public static double saigaTwinChance() {
        return Config.SPEC.isLoaded() ? Config.SAIGA_TWIN_CHANCE.get() : Config.SAIGA_TWIN_CHANCE.getDefault();
    }

    public static double saigaSowChance() {
        return Config.SPEC.isLoaded() ? Config.SAIGA_SOW_CHANCE.get() : Config.SAIGA_SOW_CHANCE.getDefault();
    }

    public static int gentleMeals() {
        return Config.SPEC.isLoaded() ? Config.WILD_HORSE_GENTLE_MEALS.get() : Config.WILD_HORSE_GENTLE_MEALS.getDefault();
    }

    public static boolean wildHorsesPawSnow() {
        return Config.SPEC.isLoaded() ? Config.WILD_HORSES_PAW_SNOW.get() : Config.WILD_HORSES_PAW_SNOW.getDefault();
    }

    public static int mareMilkTime() {
        return Config.SPEC.isLoaded() ? Config.MARE_MILK_TIME.get() : Config.MARE_MILK_TIME.getDefault();
    }

    public static boolean polecatsSpray() {
        return Config.SPEC.isLoaded() ? Config.POLECATS_SPRAY.get() : Config.POLECATS_SPRAY.getDefault();
    }

    public static int polecatRadius() {
        return Config.SPEC.isLoaded() ? Config.POLECAT_RADIUS.get() : Config.POLECAT_RADIUS.getDefault();
    }

    public static int bustardPestRadius() {
        return Config.SPEC.isLoaded() ? Config.BUSTARD_PEST_RADIUS.get() : Config.BUSTARD_PEST_RADIUS.getDefault();
    }

    public static double bustardArrivalChance() {
        return Config.SPEC.isLoaded() ? Config.BUSTARD_ARRIVAL_CHANCE.get() : Config.BUSTARD_ARRIVAL_CHANCE.getDefault();
    }

    public static int bustardDisplayTime() {
        return Config.SPEC.isLoaded() ? Config.BUSTARD_DISPLAY_TIME.get() : Config.BUSTARD_DISPLAY_TIME.getDefault();
    }

    public static int bustardHatchTime() {
        return Config.SPEC.isLoaded() ? Config.BUSTARD_HATCH_TIME.get() : Config.BUSTARD_HATCH_TIME.getDefault();
    }

    // --- Polecats and mice

    /** Whether a marbled polecat would go for {@code entity}: always for a mouse, and for the rest unless predators don't hunt. */
    public static boolean isPolecatPrey(LivingEntity entity) {
        if (!entity.isAlive() || !entity.getType().is(POLECAT_PREY) || entity.isInvulnerable() || entity.isInWater() || entity.isPassenger()
                || Predators.spareNamed() && entity.hasCustomName() || entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null) {
            return false;
        }
        return Predators.hunt() || entity.getType() == Mice.ENTITY.get();
    }

    /** Whether a grown marbled polecat's about near {@code pos}, and it's night: no mouse moves in then. */
    public static boolean polecatWatches(Level level, BlockPos pos) {
        int radius = polecatRadius();
        return radius > 0 && level.isNight() && !level.getEntitiesOfClass(MarbledPolecatEntity.class, new AABB(pos).inflate(radius, 6.0, radius),
                polecat -> polecat.isAlive() && !polecat.isBaby()).isEmpty();
    }

    // --- Bustards and their nests

    /** Once a minute by day, a pair of bustards may come to each empty nest near a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % CHECK_INTERVAL != 0 || level.isNight()) {
            return;
        }
        RandomSource random = level.getRandom();
        Shores.eachNearPlayers(level, BUSTARD_NEST_POI.getKey(), CHECK_REACH, nest -> {
            if (random.nextDouble() < bustardArrivalChance() && BustardNestBlock.isGoodSpot(level, nest)) {
                bustardsArrive(level, nest, random);
            }
        });
    }

    /** A pair of wild great bustards flies in to the nest at {@code nest}, if no one lives there. Returns them. */
    public static List<GreatBustardEntity> bustardsArrive(ServerLevel level, BlockPos nest, RandomSource random) {
        List<GreatBustardEntity> pair = new ArrayList<>();
        if (!BustardNestBlock.residents(level, nest).isEmpty()) {
            return pair;
        }
        SpawnGroupData group = null;
        for (int i = 0; i < BustardNestBlock.PAIR; i++) {
            GreatBustardEntity bustard = GREAT_BUSTARD.get().create(level);
            if (bustard == null) {
                break;
            }
            group = Shorebirds.flyIn(level, bustard, BustardNestBlock.top(nest).add(i * 1.5, 0.0, 0.0), group, random);
            if (group == null) {
                break;
            }
            bustard.setMale(i == 1);
            bustard.setHome(nest);
            bustard.setPersistenceRequired();
            pair.add(bustard);
        }
        return pair;
    }

    /** On grass or snow, in the light; or, for a polecat, at any hour. */
    private static boolean canSpawn(EntityType<? extends Animal> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(CragAnimals.SPAWNABLE_ON) && (type == MARBLED_POLECAT.get() ? level.canSeeSky(pos)
                : MobSpawnType.ignoresLightRequirements(spawnType) || level.getRawBrightness(pos, 0) > 8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(SAIGA.get(), SaigaEntity.createAttributes().build());
            event.put(WILD_HORSE.get(), WildHorseEntity.createAttributes().build());
            event.put(MARBLED_POLECAT.get(), MarbledPolecatEntity.createAttributes().build());
            event.put(GREAT_BUSTARD.get(), GreatBustardEntity.createAttributes().build());
        });
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> {
            for (EntityType<? extends Animal> type : List.of(SAIGA.get(), WILD_HORSE.get(), MARBLED_POLECAT.get())) {
                event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Steppes::canSpawn,
                        RegisterSpawnPlacementsEvent.Operation.REPLACE);
            }
            event.register(GREAT_BUSTARD.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GreatBustardEntity::checkBustardSpawnRules,
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        });
        NeoForge.EVENT_BUS.addListener(Steppes::onLevelTick);
    }
}
