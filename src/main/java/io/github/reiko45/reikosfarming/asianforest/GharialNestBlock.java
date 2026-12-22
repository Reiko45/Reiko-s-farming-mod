package io.github.reiko45.reikosfarming.asianforest;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TurtleEggBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a gharial has buried her eggs: a low heap of sand on the bank. On a fine day with open sky over it each random tick may bring them
 * ({@code gharialHatchChance}) a stage nearer to hatching, and then {@value #FEWEST} to {@value #MOST} hatchlings dig themselves out. It has
 * no item: break it and the eggs are lost.
 */
public class GharialNestBlock extends Block {
    public static final MapCodec<GharialNestBlock> CODEC = simpleCodec(GharialNestBlock::new);
    /** How near they are to hatching: 0 just laid, 2 with the first ones cracking and the sand falling in. */
    public static final IntegerProperty HATCH = BlockStateProperties.HATCH;
    /** Whether they trust people, as their mother does. */
    public static final BooleanProperty TRUSTING = BooleanProperty.create("trusting");
    public static final int FEWEST = 3;
    public static final int MOST = 5;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 5, 15);

    public GharialNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HATCH, 0).setValue(TRUSTING, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HATCH, TRUSTING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false; // nobody treads on it
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < AsianForests.gharialHatchChance()) {
            warm(state, level, pos);
        }
    }

    /** The sun brings the eggs at {@code pos} a stage on, if it's on them. Returns the hatchlings, if they hatched. */
    public static List<GharialEntity> warm(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.is(AsianForests.GHARIAL_NEST.get()) || !PondTurtles.sunOn(level, pos)) {
            return List.of();
        }
        int hatch = state.getValue(HATCH);
        if (hatch < TurtleEggBlock.MAX_HATCH_LEVEL) {
            level.setBlock(pos, state.setValue(HATCH, hatch + 1), UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.6F, 0.8F + level.getRandom().nextFloat() * 0.2F);
            return List.of();
        }
        return hatch(state, level, pos);
    }

    /** They dig themselves out, and the nest is gone. */
    public static List<GharialEntity> hatch(BlockState state, ServerLevel level, BlockPos pos) {
        RandomSource random = level.getRandom();
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.8F, 0.8F + random.nextFloat() * 0.2F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5,
                24, 0.3, 0.15, 0.3, 0.1);
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
        List<GharialEntity> hatchlings = new ArrayList<>();
        int count = FEWEST + random.nextInt(MOST - FEWEST + 1);
        String coat = GharialEntity.COATS.get(random.nextInt(GharialEntity.COATS.size()));
        for (int i = 0; i < count; i++) {
            GharialEntity hatchling = AsianForests.GHARIAL.get().create(level);
            if (hatchling == null) {
                break;
            }
            hatchling.setCoat(coat);
            hatchling.setMale(random.nextBoolean());
            hatchling.setTrusting(state.getValue(TRUSTING));
            hatchling.setAge(AgeableMob.BABY_START_AGE);
            hatchling.setPersistenceRequired();
            hatchling.moveTo(pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY(), pos.getZ() + 0.2 + random.nextDouble() * 0.6, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(hatchling);
            hatchlings.add(hatchling);
        }
        return hatchlings;
    }
}
