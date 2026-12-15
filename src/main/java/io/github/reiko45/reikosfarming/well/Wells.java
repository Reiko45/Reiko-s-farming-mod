package io.github.reiko45.reikosfarming.well;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.tags.FluidTags;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Wells: water from the ground, where there's no rain to catch.
 *
 * <ul>
 *   <li>Dig a shaft and line it with {@link WellPipeBlock Well Pipe} down to the water table: sea level in swamps, by rivers and
 *       on the coast, {@code wellWaterTableDepth} blocks below it elsewhere, and {@code wellDryWaterTableDepth} below it in
 *       deserts, badlands and savannas. A pipe that touches water anywhere finds it too. Right-click the pipe with more pipe to
 *       feed it on down the shaft.</li>
 *   <li>A {@link HandPumpBlock Hand Pump} on top lifts the water a stroke of the handle at a time, into whatever is under its
 *       spout (a Water Trough, a cauldron, a Rain Collector, any tank), into a bucket, jug, bottle or watering can, or into its
 *       own barrel for Irrigation Pipes to carry off to sprinklers, drip lines, Water Towers and troughs.</li>
 *   <li>Build a {@link WindpumpTowerBlock Windpump Tower} up from the pump and put a {@link WindpumpBlock Windpump} on top, and the
 *       wind works the handle for you, faster up high and in rain or a storm, like a windmill.</li>
 *   <li>A {@link WaterTroughBlock Water Trough} holds water for animals: farm animals near it have a drink once a day, which
 *       cheers them up (see {@link io.github.reiko45.reikosfarming.care.AnimalCare}). It fills from a pump's spout, from
 *       buckets, or through pipes from pumps, Rain Collectors and Water Towers.</li>
 * </ul>
 */
public final class Wells {
    /** The deepest a well can go, counting its pipes from the pump down. */
    public static final int MAX_DEPTH = 256;

    // --- Well Pipe

    public static final DeferredBlock<WellPipeBlock> WELL_PIPE = ModRegistries.BLOCKS.register("well_pipe",
            () -> new WellPipeBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.COPPER)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> WELL_PIPE_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WELL_PIPE);

    // --- Hand Pump

    public static final DeferredBlock<HandPumpBlock> HAND_PUMP = ModRegistries.BLOCKS.register("hand_pump",
            () -> new HandPumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));
    public static final DeferredItem<BlockItem> HAND_PUMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(HAND_PUMP);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HandPumpBlockEntity>> HAND_PUMP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("hand_pump",
                    () -> BlockEntityType.Builder.of(HandPumpBlockEntity::new, HAND_PUMP.get()).build(null));

    // --- Windpump

    public static final DeferredBlock<WindpumpTowerBlock> WINDPUMP_TOWER = ModRegistries.BLOCKS.register("windpump_tower",
            () -> new WindpumpTowerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .isViewBlocking((state, level, pos) -> false)
                    .isSuffocating((state, level, pos) -> false)));
    public static final DeferredItem<BlockItem> WINDPUMP_TOWER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WINDPUMP_TOWER);

    public static final DeferredBlock<WindpumpBlock> WINDPUMP = ModRegistries.BLOCKS.register("windpump",
            () -> new WindpumpBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(2.5F, 6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> WINDPUMP_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WINDPUMP);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WindpumpBlockEntity>> WINDPUMP_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("windpump",
                    () -> BlockEntityType.Builder.of(WindpumpBlockEntity::new, WINDPUMP.get()).build(null));

    // --- Water Trough

    public static final DeferredBlock<WaterTroughBlock> WATER_TROUGH = ModRegistries.BLOCKS.register("water_trough",
            () -> new WaterTroughBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> WATER_TROUGH_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WATER_TROUGH);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WaterTroughBlockEntity>> WATER_TROUGH_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("water_trough",
                    () -> BlockEntityType.Builder.of(WaterTroughBlockEntity::new, WATER_TROUGH.get()).build(null));

    // --- Tags

    /** Biomes where the water table lies at sea level: swamps, rivers, beaches, oceans and other wet biomes. */
    public static final TagKey<Biome> SHALLOW_WATER_TABLE = TagKey.create(Registries.BIOME, ReikosFarming.id("shallow_water_table"));
    /** Biomes where the water table lies deep ({@code wellDryWaterTableDepth}): deserts, badlands, savannas and other dry biomes. */
    public static final TagKey<Biome> DEEP_WATER_TABLE = TagKey.create(Registries.BIOME, ReikosFarming.id("deep_water_table"));

    /** The pipe, the pump, the windpump and the trough, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(WELL_PIPE_ITEM, HAND_PUMP_ITEM, WINDPUMP_TOWER_ITEM,
            WINDPUMP_ITEM, WATER_TROUGH_ITEM);

    private Wells() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(Wells::registerCapabilities);
    }

    /**
     * A pump's barrel gives water to pipes, buckets and other mods' tanks (nothing can be poured back in); a trough takes water
     * from them, and gives it back to a bucket.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, HAND_PUMP_BLOCK_ENTITY.get(), (pump, side) -> pump.getFluidHandler());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, WATER_TROUGH_BLOCK_ENTITY.get(), (trough, side) -> trough.getTank());
    }

    // --- The water table

    /** The height of the water table at {@code pos}: a well whose pipes reach down to it or below finds water. */
    public static int waterTable(Level level, BlockPos pos) {
        Holder<Biome> biome = level.getBiome(pos);
        int depth;
        if (biome.is(SHALLOW_WATER_TABLE)) {
            depth = 0;
        } else if (biome.is(DEEP_WATER_TABLE)) {
            depth = Config.WELL_DRY_WATER_TABLE_DEPTH.get();
        } else {
            depth = Config.WELL_WATER_TABLE_DEPTH.get();
        }
        return level.getSeaLevel() - depth;
    }

    /** What a well is like: how many pipes it has, where they end, where the water table is, and whether they reach water. */
    public record Survey(int pipes, int bottomY, int tableY, boolean water) {
        /** How many more blocks down its pipes must go to reach the water table. */
        public int shortBy() {
            return Math.max(0, bottomY - tableY);
        }
    }

    /**
     * Looks down the well under a pump at {@code pump}: the column of Well Pipe straight below it, and whether the bottom pipe is
     * down at the water table or touches water. There's no water table in the Nether or the End, though a pipe that touches water
     * still finds it (except in the Nether, where there's none to be had).
     */
    public static Survey survey(Level level, BlockPos pump) {
        BlockPos.MutableBlockPos cursor = pump.mutable().move(Direction.DOWN);
        int pipes = 0;
        while (pipes < MAX_DEPTH && cursor.getY() >= level.getMinBuildHeight() && level.getBlockState(cursor).getBlock() instanceof WellPipeBlock) {
            pipes++;
            cursor.move(Direction.DOWN);
        }
        BlockPos bottom = cursor.above().immutable();
        boolean natural = level.dimensionType().natural();
        int table = natural ? waterTable(level, bottom) : level.getMinBuildHeight() - 1;
        if (pipes == 0) {
            return new Survey(0, pump.getY(), table, false);
        }
        boolean water = !level.dimensionType().ultraWarm() && (bottom.getY() <= table || touchesWater(level, bottom));
        return new Survey(pipes, bottom.getY(), table, water);
    }

    /** Whether the pipe at {@code pos} stands in water, or water lies against it. */
    private static boolean touchesWater(Level level, BlockPos pos) {
        if (isWater(level.getFluidState(pos))) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (side != Direction.UP && isWater(level.getFluidState(pos.relative(side)))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isWater(FluidState fluid) {
        return fluid.is(FluidTags.WATER) && fluid.isSource();
    }

    /** Whether {@code state} is a Well Pipe. */
    public static boolean isPipe(BlockState state) {
        return state.getBlock() instanceof WellPipeBlock;
    }
}
