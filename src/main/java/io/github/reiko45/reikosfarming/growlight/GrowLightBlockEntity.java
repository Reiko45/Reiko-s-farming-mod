package io.github.reiko45.reikosfarming.growlight;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A Grow Light's place in its string of lights: every {@value GrowLightNetwork#INTERVAL} ticks (all lights on the same tick, so
 * each string is looked over once) it asks the string to light or darken its lights as its power allows, and it keeps the list
 * of lit lights up to date as it loads and goes.
 */
public class GrowLightBlockEntity extends BlockEntity {
    public GrowLightBlockEntity(BlockPos pos, BlockState state) {
        super(GrowLights.GROW_LIGHT_BLOCK_ENTITY.get(), pos, state);
    }

    /** Called every tick on the server. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, GrowLightBlockEntity light) {
        if (level.getGameTime() % GrowLightNetwork.INTERVAL == 0) {
            GrowLightNetwork.update(level, pos);
        }
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide() && getBlockState().getValue(GrowLightBlock.LIT)) {
            GrowLightNetwork.setLit(level, worldPosition, true);
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide()) {
            GrowLightNetwork.setLit(level, worldPosition, false);
        }
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && !level.isClientSide()) {
            GrowLightNetwork.setLit(level, worldPosition, false);
        }
    }
}
