package io.github.reiko45.reikosfarming.guineapig;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Guinea Pig Hutch: a low birch hutch that sits right on the ground (guinea pigs don't climb), under a red roof, with an arched
 * doorway into its straw on one side and a wire window on the other, and a little hay rack on the front. Guinea pigs round it
 * live at it (see {@link GuineaPigHutchBlockEntity}).
 *
 * <ul>
 *   <li>Right-click with wheat or a hay bale to bed it, with a shovel to muck the manure out, or with an empty hand to see how
 *       it's doing.</li>
 *   <li>Hoppers and pipes take the manure out, and put bedding in.</li>
 *   <li>Comparators read how much manure is in it.</li>
 * </ul>
 */
public class GuineaPigHutchBlock extends BaseEntityBlock {
    public static final MapCodec<GuineaPigHutchBlock> CODEC = simpleCodec(GuineaPigHutchBlock::new);
    /** Which way the doorway, the window and the hay rack face. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** What's on its floor: 0 bare boards, 1 clean straw, 2 soiled straw. */
    public static final IntegerProperty LITTER = IntegerProperty.create("litter", 0, 2);

    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(
                    rotated(facing, 0, 0, 2, 16, 9, 16),
                    rotated(facing, 0, 9, 1, 16, 11, 16),
                    rotated(facing, 9, 3, 0, 15, 7, 2));
        }
    }

    public GuineaPigHutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LITTER, 0));
    }

    /** A box given as if the hutch faced north (its front at z = 0), turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LITTER);
    }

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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GuineaPigHutchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GuineaPigs.HUTCH_BLOCK_ENTITY.get(), GuineaPigHutchBlockEntity::serverTick);
    }

    /** Straw beds the hutch, and a shovel mucks it out. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof GuineaPigHutchBlockEntity hutch)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(ItemTags.SHOVELS)) {
            if (hutch.manure() <= 0) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                player.getInventory().placeItemBackInInventory(hutch.muckOut());
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level.playSound(null, pos, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.BLOCKS, 1.0F, 1.1F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!GuineaPigHutchBlockEntity.isBedding(stack)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            int moved = hutch.insertBedding(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            showStatus(player, hutch);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GuineaPigHutchBlockEntity hutch)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            hutch.lookIn(serverLevel, 0);
            showStatus(player, hutch);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Shows "Guinea Pig Hutch: 12 / 18 straw, 3 manure, 4 guinea pigs live here" (or that it needs bedding, or mucking out, or
     * that nobody lives here yet) above the hotbar.
     */
    private static void showStatus(Player player, GuineaPigHutchBlockEntity hutch) {
        Component message;
        if (hutch.isDirty()) {
            message = Component.translatable("block.reikosfarming.guinea_pig_hutch.dirty");
        } else if (hutch.bedding() <= 0) {
            message = Component.translatable("block.reikosfarming.guinea_pig_hutch.unbedded");
        } else if (hutch.residents() == 0) {
            message = Component.translatable("block.reikosfarming.guinea_pig_hutch.empty", hutch.bedding(),
                    GuineaPigHutchBlockEntity.BEDDING_CAPACITY, GuineaPigs.hutchRadius());
        } else {
            message = Component.translatable("block.reikosfarming.guinea_pig_hutch.status", hutch.bedding(),
                    GuineaPigHutchBlockEntity.BEDDING_CAPACITY, hutch.manure(), hutch.residents());
        }
        player.displayClientMessage(message, true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof GuineaPigHutchBlockEntity hutch && hutch.manure() > 0) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), hutch.muckOut());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much manure is in it

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof GuineaPigHutchBlockEntity hutch) || hutch.manure() <= 0) {
            return 0;
        }
        return Math.min(15, 1 + hutch.manure() * 14 / GuineaPigHutchBlockEntity.MANURE_CAPACITY);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.guinea_pig_hutch.hint").withStyle(ChatFormatting.GRAY));
    }
}
