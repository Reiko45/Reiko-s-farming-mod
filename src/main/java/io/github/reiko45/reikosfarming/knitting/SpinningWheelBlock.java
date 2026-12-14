package io.github.reiko45.reikosfarming.knitting;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
 * A wooden spinning wheel on a three-legged bench, with a treadle underneath, a flyer and bobbin that wind the yarn, and a
 * distaff holding the fiber.
 *
 * <ul>
 *   <li>Right-click with wool, Llama Fiber, Silk Cocoons or Silk Thread (or anything with a {@link SpinningRecipe}) to put it
 *       on the distaff; hoppers load it too.</li>
 *   <li>Turn the wheel: right-click with an empty hand, or give it a redstone pulse. After four turns a batch is spun: one
 *       wool into four Wool Yarn, two Llama Fiber into two Llama Yarn, a cocoon into two Silk Yarn.</li>
 *   <li>Right-click with an empty hand to take the yarn, or let a hopper underneath take it. Sneak to take everything off.</li>
 * </ul>
 */
public class SpinningWheelBlock extends BaseEntityBlock {
    public static final MapCodec<SpinningWheelBlock> CODEC = simpleCodec(SpinningWheelBlock::new);
    /** Which way the spinner's side faces: the wheel's face, with the bobbin to its left. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    /** The bench, legs and treadle; the wheel on its posts; and the flyer and the distaff with its fiber, drawn facing north. */
    private static final VoxelShape SHAPE_NORTH = Shapes.or(box(1, 0, 2, 15, 5, 12), box(1, 5, 6, 11, 16, 11), box(11, 5, 7, 16, 16, 13));
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        VoxelShape shape = SHAPE_NORTH;
        for (Direction facing : List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST)) {
            SHAPES.put(facing, shape);
            shape = turnedClockwise(shape);
        }
    }

    public SpinningWheelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, POWERED);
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
        return SHAPES.get(state.getValue(FACING));
    }

    /** {@code shape} turned a quarter clockwise seen from above, as the block model turns: what faced north faces east. */
    private static VoxelShape turnedClockwise(VoxelShape shape) {
        VoxelShape[] turned = {Shapes.empty()};
        shape.forAllBoxes((x1, y1, z1, x2, y2, z2) -> turned[0] = Shapes.or(turned[0], Shapes.box(1 - z2, y1, x1, 1 - z1, y2, x2)));
        return turned[0].optimize();
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SpinningWheelBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, Knitting.SPINNING_WHEEL_BLOCK_ENTITY.get(), SpinningWheelBlockEntity::clientTick) : null;
    }

    // --- Right-clicking

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof SpinningWheelBlockEntity wheel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (wheel.canSpin(stack)) {
            if (!level.isClientSide()) {
                int taken = wheel.addFiber(stack);
                if (taken > 0) {
                    stack.consume(taken, player);
                    level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.spinning_wheel.full_of_fiber"), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        // With yarn waiting, any click takes it. Otherwise the item does what it normally does.
        return wheel.getYarn().isEmpty()
                ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SpinningWheelBlockEntity wheel)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            List<ItemStack> taken = wheel.takeAll();
            taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
            if (!taken.isEmpty()) {
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 0.8F, 1.0F);
            }
            return InteractionResult.CONSUME;
        }
        if (!wheel.getYarn().isEmpty()) {
            player.getInventory().placeItemBackInInventory(wheel.takeYarn());
            level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
            return InteractionResult.CONSUME;
        }
        SpinningWheelBlockEntity.Spin spin = wheel.spin();
        Component message = message(spin, wheel);
        if (message != null) {
            player.displayClientMessage(message, true);
        }
        return InteractionResult.CONSUME;
    }

    /** What to tell a player who turned the wheel, or null to say nothing. */
    @Nullable
    private static Component message(SpinningWheelBlockEntity.Spin spin, SpinningWheelBlockEntity wheel) {
        return switch (spin) {
            case EMPTY -> Component.translatable("block.reikosfarming.spinning_wheel.empty");
            case NOT_ENOUGH -> Component.translatable("block.reikosfarming.spinning_wheel.not_enough",
                    wheel.recipeFor(wheel.getFiber()).map(recipe -> recipe.value().count()).orElse(1));
            case FULL -> Component.translatable("block.reikosfarming.spinning_wheel.yarn_full");
            case SPUN -> Component.translatable("block.reikosfarming.spinning_wheel.spun", wheel.getSpins(), wheel.spinsNeeded());
            case FINISHED -> null;
        };
    }

    // --- Redstone

    /** A redstone pulse turns the wheel once. */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean movedByPiston) {
        boolean powered = level.hasNeighborSignal(pos);
        if (powered == state.getValue(POWERED)) {
            return;
        }
        level.setBlock(pos, state.setValue(POWERED, powered), Block.UPDATE_CLIENTS);
        if (powered && !level.isClientSide() && level.getBlockEntity(pos) instanceof SpinningWheelBlockEntity wheel) {
            wheel.spin();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SpinningWheelBlockEntity wheel) {
            for (ItemStack stack : wheel.contents()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy());
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how much yarn is waiting

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof SpinningWheelBlockEntity wheel) || wheel.getYarn().isEmpty()) {
            return 0;
        }
        ItemStack yarn = wheel.getYarn();
        return 1 + yarn.getCount() * 14 / yarn.getMaxStackSize();
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.spinning_wheel.hint").withStyle(ChatFormatting.GRAY));
    }
}
