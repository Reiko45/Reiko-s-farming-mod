package io.github.reiko45.reikosfarming.meadow;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wildflower sprout: what a Wildflower Seed Mix leaves on the grass. A little tuft of seedlings that opens into its flower
 * ({@link #BLOOM}) after a few minutes ({@code wildflowerBloomChance} each random tick), or at once with bone meal. It
 * drops nothing when broken: the seed went into the ground.
 */
public class WildflowerSproutBlock extends BushBlock implements BonemealableBlock {
    public static final MapCodec<WildflowerSproutBlock> CODEC = simpleCodec(WildflowerSproutBlock::new);
    public static final EnumProperty<Bloom> BLOOM = EnumProperty.create("bloom", Bloom.class);
    private static final VoxelShape SHAPE = box(3, 0, 3, 13, 6, 13);

    public WildflowerSproutBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BLOOM, Bloom.CLOVER));
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(BLOOM);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** A sprout picked in creative gives the mix it came from. */
    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        Bloom bloom = state.getValue(BLOOM);
        return new ItemStack(bloom.ordinal() < WildflowerKind.values().length
                ? Meadows.seedMix(WildflowerKind.values()[bloom.ordinal()]) : Meadows.MEADOW_SEED_MIX.get());
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextDouble() < Config.WILDFLOWER_BLOOM_CHANCE.get()) {
            bloom(level, pos, state);
        }
    }

    /** Opens the sprout at {@code pos} into its flower. */
    public static void bloom(ServerLevel level, BlockPos pos, BlockState state) {
        BlockState flower = state.getValue(BLOOM).flower().defaultBlockState();
        level.setBlock(pos, flower, Block.UPDATE_ALL);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(flower));
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 3, 0.25, 0.1, 0.25, 0.0);
    }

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
        bloom(level, pos, state);
    }
}
