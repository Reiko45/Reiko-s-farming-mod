package io.github.reiko45.reikosfarming.deepsea;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Moray Den: a heap of reef rock with a hole in it just the size a moray likes. Under water in the sea, one moves in by and by (see
 * {@link DeepSea}), and Lobster Pots close by fill sooner for it.
 *
 * <p>Right-click it to see who's in. Whoever's in may not care for that.
 */
public class MorayDenBlock extends HorizontalDirectionalBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<MorayDenBlock> CODEC = simpleCodec(MorayDenBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    public MorayDenBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    // --- Who lives there

    /** Which way the hole faces, or north for anything else than a den. */
    public static Direction facing(BlockState state) {
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
    }

    /** Where a moray sits in the den at {@code pos}: well back, with its head and neck out of the door. */
    public static Vec3 inside(BlockGetter level, BlockPos pos) {
        Direction out = facing(level.getBlockState(pos));
        return Vec3.atBottomCenterOf(pos).add(out.getStepX() * 0.4, 0.25, out.getStepZ() * 0.4);
    }

    /** The morays that live in the den at {@code pos}: one, at most. */
    public static List<MorayEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(MorayEntity.class, new AABB(pos).inflate(MorayEntity.RANGE + 16.0), moray -> moray.isAlive() && pos.equals(moray.getHome()));
    }

    /** {@code moray} moves into the den at {@code pos}, if it's empty and under water. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, MorayEntity moray) {
        if (!isOpen(level, pos) || !residents(level, pos).isEmpty()) {
            return false;
        }
        moray.setHome(pos);
        return true;
    }

    /** Whether it's under water, with water before its door too. */
    private static boolean isOpen(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(DeepSea.MORAY_DEN.get()) && state.getValue(WATERLOGGED) && Shores.isWater(level, pos.relative(state.getValue(FACING)));
    }

    /** Whether a wild moray might come to it: it's under water, in the sea. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return isOpen(level, pos) && level.getBiome(pos).is(SeaLife.HOTEL_WATERS);
    }

    /** A fish held out to the den goes to whoever's in. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(Shores.FISH)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel server) {
            for (MorayEntity moray : residents(server, pos)) {
                if (moray.isDenned() && moray.interact(player, hand).consumesAction()) {
                    return ItemInteractionResult.CONSUME;
                }
            }
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            for (MorayEntity moray : residents(server, pos)) {
                if (moray.isDenned() && !moray.isTrusting()) {
                    moray.bite(player);
                    player.displayClientMessage(Component.translatable("block.reikosfarming.moray_den.bitten"), true);
                    return InteractionResult.CONSUME;
                }
            }
            player.displayClientMessage(look(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked into. */
    public static Component look(ServerLevel level, BlockPos pos) {
        List<MorayEntity> there = residents(level, pos);
        String how = !there.isEmpty() ? there.getFirst().isDenned() ? "in" : "out"
                : !isOpen(level, pos) ? "shut" : level.getBiome(pos).is(SeaLife.HOTEL_WATERS) ? "empty" : "inland";
        return Component.translatable("block.reikosfarming.moray_den." + how);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.moray_den.hint").withStyle(ChatFormatting.GRAY));
    }
}
