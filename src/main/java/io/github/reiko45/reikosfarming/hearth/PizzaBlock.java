package io.github.reiko45.reikosfarming.hearth;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A whole pizza from the Stone Hearth Oven, set down like a cake. It's cut in four: right-click to eat a slice, a quarter at a
 * time from the north-west round, until it's gone. A pizza nobody has started can be picked back up by breaking it.
 */
public class PizzaBlock extends Block {
    public static final MapCodec<PizzaBlock> CODEC = simpleCodec(properties -> new PizzaBlock(Hearth.Pizza.CHEESE, properties));
    public static final int SLICES = 4;
    /** How many slices are gone. */
    public static final IntegerProperty BITES = IntegerProperty.create("bites", 0, SLICES - 1);
    /** The slices, north-west, north-east, south-east and south-west, each a round quarter two pixels thick. */
    private static final VoxelShape[] QUARTERS = {
            box(1, 0, 1, 8, 2, 8),
            box(8, 0, 1, 15, 2, 8),
            box(8, 0, 8, 15, 2, 15),
            box(1, 0, 8, 8, 2, 15)};
    private static final VoxelShape[] SHAPES = new VoxelShape[SLICES];

    static {
        for (int bites = 0; bites < SLICES; bites++) {
            VoxelShape shape = Shapes.empty();
            for (int quarter = bites; quarter < SLICES; quarter++) {
                shape = Shapes.or(shape, QUARTERS[quarter]);
            }
            SHAPES[bites] = shape;
        }
    }

    private final Hearth.Pizza pizza;

    public PizzaBlock(Hearth.Pizza pizza, Properties properties) {
        super(properties);
        this.pizza = pizza;
        registerDefaultState(stateDefinition.any().setValue(BITES, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    public Hearth.Pizza pizza() {
        return pizza;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BITES);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(BITES)];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.canEat(false)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        eatSlice(level, pos, state, player);
        return InteractionResult.CONSUME;
    }

    /** {@code player} eats a slice of the pizza at {@code pos}; the last slice takes the pizza away. */
    public void eatSlice(Level level, BlockPos pos, BlockState state, Player player) {
        player.getFoodData().eat(pizza.sliceNutrition(), pizza.sliceSaturation());
        player.awardStat(Stats.ITEM_USED.get(asItem()));
        level.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 0.8F, 0.9F + level.random.nextFloat() * 0.2F);
        level.gameEvent(player, GameEvent.EAT, pos);
        int bites = state.getValue(BITES);
        if (bites < SLICES - 1) {
            level.setBlock(pos, state.setValue(BITES, bites + 1), Block.UPDATE_ALL);
        } else {
            level.removeBlock(pos, false);
            level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
        }
    }

    // --- It sits on something solid, like a cake

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isSolid();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- Comparators read how much is left, like a cake

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return (SLICES - state.getValue(BITES)) * 3;
    }
}
