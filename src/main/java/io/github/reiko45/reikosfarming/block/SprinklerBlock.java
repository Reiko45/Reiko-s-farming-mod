package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.compost.CompostTea;
import io.github.reiko45.reikosfarming.feature.Watering;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.irrigation.WaterTowers;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * A sprinkler. Place it in water (for example the water hole in the middle of a 9×9 field), or on
 * top of or next to a Rain Collector, any other water tank or an Irrigation Pipe that leads to one,
 * and once a second it waters the
 * crops around it: {@code sprinklerRadius} blocks to each side (4 = 9×9 by default), one block up
 * and down. Each crop gets an extra growth tick with chance {@code sprinklerGrowthChance}. Fed
 * from a tank, it drinks {@value #WATER_PER_SPRINKLE} mB a sprinkle. With no water it does nothing.
 *
 * <p>If it can reach Compost Tea (a Compost Tea Brewer beside or under it, or pipes that lead to
 * one), it sprays the tea over any farmland in its area that isn't fed yet, working Growth
 * Fertilizer into it (see {@link CompostTea#feedField}). Once the field is fed it goes back to
 * water, and only drinks tea as water when it has no water.
 *
 * <p>Fed from a Water Tower standing high above it, it has water pressure and sprays further (see
 * {@link WaterTowers#pressureBonus}).
 */
public class SprinklerBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<SprinklerBlock> CODEC = simpleCodec(SprinklerBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** True while it is drinking from a tank next to it (so clients can show the spray). */
    public static final BooleanProperty FED = BooleanProperty.create("fed");
    /** True while it is spraying Compost Tea, so the spray shows brown. */
    public static final BooleanProperty TEA = BooleanProperty.create("tea");
    /** The brown of the tea in the spray. */
    private static final DustParticleOptions TEA_DROPLET = new DustParticleOptions(Vec3.fromRGB24(CompostTea.COLOR).toVector3f(), 0.8F);
    /** Where an Irrigation Pipe joins it from the side, so the model can draw the pipe going in. */
    public static final Map<Direction, BooleanProperty> INLETS = Map.of(
            Direction.NORTH, BlockStateProperties.NORTH, Direction.SOUTH, BlockStateProperties.SOUTH,
            Direction.WEST, BlockStateProperties.WEST, Direction.EAST, BlockStateProperties.EAST);
    /** Water a sprinkler takes from a tank each time it sprinkles, in mB. */
    public static final int WATER_PER_SPRINKLE = 2;
    /** Where it looks for a tank: below first, then the sides. */
    private static final Direction[] TANK_SIDES = {Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
    /** Ticks between sprinkles. */
    public static final int INTERVAL = 20;
    private static final VoxelShape SHAPE = Shapes.or(
            box(5, 0, 5, 11, 1, 11),   // base
            box(7, 1, 7, 9, 9, 9),     // pipe
            box(5, 9, 5, 11, 12, 11),  // head
            box(7, 12, 7, 9, 13, 9));  // nozzle

    public SprinklerBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(WATERLOGGED, false).setValue(FED, false).setValue(TEA, false);
        for (BooleanProperty inlet : INLETS.values()) {
            state = state.setValue(inlet, false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, FED, TEA);
        INLETS.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        boolean inWater = level.getFluidState(pos).getType() == Fluids.WATER;
        BlockState state = defaultBlockState().setValue(WATERLOGGED, inWater);
        for (Map.Entry<Direction, BooleanProperty> inlet : INLETS.entrySet()) {
            state = state.setValue(inlet.getValue(), isPipe(level.getBlockState(pos.relative(inlet.getKey()))));
        }
        return state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        BooleanProperty inlet = INLETS.get(direction);
        if (inlet != null) {
            state = state.setValue(inlet, isPipe(neighborState));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    private static boolean isPipe(BlockState state) {
        return state.getBlock() instanceof IrrigationPipeBlock;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide()) {
            level.scheduleTick(pos, this, INTERVAL);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int radius = Config.SPRINKLER_RADIUS.get() + WaterTowers.pressureBonus(level, pos);
        Spray spray = spray(level, pos, state, random, radius, Config.SPRINKLER_GROWTH_CHANCE.get());
        boolean fed = spray == Spray.TEA || spray == Spray.WATER && !state.getValue(WATERLOGGED);
        boolean tea = spray == Spray.TEA;
        if (state.getValue(FED) != fed || state.getValue(TEA) != tea) {
            level.setBlock(pos, state.setValue(FED, fed).setValue(TEA, tea), Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, INTERVAL);
    }

    /** What a sprinkle sprayed. */
    public enum Spray {
        /** Nothing: no water or tea in reach. */
        NONE,
        WATER,
        /** Compost Tea, which waters the field too. */
        TEA
    }

    /**
     * Waters the area around the sprinkler, if it is in water or can drink from a tank next to it.
     * Returns false and does nothing if it has no water.
     */
    public static boolean sprinkle(ServerLevel level, BlockPos pos, BlockState state, RandomSource random, int radius, double growthChance) {
        return spray(level, pos, state, random, radius, growthChance) != Spray.NONE;
    }

    /**
     * One sprinkle. Compost Tea in reach goes on farmland that needs feeding first; otherwise it
     * waters with the water it stands in or drinks from a tank, and with tea when there's no water.
     */
    public static Spray spray(ServerLevel level, BlockPos pos, BlockState state, RandomSource random, int radius, double growthChance) {
        Spray spray;
        if (CompostTea.feedField(level, pos, radius)) {
            spray = Spray.TEA;
        } else if (state.hasProperty(WATERLOGGED) && state.getValue(WATERLOGGED) || drinkFromTank(level, pos)) {
            spray = Spray.WATER;
        } else if (CompostTea.drinkTea(level, pos, WATER_PER_SPRINKLE)) {
            spray = Spray.TEA;
        } else {
            return Spray.NONE;
        }
        Watering.waterArea(level, pos, radius, 1, 1, growthChance, random);
        return spray;
    }

    /** Takes {@value #WATER_PER_SPRINKLE} mB of water from a tank below or beside it, if one has it. */
    public static boolean drinkFromTank(Level level, BlockPos pos) {
        FluidStack wanted = new FluidStack(Fluids.WATER, WATER_PER_SPRINKLE);
        for (Direction side : TANK_SIDES) {
            IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.relative(side), side.getOpposite());
            if (tank != null && tank.drain(wanted, IFluidHandler.FluidAction.SIMULATE).getAmount() == WATER_PER_SPRINKLE) {
                tank.drain(wanted, IFluidHandler.FluidAction.EXECUTE);
                return true;
            }
        }
        return false;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WATERLOGGED) && !state.getValue(FED)) {
            return;
        }
        // Spray: droplets thrown out from the head, landing in a ring around it. Brown ones for tea.
        boolean tea = state.getValue(TEA);
        for (int i = 0; i < 8; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double speed = 0.15 + random.nextDouble() * 0.2;
            level.addParticle(tea && i % 2 == 0 ? TEA_DROPLET : ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 0.85, pos.getZ() + 0.5,
                    Math.cos(angle) * speed, 0.2, Math.sin(angle) * speed);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.sprinkler.hint").withStyle(ChatFormatting.GRAY));
    }
}
