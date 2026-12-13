package io.github.reiko45.reikosfarming.hutch;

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
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.animal.Rabbit;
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
 * A Rabbit Hutch: a wooden hutch on legs, with a nesting box behind a door on one side and a wire-fronted run on the
 * other. Rabbits nearby live at it and leave their shed fur in it (see {@link RabbitHutches}).
 *
 * <ul>
 *   <li>Right-click with an empty hand to collect the fur, or to see who lives here when there's none.</li>
 *   <li>Hoppers and pipes can take the fur out.</li>
 *   <li>Comparators read how full it is.</li>
 * </ul>
 */
public class RabbitHutchBlock extends BaseEntityBlock {
    public static final MapCodec<RabbitHutchBlock> CODEC = simpleCodec(RabbitHutchBlock::new);
    /** Which way the door and the wire front face. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether there's fur in the straw. */
    public static final BooleanProperty FUR = BooleanProperty.create("fur");

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 13.0, 15.0),
            Block.box(0.0, 13.0, 0.0, 16.0, 15.0, 16.0));

    public RabbitHutchBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FUR, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FUR);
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
        return new RabbitHutchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, RabbitHutches.RABBIT_HUTCH_BLOCK_ENTITY.get(), RabbitHutchBlockEntity::serverTick);
    }

    /** An empty hand collects the fur, or says who lives here when there's none. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof RabbitHutchBlockEntity hutch)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            List<ItemStack> taken = hutch.takeAll();
            if (!taken.isEmpty()) {
                int count = taken.stream().mapToInt(ItemStack::getCount).sum();
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                player.displayClientMessage(Component.translatable("block.reikosfarming.rabbit_hutch.collected", count), true);
                level.playSound(null, pos, SoundEvents.WOOL_HIT, SoundSource.BLOCKS, 0.6F, 1.2F);
            } else {
                List<Rabbit> residents = hutch.residents(serverLevel);
                long grown = residents.stream().filter(rabbit -> !rabbit.isBaby()).count();
                player.displayClientMessage(residents.isEmpty()
                        ? Component.translatable("block.reikosfarming.rabbit_hutch.empty", RabbitHutches.radius())
                        : Component.translatable("block.reikosfarming.rabbit_hutch.status", residents.size(),
                                Math.min(grown, RabbitHutches.rabbitsPerHutch())), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RabbitHutchBlockEntity hutch) {
            hutch.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the hutch is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof RabbitHutchBlockEntity hutch)) {
            return 0;
        }
        int count = hutch.furCount();
        return count == 0 ? 0 : 1 + count * 14 / (RabbitHutchBlockEntity.SLOTS * 64);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.rabbit_hutch.hint").withStyle(ChatFormatting.GRAY));
    }
}
