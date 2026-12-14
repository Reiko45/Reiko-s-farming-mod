package io.github.reiko45.reikosfarming.compost;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Compost Tea: Fertilizer steeped in water in a Compost Tea Brewer. Irrigation Pipes carry it like
 * water, and a sprinkler that can reach it sprays it over its field, working Growth Fertilizer into
 * the farmland there (see {@link #feedField}).
 *
 * <p>It is a real fluid: buckets carry it, and other mods' tanks and pipes can hold it. Poured out
 * in the world it's a brown pool that keeps farmland wet, like water.
 */
public final class CompostTea {
    public static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, ReikosFarming.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, ReikosFarming.MOD_ID);

    /** Tea brewed from one Fertilizer, in mB: a bucket. */
    public static final int TEA_PER_FERTILIZER = 1000;
    /** The colour of the tea, for the fluid, buckets and the brewer's tub (ARGB). */
    public static final int COLOR = 0xFF7A5230;

    public static final DeferredHolder<FluidType, FluidType> TYPE = FLUID_TYPES.register("compost_tea", () -> new FluidType(
            FluidType.Properties.create()
                    .canSwim(true)
                    .canDrown(true)
                    .canExtinguish(true)
                    .supportsBoating(true)
                    .canHydrate(true)
                    .canConvertToSource(false)
                    .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                    .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
                    .density(1050)
                    .viscosity(1200)));

    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("compost_tea",
            () -> new BaseFlowingFluid.Source(fluidProperties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_compost_tea",
            () -> new BaseFlowingFluid.Flowing(fluidProperties()));

    /** Compost Tea poured out in the world. */
    public static final DeferredBlock<LiquidBlock> BLOCK = ModRegistries.BLOCKS.register("compost_tea",
            () -> new LiquidBlock(SOURCE.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.WATER)
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .noLootTable()));

    public static final DeferredItem<BucketItem> BUCKET = ModRegistries.ITEMS.register("compost_tea_bucket",
            () -> new BucketItem(SOURCE.get(), new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    // --- The brewer

    public static final DeferredBlock<CompostTeaBrewerBlock> BREWER = ModRegistries.BLOCKS.register("compost_tea_brewer",
            () -> new CompostTeaBrewerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));

    public static final DeferredItem<BlockItem> BREWER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BREWER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CompostTeaBrewerBlockEntity>> BREWER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("compost_tea_brewer",
                    () -> BlockEntityType.Builder.of(CompostTeaBrewerBlockEntity::new, BREWER.get()).build(null));

    /** The brewer and the bucket, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> ITEMS = List.of(BREWER_ITEM, BUCKET);

    /** Where a sprinkler looks for a tank of tea: below first, then the sides, like for water. */
    private static final Direction[] TANK_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    private CompostTea() {
    }

    private static BaseFlowingFluid.Properties fluidProperties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING)
                .bucket(BUCKET)
                .block(BLOCK)
                .slopeFindDistance(3)
                .levelDecreasePerBlock(2)
                .tickRate(10);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        FLUID_TYPES.register(modEventBus);
        FLUIDS.register(modEventBus);
        modEventBus.addListener(CompostTea::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, BREWER_BLOCK_ENTITY.get(), (brewer, side) -> brewer.getFluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, BREWER_BLOCK_ENTITY.get(), (brewer, side) -> brewer.getItemHandler());
    }

    /** {@code amount} mB of Compost Tea. */
    public static FluidStack stack(int amount) {
        return new FluidStack(SOURCE.get(), amount);
    }

    /** Whether {@code stack} is Compost Tea. */
    public static boolean isTea(FluidStack stack) {
        return !stack.isEmpty() && stack.is(TYPE.get());
    }

    // --- Spraying a field

    /** Tea it takes to work Growth Fertilizer into one block of farmland, in mB. */
    public static int teaPerFarmland() {
        return Config.COMPOST_TEA_PER_FARMLAND.get();
    }

    /**
     * The farmland around a sprinkler at {@code center} that Compost Tea would feed, nearest first:
     * plain farmland, and farmland with Growth Fertilizer that has used up some of its harvests.
     * Farmland with Quality or Yield Fertilizer is left as it is. Same box as the sprinkler waters:
     * {@code radius} to each side, one block up and down.
     */
    public static List<BlockPos> hungryFarmland(Level level, BlockPos center, int radius) {
        List<BlockPos> hungry = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 1, radius))) {
            if (isHungry(level.getBlockState(pos))) {
                hungry.add(pos.immutable());
            }
        }
        hungry.sort(Comparator.comparingDouble(pos -> pos.distSqr(center)));
        return hungry;
    }

    /**
     * Whether Compost Tea would feed the farmland {@code state}: plain farmland, or farmland with Growth Fertilizer that has
     * used up some of its harvests. Farmland with Quality or Yield Fertilizer is left as it is.
     */
    public static boolean isHungry(BlockState state) {
        return state.is(Blocks.FARMLAND)
                || state.is(Fertilizers.FERTILIZED_FARMLAND.get())
                && state.getValue(FertilizedFarmlandBlock.FERTILIZER) == FertilizerType.GROWTH
                && state.getValue(FertilizedFarmlandBlock.HARVESTS) < fullHarvests();
    }

    /**
     * Sprays Compost Tea from a tank beside or under the sprinkler at {@code sprinkler} (a brewer, or
     * pipes that lead to one) over the farmland around it that needs feeding, working Growth
     * Fertilizer into as much of it as the tea there pays for, nearest first. Returns whether any
     * farmland was fed. Takes no tea when all the farmland is already fed.
     */
    public static boolean feedField(ServerLevel level, BlockPos sprinkler, int radius) {
        int perBlock = teaPerFarmland();
        List<BlockPos> hungry = null; // only looked for once there's tea in reach
        for (Direction side : TANK_SIDES) {
            IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, sprinkler.relative(side), side.getOpposite());
            if (tank == null || tank.drain(stack(perBlock), IFluidHandler.FluidAction.SIMULATE).getAmount() < perBlock) {
                continue;
            }
            if (hungry == null) {
                hungry = hungryFarmland(level, sprinkler, radius);
                if (hungry.isEmpty()) {
                    return false;
                }
            }
            int available = tank.drain(stack(hungry.size() * perBlock), IFluidHandler.FluidAction.SIMULATE).getAmount();
            int blocks = Math.min(hungry.size(), available / perBlock);
            if (blocks <= 0) {
                continue;
            }
            tank.drain(stack(blocks * perBlock), IFluidHandler.FluidAction.EXECUTE);
            for (BlockPos soil : hungry.subList(0, blocks)) {
                feed(level, soil);
            }
            return true;
        }
        return false;
    }

    /** Takes {@code amount} mB of tea from a tank beside or under {@code pos}, if one has that much. */
    public static boolean drinkTea(Level level, BlockPos pos, int amount) {
        for (Direction side : TANK_SIDES) {
            IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (tank != null && tank.drain(stack(amount), IFluidHandler.FluidAction.SIMULATE).getAmount() == amount) {
                tank.drain(stack(amount), IFluidHandler.FluidAction.EXECUTE);
                return true;
            }
        }
        return false;
    }

    /** Works Growth Fertilizer into the farmland at {@code soil} for a full {@code fertilizerHarvests}, and wets it. */
    public static void feed(ServerLevel level, BlockPos soil) {
        BlockState fed = Fertilizers.FERTILIZED_FARMLAND.get().defaultBlockState()
                .setValue(FarmBlock.MOISTURE, FarmBlock.MAX_MOISTURE)
                .setValue(FertilizedFarmlandBlock.FERTILIZER, FertilizerType.GROWTH)
                .setValue(FertilizedFarmlandBlock.HARVESTS, fullHarvests());
        level.setBlock(soil, fed, Block.UPDATE_ALL);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, soil.getX() + 0.5, soil.getY() + 1.0, soil.getZ() + 0.5,
                1, 0.3, 0.05, 0.3, 0.0);
    }

    private static int fullHarvests() {
        return Mth.clamp(Config.FERTILIZER_HARVESTS.get(), 1, FertilizedFarmlandBlock.MAX_HARVESTS);
    }
}
