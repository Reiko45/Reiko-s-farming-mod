package io.github.reiko45.reikosfarming.beaver;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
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
 * Beavers: the builders of the riverbank, who fell trees, dam the water and make new ponds and wetlands where there were none.
 *
 * <ul>
 *   <li>Beavers ({@link BeaverEntity}) live wild along rivers and in swamps, in families. They're out from dusk till dawn and
 *       spend the day asleep in their {@link BeaverLodgeBlock Beaver Lodge}, a mound of sticks and mud standing in the water
 *       (inside it, out of the world). A homeless pair builds a lodge of its own, well apart from any other; a player can set one
 *       too, in still water at the surface, and an empty lodge near a player draws in a wild pair now and then at night
 *       ({@code beaverArrivalChance} a minute).</li>
 *   <li>At night the family works on its pond ({@link BeaverPonds}): it means to raise the water round the lodge by one block,
 *       over the low banks within {@code beaverRadius} blocks and up to {@code beaverPondSize} blocks of water. First it dams
 *       every way the raised water would run out, with Beaver Dams of sticks and mud built up from the bed; then the pond fills,
 *       a little at a time. The flooded grass under it turns to mud, and in time reeds (sugar cane) come up along the new banks
 *       and lily pads on the water: a wetland. Nothing is flooded that isn't soil, sand or grass, and where water would reach a
 *       crop, a sapling, a fence or the like, the beavers dam it off instead.</li>
 *   <li>Each dam section takes timber. The beavers gnaw down trees round the pond for it ({@code beaverFellTrees}): only real
 *       trees, standing on soil with their own leaves, and none too big. The tree's trunk goes into the dam, now and then a log
 *       is left for you, and a gnawed stump stays behind; the leaves fall and drop saplings. Sticks and logs given to the lodge
 *       are timber too.</li>
 *   <li>They breed on saplings, willow and apples; kits live in the lodge with their family.</li>
 * </ul>
 */
public final class Beavers {
    /** How often a wild pair may come to an empty lodge, in ticks. */
    public static final int ARRIVAL_INTERVAL = 1200;
    /** How far round each player empty lodges are looked over for beavers to come to. */
    public static final int ARRIVAL_REACH = 48;
    /** How far a homeless beaver looks for a lodge with room to move into. */
    public static final int LODGE_SEARCH = 24;
    /** How far from any other lodge a pair builds a new one. */
    public static final int LODGE_SPACING = 48;
    /** The most logs a tree may have for a beaver to fell it. */
    public static final int MAX_TREE_LOGS = 24;
    /** How deep a dam is built down to the bed, at the most, in blocks. */
    public static final int MAX_DAM_DEPTH = 4;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Big front teeth on wood: a steady, rasping gnaw. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GNAW = sound("entity.beaver.gnaw");
    /** Its broad tail smacked down on the water: a sharp, echoing slap and splash, the warning to the family. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TAIL_SLAP = sound("entity.beaver.tail_slap");
    /** Its quiet voice: soft murmurs and whines, and the kits' high mewling. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MURMUR = sound("entity.beaver.murmur");
    /** A tree going over: a creak, a crack, a swish and a thud. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TIMBER = sound("entity.beaver.timber");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.beaver.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.beaver.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<BeaverEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("beaver", () -> EntityType.Builder.of(BeaverEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.55F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("beaver"));

    /** A beaver's glossy brown fur and its dark, scaly tail. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("beaver_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x6B4428, 0x2E2620, new Item.Properties()));

    // --- The lodge, the dam and the stumps

    public static final DeferredBlock<BeaverLodgeBlock> LODGE = ModRegistries.BLOCKS.register("beaver_lodge",
            () -> new BeaverLodgeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.ROOTED_DIRT)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BeaverLodgeItem> LODGE_ITEM = ModRegistries.ITEMS.register("beaver_lodge",
            () -> new BeaverLodgeItem(LODGE.get(), new Item.Properties()));
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BeaverLodgeBlockEntity>> LODGE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("beaver_lodge",
                    () -> BlockEntityType.Builder.of(BeaverLodgeBlockEntity::new, LODGE.get()).build(null));
    /** So beavers find the lodges round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> LODGE_POI = ModRegistries.POI_TYPES.register("beaver_lodge",
            () -> new PoiType(ImmutableSet.copyOf(LODGE.get().getStateDefinition().getPossibleStates().stream()
                    .filter(state -> state.getValue(BeaverLodgeBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER)
                    .toList()), 0, 1));

    /** A Beaver Dam: sticks, branches and mud packed tight, that holds water back. */
    public static final DeferredBlock<Block> DAM = ModRegistries.BLOCKS.register("beaver_dam",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(1.0F)
                    .sound(SoundType.MUD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> DAM_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(DAM);

    /** A Gnawed Stump: what a beaver leaves of a tree it fells, chewed to a point. */
    public static final DeferredBlock<GnawedStumpBlock> STUMP = ModRegistries.BLOCKS.register("gnawed_stump",
            () -> new GnawedStumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> STUMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(STUMP);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    /** The Beaver Lodge, Beaver Dam and Gnawed Stump. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(LODGE_ITEM, DAM_ITEM, STUMP_ITEM);

    // --- Tags

    /** What beavers eat and breed on: saplings, willow, apples. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("beaver_food"));
    /** What a lodge takes as timber for the dam: sticks (one section each) and logs (four). */
    public static final TagKey<Item> TIMBER_ITEMS = ItemTags.create(ReikosFarming.id("beaver_timber"));
    /** What a raised pond may flood: grass, soil, sand, gravel, mud. Never farmland, paths or anything built. */
    public static final TagKey<Block> FLOODABLE = net.minecraft.tags.BlockTags.create(ReikosFarming.id("beaver_floodable"));
    /** The logs beavers fell trees of: the wood that burns (not nether stems). */
    public static final TagKey<Block> FELLABLE = net.minecraft.tags.BlockTags.create(ReikosFarming.id("beaver_fellable"));
    /** What makes a beaver slap its tail and make for the water: wolves, bears, alligators, dogs. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("beaver_threats"));
    /** Biomes beavers live wild in: rivers and swamps. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_beavers"));

    private Beavers() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.BEAVER_RADIUS.get() : Config.BEAVER_RADIUS.getDefault();
    }

    public static int pondSize() {
        return Config.SPEC.isLoaded() ? Config.BEAVER_POND_SIZE.get() : Config.BEAVER_POND_SIZE.getDefault();
    }

    public static boolean fellTrees() {
        return Config.SPEC.isLoaded() ? Config.BEAVER_FELL_TREES.get() : Config.BEAVER_FELL_TREES.getDefault();
    }

    public static boolean buildLodges() {
        return Config.SPEC.isLoaded() ? Config.BEAVER_BUILD_LODGES.get() : Config.BEAVER_BUILD_LODGES.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.BEAVER_ARRIVAL_CHANCE.get() : Config.BEAVER_ARRIVAL_CHANCE.getDefault();
    }

    /** Whether it's night in {@code level}: when beavers are out. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    // --- Timber

    /** How many dam sections one of {@code stack} is worth as timber: four for a log, one for a stick, none for anything else. */
    public static int timberIn(ItemStack stack) {
        if (!stack.is(TIMBER_ITEMS)) {
            return 0;
        }
        return stack.is(ItemTags.LOGS) ? 4 : 1;
    }

    // --- Lodges

    /** The Beaver Lodges (their lower halves) within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BeaverLodgeBlockEntity> lodgesNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(LODGE_POI.getKey()), lodgePos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(lodgePos -> level.getBlockEntity(lodgePos) instanceof BeaverLodgeBlockEntity lodge ? lodge : null)
                .filter(lodge -> lodge != null)
                .toList();
    }

    /** Whether {@code pos} suits a lodge: still water at the surface (sky, not more water, above), not the sea. */
    public static boolean isLodgeSpot(Level level, BlockPos pos) {
        return level.getFluidState(pos).is(FluidTags.WATER) && level.getFluidState(pos).isSource()
                && level.getBlockState(pos).is(Blocks.WATER) && level.getBlockState(pos.above()).isAir()
                && !level.getBiome(pos).is(BiomeTags.IS_OCEAN);
    }

    // --- Felling trees

    /**
     * The logs of the tree standing at {@code base}, if it's one a beaver fells: a log ({@link #FELLABLE}) standing on soil, with
     * the logs above and around it joined to it making no more than {@value #MAX_TREE_LOGS} and touching some leaves that grew
     * there (not ones a player set). Null for a building's logs, a big tree, or no tree.
     */
    @Nullable
    public static Set<BlockPos> treeAt(Level level, BlockPos base) {
        if (!level.getBlockState(base).is(FELLABLE) || !level.getBlockState(base.below()).is(BlockTags.DIRT)) {
            return null;
        }
        Set<BlockPos> logs = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        queue.add(base.immutable());
        logs.add(base.immutable());
        boolean leaves = false;
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (BlockPos next : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 1, 1))) {
                BlockState state = level.getBlockState(next);
                if (state.getBlock() instanceof LeavesBlock && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT)) {
                    leaves = true;
                } else if (state.is(FELLABLE) && next.getY() >= base.getY() && !logs.contains(next)) {
                    if (logs.size() >= MAX_TREE_LOGS) {
                        return null;
                    }
                    BlockPos found = next.immutable();
                    logs.add(found);
                    queue.add(found);
                }
            }
        }
        return leaves ? logs : null;
    }

    /** The foot of the nearest tree within {@code radius} blocks of {@code pos} a beaver would fell, or null. */
    @Nullable
    public static BlockPos findTree(Level level, BlockPos pos, int radius) {
        List<BlockPos> bases = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -3, -radius), pos.offset(radius, 6, radius))) {
            if (at.distSqr(pos) <= (double) radius * radius && level.getBlockState(at).is(FELLABLE)
                    && level.getBlockState(at.below()).is(BlockTags.DIRT)) {
                bases.add(at.immutable());
            }
        }
        bases.sort((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)));
        for (BlockPos base : bases) {
            if (treeAt(level, base) != null) {
                return base;
            }
        }
        return null;
    }

    /**
     * Fells the tree at {@code base}: its trunk and branches are gone (into the dam), one log in four left lying for you, and a
     * Gnawed Stump stands where it grew. The leaves, with nothing to hold them, fall in time. Returns how many logs it had (0 if
     * it isn't a tree a beaver fells).
     */
    public static int fell(ServerLevel level, BlockPos base) {
        Set<BlockPos> logs = treeAt(level, base);
        if (logs == null) {
            return 0;
        }
        RandomSource random = level.getRandom();
        for (BlockPos log : logs) {
            BlockState state = level.getBlockState(log);
            if (!log.equals(base)) {
                level.levelEvent(2001, log, Block.getId(state));
                level.setBlock(log, Blocks.AIR.defaultBlockState(), 3);
                if (random.nextInt(4) == 0) {
                    Block.popResource(level, base.above(), new ItemStack(state.getBlock()));
                }
            }
        }
        level.setBlock(base, STUMP.get().defaultBlockState(), 3);
        level.playSound(null, base, TIMBER.get(), net.minecraft.sounds.SoundSource.BLOCKS, 1.2F, 0.9F + random.nextFloat() * 0.2F);
        return logs.size();
    }

    // --- Pairs coming to live in empty lodges

    /** Once a minute at night: with {@code beaverArrivalChance}, a wild pair comes to each empty lodge within reach of a player. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 0 || !isNight(level)) {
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
            for (BeaverLodgeBlockEntity lodge : lodgesNear(level, player.blockPosition(), ARRIVAL_REACH)) {
                if (seen.add(lodge.getBlockPos().asLong()) && lodge.isVacant() && level.getRandom().nextDouble() < chance) {
                    arrive(level, lodge, level.getRandom());
                }
            }
        }
    }

    /**
     * A wild pair of beavers swims in to live in {@code lodge}: they appear on the water (or the bank) 6 to 12 blocks away and
     * make for it. Returns them (none if it's taken, dry, or there's nowhere for them to come from).
     */
    public static List<BeaverEntity> arrive(ServerLevel level, BeaverLodgeBlockEntity lodge, RandomSource random) {
        List<BeaverEntity> pair = new ArrayList<>();
        BlockPos at = lodge.getBlockPos();
        if (!lodge.isVacant()) {
            return pair;
        }
        for (int tries = 0; tries < 16 && pair.size() < 2; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int distance = 6 + random.nextInt(7);
            int x = at.getX() + Mth.floor(Mth.cos(angle) * distance);
            int z = at.getZ() + Mth.floor(Mth.sin(angle) * distance);
            if (!level.isLoaded(new BlockPos(x, at.getY(), z))) {
                continue;
            }
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos spot = new BlockPos(x, y, z);
            boolean water = level.getFluidState(spot.below()).is(FluidTags.WATER);
            if (Math.abs(y - at.getY()) > 6 || !water && !level.getBlockState(spot.below()).isFaceSturdy(level, spot.below(), Direction.UP)) {
                continue;
            }
            BeaverEntity beaver = ENTITY.get().create(level);
            if (beaver == null) {
                break;
            }
            beaver.moveTo(x + 0.5, water ? y - 0.4 : y, z + 0.5, random.nextFloat() * 360.0F, 0.0F);
            if (!level.noCollision(beaver)) {
                beaver.discard();
                continue;
            }
            beaver.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            level.addFreshEntity(beaver);
            lodge.takeIn(beaver);
            pair.add(beaver);
        }
        return pair;
    }

    // --- Events

    /** A beaver that dies leaves its family's lodge. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BeaverEntity beaver && beaver.level() instanceof ServerLevel) {
            BeaverLodgeBlockEntity lodge = beaver.homeLodge();
            if (lodge != null) {
                lodge.forget(beaver.getUUID());
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), BeaverEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        BeaverEntity::checkBeaverSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Beavers::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Beavers::onLivingDeath);
    }
}
