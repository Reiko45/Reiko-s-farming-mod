package io.github.reiko45.reikosfarming.worldbread;

import io.github.reiko45.reikosfarming.woodlot.HotFires;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The four spots of a Griddle. Laid on it over something hot and lit (see {@link WorldBreads#GRIDDLE_HEAT_SOURCES}), dough cooks
 * into tortillas, masa into corn tortillas, and the rest by their {@link GriddleRecipe}s; a Charcoal Brazier below cooks faster.
 */
public class GriddleBlockEntity extends CookSpotsBlockEntity<GriddleRecipe> {
    public GriddleBlockEntity(BlockPos pos, BlockState state) {
        super(WorldBreads.GRIDDLE_BLOCK_ENTITY.get(), pos, state, WorldBreads.GRIDDLE_COOKING_TYPE.get());
    }

    @Override
    public boolean isWorking() {
        return level != null && isHeated(level, worldPosition);
    }

    @Override
    protected int heat(int ticks) {
        return level == null ? ticks : HotFires.heat(level, worldPosition, 1, ticks);
    }

    @Override
    protected void showWorking(boolean working) {
        BlockState state = getBlockState();
        if (level != null && state.hasProperty(GriddleBlock.SIZZLING) && state.getValue(GriddleBlock.SIZZLING) != working) {
            level.setBlock(worldPosition, state.setValue(GriddleBlock.SIZZLING, working), Block.UPDATE_ALL);
        }
    }

    /** Whether something hot and lit is right below {@code pos} (see {@link WorldBreads#GRIDDLE_HEAT_SOURCES}). */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(WorldBreads.GRIDDLE_HEAT_SOURCES)
                && (!below.hasProperty(BlockStateProperties.LIT) || below.getValue(BlockStateProperties.LIT));
    }
}
