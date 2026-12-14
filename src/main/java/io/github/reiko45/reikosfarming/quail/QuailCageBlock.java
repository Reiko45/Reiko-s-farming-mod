package io.github.reiko45.reikosfarming.quail;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Quail Cage: a little spruce hutch with wire sides, a straw floor, a seed feeder along its back and an egg tray across its
 * front. Cages stack. See {@link QuailCageBlockEntity}.
 *
 * <ul>
 *   <li>Use a Live Quail on it to put the quail in; up to {@code quailCageCapacity} fit.</li>
 *   <li>Use seeds on it to fill the feeder (64 seeds; a hopper above or beside fills it too).</li>
 *   <li>Right-click with an empty hand to take the eggs, or to see how the cage is doing when there are none. Sneak with an
 *       empty hand to take a quail back out.</li>
 *   <li>Hoppers below take the eggs; comparators read how full the tray is.</li>
 *   <li>Broken, it lets its quail out and drops its seeds and eggs.</li>
 * </ul>
 */
public class QuailCageBlock extends BaseEntityBlock {
    public static final MapCodec<QuailCageBlock> CODEC = simpleCodec(QuailCageBlock::new);
    /** Which way the egg tray faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE = Shapes.block();

    public QuailCageBlock(Properties properties) {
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
        return new QuailCageBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Quails.QUAIL_CAGE_BLOCK_ENTITY.get(), QuailCageBlockEntity::serverTick);
    }

    /** A Live Quail goes in; seeds go in the feeder. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QuailCageBlockEntity cage)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.is(Quails.LIVE_QUAIL.get())) {
            if (!level.isClientSide()) {
                if (cage.addQuail(LiveQuailItem.quailData(stack))) {
                    stack.consume(1, player);
                    level.playSound(null, pos, SoundEvents.CHICKEN_STEP, SoundSource.BLOCKS, 0.6F, 1.6F);
                    level.playSound(null, pos, Quails.QUAIL_AMBIENT.get(), SoundSource.NEUTRAL, 0.5F, 1.0F);
                } else {
                    player.displayClientMessage(Component.translatable("block.reikosfarming.quail_cage.full",
                            QuailCageBlockEntity.capacity()), true);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (stack.is(Quails.FOOD)) {
            if (cage.seedCount() >= QuailCageBlockEntity.FEEDER_SIZE) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                ItemStack left = cage.fillFeeder(player.getAbilities().instabuild ? stack.copy() : stack);
                if (!player.getAbilities().instabuild) {
                    player.setItemInHand(hand, left);
                }
                level.playSound(null, pos, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 0.8F, 1.2F);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** An empty hand takes the eggs (or says how the cage is doing); sneaking, it takes a quail out. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof QuailCageBlockEntity cage)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            if (player.isSecondaryUseActive()) {
                CompoundTag quail = cage.takeQuail();
                if (quail != null) {
                    player.getInventory().placeItemBackInInventory(LiveQuailItem.of(quail));
                    level.playSound(null, pos, SoundEvents.CHICKEN_HURT, SoundSource.NEUTRAL, 0.3F, 1.8F);
                    return InteractionResult.SUCCESS;
                }
            }
            List<ItemStack> eggs = cage.takeEggs();
            if (!eggs.isEmpty()) {
                int count = eggs.stream().mapToInt(ItemStack::getCount).sum();
                eggs.forEach(egg -> player.getInventory().placeItemBackInInventory(egg));
                player.displayClientMessage(Component.translatable("block.reikosfarming.quail_cage.collected", count), true);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.4F);
            } else {
                player.displayClientMessage(cage.quailCount() == 0
                        ? Component.translatable("block.reikosfarming.quail_cage.empty")
                        : Component.translatable("block.reikosfarming.quail_cage.status", cage.quailCount(),
                                QuailCageBlockEntity.capacity(), cage.seedCount()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof QuailCageBlockEntity cage) {
            cage.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy()));
            if (level instanceof ServerLevel serverLevel) {
                QuailCageBlockEntity.letOut(serverLevel, cage.takeAllQuail(), Vec3.atBottomCenterOf(pos));
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the egg tray is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof QuailCageBlockEntity cage)) {
            return 0;
        }
        int count = cage.eggCount();
        return count == 0 ? 0 : 1 + count * 14 / (QuailCageBlockEntity.EGG_SLOTS * 16);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.quail_cage.hint").withStyle(ChatFormatting.GRAY));
    }
}
