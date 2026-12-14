package io.github.reiko45.reikosfarming.paper;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.AbstractChestBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A small gummed paper label, stuck on the side or top of a chest, barrel, crate or any other block, or under it. It sits
 * right on the block's face, even one smaller than a whole block (a chest's, a crock's, a Garden Stake's), and comes off
 * when that block is broken.
 *
 * <ul>
 *   <li>Right-click it with any item to draw that item on it, with the item's name written underneath. A label renamed in an
 *       anvil shows its own name instead. Right-click with a dye to write in that colour.</li>
 *   <li>Sneak and right-click with an empty hand to rub the drawing off.</li>
 *   <li>Right-click with an empty hand to use the block it's stuck on, so a labelled chest still opens from the front.</li>
 * </ul>
 */
public class LabelBlock extends FaceAttachedHorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<LabelBlock> CODEC = simpleCodec(LabelBlock::new);
    /** The paper, in pixels: a little wider than it is tall. */
    public static final float WIDTH = 12.0F;
    public static final float HEIGHT = 8.0F;
    /** How thick its outline is, in pixels. */
    private static final float DEPTH = 1.0F;
    /** Furthest a label is moved onto a block whose face is set back from the edge of its space. */
    private static final double MAX_GAP = 0.75;

    public LabelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FACE, AttachFace.WALL));
    }

    @Override
    protected MapCodec<LabelBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FACE);
    }

    /** The way the label faces, out from the block it's stuck on. */
    public static Direction out(BlockState state) {
        return getConnectedDirection(state);
    }

    /** Where the block it's stuck on is. */
    public static BlockPos supportPos(BlockState state, BlockPos pos) {
        return pos.relative(out(state).getOpposite());
    }

    /**
     * How far the face of the block a label is stuck on is set back from the edge of the label's space, in blocks: nothing for
     * a whole block, a sixteenth for a chest's side, nearly half a block for a Garden Stake. The label is drawn that much
     * further in, so it sits on the face. On a chest's front it stays out at the edge, over the latch.
     */
    public static double gap(BlockGetter level, BlockPos pos, BlockState state) {
        Direction out = out(state);
        BlockPos supportPos = pos.relative(out.getOpposite());
        BlockState support = level.getBlockState(supportPos);
        VoxelShape shape = support.getShape(level, supportPos);
        if (shape.isEmpty()) {
            return 0.0;
        }
        if (support.getBlock() instanceof AbstractChestBlock<?> && support.hasProperty(ChestBlock.FACING)
                && support.getValue(ChestBlock.FACING) == out) {
            return 0.0;
        }
        double gap = out.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1.0 - shape.max(out.getAxis()) : shape.min(out.getAxis());
        return Mth.clamp(gap, 0.0, MAX_GAP);
    }

    /** Stuck on a face clicked: a side, the top or the underside of the block. On the top or underside, it reads toward the placer. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        BlockState state = switch (clicked) {
            case UP -> defaultBlockState().setValue(FACE, AttachFace.FLOOR).setValue(FACING, context.getHorizontalDirection());
            case DOWN -> defaultBlockState().setValue(FACE, AttachFace.CEILING).setValue(FACING, context.getHorizontalDirection());
            default -> defaultBlockState().setValue(FACE, AttachFace.WALL).setValue(FACING, clicked);
        };
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    /** Sticks to anything with a shape: not air, not something that's replaced when a block goes there, and not another label. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos supportPos = supportPos(state, pos);
        BlockState support = level.getBlockState(supportPos);
        return !support.isAir() && !support.canBeReplaced() && !(support.getBlock() instanceof LabelBlock)
                && !support.getShape(level, supportPos).isEmpty();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction out = out(state);
        double gap = gap(level, pos, state);
        float w = WIDTH / 2.0F;
        float h = HEIGHT / 2.0F;
        VoxelShape shape = switch (state.getValue(FACE)) {
            case FLOOR -> state.getValue(FACING).getAxis() == Direction.Axis.Z
                    ? box(8 - w, 0, 8 - h, 8 + w, DEPTH, 8 + h) : box(8 - h, 0, 8 - w, 8 + h, DEPTH, 8 + w);
            case CEILING -> state.getValue(FACING).getAxis() == Direction.Axis.Z
                    ? box(8 - w, 16 - DEPTH, 8 - h, 8 + w, 16, 8 + h) : box(8 - h, 16 - DEPTH, 8 - w, 8 + h, 16, 8 + w);
            case WALL -> switch (out) {
                case NORTH -> box(8 - w, 8 - h, 16 - DEPTH, 8 + w, 8 + h, 16);
                case SOUTH -> box(8 - w, 8 - h, 0, 8 + w, 8 + h, DEPTH);
                case WEST -> box(16 - DEPTH, 8 - h, 8 - w, 16, 8 + h, 8 + w);
                default -> box(0, 8 - h, 8 - w, DEPTH, 8 + h, 8 + w);
            };
        };
        if (gap <= 0.0) {
            return shape;
        }
        Direction in = out.getOpposite();
        return shape.move(in.getStepX() * gap, in.getStepY() * gap, in.getStepZ() * gap);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    /** The paper and what's on it are drawn by the label's renderer, set onto the face behind it. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LabelBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof LabelBlockEntity label)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getItem() instanceof DyeItem dye) {
            if (label.getInk() == dye.getDyeColor()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                label.setInk(dye.getDyeColor());
                level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
                stack.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (ItemStack.isSameItemSameComponents(label.getIcon(), stack)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            label.setIcon(stack);
            level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 1.2F);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state));
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSecondaryUseActive()) {
            if (level.getBlockEntity(pos) instanceof LabelBlockEntity label && !label.getIcon().isEmpty()) {
                if (!level.isClientSide()) {
                    label.setIcon(ItemStack.EMPTY);
                    level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1.0F, 0.8F);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            return InteractionResult.PASS;
        }
        // The label's in the way of the block it's stuck on: use that instead, so a labelled chest still opens.
        BlockPos supportPos = supportPos(state, pos);
        BlockState support = level.getBlockState(supportPos);
        return support.useWithoutItem(level, player, new BlockHitResult(hit.getLocation(), out(state), supportPos, false));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.label.hint").withStyle(ChatFormatting.GRAY));
    }
}
