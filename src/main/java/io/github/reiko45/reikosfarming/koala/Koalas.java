package io.github.reiko45.reikosfarming.koala;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.eucalyptus.EucalyptusTrees;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Koalas: round, grey and asleep, high up a gum tree.
 *
 * <ul>
 *   <li>A koala ({@link KoalaEntity}) lives in the trees of {@link #TREES}, eucalyptus above all. All day it sleeps, hugging the
 *       trunk; at night it wakes, munches leaves and drops {@link EucalyptusTrees#SPRIG Eucalyptus Sprigs}, bellows, and may climb
 *       down to go to another tree.</li>
 *   <li>Where {@value #GROVE_SIZE} eucalyptus trees or more stand together, planted or wild, koalas may move in by themselves
 *       ({@code koalaArrivalChance}).</li>
 *   <li>It eats nothing but eucalyptus: a sprig in your hand brings it down out of its tree. A young one rides on its mother's
 *       back.</li>
 * </ul>
 */
public final class Koalas {
    /** Its coats, in order. */
    public static final List<String> COATS = List.of("grey", "brown", "pale");
    /** One wild koala in this many is a pale one. */
    public static final int PALE_CHANCE = 30;
    /** How far a koala looks for a tree, in blocks. */
    public static final int TREE_SEARCH = 16;
    /** The least height of clear trunk it climbs, and the highest it goes up one. */
    public static final int MIN_CLIMB = 3;
    public static final int MAX_CLIMB = 14;
    /** How many trees make a grove a koala would move into, how far round, and how many trees each koala there has to itself. */
    public static final int GROVE_SIZE = 3;
    public static final int GROVE_REACH = 10;
    public static final int TREES_EACH = 3;
    /** How far from a player groves are looked for, and how often, in ticks. */
    public static final int ARRIVAL_REACH = 40;
    public static final int ARRIVAL_INTERVAL = 1200;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A squeak or a grunt. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AMBIENT = sound("entity.koala.ambient");
    /** A deep, rasping, snoring bellow, far too big for it. */
    public static final DeferredHolder<SoundEvent, SoundEvent> BELLOW = sound("entity.koala.bellow");
    public static final DeferredHolder<SoundEvent, SoundEvent> SNORE = sound("entity.koala.snore");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUNCH = sound("entity.koala.munch");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.koala.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.koala.death");

    public static final DeferredHolder<EntityType<?>, EntityType<KoalaEntity>> ENTITY =
            ModRegistries.ENTITY_TYPES.register("koala", () -> EntityType.Builder.of(KoalaEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 0.75F)
                    .eyeHeight(0.55F)
                    .clientTrackingRange(8)
                    .build("koala"));

    /** Soft grey, with a big black nose. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("koala_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x9A9CA3, 0x1E1A1B, new Item.Properties()));
    public static final List<DeferredItem<? extends Item>> SPAWN_EGGS = List.of(SPAWN_EGG);

    // --- Tags

    /** What koalas eat: eucalyptus. */
    public static final TagKey<Item> FOOD = ItemTags.create(ReikosFarming.id("koala_food"));
    /** The logs of the trees koalas climb. */
    public static final TagKey<Block> TREES = BlockTags.create(ReikosFarming.id("koala_trees"));
    /** Biomes koalas live wild in. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_koalas"));

    private Koalas() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    /** The chance a grove with room for one gets a koala, each minute. */
    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.KOALA_ARRIVAL_CHANCE.get() : Config.KOALA_ARRIVAL_CHANCE.getDefault();
    }

    /** The chance a koala drops a sprig each time it has a meal. */
    public static double sprigChance() {
        return Config.SPEC.isLoaded() ? Config.KOALA_SPRIG_CHANCE.get() : Config.KOALA_SPRIG_CHANCE.getDefault();
    }

    // --- Trees

    /** A trunk to climb: the foot of it, the side to climb it on, and how many logs up it's clear beside it. */
    public record Perch(BlockPos trunk, Direction side, int height) {
        /** Where to stand to start up it. */
        public BlockPos foot() {
            return trunk.relative(side);
        }
    }

    /** How high {@code trunk} can be climbed on {@code side}: how many logs up it's clear beside it. */
    public static int climbable(Level level, BlockPos trunk, Direction side) {
        int height = 0;
        while (height < MAX_CLIMB) {
            BlockPos log = trunk.above(height);
            BlockPos beside = log.relative(side);
            if (!level.getBlockState(log).is(TREES) || !level.getBlockState(beside).getCollisionShape(level, beside).isEmpty()
                    || !level.getFluidState(beside).isEmpty()) {
                break;
            }
            height++;
        }
        return height;
    }

    /** The best side of {@code trunk} to climb, or null if there's none with a few logs' height clear. */
    @Nullable
    public static Perch perchOn(Level level, BlockPos trunk) {
        Perch best = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos foot = trunk.relative(side);
            if (!level.getBlockState(foot.below()).isFaceSturdy(level, foot.below(), Direction.UP)) {
                continue;
            }
            int height = climbable(level, trunk, side);
            if (height >= MIN_CLIMB && (best == null || height > best.height())) {
                best = new Perch(trunk, side, height);
            }
        }
        return best;
    }

    /** Whether the log at {@code pos} is the foot of a tree: rooted in the ground, with more trunk over it. */
    public static boolean isFoot(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(TREES) && level.getBlockState(pos.below()).is(BlockTags.DIRT) && level.getBlockState(pos.above()).is(TREES);
    }

    /** The trunks a koala could climb within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<Perch> perchesNear(Level level, BlockPos pos, int radius) {
        List<BlockPos> feet = new ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(pos.offset(-radius, -4, -radius), pos.offset(radius, 4, radius))) {
            if (isFoot(level, at)) {
                feet.add(at.immutable());
            }
        }
        feet.sort(Comparator.comparingDouble(foot -> foot.distSqr(pos)));
        List<Perch> perches = new ArrayList<>();
        for (BlockPos foot : feet) {
            Perch perch = perchOn(level, foot);
            if (perch != null) {
                perches.add(perch);
            }
        }
        return perches;
    }

    /** Whether another grown koala than {@code self} is up {@code trunk} already. */
    public static boolean isTaken(Level level, BlockPos trunk, @Nullable KoalaEntity self) {
        return !level.getEntitiesOfClass(KoalaEntity.class, new AABB(trunk).inflate(1.0, 0.0, 1.0).expandTowards(0.0, MAX_CLIMB, 0.0),
                other -> other != self && !other.isBaby() && other.isClimbing()).isEmpty();
    }

    // --- Koalas moving into a grove

    /**
     * The feet of the eucalyptus trees in the columns within {@code radius} blocks of {@code pos}: under leaves that see the sky,
     * down a trunk, rooted in the ground.
     */
    public static List<BlockPos> treesNear(ServerLevel level, BlockPos pos, int radius) {
        List<BlockPos> feet = new ArrayList<>();
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int x = pos.getX() - radius; x <= pos.getX() + radius; x++) {
            for (int z = pos.getZ() - radius; z <= pos.getZ() + radius; z++) {
                if (!level.isLoaded(at.set(x, pos.getY(), z))) {
                    continue;
                }
                at.setY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1);
                int leaves = 0;
                while (leaves < 8 && level.getBlockState(at).is(EucalyptusTrees.LEAVES)) {
                    at.move(Direction.DOWN);
                    leaves++;
                }
                if (leaves == 0 || !level.getBlockState(at).is(EucalyptusTrees.LOG)) {
                    continue;
                }
                int logs = 0;
                while (logs < 32 && level.getBlockState(at).is(EucalyptusTrees.LOG)) {
                    at.move(Direction.DOWN);
                    logs++;
                }
                if (logs >= MIN_CLIMB && level.getBlockState(at).is(BlockTags.DIRT)) {
                    feet.add(at.above());
                }
            }
        }
        return feet;
    }

    /** Once a minute, each grove near a player with room for another koala may get one. */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % ARRIVAL_INTERVAL != 300) {
            return;
        }
        double chance = arrivalChance();
        if (chance <= 0.0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator()) {
                List<BlockPos> trees = treesNear(level, player.blockPosition(), ARRIVAL_REACH);
                if (!trees.isEmpty() && level.getRandom().nextDouble() < chance) {
                    moveIn(level, trees.get(level.getRandom().nextInt(trees.size())), level.getRandom());
                }
            }
        }
    }

    /**
     * A koala moves in round the tree at {@code tree}, if {@value #GROVE_SIZE} trees or more stand within {@value #GROVE_REACH} blocks of
     * it and there aren't koalas enough there: one morning, there it is, up a trunk. Returns it, or null.
     */
    @Nullable
    public static KoalaEntity moveIn(ServerLevel level, BlockPos tree, RandomSource random) {
        List<BlockPos> grove = treesNear(level, tree, GROVE_REACH);
        int koalas = level.getEntitiesOfClass(KoalaEntity.class, new AABB(tree).inflate(GROVE_REACH + 6.0)).size();
        if (grove.size() < GROVE_SIZE || koalas >= Math.max(1, grove.size() / TREES_EACH)) {
            return null;
        }
        Perch perch = perchOn(level, tree);
        for (BlockPos other : grove) {
            if (perch != null && !isTaken(level, perch.trunk(), null)) {
                break;
            }
            perch = perchOn(level, other);
        }
        if (perch == null || isTaken(level, perch.trunk(), null)) {
            return null;
        }
        KoalaEntity koala = ENTITY.get().create(level);
        if (koala == null) {
            return null;
        }
        koala.moveTo(perch.foot().getBottomCenter());
        koala.finalizeSpawn(level, level.getCurrentDifficultyAt(perch.foot()), MobSpawnType.EVENT, null);
        koala.setBaby(false);
        koala.putUp(perch, perch.height() - 1);
        level.addFreshEntity(koala);
        return koala;
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), KoalaEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) ->
                event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        Animal::checkAnimalSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        NeoForge.EVENT_BUS.addListener(Koalas::onLevelTick);
    }
}
