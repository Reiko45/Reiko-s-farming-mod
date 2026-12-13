package io.github.reiko45.reikosfarming.mill;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A wooden axle that carries a Windmill's turning down its tower to the Grain Mill, or a Water Wheel's along to a mill
 * beside the stream. Stand them in a straight column, the Windmill on top and the mill at the foot, or lay them on their
 * side in a straight line from a Water Wheel's axle to the mill. Like a log, it lies along the face it's placed against.
 */
public class MillShaftBlock extends Block {
    public static final MapCodec<MillShaftBlock> CODEC = simpleCodec(MillShaftBlock::new);
    /** Which way the axle runs: up and down under a windmill, or level from a water wheel. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private static final VoxelShape UPRIGHT = box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape ALONG_X = box(0, 5, 5, 16, 11, 11);
    private static final VoxelShape ALONG_Z = box(5, 5, 0, 11, 11, 16);

    public MillShaftBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Y));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    /** Whether {@code state} is a Mill Shaft running along {@code axis}. */
    public static boolean isShaft(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof MillShaftBlock && state.getValue(AXIS) == axis;
    }

    /** It runs out from the face it's placed against: on top of a mill or another shaft it stands up. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, context.getClickedFace().getAxis());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return RotatedPillarBlock.rotatePillar(state, rotation);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(AXIS)) {
            case X -> ALONG_X;
            case Y -> UPRIGHT;
            case Z -> ALONG_Z;
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.mill_shaft.hint").withStyle(ChatFormatting.GRAY));
    }
}
