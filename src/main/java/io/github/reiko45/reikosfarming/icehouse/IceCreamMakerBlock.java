package io.github.reiko45.reikosfarming.icehouse;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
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
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A hand-cranked ice cream freezer: a wooden tub of ice around a metal can, with a crank on top.
 *
 * <ul>
 *   <li>Right-click with a bucket of milk to pour it in (it holds four), with sugar to sweeten it, and with ice (or stand it
 *       right beside an Ice Box, and it takes a block of ice from there for each batch).</li>
 *   <li>Right-click with an empty hand (or one holding ice cream) to turn the crank. After eight turns a bucket of milk, a
 *       sugar and a block of ice freeze into three Ice Cream, which go straight to whoever turned it.</li>
 *   <li>A redstone pulse turns it too; ice cream made that way waits inside for an empty hand or a hopper underneath.</li>
 * </ul>
 *
 * With HarvestCraft 2 Food Core installed it makes HarvestCraft's own Ice Cream (see {@link IceCreamRecipe}).
 */
public class IceCreamMakerBlock extends BaseEntityBlock {
    public static final MapCodec<IceCreamMakerBlock> CODEC = simpleCodec(IceCreamMakerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the crank is turned a quarter round. Flips on every turn, so it goes round. */
    public static final BooleanProperty CRANKED = BooleanProperty.create("cranked");
    /** Whether a redstone signal reaches it, so only a new signal turns it. */
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final String KEY = "block.reikosfarming.ice_cream_maker.";
    private static final VoxelShape SHAPE = Block.box(3.0, 0.0, 3.0, 13.0, 14.0, 13.0);

    public IceCreamMakerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CRANKED, false).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CRANKED, POWERED);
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
        return new IceCreamMakerBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        // Holding ice cream counts as an empty hand: ice cream made lands in the hand that turned the crank.
        if (stack.isEmpty() || stack.is(IceHouse.ICE_CREAMS) || !(level.getBlockEntity(pos) instanceof IceCreamMakerBlockEntity maker)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (maker.accepts(stack)) {
            if (!level.isClientSide()) {
                Optional<ItemStack> left = maker.pour(stack);
                if (left.isEmpty()) {
                    player.displayClientMessage(Component.translatable(KEY + "full_of_milk", IceCreamMakerBlockEntity.CAPACITY), true);
                } else {
                    if (left.get().isEmpty()) {
                        stack.consume(1, player);
                    } else {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, left.get()));
                    }
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
                    level.gameEvent(player, GameEvent.FLUID_PLACE, pos);
                    player.displayClientMessage(status(maker), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        boolean sweetener = IceHouse.iceValue(stack) <= 0 && (stack.is(IceHouse.ICE_CREAM_SWEETENERS) || maker.acceptsSweetener(stack));
        if (sweetener || IceHouse.iceValue(stack) > 0) {
            if (!level.isClientSide()) {
                int added = sweetener ? maker.addSweetener(stack, false) : maker.addIce(stack, false);
                if (added == 0) {
                    String why = !sweetener ? "full_of_ice"
                            : !maker.sweetener().isEmpty() && !ItemStack.isSameItemSameComponents(maker.sweetener(), stack) ? "other_sugar"
                            : "full_of_sugar";
                    player.displayClientMessage(Component.translatable(KEY + why, maker.sweetener().getHoverName()), true);
                } else {
                    stack.consume(added, player);
                    level.playSound(null, pos, sweetener ? SoundEvents.SAND_PLACE : SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.7F, 1.2F);
                    player.displayClientMessage(status(maker), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // Ice cream waiting comes out with any click; otherwise the item does what it normally does.
        return maker.output().isEmpty() ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof IceCreamMakerBlockEntity maker)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (!maker.output().isEmpty()) {
                takeIceCream(level, pos, player, maker);
            } else {
                IceCreamMakerBlockEntity.Result result = maker.crank();
                if (result == IceCreamMakerBlockEntity.Result.TURNING || result == IceCreamMakerBlockEntity.Result.MADE) {
                    crankSound(level, pos);
                }
                if (result == IceCreamMakerBlockEntity.Result.MADE) {
                    takeIceCream(level, pos, player, maker);
                } else {
                    player.displayClientMessage(result == IceCreamMakerBlockEntity.Result.TURNING ? status(maker) : problem(result), true);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void takeIceCream(Level level, BlockPos pos, Player player, IceCreamMakerBlockEntity maker) {
        ItemStack made = maker.takeOutput();
        Component name = made.getHoverName();
        int count = made.getCount();
        player.getInventory().placeItemBackInInventory(made);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3F, 1.2F);
        player.displayClientMessage(Component.translatable(KEY + "took", count, name), true);
    }

    private static void crankSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.4F, 1.4F + level.getRandom().nextFloat() * 0.3F);
    }

    /** Why a turn of the crank did nothing. */
    static Component problem(IceCreamMakerBlockEntity.Result result) {
        return Component.translatable(KEY + switch (result) {
            case NO_MILK -> "no_milk";
            case NO_SWEETENER -> "no_sugar";
            case NO_RECIPE -> "no_recipe";
            case NO_ICE -> "no_ice";
            default -> "blocked";
        });
    }

    /** What's in the maker and how far it's turned, shown above the hotbar. */
    static Component status(IceCreamMakerBlockEntity maker) {
        int iceBeside = maker.iceBoxBeside() != null ? 1 : 0;
        return Component.translatable(KEY + "status", maker.milkCount(), maker.sweetener().getCount(),
                Component.translatable(KEY + (iceBeside > 0 && maker.ice() == 0 ? "ice_box" : "ice"), maker.ice()),
                maker.turns(), Math.max(maker.turnsNeeded(), IceCreamRecipe.DEFAULT_TURNS));
    }

    // --- Redstone: each new signal turns the crank once

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && level.getBlockEntity(pos) instanceof IceCreamMakerBlockEntity maker) {
            IceCreamMakerBlockEntity.Result result = maker.crank();
            if (result == IceCreamMakerBlockEntity.Result.TURNING || result == IceCreamMakerBlockEntity.Result.MADE) {
                crankSound(level, pos);
            }
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof IceCreamMakerBlockEntity maker) {
            for (ItemStack stack : maker.allContents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much ice cream is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof IceCreamMakerBlockEntity maker) || maker.output().isEmpty()) {
            return 0;
        }
        ItemStack made = maker.output();
        return 1 + made.getCount() * 14 / made.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint").withStyle(ChatFormatting.GRAY));
    }
}
