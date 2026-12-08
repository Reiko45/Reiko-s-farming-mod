package io.github.reiko45.reikosfarming.block;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A scarecrow on a post. Within {@code scarecrowRadius} blocks (8 by default) nothing tramples
 * farmland, and rabbits and foxes leave the carrots and berries alone. See
 * {@link io.github.reiko45.reikosfarming.feature.Scarecrows} for how that is done.
 */
public class ScarecrowBlock extends HorizontalDirectionalBlock {
    public static final MapCodec<ScarecrowBlock> CODEC = simpleCodec(ScarecrowBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(7.0, 0.0, 7.0, 9.0, 4.0, 9.0),     // post
            Block.box(5.0, 4.0, 6.0, 11.0, 10.0, 10.0),  // body
            Block.box(0.0, 8.0, 7.0, 16.0, 9.5, 9.0),    // arms
            Block.box(5.0, 10.0, 5.0, 11.0, 16.0, 11.0)); // head and hat

    public ScarecrowBlock(Properties properties) {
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

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        // Face the player who places it.
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Shown on the item. */
    public static void appendHint(List<Component> tooltip) {
        tooltip.add(Component.translatable("block.reikosfarming.scarecrow.hint").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        appendHint(tooltip);
    }
}
