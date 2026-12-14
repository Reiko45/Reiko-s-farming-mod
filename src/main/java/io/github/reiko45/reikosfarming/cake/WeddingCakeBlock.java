package io.github.reiko45.reikosfarming.cake;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * A Wedding Cake: three tiers of white cake decorated with piping and flowers. It's not eaten where it stands but cut: right-click
 * it and a Slice of Wedding Cake goes into your hand (or your inventory) to hand round, {@value #SLICES} slices in all. The top
 * tier goes first, then the middle, then the bottom.
 */
public class WeddingCakeBlock extends Block implements SlicedCake {
    public static final MapCodec<WeddingCakeBlock> CODEC = simpleCodec(WeddingCakeBlock::new);
    public static final int SLICES = 12;
    /** How many slices have been cut. */
    public static final IntegerProperty SERVED = IntegerProperty.create("served", 0, SLICES - 1);
    public static final int NUTRITION = 4;
    public static final float SATURATION = 0.4F;
    /** The tiers, bottom to top. */
    private static final VoxelShape[] TIERS = {
            Block.box(1, 0, 1, 15, 6, 15),
            Block.box(3, 6, 3, 13, 11, 13),
            Block.box(5, 11, 5, 11, 15, 11)};

    public WeddingCakeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SERVED, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SERVED);
    }

    @Override
    public int slices() {
        return SLICES;
    }

    @Override
    public int sliceNutrition() {
        return NUTRITION;
    }

    @Override
    public float sliceSaturation() {
        return SATURATION;
    }

    /** How many tiers are left after {@code served} slices: the top one is two slices, the middle four and the bottom six. */
    public static int tiers(int served) {
        return served < 2 ? 3 : served < 6 ? 2 : 1;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = Shapes.empty();
        for (int tier = 0; tier < tiers(state.getValue(SERVED)); tier++) {
            shape = Shapes.or(shape, TIERS[tier]);
        }
        return shape;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            serve(state, level, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Cuts a slice for {@code player}: into an empty hand, else into the inventory, else at their feet. The last slice takes the cake. */
    public static void serve(BlockState state, Level level, BlockPos pos, Player player) {
        ItemStack slice = CakeSliceItem.of(state.getBlock().asItem(), null);
        if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            player.setItemInHand(InteractionHand.MAIN_HAND, slice);
        } else if (!player.getInventory().add(slice)) {
            player.drop(slice, false);
        }
        level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.7F, 1.4F);
        level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        int served = state.getValue(SERVED);
        if (served < SLICES - 1) {
            level.setBlock(pos, state.setValue(SERVED, served + 1), Block.UPDATE_ALL);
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

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return Math.max(1, (SLICES - state.getValue(SERVED)) * 15 / SLICES);
    }
}
