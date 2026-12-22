package io.github.reiko45.reikosfarming.woodpecker;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import io.github.reiko45.reikosfarming.woodpecker.WoodpeckerEntity.Kind;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Woodpeckers: birds that come to a Suet Feeder on a tree, drum on the trunks and eat the bugs in the orchard.
 *
 * <ul>
 *   <li>A {@link SuetFeederBlock Suet Feeder} hangs on the side of a trunk (or a wall with trees about) and holds four
 *       {@link #SUET_CAKE Suet Cakes}. One near a player with suet in it and trees within {@value #TREE_REACH} blocks draws a wild
 *       woodpecker in now and then by day ({@code woodpeckerArrivalChance} a minute), up to
 *       {@value SuetFeederBlockEntity#MAX_VISITORS} to a feeder: mostly downy ones, some red-headed (but not where it snows) and
 *       now and then a pileated.</li>
 *   <li>They dig the borers and beetles out of the bark, so the fruit in an orchard within {@code woodpeckerRadius} blocks of a
 *       feeder they live at does better: a plant in {@link #ORCHARD} gets an extra chance to grow
 *       ({@code woodpeckerOrchardChance}) by day.</li>
 *   <li>They pick pests off the crops there too, and bugs that would settle on one by day are eaten first
 *       {@code woodpeckerPestChance} of the time.</li>
 *   <li>Wood chips they knock loose fall at the foot of the tree, as good as Mulch.</li>
 * </ul>
 */
public final class Woodpeckers {
    /** How near a feeder there must be trees for woodpeckers to come to it, in blocks. */
    public static final int TREE_REACH = 12;

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, ReikosFarming.MOD_ID);
    /** A drum roll on a hollow trunk. */
    public static final DeferredHolder<SoundEvent, SoundEvent> DRUM = sound("entity.woodpecker.drum");
    /** One tap at the bark. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TAP = sound("entity.woodpecker.tap");
    /** A sharp "pik!" and a falling whinny. */
    public static final DeferredHolder<SoundEvent, SoundEvent> CALL = sound("entity.woodpecker.call");
    /** A pileated woodpecker's wild, ringing laugh. */
    public static final DeferredHolder<SoundEvent, SoundEvent> PILEATED_CALL = sound("entity.woodpecker.pileated_call");
    public static final DeferredHolder<SoundEvent, SoundEvent> HURT = sound("entity.woodpecker.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DEATH = sound("entity.woodpecker.death");

    public static final DeferredHolder<EntityType<?>, EntityType<WoodpeckerEntity>> ENTITY = ModRegistries.ENTITY_TYPES.register("woodpecker",
            () -> EntityType.Builder.of(WoodpeckerEntity::new, MobCategory.CREATURE)
                    .sized(0.35F, 0.5F)
                    .eyeHeight(0.42F)
                    .clientTrackingRange(8)
                    .build("woodpecker"));

    /** Black and white with a red crown. */
    public static final DeferredItem<DeferredSpawnEggItem> SPAWN_EGG = ModRegistries.ITEMS.register("woodpecker_spawn_egg",
            () -> new DeferredSpawnEggItem(ENTITY, 0x1F1C1C, 0xC8242B, new Item.Properties()));

    // --- The feeder

    public static final DeferredBlock<SuetFeederBlock> SUET_FEEDER = ModRegistries.BLOCKS.register("suet_feeder",
            () -> new SuetFeederBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.0F)
                    .sound(SoundType.CHAIN)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> SUET_FEEDER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(SUET_FEEDER);
    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SuetFeederBlockEntity>> SUET_FEEDER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("suet_feeder",
                    () -> BlockEntityType.Builder.of(SuetFeederBlockEntity::new, SUET_FEEDER.get()).build(null));
    /** So woodpeckers and crops find the feeders round them quickly. */
    public static final DeferredHolder<PoiType, PoiType> SUET_FEEDER_POI = ModRegistries.POI_TYPES.register("suet_feeder",
            () -> new PoiType(ImmutableSet.copyOf(SUET_FEEDER.get().getStateDefinition().getPossibleStates()), 0, 1));

    /** Fat pressed with Bird Seed: woodpeckers love it. */
    public static final DeferredItem<Item> SUET_CAKE = ModRegistries.ITEMS.registerSimpleItem("suet_cake");

    /** The Suet Feeder and Suet Cake, after the Nectar Feeder and Nectar. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(SUET_FEEDER_ITEM, SUET_CAKE);

    // --- Tags

    /** The fat a Suet Cake is made with: raw beef, mutton or pork, butter or peanut butter. */
    public static final TagKey<Item> SUET_FAT = ItemTags.create(ReikosFarming.id("suet_fat"));
    /** Fruit trees and bushes that do better with woodpeckers digging the borers out of the bark. */
    public static final TagKey<Block> ORCHARD = BlockTags.create(ReikosFarming.id("woodpecker_orchard"));
    /** Where wild woodpeckers live: the woods. */
    public static final TagKey<Biome> SPAWNS_IN = TagKey.create(Registries.BIOME, ReikosFarming.id("spawns_woodpeckers"));

    /**
     * A place on a trunk to take hold of: the {@code side} of the block at {@code log}, {@code out} blocks beyond the block's own
     * face (less than nothing for a thing that doesn't fill its block, like the feeder's cage).
     */
    public record Trunk(BlockPos log, Direction side, double out) {
        /** Where a bird {@code width} across hangs on to it. */
        public Vec3 hold(double width) {
            double off = 0.5 + out + width * 0.5 + 0.01;
            return new Vec3(log.getX() + 0.5 + side.getStepX() * off, log.getY() + 0.25, log.getZ() + 0.5 + side.getStepZ() * off);
        }
    }

    private Woodpeckers() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(ReikosFarming.id(name)));
    }

    // --- Config

    public static int radius() {
        return Config.SPEC.isLoaded() ? Config.WOODPECKER_RADIUS.get() : Config.WOODPECKER_RADIUS.getDefault();
    }

    public static double arrivalChance() {
        return Config.SPEC.isLoaded() ? Config.WOODPECKER_ARRIVAL_CHANCE.get() : Config.WOODPECKER_ARRIVAL_CHANCE.getDefault();
    }

    public static double pestChance() {
        return Config.SPEC.isLoaded() ? Config.WOODPECKER_PEST_CHANCE.get() : Config.WOODPECKER_PEST_CHANCE.getDefault();
    }

    public static double orchardChance() {
        return Config.SPEC.isLoaded() ? Config.WOODPECKER_ORCHARD_CHANCE.get() : Config.WOODPECKER_ORCHARD_CHANCE.getDefault();
    }

    public static double chipChance() {
        return Config.SPEC.isLoaded() ? Config.WOODPECKER_CHIP_CHANCE.get() : Config.WOODPECKER_CHIP_CHANCE.getDefault();
    }

    // --- Trees

    /** Whether {@code state} is a piece of an upright trunk. */
    public static boolean isTrunk(BlockState state) {
        return state.is(BlockTags.LOGS) && (!state.hasProperty(RotatedPillarBlock.AXIS) || state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y);
    }

    /** The upright trunks within {@code radius} blocks of {@code pos}: the top log of each. */
    public static List<BlockPos> trunksNear(Level level, BlockPos pos, int radius) {
        List<BlockPos> trunks = new ArrayList<>();
        for (int x = pos.getX() - radius; x <= pos.getX() + radius; x++) {
            for (int z = pos.getZ() - radius; z <= pos.getZ() + radius; z++) {
                BlockPos column = new BlockPos(x, pos.getY(), z);
                if (!level.isLoaded(column)) {
                    continue;
                }
                BlockPos top = column.atY(WildBirds.groundHeight(level, x, z) - 1);
                if (Math.abs(top.getY() - pos.getY()) <= 24 && isTrunk(level.getBlockState(top)) && isTrunk(level.getBlockState(top.below()))) {
                    trunks.add(top);
                }
            }
        }
        return trunks;
    }

    /** Whether there are trees within {@value #TREE_REACH} blocks of {@code pos}. */
    public static boolean treesNear(Level level, BlockPos pos) {
        return !trunksNear(level, pos, TREE_REACH).isEmpty();
    }

    /**
     * A bare place on the side of a trunk within {@code radius} blocks of {@code pos}, off the ground, picked at random. Null if there
     * are no trees, or none with bare bark.
     */
    @Nullable
    public static Trunk pickTrunk(ServerLevel level, BlockPos pos, int radius, RandomSource random) {
        List<BlockPos> tops = trunksNear(level, pos, radius);
        for (int tries = 0; tries < 4 && !tops.isEmpty(); tries++) {
            List<Trunk> bare = new ArrayList<>();
            BlockPos top = tops.get(random.nextInt(tops.size()));
            // Down the trunk to its foot, which it keeps off: a log with a log under it.
            for (BlockPos log = top; isTrunk(level.getBlockState(log)) && isTrunk(level.getBlockState(log.below())); log = log.below()) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos beside = log.relative(side);
                    if (level.isLoaded(beside) && level.getBlockState(beside).isAir()) {
                        bare.add(new Trunk(log, side, 0.0));
                    }
                }
            }
            if (!bare.isEmpty()) {
                return bare.get(random.nextInt(bare.size()));
            }
        }
        return null;
    }

    /** Which kind of woodpecker turns up at {@code pos}: mostly downy; no red-headed ones where it snows; few pileated. */
    public static Kind kindFor(LevelReader level, BlockPos pos, RandomSource random) {
        int roll = random.nextInt(6);
        if (roll == 0) {
            return Kind.PILEATED;
        }
        return roll <= 2 && Yaks.climate(level, pos) != Yaks.Climate.COLD ? Kind.RED_HEADED : Kind.DOWNY;
    }

    // --- Feeders

    /** The Suet Feeders within {@code radius} blocks of {@code pos}, nearest first. */
    public static List<SuetFeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return WildBirds.homesNear(level, SUET_FEEDER_POI.getKey(), SuetFeederBlockEntity.class, pos, radius);
    }

    /** Whether woodpeckers live at a feeder within {@code woodpeckerRadius} blocks of {@code pos}. */
    public static boolean livedInFeederNear(ServerLevel level, BlockPos pos) {
        return feedersNear(level, pos, radius()).stream().anyMatch(feeder -> feeder.visitorCount() > 0);
    }

    /**
     * Whether woodpeckers from a feeder nearby eat the bugs at {@code pos} this time: by day, within reach of a lived-in feeder,
     * {@code woodpeckerPestChance} of the time.
     */
    public static boolean eatBugs(ServerLevel level, BlockPos pos, RandomSource random) {
        double chance = pestChance();
        // Only roll when there are birds about, so crops far from any feeder see the same luck as before.
        return chance > 0 && WildBirds.isOutTime(level) && livedInFeederNear(level, pos) && random.nextDouble() < chance;
    }

    /** Fruit trees near a feeder woodpeckers live at get {@code woodpeckerOrchardChance} more chance to grow, by day. */
    private static void onCropGrow(CropGrowEvent.Pre event) {
        if (event.getLevel() instanceof ServerLevel level && event.getResult() == CropGrowEvent.Pre.Result.DEFAULT
                && helpsGrow(level, event.getPos(), event.getState(), level.getRandom())) {
            event.setResult(CropGrowEvent.Pre.Result.GROW);
            BlockPos pos = event.getPos();
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 2, 0.25, 0.2, 0.25, 0.0);
        }
    }

    /** Whether woodpeckers help the plant at {@code pos} grow this time. */
    public static boolean helpsGrow(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        return state.is(ORCHARD) && random.nextDouble() < orchardChance() && WildBirds.isOutTime(level) && livedInFeederNear(level, pos);
    }

    // --- Birds coming to feeders

    /**
     * Once a minute by day in each level: with {@code woodpeckerArrivalChance}, a wild woodpecker comes to each feeder with suet,
     * room and trees about within {@value WildBirds#ARRIVAL_REACH} blocks of a player.
     */
    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !WildBirds.isArrivalTick(level) || arrivalChance() <= 0.0) {
            return;
        }
        for (SuetFeederBlockEntity feeder : WildBirds.homesNearPlayers(level, SUET_FEEDER_POI.getKey(), SuetFeederBlockEntity.class)) {
            if (level.getRandom().nextDouble() < arrivalChance()) {
                arrive(level, feeder, level.getRandom());
            }
        }
    }

    /** A wild woodpecker flies in to {@code feeder}. Returns it, or null if there's no room, no suet or no trees for it. */
    @Nullable
    public static WoodpeckerEntity arrive(ServerLevel level, SuetFeederBlockEntity feeder, RandomSource random) {
        if (!feeder.hasRoom() || feeder.isEmpty() || !treesNear(level, feeder.getBlockPos())) {
            return null;
        }
        WoodpeckerEntity bird = WildBirds.flyIn(level, ENTITY.get(), feeder.getBlockPos(), 10, 18, 3, random, arrived -> {
        });
        if (bird != null) {
            feeder.takeIn(bird);
        }
        return bird;
    }

    // --- Events

    /** A woodpecker that dies leaves room at its feeder for another. */
    private static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof WoodpeckerEntity bird && bird.level() instanceof ServerLevel) {
            bird.leaveHome();
        }
    }

    /** Hoppers, pipes and other mods' machines can fill a feeder (and only fill it). */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SUET_FEEDER_BLOCK_ENTITY.get(), (feeder, side) -> feeder.getItemHandler());
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
        modEventBus.addListener((EntityAttributeCreationEvent event) -> event.put(ENTITY.get(), WoodpeckerEntity.createAttributes().build()));
        modEventBus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(ENTITY.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, WildBirds::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        modEventBus.addListener(Woodpeckers::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(Woodpeckers::onCropGrow);
        NeoForge.EVENT_BUS.addListener(Woodpeckers::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Woodpeckers::onLivingDeath);
    }
}
