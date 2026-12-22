package io.github.reiko45.reikosfarming.hummingbird;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.hummingbird.HummingbirdEntity.Kind;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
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
 * Hummingbirds: tiny birds that come to a Nectar Feeder and the flowers round it, and help the crops there set fruit.
 *
 * <ul>
 *   <li>A {@link NectarFeederBlock Nectar Feeder} stands on a post or hangs from a branch, and holds four bottles of
 *       {@link #NECTAR Nectar} (sugar water). One near a player with nectar in it draws a wild hummingbird in now and then by day
 *       ({@code hummingbirdArrivalChance} a minute, twice that with flowers near), up to
 *       {@value NectarFeederBlockEntity#MAX_VISITORS} to a feeder. Which kind depends on where it is ({@link #kindsAt}): only
 *       Anna's hummingbirds stay where it snows, and violet sabrewings live in the jungle.</li>
 *   <li>By day they pollinate as bees and butterflies do: a hummingbird within {@code pollinationRadius} blocks of a plant bees
 *       help grow, or living at a feeder within {@code hummingbirdRadius} blocks of it, helps it grow (see
 *       {@link io.github.reiko45.reikosfarming.bees.Pollination}), under glass or not.</li>
 *   <li>Trumpet-shaped blossoms ({@link #BLOSSOMS}: pumpkins, melons, peppers, beans and the like) are made for them: near a
 *       lived-in feeder they grow {@code hummingbirdBlossomChance} of the time (more often than bees alone manage), and one a
 *       bird drinks from may set fruit there and then.</li>
 * </ul>
 */
public final class Hummingbirds {
    /** How far round a feeder flowers count as near it, in blocks. */
    public static final int FLOWER_REACH = 8;
    /** How much Speed a bottle of Nectar gives you, in ticks. */
    public static final int NECTAR_RUSH = 200;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** The hum of its wings. */
    public static final DeferredHolder<SoundEvent, SoundEvent> HUM = sound("entity.hummingbird.hum");
    /** Dry, quick chirps. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHIRP = sound("entity.hummingbird.chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.hummingbird.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.hummingbird.death");

    public static final DeferredHolder<EntityType<?>, EntityType<HummingbirdEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("hummingbird",
            () -> EntityType.Builder.of(HummingbirdEntity::new, MobCategory.CREATURE)
                    .sized(0.25F, 0.25F)
                    .eyeHeight(0.18F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .build("hummingbird"));

    /** Shining green with a ruby throat. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("hummingbird_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x2F8F4E, 0xD0163F, new Item.Properties()));

    // --- The feeder

    public static final DeferredBlock<NectarFeederBlock> NECTAR_FEEDER = ModRegistries.BLOCKS.register("nectar_feeder",
            () -> new NectarFeederBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(0.6F)
                    .sound(SoundType.GLASS)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> NECTAR_FEEDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(NECTAR_FEEDER);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NectarFeederBlockEntity>> NECTAR_FEEDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("nectar_feeder",
                    () -> BlockEntityType.Builder.of(NectarFeederBlockEntity::new, NECTAR_FEEDER.get()).build(null));
    /** So hummingbirds and blossoms find the feeders round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> NECTAR_FEEDER_POI = ModRegistries.POI_TYPES.register("nectar_feeder",
            () -> new PoiType(ImmutableSet.copyOf(NECTAR_FEEDER.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** Sugar water, as sweet as a flower's: for the feeder, or a quick sugar rush for you. The bottle comes back. */
    public static final DeferredItem<DrinkItem> NECTAR = ModRegistries.ITEMS.register("nectar", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .craftRemainder(Items.GLASS_BOTTLE)
            .food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, NECTAR_RUSH, 0), 1.0F)
                    .build())));

    /** The Nectar Feeder and Nectar, after the Bird Feeder and Bird Seed. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(NECTAR_FEEDER_ITEM, NECTAR);

    // --- Tags

    /** What hummingbirds drink from: flowers, and {@link #BLOSSOMS}. */
    public static final TagKey<Block> FLOWERS = BlockTags.create(ReikosFarming.id("hummingbird_flowers"));
    /** Crops and fruit plants with the deep, trumpet-shaped blossoms hummingbirds pollinate best. */
    public static final TagKey<Block> BLOSSOMS = BlockTags.create(ReikosFarming.id("hummingbird_blossoms"));
    /** What brings a hummingbird to hover in front of you when you hold it: Nectar and flowers. */
    public static final TagKey<Item> LURES = ItemTags.create(ReikosFarming.id("hummingbird_lures"));
    /** Where wild hummingbirds live: flowery places, and the jungle. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_hummingbirds"));

    private Hummingbirds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.HUMMINGBIRD_RADIUS.get() : Config.HUMMINGBIRD_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.HUMMINGBIRD_ARRIVAL_CHANCE.get() : Config.HUMMINGBIRD_ARRIVAL_CHANCE.getDefault();
    }

    public static boolean pollinates() {
        return Config.SPEC.isLoaded() ? Config.HUMMINGBIRD_POLLINATION.get() : Config.HUMMINGBIRD_POLLINATION.getDefault();
    }

    public static double blossomChance() {
        return Config.SPEC.isLoaded() ? Config.HUMMINGBIRD_BLOSSOM_CHANCE.get() : Config.HUMMINGBIRD_BLOSSOM_CHANCE.getDefault();
    }

    // --- Where they live

    /** The kinds of hummingbird that live at {@code pos}: only Anna's where it snows, only violet sabrewings in the jungle. */
    public static List<Kind> kindsAt(LevelReader level, BlockPos pos) {
        if (level.getBiome(pos).is(BiomeTags.IS_JUNGLE)) {
            return List.of(Kind.VIOLET_SABREWING);
        }
        if (Yaks.climate(level, pos) == Yaks.Climate.COLD) {
            return List.of(Kind.ANNAS);
        }
        return List.of(Kind.RUBY_THROATED, Kind.RUFOUS, Kind.ANNAS);
    }

    /** Whether there's a flower for a hummingbird within {@value #FLOWER_REACH} blocks of {@code pos}. */
    public static boolean flowersNear(Level level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-FLOWER_REACH, -4, -FLOWER_REACH), pos.offset(FLOWER_REACH, 4, FLOWER_REACH))) {
            if (level.isLoaded(at) && level.getBlockState(at).is(FLOWERS)) {
                return true;
            }
        }
        return false;
    }

    // --- Feeders

    /** The Nectar Feeders within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<NectarFeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return WildBirds.homesNear(level, NECTAR_FEEDER_POI.getKey(), NectarFeederBlockEntity.class, pos, radius);
    }

    /** Whether hummingbirds live at a feeder within {@code hummingbirdRadius} blocks of {@code pos}. */
    public static boolean livedInFeederNear(ServerLevel level, BlockPos pos) {
        return feedersNear(level, pos, radius()).stream().anyMatch(feeder -> feeder.visitorCount() > 0);
    }

    // --- Pollination

    /**
     * Whether a hummingbird pollinates the plant at {@code pos}: by day, with one within {@code reach} blocks or living at a feeder
     * within {@code hummingbirdRadius} (when {@code hummingbirdPollination} is on).
     */
    public static boolean isPollinated(ServerLevel level, BlockPos pos, int reach) {
        return pollinates() && WildBirds.isOutTime(level) && (livedInFeederNear(level, pos)
                || !level.getEntitiesOfClass(HummingbirdEntity.class, new AABB(pos).inflate(reach), HummingbirdEntity::isAlive).isEmpty());
    }

    /**
     * The chance hummingbirds give the plant at {@code pos} to grow in a growth attempt: {@code hummingbirdBlossomChance} for one of
     * their {@link #BLOSSOMS} by day near a lived-in feeder, else none.
     */
    public static double blossomChance(ServerLevel level, BlockPos pos, BlockState state) {
        return pollinates() && state.is(BLOSSOMS) && WildBirds.isOutTime(level) && livedInFeederNear(level, pos) ? blossomChance() : 0.0;
    }

    /** The blossom on the plant at {@code pos} sets: it grows a stage, if it isn't grown. Returns whether it did. */
    public static boolean setFruit(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState grown = null;
        if (state.getBlock() instanceof CropBlock crop) {
            grown = crop.isMaxAge(state) ? null : crop.getStateForAge(crop.getAge(state) + 1);
        } else if (state.getBlock() instanceof StemBlock) {
            grown = state.getValue(StemBlock.AGE) >= StemBlock.MAX_AGE ? null : state.setValue(StemBlock.AGE, state.getValue(StemBlock.AGE) + 1);
        } else if (state.getBlock() instanceof BonemealableBlock plant && plant.isValidBonemealTarget(level, pos, state)) {
            plant.performBonemeal(level, level.getRandom(), pos, state);
            level.levelEvent(2011, pos, 15);
            return true;
        }
        if (grown == null) {
            return false;
        }
        level.setBlockAndUpdate(pos, grown);
        level.levelEvent(2011, pos, 15); // the sparkle bees leave on a crop they've pollinated
        return true;
    }

    // --- Birds coming to feeders

    /**
     * Once a minute by day in each level: with {@code hummingbirdArrivalChance} (twice that with flowers near), a wild hummingbird
     * comes to each feeder with nectar and room within {@value WildBirds#ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !WildBirds.isArrivalTick(level) || arrivalChance() <= 0.0) {
            return;
        }
        for (NectarFeederBlockEntity feeder : WildBirds.homesNearPlayers(level, NECTAR_FEEDER_POI.getKey(), NectarFeederBlockEntity.class)) {
            if (feeder.hasRoom() && !feeder.isEmpty()
                    && level.getRandom().nextDouble() < arrivalChance() * (flowersNear(level, feeder.getBlockPos()) ? 2.0 : 1.0)) {
                arrive(level, feeder, level.getRandom());
            }
        }
    }

    /**
     * A wild hummingbird of a kind that lives here zips in to {@code feeder}. Returns it, or null if there's no room, no nectar or
     * no open air for it to come from.
     */
    @Nullable
    public static HummingbirdEntity arrive(ServerLevel level, NectarFeederBlockEntity feeder, RandomSource random) {
        if (!feeder.hasRoom() || feeder.isEmpty()) {
            return null;
        }
        List<Kind> kinds = kindsAt(level, feeder.getBlockPos());
        Kind kind = kinds.get(random.nextInt(kinds.size()));
        HummingbirdEntity bird = WildBirds.flyIn(level, ENTITY.get(), feeder.getBlockPos(), 8, 14, 3, random, arrived -> arrived.setKind(kind));
        if (bird != null) {
            feeder.takeIn(bird);
        }
        return bird;
    }

    // --- Events

    /** A hummingbird that dies leaves room at its feeder for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof HummingbirdEntity bird && bird.level() instanceof ServerLevel) {
            bird.leaveHome();
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), HummingbirdEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildBirds::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Hummingbirds::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Hummingbirds::onLivingDeath);
    }
}
