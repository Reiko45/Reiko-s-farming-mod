package io.github.reiko45.reikosfarming.basketry;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A Wicker Chair, woven from willow: right-click it to sit down, sneak to get up. */
public class WickerChairBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<WickerChairBlock> CODEC = simpleCodec(WickerChairBlock::new);
    /** The height of the seat, in blocks: where a seated player's hips are. */
    public static final double SEAT_HEIGHT = 7.0 / 16.0;
    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
            Direction.NORTH, Shapes.or(box(2, 0, 2, 14, 7, 14), box(2, 7, 12, 14, 16, 14)),
            Direction.SOUTH, Shapes.or(box(2, 0, 2, 14, 7, 14), box(2, 7, 2, 14, 16, 4)),
            Direction.WEST, Shapes.or(box(2, 0, 2, 14, 7, 14), box(12, 7, 2, 14, 16, 14)),
            Direction.EAST, Shapes.or(box(2, 0, 2, 14, 7, 14), box(2, 7, 2, 4, 16, 14)));

    public WickerChairBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** It faces you, so you can sit straight down in it. */
    @Nullable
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
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isPassenger() || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            if (!level.getEntitiesOfClass(SeatEntity.class, new AABB(pos)).isEmpty()) {
                player.displayClientMessage(Component.translatable("block.reikosfarming.wicker_chair.taken"), true);
                return InteractionResult.SUCCESS;
            }
            sit(level, pos, state, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Seats {@code player} in the chair at {@code pos}, facing out of it. Returns the seat. */
    public static SeatEntity sit(Level level, BlockPos pos, BlockState state, Player player) {
        SeatEntity seat = new SeatEntity(Basketry.SEAT.get(), level);
        float facing = state.getValue(FACING).toYRot();
        seat.moveTo(pos.getX() + 0.5, pos.getY() + SEAT_HEIGHT, pos.getZ() + 0.5, facing, 0.0F);
        level.addFreshEntity(seat);
        player.startRiding(seat);
        player.setYRot(facing);
        player.setYHeadRot(facing);
        return seat;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.wicker_chair.hint").withStyle(ChatFormatting.GRAY));
    }
}
