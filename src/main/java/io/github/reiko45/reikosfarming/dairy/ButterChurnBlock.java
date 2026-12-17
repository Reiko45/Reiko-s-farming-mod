package io.github.reiko45.reikosfarming.dairy;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A tall wooden churn with a dasher sticking out of its lid.
 *
 * <ul>
 *   <li>Right-click with a bucket of milk to pour it in (it holds four) and get the bucket back.</li>
 *   <li>Right-click with an empty hand (or one holding butter) to plunge the dasher. After eight
 *       plunges a bucket of milk turns into two Butter, which go straight to whoever churned it.</li>
 *   <li>A redstone pulse plunges it too, so a clock can churn it. Butter churned that way waits
 *       inside; an empty hand or a hopper underneath takes it out.</li>
 *   <li>Hoppers can pour milk in; the empty buckets wait inside for a hopper to take them.</li>
 * </ul>
 *
 * With HarvestCraft 2 Food Core installed it churns HarvestCraft's own Butter (see {@link ChurningRecipe}).
 */
public class ButterChurnBlock extends BaseEntityBlock {
    public static final MapCodec<ButterChurnBlock> CODEC = simpleCodec(ButterChurnBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the dasher is pushed down. Flips on every plunge, so it bobs up and down. */
    public static final BooleanProperty PLUNGED = BooleanProperty.create("plunged");
    /** Whether a redstone signal reaches it, so only a new signal plunges. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final VoxelShape SHAPE = Block.box(3.5, 0.0, 3.5, 12.5, 15.0, 12.5);

    public ButterChurnBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PLUNGED, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLUNGED, POWERED);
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
        return new ButterChurnBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Holding butter counts as an empty hand: churned butter often lands in the hand that churned it.
        if (stack.isEmpty() || stack.is(ModTags.Items.BUTTER) || !(level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (stack.is(Items.GLASS_BOTTLE)) {
            // A glass bottle draws off the buttermilk churning leaves behind.
            if (!level.isClientSide()) {
                ItemStack buttermilk = churn.drawButtermilk();
                if (buttermilk.isEmpty()) {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.butter_churn.no_buttermilk"), true);
                } else {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, buttermilk));
                    level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.gameEvent(player, GameEvent.FLUID_PICKUP, pos);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.butter_churn.drew_buttermilk", churn.buttermilk()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!churn.accepts(stack) && stack.is(io.github.reiko45.reikosfarming.camel.Camels.CAMEL_MILK) && churn.output().isEmpty()) {
            // Camel milk is famously hard to churn: say so, rather than leave the player wondering.
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.butter_churn.camel_milk"), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!churn.accepts(stack)) {
            // Butter waiting comes out with any click; otherwise the item does what it normally does.
            return churn.output().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                    : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            Optional<ItemStack> left = churn.pour(stack);
            if (left.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.butter_churn.full", MilkMachineBlockEntity.CAPACITY), true);
            } else {
                giveBack(player, hand, stack, left.get());
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
                player.displayClientMessage(status(churn), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Uses up one of what the player poured and hands back what's left of it, like an empty bucket. */
    static void giveBack(Player player, InteractionHand hand, ItemStack poured, ItemStack left) {
        if (left.isEmpty()) {
            poured.consume(1, player);
        } else {
            player.setItemInHand(hand, ItemUtils.createFilledResult(poured, player, left));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (!churn.output().isEmpty()) {
                takeButter(level, pos, player, churn);
            } else {
                ButterChurnBlockEntity.Result result = churn.plunge();
                if (result == ButterChurnBlockEntity.Result.CHURNING || result == ButterChurnBlockEntity.Result.CHURNED) {
                    plungeSound(level, pos);
                }
                if (result == ButterChurnBlockEntity.Result.CHURNED) {
                    takeButter(level, pos, player, churn);
                } else {
                    player.displayClientMessage(status(churn), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void takeButter(Level level, BlockPos pos, Player player, ButterChurnBlockEntity churn) {
        ItemStack butter = churn.takeOutput();
        Component name = butter.getHoverName();
        int count = butter.getCount();
        player.getInventory().placeItemBackInInventory(butter);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.2F);
        player.displayClientMessage(Component.translatable("block.reikosfarming.butter_churn.took", count, name), true);
    }

    private static void plungeSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BOAT_PADDLE_WATER, SoundSource.BLOCKS, 0.6F, 0.8F + level.getRandom().nextFloat() * 0.4F);
    }

    /** What the churn is doing, shown above the hotbar. */
    static Component status(ButterChurnBlockEntity churn) {
        MutableComponent status;
        if (churn.milkCount() == 0) {
            status = Component.translatable("block.reikosfarming.butter_churn.empty");
        } else if (churn.isBlocked()) {
            status = Component.translatable("block.reikosfarming.butter_churn.blocked");
        } else {
            status = Component.translatable("block.reikosfarming.butter_churn.status", churn.plunges(), churn.plungesNeeded(), churn.milkCount());
        }
        if (churn.buttermilk() > 0) {
            status.append(Component.translatable("block.reikosfarming.butter_churn.buttermilk", churn.buttermilk()));
        }
        return status;
    }

    // --- Redstone: each new signal plunges the dasher once

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn) {
            ButterChurnBlockEntity.Result result = churn.plunge();
            if (result == ButterChurnBlockEntity.Result.CHURNING || result == ButterChurnBlockEntity.Result.CHURNED) {
                plungeSound(level, pos);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn) {
            Containers.dropContents(level, pos, churn.contents());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much butter is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof ButterChurnBlockEntity churn) || churn.output().isEmpty()) {
            return 0;
        }
        ItemStack butter = churn.output();
        return 1 + butter.getCount() * 14 / butter.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.butter_churn.hint").withStyle(ChatFormatting.GRAY));
    }
}
