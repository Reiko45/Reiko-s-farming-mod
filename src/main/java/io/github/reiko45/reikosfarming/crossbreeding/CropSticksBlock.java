package io.github.reiko45.reikosfarming.crossbreeding;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Crop Sticks: a little stick frame on empty farmland that marks the spot for crossbreeding.
 * With two different ripe crops next to it that make a cross, each growth tick may turn it into
 * a hybrid seedling (see {@link Crossbreeding}). Right-click it to see whether its neighbours
 * can cross.
 */
public class CropSticksBlock extends Block {
    public static final MapCodec<CropSticksBlock> CODEC = simpleCodec(CropSticksBlock::new);
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 13.0, 14.0);

    public CropSticksBlock(Properties properties) {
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

    /** Only on farmland, like a crop. */
    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).getBlock() instanceof FarmBlock;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
            BlockPos pos, BlockPos neighborPos) {
        return direction == Direction.DOWN && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** A growth tick: one try at a hybrid, two under Greenhouse Glass. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Crossbreeding.tryCrossbreed(level, pos, random, Greenhouse.isUnderGlass(level, pos) ? 2 : 1);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide()) {
            String key;
            if (Crossbreeding.ripeNeighbours(level, pos).size() < 2) {
                key = "block.reikosfarming.crop_sticks.waiting";
            } else if (Crossbreeding.possibleCrosses(level, pos).isEmpty()) {
                key = "block.reikosfarming.crop_sticks.no_cross";
            } else {
                key = "block.reikosfarming.crop_sticks.can_cross";
            }
            player.displayClientMessage(Component.translatable(key), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.reikosfarming.crop_sticks.hint").withStyle(ChatFormatting.GRAY));
    }
}
