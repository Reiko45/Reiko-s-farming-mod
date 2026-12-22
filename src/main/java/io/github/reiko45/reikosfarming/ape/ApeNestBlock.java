package io.github.reiko45.reikosfarming.ape;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * An ape's nest: branches and leaves bent over into a springy bed, made fresh of an evening. In a few days it withers and rots away,
 * and what was in the ape's last meals may come up in its place ({@link Apes#NEST_SPROUTS}).
 */
public class ApeNestBlock extends Block {
    public static final int WITHERED = 2;
    /** 0 while it's green, {@value #WITHERED} once it's brown and about to fall to bits. */
    public static final IntegerProperty AGE = BlockStateProperties.AGE_2;
    private static final VoxelShape SHAPE = box(0.0, 0.0, 0.0, 16.0, 4.0, 16.0);
    private static final VoxelShape BED = box(0.0, 0.0, 0.0, 16.0, 2.0, 16.0);

    public ApeNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return BED;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return true;
    }

    /** Whether somebody's in it. */
    public static boolean isSleptIn(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(PrimateEntity.class, new AABB(pos), PrimateEntity::isAsleep).isEmpty();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0 && !isSleptIn(level, pos)) {
            rot(state, level, pos, random);
        }
    }

    /** It withers a little more; a withered one is gone, and {@code apeNestSproutChance} of the time something comes up where it was. */
    public static void rot(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (age < WITHERED) {
            level.setBlock(pos, state.setValue(AGE, age + 1), UPDATE_CLIENTS);
            return;
        }
        level.removeBlock(pos, false);
        if (random.nextDouble() < Apes.nestSproutChance()) {
            BuiltInRegistries.BLOCK.getRandomElementOf(Apes.NEST_SPROUTS, random).map(Holder::value).map(Block::defaultBlockState)
                    .filter(sprout -> sprout.canSurvive(level, pos)).ifPresent(sprout -> level.setBlock(pos, sprout, UPDATE_ALL));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(getDescriptionId() + ".hint").withStyle(ChatFormatting.GRAY));
    }
}
