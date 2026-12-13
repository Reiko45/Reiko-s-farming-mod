package io.github.reiko45.reikosfarming.cane;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Cane Press: two upright wooden rollers in a frame, which squeeze sugar cane into Sugar and Molasses for baking.
 *
 * <ul>
 *   <li>Right-click with sugar cane to feed it in; hoppers fill it too.</li>
 *   <li>A Windmill on top, or on a column of Mill Shafts on top, turns the rollers by itself, and so does a Water Wheel
 *       beside it, or at the end of Mill Shafts laid from its axle. Without one, right-click with an empty hand to turn the crank: {@code canePressHandTurns} turns press a batch.</li>
 *   <li>Right-click with an empty hand to take the sugar, then the molasses, or let a hopper underneath take them. Sneak
 *       to take everything out.</li>
 * </ul>
 */
public class CanePressBlock extends BaseEntityBlock {
    public static final MapCodec<CanePressBlock> CODEC = simpleCodec(CanePressBlock::new);
    /** Which way the molasses spout faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether the wind is turning the rollers, for the drips and the sound. */
    public static final BooleanProperty PRESSING = BooleanProperty.create("pressing");
    /** Whether there's cane between the rollers, to show it. */
    public static final BooleanProperty CANE = BooleanProperty.create("cane");
    private static final VoxelShape SHAPE = Shapes.or(box(0, 0, 0, 16, 3, 16), box(1, 3, 3, 15, 14, 13), box(7, 14, 7, 9, 16, 9));

    public CanePressBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PRESSING, false).setValue(CANE, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PRESSING, CANE);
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
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CanePressBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, CanePressing.CANE_PRESS_BLOCK_ENTITY.get(), CanePressBlockEntity::serverTick);
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof CanePressBlockEntity press)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (press.canPress(stack)) {
            if (!level.isClientSide()) {
                int taken = press.addCane(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.BAMBOO_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.cane_press.full_of_cane"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With sugar or molasses waiting, any click takes it. Otherwise the item does what it normally does.
        return press.getSugar().isEmpty() && press.getMolasses().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof CanePressBlockEntity press)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = press.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 0.8F, 0.8F);
            }
            return InteractionResult.CONSUME;
        }
        if (!press.getSugar().isEmpty() || !press.getMolasses().isEmpty()) {
            player.getInventory().placeItemBackInInventory(press.takeOutput());
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
            return InteractionResult.CONSUME;
        }
        if (press.getPower() > 0.0F && !press.getCane().isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.cane_press." + press.getDrive().messageKey(),
                    Math.round(press.getPower() * 100.0F)), true);
            return InteractionResult.CONSUME;
        }
        CanePressBlockEntity.Press result = press.turnByHand();
        Component message = switch (result) {
            case EMPTY -> Component.translatable("block.reikosfarming.cane_press.empty");
            case NOT_ENOUGH -> Component.translatable("block.reikosfarming.cane_press.not_enough",
                    press.recipeFor(press.getCane()).map(recipe -> recipe.value().count()).orElse(1));
            case FULL -> Component.translatable("block.reikosfarming.cane_press.output_full");
            case TURNED -> Component.translatable("block.reikosfarming.cane_press.turned", press.handTurnsDone(),
                    Math.max(1, Config.CANE_PRESS_HAND_TURNS.get()));
            case PRESSED -> null;
        };
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** Molasses drips from the spout while the wind turns the rollers, with a creak now and then. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(PRESSING)) {
            return;
        }
        Direction facing = state.getValue(FACING);
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.DRIPPING_HONEY, pos.getX() + 0.5 + facing.getStepX() * 0.45, pos.getY() + 0.15,
                    pos.getZ() + 0.5 + facing.getStepZ() * 0.45, 0.0, 0.0, 0.0);
        }
        if (random.nextInt(40) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS,
                    0.25F, 0.6F + random.nextFloat() * 0.1F, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CanePressBlockEntity press) {
            for (ItemStack stack : press.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much sugar is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CanePressBlockEntity press) || press.getSugar().isEmpty()) {
            return 0;
        }
        ItemStack sugar = press.getSugar();
        return 1 + sugar.getCount() * 14 / sugar.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.cane_press.hint").withStyle(ChatFormatting.GRAY));
    }
}
