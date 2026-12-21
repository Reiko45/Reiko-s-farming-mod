package io.github.reiko45.reikosfarming.bat;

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
 * A Bat House: a tall, flat wooden box with a slanted roof, open at the bottom, its back board running on down below it as a
 * rough landing plate (see {@link BatHouses}). Hang it on a wall, a tree or a post, up high: the side you hang it on is its
 * back. With bats roosting inside, you can see a few of them tucked up in the slot at the bottom.
 *
 * <p>Right-click it to take out the Bat Guano its bats have left, or (with none) to see how many live there and how many crops'
 * worth of bugs they've eaten. Broken, it lets its bats out and drops its guano.
 */
public class BatHouseBlock extends BaseEntityBlock {
    public static final MapCodec<BatHouseBlock> CODEC = simpleCodec(BatHouseBlock::new);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    /** Whether bats are roosting inside. */
    public static final BooleanProperty BATS = BooleanProperty.create("bats");

    /** The box and its roof, facing north (its back against the south side of the block). */
    private static final VoxelShape[] SHAPES = new VoxelShape[4];

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            SHAPES[facing.get2DDataValue()] = Shapes.or(rotated(facing, 2, 0, 14, 14, 15, 16), rotated(facing, 2, 4, 10, 14, 15, 14),
                    rotated(facing, 1, 14, 9, 15, 16, 16));
        }
    }

    public BatHouseBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BATS, false));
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
        builder.add(FACING, BATS);
    }

    /** Hung on the side of a block, it faces away from it; set on top of something, it faces whoever set it there. */
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal() ? clicked : context.getHorizontalDirection().getOpposite();
        return defaultBlockState().setValue(FACING, facing);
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
        return new BatHouseBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, BatHouses.BAT_HOUSE_BLOCK_ENTITY.get(), BatHouseBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BatHouseBlockEntity house)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            player.displayClientMessage(use(serverLevel, house, player), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** What right-clicking {@code house} does for {@code player}: hands over its guano, or says how its colony is doing. */
    public static Component use(ServerLevel level, BatHouseBlockEntity house, Player player) {
        ItemStack guano = house.takeGuano();
        if (!guano.isEmpty()) {
            int count = guano.getCount();
            if (!player.getInventory().add(guano)) {
                player.drop(guano, false);
            }
            level.playSound(null, house.getBlockPos(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.4F, 1.0F);
            return Component.translatable("block.reikosfarming.bat_house.guano", count);
        }
        if (house.colonySize() == 0) {
            return Component.translatable(house.isHungHigh(level) ? "block.reikosfarming.bat_house.empty"
                    : "block.reikosfarming.bat_house.too_low", BatHouses.CLEAR_DROP);
        }
        if (house.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.bat_house.roosting", house.colonySize(), house.pestsEaten());
        }
        return Component.translatable("block.reikosfarming.bat_house.out", house.colonySize(), house.pestsEaten());
    }

    /** Broken, it lets its bats out (to find another house) and drops its guano. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel
                && level.getBlockEntity(pos) instanceof BatHouseBlockEntity house) {
            for (BrownBatEntity bat : house.releaseAll(serverLevel)) {
                bat.setHome(null);
            }
            ItemStack guano = house.takeGuano();
            if (!guano.isEmpty()) {
                Block.popResource(level, pos, guano);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.bat_house.hint", BatHouses.CLEAR_DROP).withStyle(ChatFormatting.GRAY));
    }
}
