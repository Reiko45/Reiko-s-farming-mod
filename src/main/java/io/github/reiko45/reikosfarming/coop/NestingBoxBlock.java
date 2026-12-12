package io.github.reiko45.reikosfarming.coop;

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
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A roofed wooden box lined with straw. Hens nearby lay their eggs in it instead of on the ground.
 *
 * <ul>
 *   <li>Right-click with an empty hand to collect the eggs, or to see how many it holds.</li>
 *   <li>Hoppers and pipes can take the eggs out (into an Incubator, say).</li>
 *   <li>Comparators read how full it is.</li>
 * </ul>
 */
public class NestingBoxBlock extends BaseEntityBlock {
    public static final MapCodec<NestingBoxBlock> CODEC = simpleCodec(NestingBoxBlock::new);
    /** Which way the open front faces. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** How many eggs show in the straw: none, one, two, or three for three or more. */
    public static final IntegerProperty EGGS = IntegerProperty.create("eggs", 0, 3);

    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 12.0, 15.0),
            Block.box(0.0, 12.0, 0.0, 16.0, 14.0, 16.0));

    public NestingBoxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EGGS, 0));
    }

    /** How many eggs to show for {@code count} eggs in the box. */
    public static int shownEggs(int count) {
        return Math.min(3, count);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EGGS);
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
        return new NestingBoxBlockEntity(pos, state);
    }

    /** An empty hand collects the eggs, or says how many there are when there are none. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            List<ItemStack> taken = box.takeAll();
            if (taken.isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.nesting_box.empty", Config.NESTING_BOX_RADIUS.get()), true);
            } else {
                int count = taken.stream().mapToInt(ItemStack::getCount).sum();
                taken.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
                player.displayClientMessage(Component.translatable("block.reikosfarming.nesting_box.collected", count), true);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.4F);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box) {
            box.contents().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack.copy()));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    // --- Comparators read how full the box is

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof NestingBoxBlockEntity box)) {
            return 0;
        }
        int count = box.eggCount();
        return count == 0 ? 0 : 1 + count * 14 / (NestingBoxBlockEntity.SLOTS * 16);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.nesting_box.hint").withStyle(ChatFormatting.GRAY));
    }
}
