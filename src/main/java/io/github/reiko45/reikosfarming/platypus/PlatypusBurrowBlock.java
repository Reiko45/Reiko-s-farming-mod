package io.github.reiko45.reikosfarming.platypus;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.den.DenBlock;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A Platypus Burrow: a low hump of river mud and reeds with a small round hole in it. See {@link PlatypusBurrowBlockEntity}. */
public class PlatypusBurrowBlock extends DenBlock {
    public static final MapCodec<PlatypusBurrowBlock> CODEC = simpleCodec(PlatypusBurrowBlock::new);
    /** Which way its mouth opens. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        SHAPES.put(Direction.NORTH, Shapes.or(box(1, 0, 3, 15, 6, 16), box(3, 6, 5, 13, 9, 14)));
        SHAPES.put(Direction.SOUTH, Shapes.or(box(1, 0, 0, 15, 6, 13), box(3, 6, 2, 13, 9, 11)));
        SHAPES.put(Direction.WEST, Shapes.or(box(3, 0, 1, 16, 6, 15), box(5, 6, 3, 14, 9, 13)));
        SHAPES.put(Direction.EAST, Shapes.or(box(0, 0, 1, 13, 6, 15), box(2, 6, 3, 11, 9, 13)));
    }

    public PlatypusBurrowBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<PlatypusBurrowBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** It opens toward whoever makes it. */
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

    /** Animals go round it, or in at the front. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PlatypusBurrowBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null
                : createTickerHelper(type, Platypuses.BURROW_BLOCK_ENTITY.get(), PlatypusBurrowBlockEntity::serverTick);
    }

    @Override
    protected Component lookIn(ServerLevel level, DenBlockEntity den, Player player) {
        int eggs = den instanceof PlatypusBurrowBlockEntity burrow ? burrow.eggs() : 0;
        if (eggs > 0) {
            return Component.translatable("block.reikosfarming.platypus_burrow.eggs", eggs, den.insideCount());
        }
        if (den.insideCount() > 0) {
            return Component.translatable("block.reikosfarming.platypus_burrow.home", den.insideCount());
        }
        return Component.translatable(den.residentCount() > 0 ? "block.reikosfarming.platypus_burrow.out" : "block.reikosfarming.platypus_burrow.empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.platypus_burrow.hint").withStyle(ChatFormatting.GRAY));
    }
}
