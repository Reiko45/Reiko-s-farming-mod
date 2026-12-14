package io.github.reiko45.reikosfarming.planter;

import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.TriState;

/**
 * A Planter: a square wooden (or terracotta) box of moist potting soil, for balconies, roofs, porches and kitchens. Herbs,
 * flowers and crops plant in it as in farmland, right on top, and it never dries out or gets trampled. Herbs grow twice as fast
 * in one. See {@link #sustains}.
 *
 * <p>The {@link WindowBoxBlock Window Box} is a long narrow planter for walls and railings.
 */
public class PlanterBlock extends Block {
    public static final MapCodec<PlanterBlock> CODEC = simpleCodec(PlanterBlock::new);
    /** The box, with a soil surface a pixel below its rim. */
    private static final VoxelShape SHAPE = Shapes.join(Shapes.block(), Block.box(2, 15, 2, 14, 16, 14), BooleanOp.ONLY_FIRST);

    public PlanterBlock(Properties properties) {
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

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    /**
     * Whether {@code plant} grows in a planter: herbs, flowers, crops, bushes and mushrooms (anything vanilla calls a bush), but
     * not saplings, which would grow into trees that need the ground, or anything in {@link Planters#NOT_FOR_PLANTERS}. Other
     * plants can be let in with {@link Planters#PLANTER_PLANTS}. Answers only for plants on top.
     */
    public static TriState sustains(Direction facing, BlockState plant) {
        if (facing != Direction.UP) {
            return TriState.DEFAULT;
        }
        if (plant.is(Planters.NOT_FOR_PLANTERS)) {
            return TriState.FALSE;
        }
        if (plant.is(Planters.PLANTER_PLANTS)) {
            return TriState.TRUE;
        }
        return plant.getBlock() instanceof BushBlock && !(plant.getBlock() instanceof SaplingBlock) ? TriState.TRUE : TriState.DEFAULT;
    }

    @Override
    public TriState canSustainPlant(BlockState state, BlockGetter level, BlockPos soilPosition, Direction facing, BlockState plant) {
        return sustains(facing, plant);
    }

    /** The potting soil is always moist, like watered farmland, so crops on it grow at full speed. */
    @Override
    public boolean isFertile(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    /** The translation key of the line under the item's name: what grows in it. */
    protected String hintKey() {
        return "block.reikosfarming.planter.hint";
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(hintKey()).withStyle(ChatFormatting.GRAY));
    }
}
