package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A row of mown grass lying on the ground to dry into hay, as the {@link MowerEntity Mower} leaves it. It holds a number of
 * cuttings (a tuft of grass is one, a tall one two; a windrow the {@link TedderEntity Tedder} rakes together holds up to
 * {@value #MAX_CUTTINGS}) and is drawn as high as it's thick.
 *
 * <p>It dries a step at a time while it's light out, from fresh-cut green through wilted and curing to golden hay
 * ({@link #DRY}): with the default {@code hayDryingMinutes}, in six minutes of daylight, or three once the Tedder has turned it.
 * Rain on it soaks it and knocks it back a stage; it has to dry off before it dries any further, or be turned again. The Hay
 * Baler only takes rows that are dry, and they pack twice as tight as fresh grass. Rows drop nothing when broken; they burn,
 * and wash away.
 */
public class HayRowBlock extends Block {
    /** The most cuttings one row holds: a windrow raked together from seven rows of tall grass, with room to spare. */
    public static final int MAX_CUTTINGS = 16;
    /** How dry a row of hay is when it's ready to bale. */
    public static final int DRY = 6;
    /** How far a shower of rain knocks a row's drying back: one stage. */
    public static final int RAIN_SETBACK = 2;

    public static final IntegerProperty CUTTINGS = IntegerProperty.create("cuttings", 1, MAX_CUTTINGS);
    public static final IntegerProperty DRYNESS = IntegerProperty.create("dryness", 0, DRY);
    /** Whether it's been turned (shaken out loose by the Tedder), which makes it dry twice as fast. */
    public static final BooleanProperty TEDDED = BooleanProperty.create("tedded");
    /** Whether it's been rained on and hasn't dried off yet. */
    public static final BooleanProperty WET = BooleanProperty.create("wet");

    /** The four stages it's drawn at, as its dryness goes from 0 to {@value #DRY}. */
    public static final String[] STAGES = {"fresh", "wilted", "curing", "dry"};

    private static final VoxelShape[] SHAPES = new VoxelShape[height(MAX_CUTTINGS)];

    static {
        for (int height = 1; height <= SHAPES.length; height++) {
            SHAPES[height - 1] = Block.box(0.0, 0.0, 0.0, 16.0, height, 16.0);
        }
    }

    public HayRowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CUTTINGS, 1).setValue(DRYNESS, 0).setValue(TEDDED, false).setValue(WET, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CUTTINGS, DRYNESS, TEDDED, WET);
    }

    /** A fresh row of {@code cuttings} cuttings, just mown. */
    public BlockState fresh(int cuttings) {
        return defaultBlockState().setValue(CUTTINGS, Math.max(1, Math.min(MAX_CUTTINGS, cuttings)));
    }

    /** How tall a row of {@code cuttings} cuttings is, in pixels: one for one or two, up to eight for a full windrow. */
    public static int height(int cuttings) {
        return 1 + (Math.max(1, cuttings) - 1) / 2;
    }

    /** Which of the four {@link #STAGES} a row as dry as {@code dryness} is drawn at. */
    public static int stage(int dryness) {
        return Math.min(STAGES.length - 1, dryness / 2);
    }

    /** Whether {@code state} is a row of hay ready to bale. */
    public static boolean isDry(BlockState state) {
        return state.getBlock() instanceof HayRowBlock && state.getValue(DRYNESS) >= DRY;
    }

    /** Whether {@code state} is a row of hay, dry or not. */
    public static boolean isRow(BlockState state) {
        return state.getBlock() instanceof HayRowBlock;
    }

    /** Green while it's fresh, yellow once it's curing, on maps. */
    public static MapColor mapColor(BlockState state) {
        return state.getValue(DRYNESS) >= 4 ? MapColor.COLOR_YELLOW : MapColor.PLANT;
    }

    // --- Drying

    /**
     * What a row becomes after another spell of weather: rain soaks it (and knocks a dry or drying row back a stage, once a
     * shower); a wet row dries off before anything else; and in daylight it dries a step, two if it's been turned. At night it
     * lies as it is.
     */
    public static BlockState weather(BlockState state, boolean daylight, boolean raining) {
        if (raining) {
            if (state.getValue(WET)) {
                return state;
            }
            return state.setValue(WET, true).setValue(DRYNESS, Math.max(0, state.getValue(DRYNESS) - RAIN_SETBACK));
        }
        if (state.getValue(WET)) {
            return state.setValue(WET, false);
        }
        if (!daylight || state.getValue(DRYNESS) >= DRY) {
            return state;
        }
        int step = state.getValue(TEDDED) ? 2 : 1;
        return state.setValue(DRYNESS, Math.min(DRY, state.getValue(DRYNESS) + step));
    }

    /** How many ticks apart a row's spells of weather are: a sixth of {@code hayDryingMinutes}, a minute by default. */
    public static int interval() {
        return Math.max(20, Config.HAY_DRYING_MINUTES.get() * 1200 / DRY);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this)) {
            // Rows mown together don't all turn on the same tick.
            level.scheduleTick(pos, this, 1 + level.random.nextInt(interval()));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState next = weather(state, level.isDay(), level.isRainingAt(pos));
        if (next != state) {
            level.setBlock(pos, next, Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, interval());
    }

    /** A wet row drips. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(WET) && random.nextInt(4) == 0) {
            double top = height(state.getValue(CUTTINGS)) / 16.0;
            level.addParticle(ParticleTypes.DRIPPING_WATER, pos.getX() + random.nextDouble(), pos.getY() + top, pos.getZ() + random.nextDouble(),
                    0.0, 0.0, 0.0);
        }
    }

    // --- The block

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[height(state.getValue(CUTTINGS)) - 1];
    }

    /** It lies on anything with a solid top. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (direction == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** Dry hay burns like grass; green hay less readily. */
    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(DRYNESS) >= 4 ? 100 : 30;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return state.getValue(DRYNESS) >= 4 ? 60 : 30;
    }
}
