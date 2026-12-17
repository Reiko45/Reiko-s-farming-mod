package io.github.reiko45.reikosfarming.conveying;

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
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Conveyor Belt: a leather belt running over rollers in a low iron frame. It carries what's on it the way it faces, at
 * {@link ConveyorBeltBlockEntity#SPEED}: onto the next belt (round a corner too), into whatever is at its end (a silo, mill, trough,
 * crate, chest or auger), or off the end onto the ground.
 *
 * <ul>
 *   <li>Placed, it runs away from you.</li>
 *   <li>Items dropped or thrown onto it are picked up and carried; hoppers and augers put items onto it, and a hopper under its end
 *       takes them off.</li>
 *   <li>Right-click with items to put them on the belt; right-click with an empty hand to take what's on it.</li>
 *   <li>Sneak and right-click with an empty hand to turn it a quarter round.</li>
 *   <li>Animals and players standing on it are carried along too ({@code conveyorsCarryMobs}), unless they're sneaking.</li>
 * </ul>
 */
public class ConveyorBeltBlock extends BaseEntityBlock {
    public static final MapCodec<ConveyorBeltBlock> CODEC = simpleCodec(ConveyorBeltBlock::new);
    /** Which way the belt carries things. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How high the belt's surface is, in sixteenths: what's on it lies at this height. */
    public static final int HEIGHT = 4;
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, HEIGHT, 16);
    /** How hard the belt pulls something standing on it along, each tick. */
    private static final double PULL = 0.2;

    public ConveyorBeltBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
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
        return new ConveyorBeltBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, Conveying.CONVEYOR_BELT_BLOCK_ENTITY.get(),
                level.isClientSide() ? ConveyorBeltBlockEntity::clientTick : ConveyorBeltBlockEntity::serverTick);
    }

    // --- Things standing on the belt

    /** Carries an animal or player standing on the belt along with it, unless they're sneaking. */
    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (entity instanceof LivingEntity && !entity.isSteppingCarefully() && Config.CONVEYORS_CARRY_MOBS.get()) {
            Vec3 along = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
            Vec3 motion = entity.getDeltaMovement();
            double speed = motion.dot(along);
            if (speed < PULL) {
                entity.setDeltaMovement(motion.add(along.scale(PULL - speed)));
            }
        }
        super.stepOn(level, pos, state, entity);
    }

    // --- Right-clicking

    /** With items: puts them on the belt where it starts. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || stack.is(Conveying.CONVEYOR_BELT_ITEM.get()) || stack.is(Conveying.GRAIN_AUGER_ITEM.get())
                || !(level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide()) {
            ItemStack left = belt.accept(stack.copy(), null, false);
            int put = stack.getCount() - left.getCount();
            if (put > 0) {
                stack.consume(put, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.0F);
            } else {
                player.displayClientMessage(Component.translatable("block.reikosfarming.conveyor_belt.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** With an empty hand: takes everything off the belt. Sneaking, turns the belt a quarter round. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            level.setBlock(pos, state.setValue(FACING, state.getValue(FACING).getClockWise()), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 1.0F);
            return InteractionResult.CONSUME;
        }
        List<ItemStack> taken = belt.takeEverything();
        if (taken.isEmpty()) {
            player.displayClientMessage(Component.translatable("block.reikosfarming.conveyor_belt.empty"), true);
        } else {
            for (ItemStack stack : taken) {
                player.getInventory().placeItemBackInInventory(stack);
            }
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
        return InteractionResult.CONSUME;
    }

    /** What was on the belt falls off when it's broken. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ConveyorBeltBlockEntity belt) {
            for (ItemStack stack : belt.takeEverything()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.conveyor_belt.hint").withStyle(ChatFormatting.GRAY));
    }
}
