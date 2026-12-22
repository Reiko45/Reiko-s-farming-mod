package io.github.reiko45.reikosfarming.porcupine;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.beaver.Beavers;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Porcupines: slow, short-sighted, thoroughly prickly tree climbers.
 *
 * <ul>
 *   <li>Porcupines ({@link PorcupineEntity}) live wild in the woods. By day one climbs a tree and dozes, clinging to the trunk;
 *       at night it comes down to potter about and gnaw the bark off a wild tree ({@code porcupineGnawsTrees}), which leaves the
 *       log stripped and a piece of Tanbark on the ground.</li>
 *   <li>It never runs. It bristles and turns its back on whatever scares it, and anything that hits it or blunders into it is
 *       pricked, and thinks better of it.</li>
 *   <li>It sheds {@link #QUILL Porcupine Quills}, sooner if it has a Salt Lick to visit (porcupines are mad about salt), and a
 *       calm one can be brushed for them once a day. Quills tip arrows, write in books, and make {@link QuillMatBlock Quill Mats}
 *       that keep animals out of a garden.</li>
 * </ul>
 */
public final class Porcupines {
    /** How far it looks for a tree to climb or gnaw. */
    public static final int TREE_SEARCH = 10;
    /** The least height of clear trunk it climbs. */
    public static final int MIN_CLIMB = 3;
    /** The highest it climbs up a trunk. */
    public static final int MAX_CLIMB = 8;
    /** How many logs it gnaws the bark off in a night. */
    public static final int GNAWS_PER_NIGHT = 2;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** Its mumbling: low, whiny little grunts to itself. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MUMBLE = sound("entity.porcupine.mumble");
    /** Its warning: chattering teeth and quills rattling. */
    public static final DeferredHolder<SoundEvent, SoundEvent> RATTLE = sound("entity.porcupine.rattle");
    /** Big front teeth on bark. */
    public static final DeferredHolder<SoundEvent, SoundEvent> GNAW = sound("entity.porcupine.gnaw");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.porcupine.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.porcupine.death");

    public static final DeferredHolder<EntityType<?>, EntityType<PorcupineEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("porcupine", () -> EntityType.Builder.of(PorcupineEntity::new, MobCategory.CREATURE)
                    .sized(0.7F, 0.6F)
                    .eyeHeight(0.35F)
                    .clientTrackingRange(8)
                    .build("porcupine"));

    /** Dark fur and pale quills. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("porcupine_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x3A3029, 0xE8DFC6, new Item.Properties()));

    /** A porcupine's quill: white with a black tip. */
    public static final DeferredItem<Item> QUILL = ModRegistries.ITEMS.registerSimpleItem("porcupine_quill", new Item.Properties());

    public static final DeferredBlock<QuillMatBlock> QUILL_MAT = ModRegistries.BLOCKS.register("quill_mat",
            () -> new QuillMatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(0.4F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()
                    .pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<BlockItem> QUILL_MAT_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(QUILL_MAT);

    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(QUILL, QUILL_MAT_ITEM);

    // --- Tags

    /** What porcupines breed on: apples, berries and acorns. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("porcupine_food"));
    /** What makes one bristle: dogs, wolves, foxes, big cats, bears, owls. */
    public static final TagKey<EntityType<?>> THREATS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("porcupine_threats"));
    /** Animals that won't walk over a Quill Mat: garden raiders, mostly. */
    public static final TagKey<EntityType<?>> QUILL_MAT_DETERS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("quill_mat_deters"));
    /** Biomes porcupines live wild in: the woods. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_porcupines"));

    private Porcupines() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** How long a porcupine takes to shed a quill, in ticks. */
    public static int quillTime() {
        return Config.SPEC.isLoaded() ? Config.PORCUPINE_QUILL_TIME.get() : Config.PORCUPINE_QUILL_TIME.getDefault();
    }

    public static boolean gnawsTrees() {
        return Config.SPEC.isLoaded() ? Config.PORCUPINE_GNAWS_TREES.get() : Config.PORCUPINE_GNAWS_TREES.getDefault();
    }

    // --- Trees

    /** A trunk to climb: the foot of it, the side to climb it on, and how high above its foot to go. */
    public record Perch(BlockPos trunk, Direction side, int height) {
        /** Where to stand to start up it. */
        public BlockPos foot() {
            return trunk.relative(side);
        }
    }

    /** How high {@code trunk} can be climbed on {@code side}: how many logs up it's clear beside it, up to one more than {@value #MAX_CLIMB}. */
    public static int climbable(Level level, BlockPos trunk, Direction side) {
        int height = 0;
        while (height <= MAX_CLIMB) {
            BlockPos log = trunk.above(height);
            BlockPos beside = log.relative(side);
            if (!level.getBlockState(log).is(BlockTags.LOGS) || !level.getBlockState(beside).getCollisionShape(level, beside).isEmpty()
                    || !level.getFluidState(beside).isEmpty()) {
                break;
            }
            height++;
        }
        return height;
    }

    /** The nearest trunk within {@code radius} blocks of {@code pos} with room beside it for a porcupine to climb, or null. */
    @Nullable
    public static Perch findPerch(Level level, BlockPos pos, int radius) {
        List<BlockPos> trunks = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -3, -radius), pos.offset(radius, 3, radius))) {
            if (level.getBlockState(at).is(BlockTags.LOGS) && level.getBlockState(at.below()).is(BlockTags.DIRT)
                    && level.getBlockState(at.above()).is(BlockTags.LOGS)) {
                trunks.add(at.immutable());
            }
        }
        trunks.sort(Comparator.comparingDouble(trunk -> trunk.distSqr(pos)));
        for (BlockPos trunk : trunks) {
            Perch best = null;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos foot = trunk.relative(side);
                if (!level.getBlockState(foot.below()).isFaceSturdy(level, foot.below(), Direction.UP)) {
                    continue;
                }
                int height = climbable(level, trunk, side);
                if (height >= MIN_CLIMB && (best == null || height > best.height() + 1)) {
                    best = new Perch(trunk, side, height - 1);
                }
            }
            if (best != null) {
                return best;
            }
        }
        return null;
    }

    /** Whether {@code log} has bark a porcupine would gnaw: a log an axe would strip. */
    public static boolean hasBark(BlockState log) {
        return log.is(BlockTags.LOGS) && AxeItem.getAxeStrippingState(log) != null;
    }

    /**
     * The nearest log with its bark on, at the foot of a wild tree within {@code radius} blocks of {@code pos} (a tree with leaves
     * that grew there, never a log someone built with), or null.
     */
    @Nullable
    public static BlockPos findBark(Level level, BlockPos pos, int radius) {
        List<BlockPos> bases = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -3, -radius), pos.offset(radius, 3, radius))) {
            if (hasBark(level.getBlockState(at)) && level.getBlockState(at.below()).is(BlockTags.DIRT)) {
                bases.add(at.immutable());
            }
        }
        bases.sort(Comparator.comparingDouble(base -> base.distSqr(pos)));
        for (BlockPos base : bases) {
            if (Beavers.treeAt(level, base) != null) {
                return base;
            }
        }
        return null;
    }

    /** Gnaws the bark off the log at {@code pos}, which drops a piece of Tanbark if it's a tanner's wood. Returns whether it had any. */
    public static boolean gnaw(ServerLevel level, BlockPos pos) {
        BlockState log = level.getBlockState(pos);
        BlockState stripped = hasBark(log) ? AxeItem.getAxeStrippingState(log) : null;
        if (stripped == null) {
            return false;
        }
        level.levelEvent(2001, pos, Block.getId(log));
        level.setBlock(pos, stripped, Block.UPDATE_ALL);
        if (log.is(Tanning.TANBARK_LOGS)) {
            Block.popResource(level, pos.above(), new ItemStack(Tanning.TANBARK.get()));
        }
        return true;
    }

    /** Which night it is, counting from the world's first. */
    static long nightOf(Level level) {
        return Badgers.nightOf(level);
    }

    /** Whether it's time to doze up a tree: by day. */
    public static boolean isBedtime(Level level) {
        return level.isDay();
    }

    // --- Events

    /** Animals a Quill Mat deters won't set foot on one: they path round it (and, sensibly, wither roses and dripstone too). */
    private static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Mob mob && mob.getType().is(QUILL_MAT_DETERS)) {
            mob.setPathfindingMalus(PathType.DAMAGE_CAUTIOUS, -1.0F);
        }
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), PorcupineEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Porcupines::onEntityJoinLevel);
    }
}
