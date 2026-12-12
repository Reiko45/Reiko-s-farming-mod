package io.github.reiko45.reikosfarming.textiles;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A length of rope hanging straight down, to climb down a well, up into a hay loft or onto a Silo. It hangs from the
 * underside of a block (or a fence, post or beam), or from more rope; you climb it like a vine, holding jump to go up
 * and sneaking to hold still. Right-click a rope with more rope to lengthen it at the bottom. Break a length and the rope
 * below it falls (and drops). It can hang in water.
 *
 * <p>Clicking rope with rope never hangs the new length beside it: when there's no room below, it says so instead.
 */
public class RopeBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<RopeBlock> CODEC = simpleCodec(RopeBlock::new);
    /** Whether this is the bottom length, which ends in a knot. */
    public static final BooleanProperty END = BooleanProperty.create("end");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** How far below the rope it can be lengthened in one click: past that, it has to be climbed down. */
    public static final int MAX_REACH = 64;

    private static final VoxelShape SHAPE = box(6.5, 0, 6.5, 9.5, 16, 9.5);
    private static final VoxelShape END_SHAPE = box(6, 3, 6, 10, 16, 10);

    public RopeBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(END, true).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(END, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(END) ? END_SHAPE : SHAPE;
    }

    /** Nothing to bump into: you climb it from inside, like a vine. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    // --- Hanging

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        return level.getBlockState(above).is(this) || Block.canSupportCenter(level, above, Direction.DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState()
                .setValue(END, !context.getLevel().getBlockState(context.getClickedPos().below()).is(this))
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            return net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(); // falls, and drops itself
        }
        if (direction == Direction.DOWN) {
            return state.setValue(END, !neighbor.is(this));
        }
        return state;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    // --- Lengthening

    /** Right-click with rope to add a length at the bottom, however far down that is. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(asItem())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        BlockPos below = bottom(level, pos).below();
        BlockState there = level.getBlockState(below);
        boolean water = there.getFluidState().is(Fluids.WATER) && there.getFluidState().isSource();
        if (!(there.isAir() || water || there.canBeReplaced() && there.getFluidState().isEmpty())
                || below.getY() < level.getMinBuildHeight() || !player.mayUseItemAt(below, Direction.DOWN, stack)) {
            // Nowhere to go: say so, rather than hang the new length beside this one.
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.rope.reaches_bottom"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            BlockState rope = defaultBlockState().setValue(END, true).setValue(WATERLOGGED, water);
            level.setBlock(below, rope, Block.UPDATE_ALL);
            level.gameEvent(GameEvent.BLOCK_PLACE, below, GameEvent.Context.of(player, rope));
            SoundType sound = rope.getSoundType(level, below, player);
            level.playSound(null, below, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The bottom length of the rope {@code pos} is part of (or {@code pos}, if it's further than {@link #MAX_REACH}). */
    public BlockPos bottom(BlockGetter level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = pos.mutable();
        for (int i = 0; i < MAX_REACH && level.getBlockState(cursor.below()).is(this); i++) {
            cursor.move(Direction.DOWN);
        }
        return cursor.immutable();
    }
}
