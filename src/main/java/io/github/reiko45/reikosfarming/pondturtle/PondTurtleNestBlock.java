package io.github.reiko45.reikosfarming.pondturtle;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleEntity.Variant;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pond turtle's nest: a low mound of scraped-up earth on a sunny bank, with the tops of a few round white eggs showing (see
 * {@link PondTurtles}). The sun warms them through: on a fine day with open sky over it, each random tick may bring them
 * ({@code pondTurtleHatchChance}) a stage closer to hatching, and after the last the hatchlings dig out and make for the water. A
 * nest in the shade, or at night or in the rain, doesn't move on. It has no item: break it and the eggs are lost.
 */
public class PondTurtleNestBlock extends Block {
    public static final MapCodec<PondTurtleNestBlock> CODEC = simpleCodec(PondTurtleNestBlock::new);
    /** How many eggs are in it. */
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 1, 6);
    /** How near they are to hatching: 0 just laid, 2 cracking. */
    public static final IntegerProperty HATCH = IntegerProperty.create("hatch", 0, 2);
    /** What kind of turtle laid them, and so what hatches. */
    public static final EnumProperty<Variant> KIND = EnumProperty.create("kind", Variant.class);

    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 3, 14);

    public PondTurtleNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(EGGS, 4).setValue(HATCH, 0).setValue(KIND, Variant.PAINTED));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(EGGS, HATCH, KIND);
    }

    /** A nest of {@code eggs} eggs laid by a turtle of the kind {@code kind}. */
    public BlockState withEggs(int eggs, Variant kind) {
        return defaultBlockState().setValue(EGGS, Math.max(1, Math.min(6, eggs))).setValue(KIND, kind);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < PondTurtles.hatchChance()) {
            warm(state, level, pos);
        }
    }

    /** Whether the sun is warming the nest at {@code pos} now: a fine day, and open sky over it. */
    public static boolean inTheSun(ServerLevel level, BlockPos pos) {
        return PondTurtles.sunOn(level, pos);
    }

    /**
     * The sun warms the eggs at {@code pos} a stage on, if it's on them: past the last stage they hatch. Returns the hatchlings, if
     * they hatched (none if the nest was only warmed, or was in the shade).
     */
    public static List<PondTurtleEntity> warm(BlockState state, ServerLevel level, BlockPos pos) {
        if (!state.is(PondTurtles.NEST.get()) || !inTheSun(level, pos)) {
            return List.of();
        }
        int hatch = state.getValue(HATCH);
        if (hatch < 2) {
            level.setBlock(pos, state.setValue(HATCH, hatch + 1), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.5F, 1.2F + level.getRandom().nextFloat() * 0.2F);
            return List.of();
        }
        return hatch(state, level, pos);
    }

    /** The eggs at {@code pos} hatch: as many hatchlings as there were eggs dig out, and the nest is gone. */
    public static List<PondTurtleEntity> hatch(BlockState state, ServerLevel level, BlockPos pos) {
        List<PondTurtleEntity> hatchlings = new ArrayList<>();
        Variant kind = state.getValue(KIND);
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.TURTLE_EGG_HATCH, SoundSource.BLOCKS, 0.7F, 1.1F + level.getRandom().nextFloat() * 0.2F);
        level.gameEvent(GameEvent.BLOCK_DESTROY, pos, GameEvent.Context.of(state));
        for (int i = 0; i < state.getValue(EGGS); i++) {
            PondTurtleEntity hatchling = PondTurtles.ENTITY.get().create(level);
            if (hatchling == null) {
                break;
            }
            hatchling.setVariant(kind);
            hatchling.setMale(level.getRandom().nextBoolean());
            hatchling.setAge(PondTurtleEntity.HATCHLING_AGE);
            hatchling.moveTo(pos.getX() + 0.3 + level.getRandom().nextDouble() * 0.4, pos.getY(),
                    pos.getZ() + 0.3 + level.getRandom().nextDouble() * 0.4, level.getRandom().nextFloat() * 360.0F, 0.0F);
            hatchling.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.BREEDING, new AgeableMob.AgeableMobGroupData(1.0F));
            hatchling.setVariant(kind); // finalizeSpawn picks a wild kind: it's its mother's
            hatchling.setAge(PondTurtleEntity.HATCHLING_AGE);
            hatchling.setPersistenceRequired();
            level.addFreshEntity(hatchling);
            hatchlings.add(hatchling);
        }
        return hatchlings;
    }
}
