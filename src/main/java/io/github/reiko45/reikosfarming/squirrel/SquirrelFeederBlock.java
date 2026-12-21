package io.github.reiko45.reikosfarming.squirrel;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Squirrel Feeder: a little wooden box with a lift-up lid and an open front with a lip, set on a fence post, a stump or the
 * ground, for leaving acorns and nuts out for the squirrels (see {@link Squirrels}). Its open front faces the one who sets it
 * down; stocked, nuts show in its tray.
 *
 * <p>Right-click it with acorns or nuts to fill it, with an empty hand to see how many it holds and how many the squirrels have
 * carried off (and come up as saplings); crouch with an empty hand to take its nuts back. Hoppers fill it.
 */
public class SquirrelFeederBlock extends BaseEntityBlock {
    public static final MapCodec<SquirrelFeederBlock> CODEC = simpleCodec(SquirrelFeederBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there are nuts in its tray. */
    public static final BooleanProperty STOCKED = BooleanProperty.create("stocked");

    private static final VoxelShape SHAPE = Shapes.or(Block.box(2, 0, 2, 14, 9, 14), Block.box(1, 9, 1, 15, 11, 15));
    /**
     * What bumps into it: the tray's width all the way down. Paths go over a feeder (it's low enough to hop onto), and with
     * the tray's lip sticking out over the post, a squirrel heading over it could slip under the lip and stick there.
     */
    private static final VoxelShape COLLISION = Block.box(1, 0, 1, 15, 11, 15);

    public SquirrelFeederBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STOCKED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STOCKED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SquirrelFeederBlockEntity(pos, state);
    }

    /** Acorns and nuts go in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!Squirrels.isNut(stack) || !(level.getBlockEntity(pos) instanceof SquirrelFeederBlockEntity feeder)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            int moved = feeder.insert(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 1.3F);
            }
            player.displayClientMessage(status(feeder), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** An empty hand looks in; crouching, it takes the nuts back out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SquirrelFeederBlockEntity feeder)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (player.isSecondaryUseActive() && feeder.hasNuts()) {
                for (ItemStack nuts : feeder.empty()) {
                    if (!player.getInventory().add(nuts)) {
                        player.drop(nuts, false);
                    }
                }
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 1.3F);
            }
            player.displayClientMessage(status(feeder), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What the feeder says when looked in: how many nuts it holds, how many squirrels have taken and how many came up. */
    public static Component status(SquirrelFeederBlockEntity feeder) {
        if (!feeder.hasNuts()) {
            return feeder.taken() > 0
                    ? Component.translatable("block.reikosfarming.squirrel_feeder.emptied", feeder.taken(), feeder.saplings())
                    : Component.translatable("block.reikosfarming.squirrel_feeder.empty");
        }
        return Component.translatable("block.reikosfarming.squirrel_feeder.stocked", feeder.nutCount(), feeder.taken(), feeder.saplings());
    }

    /** Broken, it spills its nuts. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SquirrelFeederBlockEntity feeder) {
            Containers.dropContents(level, pos, feeder.nuts());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SquirrelFeederBlockEntity feeder
                ? Math.round(15.0F * feeder.nutCount() / (SquirrelFeederBlockEntity.SLOTS * 64.0F)) : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.squirrel_feeder.hint", Squirrels.cacheRadius()).withStyle(ChatFormatting.GRAY));
    }
}
