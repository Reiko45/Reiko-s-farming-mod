package io.github.reiko45.reikosfarming.bamboo;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Garden Stake: a thin bamboo pole pushed into the soil between crops, with twine to tie them to. A ripe crop gardeners
 * stake (block tag {@code reikosfarming:stakeable_crops}: tomatoes, peppers, beans, peas, cucumbers, sunflowers and the like)
 * that grows right beside one, sides or corners, gives a bigger harvest (see {@link GardenStakes}). It stands in farmland
 * without drying it out, and a Label stuck on it makes a plant marker.
 */
public class GardenStakeBlock extends Block {
    public static final MapCodec<GardenStakeBlock> CODEC = simpleCodec(GardenStakeBlock::new);
    private static final VoxelShape SHAPE = box(7, 0, 7, 9, 16, 9);

    public GardenStakeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Pushed into farmland, dirt or grass, or stood on anything with a solid top. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.getBlock() instanceof FarmBlock || below.is(BlockTags.DIRT) || below.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos,
            BlockPos neighborPos) {
        return direction == Direction.DOWN && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.garden_stake.hint").withStyle(ChatFormatting.GRAY));
    }
}
