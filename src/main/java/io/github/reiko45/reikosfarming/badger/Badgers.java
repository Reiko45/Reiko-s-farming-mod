package io.github.reiko45.reikosfarming.badger;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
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
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Badgers: stocky, short-legged diggers of the woods and field edges, out after dark snuffling for worms, grubs and beetles.
 *
 * <ul>
 *   <li>A few badgers ({@link BadgerEntity}) live wild in the woods and meadows, grey with a black-and-white striped face; one in
 *       forty is a sandy-red ginger badger, and now and then one is nearly black.</li>
 *   <li>A clan of up to {@value BadgerSettBlockEntity#MAX_CLAN} lives in a {@link BadgerSettBlock sett}: a hole in the ground with
 *       a heap of fresh earth thrown out in front of it. They sleep inside by day (out of the world, the way bees keep in a hive)
 *       and come out at dusk to forage. A homeless badger moves into a sett with room nearby, or at dawn digs a new one where the
 *       ground's soft ({@code badgerDigsSetts}).</li>
 *   <li>At night a badger looks for crops with pests on them within {@code badgerRadius} blocks of its sett, trundles over and
 *       eats the bugs off them, up to {@code badgerAppetite} crops a night. Here and there it digs a snuffle hole in the grass
 *       after worms ({@code badgerScrapes}), leaving a bare patch of dirt that grows back over.</li>
 *   <li>Each night they're out, the clan digs its tunnels a little deeper and throws the earth out onto the spoil heap. Sift the
 *       heap with a shovel or a brush and you may turn up what they dug out: flint and bones, clay, old nuggets, and now and
 *       then a pottery sherd from long ago.</li>
 *   <li>Leave them be: a grown badger turns and bites whoever hurts it. They breed on earthworms, and a sett with two or more
 *       grown badgers in it sometimes has a cub of a morning ({@code badgerCubChance}).</li>
 * </ul>
 */
public final class Badgers {
    /** How far a homeless badger looks for a sett with room to move into. */
    public static final int SETT_SEARCH = 32;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its snuffling and grunting as it noses through the grass. */
    public static final DeferredHolder<SoundEvent, SoundEvent> SNUFFLE = sound("entity.badger.snuffle");
    /** A low, chattering growl: a warning. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GROWL = sound("entity.badger.growl");
    /** Strong claws scraping and flinging earth. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DIG = sound("entity.badger.dig");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.badger.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.badger.death");

    // --- The animal

    public static final DeferredHolder<EntityType<?>, EntityType<BadgerEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("badger", () -> EntityType.Builder.of(BadgerEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.55F)
                    .eyeHeight(0.4F)
                    .clientTrackingRange(8)
                    .build("badger"));

    /** A badger's grey back and white face stripes. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("badger_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x8A8782, 0x1E1C1B, new Item.Properties()));

    // --- The sett

    public static final DeferredBlock<BadgerSettBlock> SETT = ModRegistries.BLOCKS.register("badger_sett",
            () -> new BadgerSettBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.8F)
                    .sound(SoundType.ROOTED_DIRT)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SETT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SETT);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BadgerSettBlockEntity>> SETT_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("badger_sett",
                    () -> BlockEntityType.Builder.of(BadgerSettBlockEntity::new, SETT.get()).build(null));
    /** So badgers find the setts round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> SETT_POI = ModRegistries.POI_TYPES.register("badger_sett",
            () -> new PoiType(ImmutableSet.copyOf(SETT.get().getStateDefinition().getPossibleStates()), 0, 1));

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(SETT_ITEM);

    // --- Tags and tables

    /** What badgers eat and breed on: earthworms, and sweet berries. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("badger_food"));
    /** Ground soft enough for a badger to dig a sett in: grass, dirt, podzol and the like. */
    public static final TagKey<Block> DIGGABLE = BlockTags.create(ReikosFarming.id("badger_diggable"));
    /** What a badger digs a snuffle hole in, after worms: grass. */
    public static final TagKey<Block> SCRAPEABLE = BlockTags.create(ReikosFarming.id("badger_scrapeable"));
    /** What sifts through a spoil heap: shovels and the brush. */
    public static final TagKey<Item> SIFTERS = ItemTags.create(ReikosFarming.id("sett_sifters"));
    /** Biomes badgers live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_badgers"));
    /** What sifting a sett's spoil heap turns up, one roll a heap's worth: {@code reikosfarming:gameplay/badger_sett_spoil}. */
    public static final ResourceKey<LootTable> SPOIL_FINDS = ResourceKey.create(Registries.LOOT_TABLE,
            ReikosFarming.id("gameplay/badger_sett_spoil"));

    private Badgers() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.BADGER_RADIUS.get() : Config.BADGER_RADIUS.getDefault();
    }

    public static int appetite() {
        return Config.SPEC.isLoaded() ? Config.BADGER_APPETITE.get() : Config.BADGER_APPETITE.getDefault();
    }

    public static boolean scrapes() {
        return Config.SPEC.isLoaded() ? Config.BADGER_SCRAPES.get() : Config.BADGER_SCRAPES.getDefault();
    }

    public static boolean digsSetts() {
        return Config.SPEC.isLoaded() ? Config.BADGER_DIGS_SETTS.get() : Config.BADGER_DIGS_SETTS.getDefault();
    }

    public static double cubChance() {
        return Config.SPEC.isLoaded() ? Config.BADGER_CUB_CHANCE.get() : Config.BADGER_CUB_CHANCE.getDefault();
    }

    // --- Night and day

    /** Whether it's night in {@code level}: when badgers are out. */
    public static boolean isNight(Level level) {
        return level.isNight();
    }

    /** Which night it is, counting from the world's first; it moves on at each dusk (see the hedgehogs' count). */
    public static long nightOf(Level level) {
        return Math.floorDiv(level.getDayTime() + 12000L, 24000L);
    }

    /** Which day it is, counting from the world's first; it moves on at each dawn. */
    public static long dayOf(Level level) {
        return Math.floorDiv(level.getDayTime(), 24000L);
    }

    // --- Setts

    /** The setts within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<BadgerSettBlockEntity> settsNear(ServerLevel level, BlockPos pos, int radius) {
        return level.getPoiManager()
                .findAll(type -> type.is(SETT_POI.getKey()), settPos -> true, pos, radius, PoiManager.Occupancy.ANY)
                .sorted((a, b) -> Double.compare(a.distSqr(pos), b.distSqr(pos)))
                .map(settPos -> level.getBlockEntity(settPos) instanceof BadgerSettBlockEntity sett ? sett : null)
                .filter(sett -> sett != null)
                .toList();
    }

    /** The nearest sett within {@code radius} blocks of {@code pos} whose clan has room for another, if any. */
    public static Optional<BadgerSettBlockEntity> settWithRoomNear(ServerLevel level, BlockPos pos, int radius) {
        return settsNear(level, pos, radius).stream().filter(BadgerSettBlockEntity::hasRoom).findFirst();
    }

    /** Where a badger comes out of (and goes into) the sett at {@code sett}: just in front of the hole. */
    public static Vec3 doorOf(BlockPos sett, Direction facing) {
        return Vec3.atBottomCenterOf(sett).add(facing.getStepX() * 0.95, 0.0, facing.getStepZ() * 0.95);
    }

    /**
     * Whether a badger can dig a sett at {@code pos}: open air (or grass and flowers) over soft, diggable ground, with room in
     * front for the hole. The sett faces {@code facing}.
     */
    public static boolean canDigSettAt(Level level, BlockPos pos, Direction facing) {
        BlockPos ground = pos.below();
        if (!level.getBlockState(ground).is(DIGGABLE) || !level.getFluidState(pos).isEmpty()
                || !level.getBlockState(pos).canBeReplaced() || level.getBlockState(pos).hasBlockEntity()) {
            return false;
        }
        BlockPos front = pos.relative(facing);
        return level.getBlockState(front).getCollisionShape(level, front).isEmpty() && level.getFluidState(front).isEmpty();
    }

    // --- Events

    /** A badger that dies leaves its clan. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof BadgerEntity badger && badger.level() instanceof ServerLevel) {
            BadgerSettBlockEntity sett = badger.homeSett();
            if (sett != null) {
                sett.leave(badger.getUUID());
            }
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), BadgerEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Badgers::onLivingDeath);
    }
}
