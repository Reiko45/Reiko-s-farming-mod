package io.github.reiko45.reikosfarming.squirrel;

import com.google.common.collect.ImmutableSet;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Squirrels: busy, bushy-tailed tree folk who bury nuts and acorns all over, forget most of them, and so plant the woods.
 *
 * <ul>
 *   <li>Squirrels ({@link SquirrelEntity}) live wild in the woods: grey ones and the bigger, rusty fox squirrels in the
 *       broadleaf woods (now and then a black one), and small red squirrels with ear tufts in the pine and spruce. They scamper
 *       up the nearest trunk when a dog, cat, fox, ferret or a player striding at them comes close.</li>
 *   <li>Acorns fall from oak and dark oak leaves. A squirrel picks up the acorns and nuts it finds lying about (and takes them
 *       from a stocked {@link SquirrelFeederBlock Squirrel Feeder}): a hungry one sits up and eats it, otherwise it carries it
 *       off and buries it in the grass within {@code squirrelCacheRadius} blocks ({@link NutCaches}). Later, hungry, it digs some
 *       of its caches up again.</li>
 *   <li>A cache it forgets for {@code squirrelSproutDays} days comes up, {@code squirrelSproutChance} of the time, as the
 *       sapling of its nut (data map {@code reikosfarming:sprouts_into}): an acorn an oak, and HarvestCraft's nuts their own trees.
 *       So a feeder stocked with the nuts of one tree plants a wood of it round about. Dig where a squirrel dug and you may find
 *       the nut it buried there.</li>
 *   <li>A stocked feeder near a player draws in a wild squirrel now and then by day ({@code squirrelArrivalChance} a minute),
 *       where there are trees nearby. They breed on nuts and acorns.</li>
 * </ul>
 */
public final class Squirrels {
    /** How often a wild squirrel may come to a stocked feeder, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player stocked feeders are looked over for a squirrel to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How many squirrels about a feeder (within {@value #CROWD_RANGE} blocks) are enough: no more come. */
    public static final int CROWD = 4;
    public static final int CROWD_RANGE = 24;
    /** How far a squirrel looks for a stocked feeder, and for nuts lying on the ground. */
    public static final int FEEDER_SEARCH = 16;
    public static final int NUT_SEARCH = 12;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its chattering: quick clicks and little chirps, its tail flicking. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CHATTER = sound("entity.squirrel.chatter");
    /** Its alarm: a harsh, scolding "kuk-kuk-kuk" from up the tree. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ALARM = sound("entity.squirrel.alarm");
    /** Little paws scrabbling in the soil. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DIG = sound("entity.squirrel.dig");
    /** Teeth on a shell: a quick, dry gnawing. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NIBBLE = sound("entity.squirrel.nibble");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.squirrel.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.squirrel.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<SquirrelEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("squirrel", () -> EntityType.Builder.of(SquirrelEntity::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.5F)
                    .eyeHeight(0.38F)
                    .clientTrackingRange(8)
                    .build("squirrel"));

    /** A grey squirrel's grey back and white belly. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("squirrel_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8C8A86, 0xB8693A, new Item.Properties()));

    // --- Acorns and the feeder

    /** An acorn, fallen from an oak or a dark oak: squirrels love them, and one planted grows an oak. */
    public static final DeferredItem<AcornItem> ACORN = ModRegistries.ITEMS.register("acorn", () -> new AcornItem(new Item.Properties()));

    public static final DeferredBlock<SquirrelFeederBlock> FEEDER = ModRegistries.BLOCKS.register("squirrel_feeder",
            () -> new SquirrelFeederBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> FEEDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(FEEDER);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SquirrelFeederBlockEntity>> FEEDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("squirrel_feeder",
                    () -> BlockEntityType.Builder.of(SquirrelFeederBlockEntity::new, FEEDER.get()).build(null));
    /** So squirrels find the feeders round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> FEEDER_POI = ModRegistries.POI_TYPES.register("squirrel_feeder",
            () -> new PoiType(ImmutableSet.copyOf(FEEDER.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** The spawn egg, for the creative tab. */
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Acorn and the Squirrel Feeder. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(ACORN, FEEDER_ITEM);

    // --- Tags

    /** What squirrels eat, bury and breed on: acorns and nuts (c:nuts, peanuts and sunflower seeds among them). */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("squirrel_food"));
    /** Acorns, this mod's and HarvestCraft's: {@code c:nuts/acorn}. */
    public static final TagKey<Item> ACORNS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "nuts/acorn"));
    /** Where a squirrel buries a nut: in grass, dirt, podzol, moss or leaf litter. Never farmland. */
    public static final TagKey<Block> CACHE_GROUND = BlockTags.create(ReikosFarming.id("squirrel_cache_ground"));
    /** What sends a squirrel up a tree: dogs, cats, foxes, wolves, ferrets, owls. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("squirrel_threats"));
    /** Biomes squirrels live wild in: the woods. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_squirrels"));
    /** The pine and spruce woods, where the squirrels are red. */
    public static final TagKey<Biome> RED_SQUIRREL_BIOMES = TagKey.create(Registries.BIOME, ReikosFarming.id("red_squirrel_biomes"));

    /** The acorns now and then in oak and dark oak leaves, rolled when they're broken or decay. */
    public static final ResourceKey<LootTable> ACORNS_FROM_LEAVES =
            ResourceKey.create(Registries.LOOT_TABLE, ReikosFarming.id("gameplay/acorns_from_leaves"));

    /**
     * What a buried nut comes up as: data map {@code reikosfarming:sprouts_into} on items, in
     * {@code data/<namespace>/data_maps/item/sprouts_into.json}, for example {@code {"sapling": "minecraft:oak_sapling"}}. A nut
     * with none rots where it's buried.
     */
    public record Sprout(Block sapling) {
        public static final Codec<Sprout> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("sapling").forGetter(Sprout::sapling)).apply(instance, Sprout::new));
    }

    public static final DataMapType<Item, Sprout> SPROUTS_INTO = DataMapType.builder(ReikosFarming.id("sprouts_into"), Registries.ITEM,
            Sprout.CODEC).build();

    private Squirrels() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int cacheRadius() {
        return Config.SPEC.isLoaded() ? Config.SQUIRREL_CACHE_RADIUS.get() : Config.SQUIRREL_CACHE_RADIUS.getDefault();
    }

    public static double sproutChance() {
        return Config.SPEC.isLoaded() ? Config.SQUIRREL_SPROUT_CHANCE.get() : Config.SQUIRREL_SPROUT_CHANCE.getDefault();
    }

    /** How long a forgotten cache lies before it comes up (or rots), in ticks. */
    public static long sproutTime() {
        return 24000L * (Config.SPEC.isLoaded() ? Config.SQUIRREL_SPROUT_DAYS.get() : Config.SQUIRREL_SPROUT_DAYS.getDefault());
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.SQUIRREL_ARRIVAL_CHANCE.get() : Config.SQUIRREL_ARRIVAL_CHANCE.getDefault();
    }

    // --- Nuts

    /** Whether a squirrel eats and buries {@code stack}: an acorn or a nut. */
    public static boolean isNut(ItemStack stack) {
        return stack.is(FOOD);
    }

    /** The sapling a buried {@code stack} comes up as, or null if it just rots. */
    @Nullable
    public static Block sproutOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Sprout sprout = stack.getItemHolder().getData(SPROUTS_INTO);
        return sprout == null ? null : sprout.sapling();
    }

    /**
     * Plants {@code sapling} somewhere on soft open ground within {@code radius} blocks of {@code pos}, with nothing growing there yet
     * and no other tree too near. Returns where, or null if there's nowhere it'd grow.
     */
    @Nullable
    public static BlockPos plantNear(ServerLevel level, BlockPos pos, Block sapling, int radius, RandomSource random) {
        BlockState plant = sapling.defaultBlockState();
        for (int tries = 0; tries < 16; tries++) {
            int x = pos.getX() + random.nextInt(radius * 2 + 1) - radius;
            int z = pos.getZ() + random.nextInt(radius * 2 + 1) - radius;
            BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            if (Math.abs(spot.getY() - pos.getY()) > 16 || !level.getBlockState(spot.below()).is(CACHE_GROUND)
                    || !level.getBlockState(spot).canBeReplaced() || !level.getFluidState(spot).isEmpty() || !plant.canSurvive(level, spot)
                    || isCrowded(level, spot)) {
                continue;
            }
            level.setBlock(spot, plant, Block.UPDATE_ALL);
            return spot;
        }
        return null;
    }

    /** Whether there's a sapling, a trunk or the like within two blocks of {@code spot}: no room for another tree. */
    private static boolean isCrowded(ServerLevel level, BlockPos spot) {
        for (BlockPos pos : BlockPos.betweenClosed(spot.offset(-2, 0, -2), spot.offset(2, 1, 2))) {
            BlockState state = level.getBlockState(pos);
            if (state.is(BlockTags.SAPLINGS) || state.is(BlockTags.LOGS) || state.hasBlockEntity()) {
                return true;
            }
        }
        return false;
    }

    // --- Feeders

    /** The Squirrel Feeders within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<SquirrelFeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(FEEDER_POI.getKey()), feederPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(feederPos -> level.getBlockEntity(feederPos) instanceof SquirrelFeederBlockEntity feeder ? feeder : null)
                .filter(feeder -> feeder != null)
                .toList();
    }

    /** The nearest feeder with nuts in it within {@code radius} blocks of {@code pos}, if any. */
    public static Optional<SquirrelFeederBlockEntity> stockedFeederNear(ServerLevel level, BlockPos pos, int radius) {
        return feedersNear(level, pos, radius).stream().filter(SquirrelFeederBlockEntity::hasNuts).findFirst();
    }

    // --- Wild squirrels coming to feeders

    /**
     * Once a minute by day in each level: with {@code squirrelArrivalChance}, a wild squirrel comes to each stocked feeder within
     * {@value #ARRIVAL_REACH} blocks of a player. Also lets the nut caches that have lain long enough come up.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (level.getGameTime() % NutCaches.CHECK_INTERVAL == 0) {
            NutCaches.get(level).tick(level);
        }
        if (level.getGameTime() % ARRIVAL_INTERVAL != 0 || level.isNight()) {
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
            for (SquirrelFeederBlockEntity feeder : feedersNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(feeder.getBlockPos().asLong()) && feeder.hasNuts() && level.getRandom().nextDouble() < chance) {
                    arrive(level, feeder.getBlockPos(), level.getRandom());
                }
            }
        }
    }

    /** Whether there are trees round {@code pos} for a squirrel to come from: a log within 8 blocks, or a wood biome. */
    public static boolean hasTreesNear(ServerLevel level, BlockPos pos) {
        if (level.getBiome(pos).is(SPAWNS_IN)) {
            return true;
        }
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-8, -3, -8), pos.offset(8, 6, 8))) {
            if (level.getBlockState(at).is(BlockTags.LOGS)) {
                return true;
            }
        }
        return false;
    }

    /**
     * A wild squirrel scampers in from the trees to the feeder at {@code feeder}: it appears on the ground 8 to 14 blocks away.
     * Returns it, or null if there are squirrels enough about it already, no trees near, or no ground for it.
     */
    @Nullable
    public static SquirrelEntity arrive(ServerLevel level, BlockPos feeder, RandomSource random) {
        if (!hasTreesNear(level, feeder) || level.getEntitiesOfClass(SquirrelEntity.class,
                new net.minecraft.world.phys.AABB(feeder).inflate(CROWD_RANGE)).size() >= CROWD) {
            return null;
        }
        for (int tries = 0; tries < 10; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 8 + random.nextInt(7);
            int x = feeder.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = feeder.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, feeder.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            if (Math.abs(y - feeder.getY()) > 8 || !level.getFluidState(spot).isEmpty()
                    || !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) {
                continue;
            }
            SquirrelEntity squirrel = ENTITY.get().create(level);
            if (squirrel == null) {
                return null;
            }
            squirrel.moveTo(x + 0.5, y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(squirrel)) {
                squirrel.discard();
                continue;
            }
            squirrel.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(squirrel);
            return squirrel;
        }
        return null;
    }

    /** Whether {@code level}'s biome at {@code pos} is pine or spruce wood, where red squirrels live. */
    public static boolean isRedSquirrelCountry(Level level, BlockPos pos) {
        return level.getBiome(pos).is(RED_SQUIRREL_BIOMES);
    }

    // --- Events

    /** Breaking the ground where a squirrel buried a nut turns the nut up. */
    private static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !event.getPlayer().isCreative()) {
            ItemStack nut = NutCaches.get(level).dig(event.getPos());
            if (!nut.isEmpty()) {
                Block.popResource(level, event.getPos(), nut);
            }
        }
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FEEDER_BLOCK_ENTITY.get(), (feeder, side) -> feeder.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), SquirrelEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(SPROUTS_INTO));
        modEventBus.addListener(Squirrels::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Squirrels::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Squirrels::onBlockBreak);
    }
}
