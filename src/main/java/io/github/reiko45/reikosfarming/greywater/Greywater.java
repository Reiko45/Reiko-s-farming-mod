package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Greywater and the compost toilet: water used once in the kitchen or the bath, put to work again on the plants that aren't
 * eaten.
 *
 * <ul>
 *   <li>A {@link KitchenSinkBlock Kitchen Sink} and a {@link WashTubBlock Wash Tub} draw clean water from Irrigation Pipes and
 *       tanks, and what's been washed in them runs out of the drain as Greywater, into a pipe or tank below or beside them.</li>
 *   <li>Pipes carry greywater (they keep it apart from water and Compost Tea) to {@link MulchBasinBlock Mulch Basins}, which
 *       soak it into the ground round trees, shrubs, flowers and fibre crops ({@link #NON_FOOD_PLANTS}). Food crops never get
 *       any.</li>
 *   <li>The {@link CompostToiletBlock Compost Toilet} uses no water at all: a scoop of cover after each use, and a full chamber
 *       turns into {@link HumusItem Humus}, a rich compost for the same plants.</li>
 * </ul>
 */
public final class Greywater {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ReikosFarming.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ReikosFarming.MOD_ID);

    /** The colour of greywater, for the fluid, buckets and basins (ARGB): soapy and grey. */
    public static final int COLOR = 0xFF8F948C;

    /**
     * Plants greywater and Humus may feed: trees, shrubs, hedges, flowers and the crops grown for fibre or dye, not food. Its
     * own items' tooltips and the Almanac name them; packs can add more.
     */
    public static final TagKey<Block> NON_FOOD_PLANTS = BlockTags.create(ReikosFarming.id("non_food_plants"));
    /** What covers each use of a Compost Toilet: Wood Ash, leaves, grass and the like. */
    public static final TagKey<Item> TOILET_COVERS = ItemTags.create(ReikosFarming.id("toilet_covers"));

    // --- Greywater, the fluid

    public static final DeferredHolder<FluidType, FluidType> TYPE = FLUID_TYPES.register("greywater", () -> new FluidType(
            FluidType.Properties.create()
                    .canSwim(true)
                    .canDrown(true)
                    .canExtinguish(true)
                    .supportsBoating(true)
                    .canHydrate(true)
                    .canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .density(1010)
                    .viscosity(1050)) {
        /** A pool of greywater keeps farmland wet only where nothing grows, or a plant that isn't food does. */
        @Override
        public boolean canHydrate(FluidState state, BlockGetter getter, BlockPos pos, BlockState source, BlockPos sourcePos) {
            return !(source.getBlock() instanceof FarmBlock) || mayWater(getter.getBlockState(sourcePos.above()));
        }
    });

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("greywater",
            () -> new BaseFlowingFluid.Source(fluidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_greywater",
            () -> new BaseFlowingFluid.Flowing(fluidProperties()));

    /** Greywater poured out in the world. */
    public static final DeferredBlock<LiquidBlock> BLOCK = ModRegistries.BLOCKS.register("greywater",
            () -> new LiquidBlock(SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .noLootTable()));

    public static final DeferredItem<BucketItem> BUCKET = ModRegistries.ITEMS.register("greywater_bucket",
            () -> new BucketItem(SOURCE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    // --- The Kitchen Sink and the Wash Tub

    public static final DeferredBlock<KitchenSinkBlock> KITCHEN_SINK = ModRegistries.BLOCKS.register("kitchen_sink",
            () -> new KitchenSinkBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.QUARTZ)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .strength(2.0F, 6.0F)
                    .sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> KITCHEN_SINK_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(KITCHEN_SINK);

    public static final DeferredBlock<WashTubBlock> WASH_TUB = ModRegistries.BLOCKS.register("wash_tub",
            () -> new WashTubBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.LANTERN)
                    .noOcclusion()));
    public static final DeferredItem<BlockItem> WASH_TUB_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(WASH_TUB);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<WashingBlockEntity>> WASHING_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("washing",
                    () -> BlockEntityType.Builder.of(WashingBlockEntity::new, KITCHEN_SINK.get(), WASH_TUB.get()).build(null));

    // --- The Mulch Basin

    public static final DeferredBlock<MulchBasinBlock> MULCH_BASIN = ModRegistries.BLOCKS.register("mulch_basin",
            () -> new MulchBasinBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.6F)
                    .sound(SoundType.ROOTED_DIRT)));
    public static final DeferredItem<BlockItem> MULCH_BASIN_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(MULCH_BASIN);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MulchBasinBlockEntity>> MULCH_BASIN_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("mulch_basin",
                    () -> BlockEntityType.Builder.of(MulchBasinBlockEntity::new, MULCH_BASIN.get()).build(null));

    // --- The Compost Toilet and Humus

    public static final DeferredBlock<CompostToiletBlock> COMPOST_TOILET = ModRegistries.BLOCKS.register("compost_toilet",
            () -> new CompostToiletBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> COMPOST_TOILET_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(COMPOST_TOILET);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompostToiletBlockEntity>> COMPOST_TOILET_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("compost_toilet",
                    () -> BlockEntityType.Builder.of(CompostToiletBlockEntity::new, COMPOST_TOILET.get()).build(null));

    public static final DeferredItem<HumusItem> HUMUS = ModRegistries.ITEMS.register("humus", () -> new HumusItem(new Item.Properties()));

    /** Everything, in the order it goes in the creative tab: right after the drip irrigation, the last of the watering. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(KITCHEN_SINK_ITEM, WASH_TUB_ITEM, BUCKET, MULCH_BASIN_ITEM,
            COMPOST_TOILET_ITEM, HUMUS);

    private Greywater() {
    }

    private static BaseFlowingFluid.Properties fluidProperties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING)
                .bucket(BUCKET)
                .block(BLOCK)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .tickRate(8);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        modEventBus.addListener(Greywater::registerCapabilities);
    }

    /**
     * Buckets and other mods' pipes can fill a sink or tub with water and a Mulch Basin with greywater; neither hands any back.
     * Hoppers take Humus out of a Compost Toilet from below, and put cover in from above or the sides.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, WASHING_BLOCK_ENTITY.get(), (washing, side) -> washing.getInlet());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, MULCH_BASIN_BLOCK_ENTITY.get(), (basin, side) -> basin.getInlet());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COMPOST_TOILET_BLOCK_ENTITY.get(), CompostToiletBlockEntity::itemHandler);
    }

    /** {@code amount} mB of greywater. */
    public static FluidStack stack(int amount) {
        return new FluidStack(SOURCE.get(), amount);
    }

    /** Whether {@code stack} is greywater. */
    public static boolean isGreywater(FluidStack stack) {
        return !stack.isEmpty() && stack.is(TYPE.get());
    }

    /** Whether {@code state} is a Kitchen Sink or a Wash Tub: they drink water from pipes and give none back. */
    public static boolean isWashing(BlockState state) {
        return state.getBlock() instanceof WashingBlock;
    }

    /** Whether greywater may water what grows at {@code plant}: nothing, or a plant that isn't food. */
    public static boolean mayWater(BlockState plant) {
        return plant.isAir() || plant.is(NON_FOOD_PLANTS);
    }
}
