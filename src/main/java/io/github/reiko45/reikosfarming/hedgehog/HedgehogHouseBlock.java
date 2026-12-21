package io.github.reiko45.reikosfarming.hedgehog;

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
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Hedgehog House: a low wooden box under a roof of moss and leaves, with a short tunnel out of its front (too low and
 * narrow for a cat or a fox to follow), for a hedgehog to sleep in (see {@link Hedgehogs}). Its tunnel faces the one who sets
 * it down. Bedded, leaves show in the tunnel; with a hedgehog asleep inside, its spiny back.
 *
 * <p>Right-click it with leaves, wheat or a hay or straw bale to bed it (a bale fills it), or with an empty hand to see who
 * lives there and how many crops' bugs it has eaten. Broken, it lets its hedgehogs out.
 */
public class HedgehogHouseBlock extends BaseEntityBlock {
    public static final MapCodec<HedgehogHouseBlock> CODEC = simpleCodec(HedgehogHouseBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether there's bedding in it. */
    public static final BooleanProperty BEDDED = BooleanProperty.create("bedded");
    /** Whether a hedgehog is asleep inside. */
    public static final BooleanProperty OCCUPIED = BooleanProperty.create("occupied");

    /** The box, its roof and its tunnel, facing north (the tunnel on the north side). */
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(rotated(facing, 1, 0, 4, 15, 8, 16), rotated(facing, 0, 8, 3, 16, 11, 16),
                    rotated(facing, 5, 0, 0, 11, 5, 4));
        }
    }

    public HedgehogHouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BEDDED, false).setValue(OCCUPIED, false));
    }

    /** A box given facing north, turned to face {@code facing}. */
    private static VoxelShape rotated(Direction facing, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (facing) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BEDDED, OCCUPIED);
    }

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
        return SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HedgehogHouseBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, Hedgehogs.HOUSE_BLOCK_ENTITY.get(), HedgehogHouseBlockEntity::serverTick);
    }

    /** Leaves or straw bed it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!HedgehogHouseBlockEntity.isBedding(stack) || !(level.getBlockEntity(pos) instanceof HedgehogHouseBlockEntity house)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!level.isClientSide()) {
            int moved = house.insertBedding(stack, false);
            if (moved > 0) {
                stack.consume(moved, player);
                level.playSound(null, pos, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            player.displayClientMessage(status(house), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof HedgehogHouseBlockEntity house)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            player.displayClientMessage(status(house), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * What the house says when looked in: that its hedgehog is asleep inside (with how many hoglets) or out foraging, with its
     * bedding and how many crops it has cleared of bugs; or that it's empty, or needs bedding first.
     */
    public static Component status(HedgehogHouseBlockEntity house) {
        int bedding = house.bedding();
        int capacity = HedgehogHouseBlockEntity.BEDDING_CAPACITY;
        if (house.hasResident() || house.isOccupied()) {
            String key = house.isResidentInside() ? "asleep" : house.isOccupied() ? "hoglets" : "out";
            if (house.isResidentInside() && house.hogletsInside() > 0) {
                key = "asleep_with_hoglets";
            }
            return Component.translatable("block.reikosfarming.hedgehog_house." + key, bedding, capacity, house.bugsEaten(),
                    house.hogletsInside());
        }
        if (bedding <= 0) {
            return Component.translatable("block.reikosfarming.hedgehog_house.unbedded");
        }
        return Component.translatable("block.reikosfarming.hedgehog_house.empty", bedding, capacity);
    }

    /** Broken, it lets its hedgehogs out, to find another house. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof HedgehogHouseBlockEntity house) {
            for (HedgehogEntity hedgehog : house.release(serverLevel)) {
                hedgehog.setHome(null);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.hedgehog_house.hint", Hedgehogs.radius()).withStyle(ChatFormatting.GRAY));
    }
}
