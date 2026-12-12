package io.github.reiko45.reikosfarming.vineyard;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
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
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden tub under a screw press that squeezes fruit into juice.
 *
 * <ul>
 *   <li>Right-click with grapes (or other fruit that presses) to fill the tub; hoppers fill it too.</li>
 *   <li>Turn the screw: right-click with an empty hand, give it a redstone pulse, or jump on it to
 *       tread the grapes. After {@code winePressTurns} turns, three fruit become two juices.</li>
 *   <li>Right-click with an empty hand to take the juice, or let a hopper underneath take it. Sneak
 *       to take everything out.</li>
 *   <li>Grapes make Grape Juice and Green Grape Juice. With HarvestCraft 2 it makes HarvestCraft's own
 *       juices, from its grapes and every other fruit its juicer takes.</li>
 * </ul>
 */
public class WinePressBlock extends BaseEntityBlock {
    public static final MapCodec<WinePressBlock> CODEC = simpleCodec(WinePressBlock::new);
    /** Which way the spout faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final int MAX_PRESS = 3;
    /** How far down the plate is, from 0 (up) to {@value #MAX_PRESS}. */
    public static final IntegerProperty PRESS = IntegerProperty.create("press", 0, MAX_PRESS);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Least fall onto the press, in blocks, that treads the fruit: a jump is about 1.25. */
    public static final float STOMP_FALL = 0.5F;

    /** The tub's rim, which you can stand on to tread the grapes. */
    private static final VoxelShape TUB = box(1, 0, 1, 15, 10, 15);
    private static final VoxelShape OUTLINE = Shapes.or(TUB, box(0, 0, 6, 2, 16, 10), box(14, 0, 6, 16, 16, 10), box(0, 14, 6, 16, 16, 10));
    private static final VoxelShape OUTLINE_TURNED = Shapes.or(TUB, box(6, 0, 0, 10, 16, 2), box(6, 0, 14, 10, 16, 16), box(6, 14, 0, 10, 16, 16));

    public WinePressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PRESS, 0).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRESS, POWERED);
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

    /** The frame's posts stand either side of the spout. */
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? OUTLINE : OUTLINE_TURNED;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return TUB;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WinePressBlockEntity(pos, state);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof WinePressBlockEntity press)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (press.canPress(stack)) {
            if (!level.isClientSide()) {
                int taken = press.addFruit(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.8F, 0.9F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.wine_press.full_of_fruit"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With juice waiting, any click takes it. Otherwise the item does what it normally does.
        return press.getJuice().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof WinePressBlockEntity press)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = press.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 0.9F);
            }
            return InteractionResult.CONSUME;
        }
        if (!press.getJuice().isEmpty()) {
            player.getInventory().placeItemBackInInventory(press.takeJuice());
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        WinePressBlockEntity.Turn turn = press.turn();
        Component message = message(turn, press);
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the screw, or null to say nothing. */
    @Nullable
    private static Component message(WinePressBlockEntity.Turn turn, WinePressBlockEntity press) {
        return switch (turn) {
            case EMPTY -> Component.translatable("block.reikosfarming.wine_press.empty");
            case NOT_ENOUGH -> Component.translatable("block.reikosfarming.wine_press.not_enough",
                    press.recipeFor(press.getFruit()).map(recipe -> recipe.value().count()).orElse(1));
            case FULL -> Component.translatable("block.reikosfarming.wine_press.juice_full");
            case TURNED -> Component.translatable("block.reikosfarming.wine_press.turned", press.getTurns(),
                    Math.max(1, Config.WINE_PRESS_TURNS.get()));
            case PRESSED -> null;
        };
    }

    // --- Redstone and treading

    /** A redstone pulse turns the screw once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && !level.isClientSide() && level.getBlockEntity(pos) instanceof WinePressBlockEntity press) {
            press.turn();
        }
    }

    /** Jumping on the press treads the fruit, a turn of the screw a jump. */
    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        if (!level.isClientSide() && fallDistance >= STOMP_FALL && entity instanceof LivingEntity
                && level.getBlockEntity(pos) instanceof WinePressBlockEntity press) {
            press.turn();
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WinePressBlockEntity press) {
            for (ItemStack stack : press.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much juice is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof WinePressBlockEntity press) || press.getJuice().isEmpty()) {
            return 0;
        }
        ItemStack juice = press.getJuice();
        return 1 + juice.getCount() * 14 / juice.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.wine_press.hint", Math.max(1, Config.WINE_PRESS_TURNS.get()))
                .withStyle(ChatFormatting.GRAY));
    }
}
