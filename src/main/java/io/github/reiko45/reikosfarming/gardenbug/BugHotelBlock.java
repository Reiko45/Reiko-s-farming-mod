package io.github.reiko45.reikosfarming.gardenbug;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Bug Hotel: a little wooden house stuffed with bamboo ends, bark, pine cones and straw. Ladybugs and mantises near it move in, up
 * to {@value #ROOM} of them, and stay for good, sleeping on its roof at night and keeping the pests off the crops round it by day.
 */
public class BugHotelBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<BugHotelBlock> CODEC = simpleCodec(BugHotelBlock::new);
    /** How many bugs can live in one. */
    public static final int ROOM = 6;
    /** How high its roof is where they sit, in sixteenths of a block. */
    public static final int TOP = 15;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES.put(facing, facing.getAxis() == Direction.Axis.Z
                    ? Shapes.or(box(1, 0, 4, 15, 11, 12), box(0, 11, 3, 16, 13, 13), box(3, 13, 3, 13, 15, 13))
                    : Shapes.or(box(4, 0, 1, 12, 11, 15), box(3, 11, 0, 13, 13, 16), box(3, 13, 3, 13, 15, 13)));
        }
    }

    public BugHotelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<BugHotelBlock> codec() {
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /** Tells you who's staying. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            List<GardenBug> guests = GardenBugs.guestsOf(server, pos);
            long ladybugs = guests.stream().filter(LadybugEntity.class::isInstance).count();
            player.displayClientMessage(guests.isEmpty() ? Component.translatable("block.reikosfarming.bug_hotel.empty")
                    : Component.translatable("block.reikosfarming.bug_hotel.guests", ladybugs, guests.size() - ladybugs, ROOM), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bug_hotel.hint", ROOM).withStyle(ChatFormatting.GRAY));
    }
}
