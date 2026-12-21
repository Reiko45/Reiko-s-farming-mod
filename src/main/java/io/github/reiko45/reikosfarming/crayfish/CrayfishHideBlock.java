package io.github.reiko45.reikosfarming.crayfish;

import com.mojang.serialization.MapCodec;
import java.util.List;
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
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Crayfish Hide: a short length of fired clay pipe laid on the bottom of a pond, for crayfish to shelter in. Crayfish only
 * raise young where they have somewhere to hide, and each hide shelters {@code crayfishPerHide} of them (see
 * {@link CrayfishPonds#hasShelterRoom}). By day they creep inside, out of the light. It's open at both ends and hollow, so a
 * crayfish fits inside; right-click it to see how many crayfish it shelters.
 */
public class CrayfishHideBlock extends Block implements SimpleWaterloggedBlock {
    public static final MapCodec<CrayfishHideBlock> CODEC = simpleCodec(CrayfishHideBlock::new);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Which way the pipe runs. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final String KEY = "block.reikosfarming.crayfish_hide.";

    // The pipe running north to south, and turned to run east to west: its walls only, so a crayfish can walk in.
    private static final VoxelShape OUTLINE_Z = Block.box(3.0, 0.0, 0.0, 13.0, 8.0, 16.0);
    private static final VoxelShape OUTLINE_X = Block.box(0.0, 0.0, 3.0, 16.0, 8.0, 13.0);
    private static final VoxelShape WALLS_Z = Shapes.or(Block.box(4.0, 0.0, 0.0, 12.0, 1.0, 16.0),
            Block.box(3.0, 1.0, 0.0, 4.0, 7.0, 16.0), Block.box(12.0, 1.0, 0.0, 13.0, 7.0, 16.0),
            Block.box(4.0, 7.0, 0.0, 12.0, 8.0, 16.0));
    private static final VoxelShape WALLS_X = Shapes.or(Block.box(0.0, 0.0, 4.0, 16.0, 1.0, 12.0),
            Block.box(0.0, 1.0, 3.0, 16.0, 7.0, 4.0), Block.box(0.0, 1.0, 12.0, 16.0, 7.0, 13.0),
            Block.box(0.0, 7.0, 4.0, 16.0, 8.0, 12.0));

    public CrayfishHideBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(WATERLOGGED, false).setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WATERLOGGED, AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water).setValue(AXIS, context.getHorizontalDirection().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
            default -> state;
        };
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? OUTLINE_X : OUTLINE_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? WALLS_X : WALLS_Z;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            player.displayClientMessage(status(server, pos), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How the crayfish round this hide are doing, shown above the hotbar. */
    public static Component status(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).is(net.minecraft.tags.FluidTags.WATER)) {
            return Component.translatable(KEY + "dry");
        }
        int places = CrayfishPonds.shelterFor(level, pos);
        int crayfish = CrayfishPonds.crayfishNear(level, pos);
        if (crayfish == 0) {
            return Component.translatable(KEY + "empty", places);
        }
        return crayfish < places ? Component.translatable(KEY + "room", crayfish, places, places - crayfish)
                : Component.translatable(KEY + "full", crayfish, places);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(KEY + "hint", CrayfishPonds.perHide()).withStyle(ChatFormatting.GRAY));
    }
}
