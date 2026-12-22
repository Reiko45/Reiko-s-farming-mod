package io.github.reiko45.reikosfarming.sealife;

import com.mojang.serialization.MapCodec;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Seahorse Hotel: a cage of sticks and old net sunk in the sea, for weed to grow over and seahorses to hold on to. A pair comes to
 * live there by and by, up to {@value #ROOM} find room, and with any at home Fish Traps close by fill sooner (see {@link SeaLife}).
 *
 * <p>Right-click it to see who's staying.
 */
public class SeahorseHotelBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<SeahorseHotelBlock> CODEC = simpleCodec(SeahorseHotelBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** How many seahorses it has room for, little ones too. */
    public static final int ROOM = 6;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);

    public SeahorseHotelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    // --- Who's staying

    /** The seahorses that live at the hotel at {@code pos}. */
    public static List<SeahorseEntity> residents(ServerLevel level, BlockPos pos) {
        return level.getEntitiesOfClass(SeahorseEntity.class, new AABB(pos).inflate(SeahorseEntity.RANGE + 12.0),
                seahorse -> seahorse.isAlive() && pos.equals(seahorse.getHome()));
    }

    /** {@code seahorse} moves in at {@code pos}, if there's room. Returns whether it did. */
    public static boolean takeIn(ServerLevel level, BlockPos pos, SeahorseEntity seahorse) {
        if (residents(level, pos).size() >= ROOM || !isUnderWater(level, pos)) {
            return false;
        }
        seahorse.setHome(pos.immutable());
        return true;
    }

    /** Whether wild seahorses might come to it: it's under water, in the sea. */
    public static boolean isGoodSpot(ServerLevel level, BlockPos pos) {
        return isUnderWater(level, pos) && level.getBiome(pos).is(SeaLife.HOTEL_WATERS);
    }

    private static boolean isUnderWater(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(SeaLife.HOTEL.get()) && state.getValue(WATERLOGGED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What it says when it's looked at: that it's dry, too far from the sea, empty, or how many are staying. */
    public static Component status(ServerLevel level, BlockPos pos) {
        int guests = residents(level, pos).size();
        if (guests > 0) {
            return Component.translatable("block.reikosfarming.seahorse_hotel.lived_in", guests, (int) Math.round(SeaLife.trapBonus() * 100.0));
        }
        return Component.translatable("block.reikosfarming.seahorse_hotel." + (!isUnderWater(level, pos) ? "dry"
                : level.getBiome(pos).is(SeaLife.HOTEL_WATERS) ? "empty" : "inland"));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.seahorse_hotel.hint").withStyle(ChatFormatting.GRAY));
    }
}
