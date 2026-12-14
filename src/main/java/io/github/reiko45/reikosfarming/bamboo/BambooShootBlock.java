package io.github.reiko45.reikosfarming.bamboo;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.CommonHooks;

/**
 * A bamboo shoot coming up out of the ground: a pointed bud wrapped in brown sheaths, growing taller over three stages. A
 * grove sends them up round itself (see {@link BambooGroves}), and a Bamboo Shoot planted on any ground bamboo grows on starts
 * one. Break it to dig up the shoot (two once it's in its last stage); leave it, and after its last stage it turns into a
 * young bamboo cane. Bone meal grows it a stage.
 */
public class BambooShootBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<BambooShootBlock> CODEC = simpleCodec(BambooShootBlock::new);
    public static final int MAX_AGE = 2;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    /** Light a shoot needs to grow, like bamboo. */
    public static final int MIN_LIGHT = 9;
    private static final VoxelShape[] SHAPES = {
            box(6, 0, 6, 10, 4, 10),
            box(5, 0, 5, 11, 7, 11),
            box(4.5, 0, 4.5, 11.5, 11, 11.5)};

    public BambooShootBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    /** Grows on whatever bamboo grows on: dirt, grass, sand, gravel, mud and the like. */
    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.BAMBOO_PLANTABLE_ON);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return SHAPES[state.getValue(AGE)].move(offset.x, offset.y, offset.z);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getRawBrightness(pos, 0) >= MIN_LIGHT
                && CommonHooks.canCropGrow(level, pos, state, random.nextDouble() < Config.BAMBOO_SHOOT_GROWTH_CHANCE.get())) {
            grow(level, pos, state);
            CommonHooks.fireCropGrowPost(level, pos, state);
        }
    }

    /** Grows a stage, or after the last stage, into a young bamboo cane. */
    public static void grow(Level level, BlockPos pos, BlockState state) {
        int age = state.getValue(AGE);
        if (age < MAX_AGE) {
            level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_CLIENTS);
        } else {
            level.setBlock(pos, Blocks.BAMBOO_SAPLING.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    // --- Bone meal

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        grow(level, pos, state);
    }
}
