package io.github.reiko45.reikosfarming.songbird;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity.Species;
import io.github.reiko45.reikosfarming.woodland.Birdsong;
import io.github.reiko45.reikosfarming.yak.Yaks;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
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
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Songbirds: robins, cardinals and blue jays, the garden birds that come to a Bird Feeder.
 *
 * <ul>
 *   <li>A {@link BirdFeederBlock Bird Feeder} stands on a fence post or a block, or hangs from a branch or a beam, and holds up to
 *       a stack of one food. Each kind of bird eats only some foods ({@link Species#food}): cardinals seed, blue jays seed, peanuts,
 *       nuts and corn, and robins, who don't eat seed, berries, fruit and earthworms. A feeder near a player with a food that
 *       suits a kind of bird draws a wild one in now and then by day ({@code songbirdArrivalChance} a minute), up to
 *       {@value BirdFeederBlockEntity#MAX_VISITORS} birds to a feeder. Cardinals come in pairs. No robins come where it snows
 *       (they've gone south for the winter), and blue jays only to a feeder with trees close by.</li>
 *   <li>The birds stay round their feeder: they come to it for a meal every couple of minutes by day, hop about the ground
 *       foraging, sing from a perch (most at dawn), and roost in the trees at night. A bird whose feeder has had nothing for it
 *       for a day flies off.</li>
 *   <li>They eat the bugs off the crops within {@code songbirdRadius} blocks of their feeder: a bird that spots a crop with pests
 *       flies down and picks it clean, and while birds live at a feeder, bugs that would settle on a crop near it by day are
 *       eaten first {@code songbirdPestChance} of the time. (Bats do the same by night.)</li>
 *   <li>Their singing cheers the farm animals: a cared-for animal within {@code songbirdRadius} blocks of a feeder the birds have
 *       eaten at today is happier ({@value #MOOD_BIRDSONG}).</li>
 *   <li>A blue jay screams at a fox, a cat, a ferret or a phantom near it: the other songbirds round about scatter for cover and
 *       keep off the feeder a while, and the intruder glows for a few seconds so you can see it. A jay at the feeder chases the
 *       smaller birds off it, too.</li>
 * </ul>
 */
public final class Songbirds {
    /** How often a wild songbird may come to a feeder, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player feeders are looked over for a bird to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a songbird with no feeder looks for one with food for it and room. */
    public static final int FEEDER_SEARCH = 32;
    /** How near a feeder trees must be for blue jays to come to it, in blocks. */
    public static final int JAY_TREES = 12;
    /** How a cared-for animal's mood is lifted by birdsong. */
    public static final float MOOD_BIRDSONG = 5.0F;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A robin's carol: rich, whistled phrases rising and falling, "cheerily, cheer up, cheer up". */
    public static final DeferredHolder<SoundEvent, SoundEvent> ROBIN_SONG = sound("entity.robin.song");
    /** A cardinal's song: loud, clear slurred whistles, "cheer, cheer, cheer, birdie birdie birdie". */
    public static final DeferredHolder<SoundEvent, SoundEvent> CARDINAL_SONG = sound("entity.cardinal.song");
    /** A blue jay's "jay! jay!", and the bell-like whistle it gives too. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLUE_JAY_CALL = sound("entity.blue_jay.call");
    /** A blue jay's harsh, loud scream at a predator. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BLUE_JAY_ALARM = sound("entity.blue_jay.alarm");
    /** A sharp alarm chip, when one's hurt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SONGBIRD_HURT = sound("entity.songbird.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SONGBIRD_DEATH = sound("entity.songbird.death");

    public static final DeferredHolder<EntityType<?>, EntityType<SongbirdEntity>> ROBIN = bird("robin");
    public static final DeferredHolder<EntityType<?>, EntityType<SongbirdEntity>> CARDINAL = bird("cardinal");
    public static final DeferredHolder<EntityType<?>, EntityType<SongbirdEntity>> BLUE_JAY = bird("blue_jay");

    /** A grey-brown back and a brick-orange breast. */
    public static final DeferredItem<DeferredSpawnEggItem> ROBIN_SPAWN_EGG = ModRegistries.ITEMS.register("robin_spawn_egg",
            () -> new DeferredSpawnEggItem(ROBIN, 0x5B4F45, 0xD8652B, new Item.Properties()));
    /** All red, with a black mask. */
    public static final DeferredItem<DeferredSpawnEggItem> CARDINAL_SPAWN_EGG = ModRegistries.ITEMS.register("cardinal_spawn_egg",
            () -> new DeferredSpawnEggItem(CARDINAL, 0xC3172C, 0x231616, new Item.Properties()));
    /** Bright blue, barred black and white. */
    public static final DeferredItem<DeferredSpawnEggItem> BLUE_JAY_SPAWN_EGG = ModRegistries.ITEMS.register("blue_jay_spawn_egg",
            () -> new DeferredSpawnEggItem(BLUE_JAY, 0x3B78C8, 0xEDEFF2, new Item.Properties()));

    // --- The feeder

    public static final DeferredBlock<BirdFeederBlock> BIRD_FEEDER = ModRegistries.BLOCKS.register("bird_feeder",
            () -> new BirdFeederBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> BIRD_FEEDER_ITEM =
            ModRegistries.ITEMS.registerSimpleBlockItem(BIRD_FEEDER);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BirdFeederBlockEntity>> BIRD_FEEDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bird_feeder",
                    () -> BlockEntityType.Builder.of(BirdFeederBlockEntity::new, BIRD_FEEDER.get()).build(null));
    /** So birds find the feeders round them quickly, and crops and animals the feeders round them. */
    public static final DeferredHolder<PoiType, PoiType> BIRD_FEEDER_POI = ModRegistries.POI_TYPES.register("bird_feeder",
            () -> new PoiType(ImmutableSet.copyOf(BIRD_FEEDER.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** A mix of seeds for the feeder: cardinals and blue jays love it (robins don't eat seed). */
    public static final DeferredItem<Item> BIRD_SEED = ModRegistries.ITEMS.registerSimpleItem("bird_seed");

    /** The spawn eggs, after the barn swallow's. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(ROBIN_SPAWN_EGG, CARDINAL_SPAWN_EGG, BLUE_JAY_SPAWN_EGG);
    /** The Bird Feeder and Bird Seed, after the Swallow Nest. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BIRD_FEEDER_ITEM, BIRD_SEED);

    // --- Tags

    /** What robins eat at a feeder: berries, fruit and earthworms (never seed). */
    public static final TagKey<Item> ROBIN_FOOD = ItemTags.create(ReikosFarming.id("songbird_food/robin"));
    /** What cardinals eat at a feeder: Bird Seed, sunflower seeds and other seeds. */
    public static final TagKey<Item> CARDINAL_FOOD = ItemTags.create(ReikosFarming.id("songbird_food/cardinal"));
    /** What blue jays eat at a feeder: Bird Seed, sunflower seeds, peanuts, nuts and corn. */
    public static final TagKey<Item> BLUE_JAY_FOOD = ItemTags.create(ReikosFarming.id("songbird_food/blue_jay"));
    /** Everything a Bird Feeder takes: all of the above. */
    public static final TagKey<Item> FEEDER_FOOD = ItemTags.create(ReikosFarming.id("bird_feeder_food"));
    /** What a blue jay screams at: foxes, cats, ocelots, ferrets and phantoms (a pet cat sitting is left alone). */
    public static final TagKey<EntityType<?>> PREDATORS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("songbird_predators"));

    private Songbirds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    private static DeferredHolder<EntityType<?>, EntityType<SongbirdEntity>> bird(String name) {
        return ModRegistries.ENTITY_TYPES.register(name, () -> EntityType.Builder.of(SongbirdEntity::new, MobCategory.CREATURE)
                .sized(0.4F, 0.4F)
                .eyeHeight(0.32F)
                .clientTrackingRange(8)
                .build(name));
    }

    /** Which kind of songbird an entity type is (robins for anything else). */
    public static Species speciesOf(EntityType<?> type) {
        if (type == CARDINAL.get()) {
            return Species.CARDINAL;
        }
        if (type == BLUE_JAY.get()) {
            return Species.BLUE_JAY;
        }
        return Species.ROBIN;
    }

    /** The entity type of a kind of songbird. */
    public static EntityType<SongbirdEntity> typeOf(Species species) {
        return switch (species) {
            case ROBIN -> ROBIN.get();
            case CARDINAL -> CARDINAL.get();
            case BLUE_JAY -> BLUE_JAY.get();
        };
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.SONGBIRD_RADIUS.get() : Config.SONGBIRD_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SONGBIRD_ARRIVAL_CHANCE.get() : Config.SONGBIRD_ARRIVAL_CHANCE.getDefault();
    }

    public static double pestChance() {
        return Config.SPEC.isLoaded() ? Config.SONGBIRD_PEST_CHANCE.get() : Config.SONGBIRD_PEST_CHANCE.getDefault();
    }

    public static boolean jayAlarms() {
        return Config.SPEC.isLoaded() ? Config.BLUE_JAY_ALARMS.get() : Config.BLUE_JAY_ALARMS.getDefault();
    }

    // --- Time of day

    /** Whether songbirds are up and about: by day. Never in a dimension without days. */
    public static boolean isOutTime(Level level) {
        return level.dimensionType().hasSkyLight() && !level.isNight();
    }

    /** Whether it's the dawn chorus: the first part of the morning, when the birds sing most. */
    public static boolean isDawn(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 23000L || time < 1500L;
    }

    // --- Feeders

    /** The Bird Feeders within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BirdFeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(BIRD_FEEDER_POI.getKey()), feederPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(feederPos -> level.getBlockEntity(feederPos) instanceof BirdFeederBlockEntity feeder ? feeder : null)
                .filter(feeder -> feeder != null)
                .toList();
    }

    /** The nearest Bird Feeder within {@code radius} blocks of {@code pos} with room for a bird and food for {@code species}. */
    public static Optional<BirdFeederBlockEntity> feederFor(ServerLevel level, BlockPos pos, int radius, Species species) {
        return feedersNear(level, pos, radius).stream().filter(feeder -> feeder.hasRoom() && feeder.suits(species)).findFirst();
    }

    /** Whether there's a feeder within {@code songbirdRadius} blocks of {@code pos} matching {@code test}. */
    private static boolean feederNear(Level level, BlockPos pos, Predicate<BirdFeederBlockEntity> test) {
        if (!(level instanceof ServerLevel server)) {
            return false;
        }
        int radius = radius();
        return server.getPoiManager()
                .findAll(type -> type.is(BIRD_FEEDER_POI.getKey()), feederPos -> feederPos.distSqr(pos) <= (double) radius * radius,
                        pos, radius, PoiManager.Occupancy.ANY)
                .anyMatch(feederPos -> server.getBlockEntity(feederPos) instanceof BirdFeederBlockEntity feeder && test.test(feeder));
    }

    /** Whether songbirds live at a feeder within {@code songbirdRadius} blocks of {@code pos}: they look after the crops there. */
    public static boolean livedInFeederNear(Level level, BlockPos pos) {
        return feederNear(level, pos, feeder -> feeder.visitorCount() > 0);
    }

    /** Whether birds have eaten at a feeder within {@code songbirdRadius} blocks of {@code pos} today: they sing round there. (Or some other bird has, see {@link Birdsong}.) */
    public static boolean birdsongNear(Level level, BlockPos pos) {
        return Birdsong.heardNear(level, pos) || feederNear(level, pos, feeder -> feeder.visitedToday(level));
    }

    /**
     * Whether songbirds from a feeder nearby eat the bugs at {@code pos} this time: by day, within reach of a lived-in feeder,
     * {@code songbirdPestChance} of the time.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = pestChance();
        // Only roll when there are birds about, so crops far from any feeder see the same luck as before.
        return chance > 0 && isOutTime(level) && livedInFeederNear(level, pos) && random.nextDouble() < chance;
    }

    /** Whether there are trees (leaves or logs) within {@value #JAY_TREES} blocks of {@code pos}: blue jays need woods near. */
    public static boolean treesNear(Level level, BlockPos pos) {
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-JAY_TREES, -4, -JAY_TREES), pos.offset(JAY_TREES, 8, JAY_TREES))) {
            if (level.isLoaded(at) && (level.getBlockState(at).is(BlockTags.LEAVES) || level.getBlockState(at).is(BlockTags.LOGS))) {
                return true;
            }
        }
        return false;
    }

    /**
     * The kinds of songbird a feeder holding {@code food} can draw: those the food suits, but no robins where it's {@code cold}
     * enough to snow, and no blue jays without {@code trees} near.
     */
    public static List<Species> speciesFor(ItemStack food, boolean cold, boolean trees) {
        List<Species> kinds = new ArrayList<>();
        for (Species species : Species.values()) {
            if (food.isEmpty() || !food.is(species.food())) {
                continue;
            }
            if (species == Species.ROBIN && cold || species == Species.BLUE_JAY && !trees) {
                continue;
            }
            kinds.add(species);
        }
        return kinds;
    }

    /** The kinds of songbird {@code feeder} can draw where it is now. */
    public static List<Species> speciesFor(ServerLevel level, BirdFeederBlockEntity feeder) {
        BlockPos pos = feeder.getBlockPos();
        return speciesFor(feeder.food(), Yaks.climate(level, pos) == Yaks.Climate.COLD, treesNear(level, pos));
    }

    // --- Birdsong and the farm animals

    /** How birdsong moves a cared-for animal's mood: up by {@value #MOOD_BIRDSONG} near a feeder the birds ate at today. */
    public static float moodShift(ServerLevel level, Animal animal) {
        return AnimalCare.isCaredFor(animal) && birdsongNear(level, animal.blockPosition()) ? MOOD_BIRDSONG : 0.0F;
    }

    /** Birdsong, for {@link AnimalCare#reasons}. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (animal.level() instanceof ServerLevel level && AnimalCare.isCaredFor(animal) && birdsongNear(level, animal.blockPosition())) {
            reasons.add(Component.translatable("care.reikosfarming.reason.birdsong"));
        }
    }

    // --- Birds coming to feeders

    /**
     * Once a minute by day in each level: with {@code songbirdArrivalChance}, a wild songbird comes to each Bird Feeder with food
     * and room within {@value #ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !isOutTime(level)) {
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
            for (BirdFeederBlockEntity feeder : feedersNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(feeder.getBlockPos().asLong()) && feeder.hasRoom() && !feeder.food().isEmpty()
                        && level.getRandom().nextDouble() < chance) {
                    arrive(level, feeder, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild songbird flies in to {@code feeder} from 12 to 20 blocks off, of a kind its food suits and that lives here (a pair,
     * for cardinals, if there's room for two). Returns the birds that came: none if there's no room, nothing in it for any bird
     * here, or no open sky round it for them to come from.
     */
    public static List<SongbirdEntity> arrive(ServerLevel level, BirdFeederBlockEntity feeder, RandomSource random) {
        List<Species> kinds = speciesFor(level, feeder);
        if (!feeder.hasRoom() || kinds.isEmpty()) {
            return List.of();
        }
        Species species = kinds.get(random.nextInt(kinds.size()));
        boolean pair = species == Species.CARDINAL && feeder.room() >= 2;
        BlockPos at = feeder.getBlockPos();
        for (int tries = 0; tries < 8; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 12 + random.nextInt(9);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3;
            BlockPos spot = new BlockPos(x, y, z);
            if (!level.getFluidState(spot).isEmpty()) {
                continue;
            }
            // All of them have to fit: the second of a pair is a little way over, maybe beside something the first isn't.
            int count = pair ? 2 : 1;
            List<SongbirdEntity> came = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                SongbirdEntity bird = typeOf(species).create(level);
                if (bird == null) {
                    break;
                }
                bird.moveTo(x + 0.5 + i * 0.6, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
                if (!level.noCollision(bird)) {
                    bird.discard();
                    break;
                }
                came.add(bird);
            }
            if (came.size() < count) {
                came.forEach(SongbirdEntity::discard);
                continue;
            }
            for (int i = 0; i < count; i++) {
                SongbirdEntity bird = came.get(i);
                bird.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
                if (pair) {
                    bird.setFemale(i == 1); // a red male and his brown mate
                }
                level.addFreshEntity(bird);
                feeder.takeIn(bird);
            }
            return came;
        }
        return List.of();
    }

    // --- Events

    /** A bird that dies leaves room at its feeder for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof SongbirdEntity bird && bird.level() instanceof ServerLevel) {
            BirdFeederBlockEntity feeder = bird.homeFeeder();
            if (feeder != null) {
                feeder.forget(bird.getUUID());
            }
        }
    }

    /** Hoppers, pipes and other mods' machines can fill a feeder (and only fill it). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BIRD_FEEDER_BLOCK_ENTITY.get(), (feeder, side) -> feeder.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(ROBIN.get(), SongbirdEntity.createAttributes().build());
            event.put(CARDINAL.get(), SongbirdEntity.createAttributes().build());
            event.put(BLUE_JAY.get(), SongbirdEntity.createAttributes().build());
        });
        modEventBus.addListener(Songbirds::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Songbirds::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Songbirds::onLivingDeath);
    }
}
