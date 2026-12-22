package io.github.reiko45.reikosfarming.island;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Coconuts hanging from the top of a palm's trunk, under the fronds: small and green, then big and green, then brown. Ripe ones come off in
 * the hand, and more grow in their place; now and then one drops by itself. {@link #FACING} is where the trunk is.
 */
public class CoconutsBlock extends HorizontalDirectionalBlock implements BonemealableBlock {
    public static final MapCodec<CoconutsBlock> CODEC = simpleCodec(CoconutsBlock::new);
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    public static final int RIPE = 2;
    /** Once in so many random ticks a ripe bunch lets go by itself. */
    private static final int DROP_CHANCE = 30;

    private static final VoxelShape[] SHAPES = {
            Block.box(3.0, 5.0, 0.0, 13.0, 15.0, 9.0), Block.box(7.0, 5.0, 3.0, 16.0, 15.0, 13.0),
            Block.box(3.0, 5.0, 7.0, 13.0, 15.0, 16.0), Block.box(0.0, 5.0, 3.0, 9.0, 15.0, 13.0)};

    public CoconutsBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(AGE, 0));
    }

    @Override
    protected MapCodec<CoconutsBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, AGE);
    }

    public static boolean isRipe(BlockState state) {
        return state.is(CoconutPalms.COCONUTS) && state.getValue(AGE) == RIPE;
    }

    /** The bunch at {@code pos} comes off: a coconut or two fall, and new ones start. Returns how many. */
    public static int drop(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isRipe(state) || level.isClientSide()) {
            return 0;
        }
        int count = 1 + level.random.nextInt(2);
        popResource(level, pos, new ItemStack(CoconutPalms.COCONUT.get(), count));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.9F, 0.7F + level.random.nextFloat() * 0.2F);
        BlockState bare = state.setValue(AGE, 0);
        level.setBlock(pos, bare, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(bare));
        return count;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!isRipe(state)) {
            return InteractionResult.PASS;
        }
        drop(level, pos);
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING))).is(CoconutPalms.TRUNK);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == state.getValue(FACING) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(AGE) < RIPE) {
            if (random.nextDouble() < CoconutPalms.growthChance()) {
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
            }
        } else if (CoconutPalms.coconutsFall() && random.nextInt(DROP_CHANCE) == 0) {
            drop(level, pos);
        }
        CoconutCrabEntity.comeToPalm(level, pos, random);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return state.getValue(AGE) < RIPE;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), Block.UPDATE_CLIENTS);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(CoconutPalms.COCONUT.get());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPES[1];
            case SOUTH -> SHAPES[2];
            case WEST -> SHAPES[3];
            default -> SHAPES[0];
        };
    }
}
