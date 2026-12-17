package io.github.reiko45.reikosfarming.yak;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Tea Churn: a tall, narrow wooden tube bound with brass, and a long dasher standing up out of it, for churning Butter Tea.
 *
 * <ul>
 *   <li>Right-click with a cup of Tea to pour it in (it holds four), then with a Yak Butter and with salt.</li>
 *   <li>Right-click with an empty hand to plunge the dasher; after {@code teaChurnPlunges} plunges the tea is Butter Tea, a bowl
 *       for each cup. A redstone pulse plunges it too.</li>
 *   <li>Right-click with a bowl, or a Teacup, to pour a bowl (or a cup) of Butter Tea out.</li>
 * </ul>
 *
 * <p>The top of the churn shows what's in it: tea, or pale Butter Tea. Comparators read how many bowls are waiting.
 */
public class TeaChurnBlock extends BaseEntityBlock {
    public static final MapCodec<TeaChurnBlock> CODEC = simpleCodec(TeaChurnBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the dasher is pushed down. Flips on every plunge, so it bobs up and down. */
    public static final BooleanProperty PLUNGED = BooleanProperty.create("plunged");
    /** Whether a redstone signal reaches it, so only a new signal plunges. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** What shows at the top of the churn. */
    public static final EnumProperty<Liquid> LIQUID = EnumProperty.create("liquid", Liquid.class);

    /** The banded tube, and the dasher's rod standing up out of it. */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(4.75, 0.0, 4.75, 11.25, 16.0, 11.25),
            Block.box(7.0, 16.0, 7.0, 9.0, 22.0, 9.0));

    /** What's in the churn, as it shows at the top. */
    public enum Liquid implements StringRepresentable {
        NONE("none"),
        TEA("tea"),
        BUTTER_TEA("butter_tea");

        private final String name;

        Liquid(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    public TeaChurnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PLUNGED, false).setValue(POWERED, false)
                .setValue(LIQUID, Liquid.NONE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLUNGED, POWERED, LIQUID);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TeaChurnBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof TeaChurnBlockEntity churn)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (TeaChurnBlockEntity.isContainer(stack)) {
            if (!level.isClientSide()) {
                ItemStack poured = churn.pourOut(stack);
                if (poured.isEmpty()) {
                    player.displayClientMessage(status(churn), true);
                } else {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, poured));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 0.9F);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.tea_churn.poured", churn.butterTea()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean tea = stack.is(Yaks.CHURN_TEAS);
        boolean butter = stack.is(Yaks.CHURN_BUTTERS);
        boolean salt = stack.is(Yaks.CHURN_SALTS);
        if (!tea && !butter && !salt) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            boolean added = tea ? churn.pourTea() : butter ? churn.addButter() : churn.addSalt();
            if (added) {
                ItemStack left = stack.getCraftingRemainingItem();
                if (left.isEmpty()) {
                    stack.consume(1, player);
                } else {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, left));
                }
                level.playSound(null, pos, tea ? SoundEvents.BOTTLE_EMPTY : SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.8F, 1.0F);
                level.gameEvent(player, tea ? GameEvent.FLUID_PLACE : GameEvent.BLOCK_CHANGE, pos);
                player.displayClientMessage(status(churn), true);
            } else if (churn.butterTea() > 0) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.tea_churn.pour_first", churn.butterTea()), true);
            } else {
                player.displayClientMessage(Component.translatable(tea ? "block.reikosfarming.tea_churn.full"
                        : butter ? "block.reikosfarming.tea_churn.has_butter" : "block.reikosfarming.tea_churn.has_salt",
                        TeaChurnBlockEntity.CAPACITY), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TeaChurnBlockEntity churn)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            TeaChurnBlockEntity.Result result = churn.plunge();
            if (result == TeaChurnBlockEntity.Result.CHURNING || result == TeaChurnBlockEntity.Result.CHURNED) {
                plungeSound(level, pos);
            }
            player.displayClientMessage(result == TeaChurnBlockEntity.Result.CHURNED
                    ? Component.translatable("block.reikosfarming.tea_churn.churned", churn.butterTea())
                    : status(churn), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void plungeSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOAT_PADDLE_WATER, SoundSource.BLOCKS, 0.6F, 1.0F + level.getRandom().nextFloat() * 0.3F);
    }

    /** What the churn is doing, shown above the hotbar. */
    static Component status(TeaChurnBlockEntity churn) {
        if (churn.butterTea() > 0) {
            return Component.translatable("block.reikosfarming.tea_churn.ready", churn.butterTea());
        }
        if (churn.tea() == 0) {
            return Component.translatable("block.reikosfarming.tea_churn.empty", TeaChurnBlockEntity.CAPACITY);
        }
        if (!churn.hasButter() || !churn.hasSalt()) {
            String needs = !churn.hasButter() && !churn.hasSalt() ? "both" : !churn.hasButter() ? "butter" : "salt";
            return Component.translatable("block.reikosfarming.tea_churn.needs_" + needs, churn.tea());
        }
        return Component.translatable("block.reikosfarming.tea_churn.churning", churn.plunges(), churn.plungesNeeded(), churn.tea());
    }

    // --- Redstone: each new signal plunges the dasher once

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level.getBlockEntity(pos) instanceof TeaChurnBlockEntity churn) {
            TeaChurnBlockEntity.Result result = churn.plunge();
            if (result == TeaChurnBlockEntity.Result.CHURNING || result == TeaChurnBlockEntity.Result.CHURNED) {
                plungeSound(level, pos);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof TeaChurnBlockEntity churn) {
            for (ItemStack left : churn.leftovers()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), left);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how many bowls are waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TeaChurnBlockEntity churn ? churn.butterTea() * 3 : 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.tea_churn.hint").withStyle(ChatFormatting.GRAY));
    }
}
