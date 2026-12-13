package io.github.reiko45.reikosfarming.herbs;

import io.github.reiko45.reikosfarming.drying.DryingRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The four bunches tied to a Drying Hook, how far along each is, and what it dries into. It works like a Drying Rack's four
 * spots, by {@link HangingRecipe}s, except that a hook hangs in the shade under a ceiling: rain never reaches it and it needs
 * no heat, so it always dries at the same pace.
 */
public class DryingHookBlockEntity extends DryingRackBlockEntity {
    public DryingHookBlockEntity(BlockPos pos, BlockState state) {
        super(HerbDrying.DRYING_HOOK_BLOCK_ENTITY.get(), HerbDrying.HANGING_TYPE.get(), pos, state);
    }

    /** Hung in the shade, herbs dry at one steady pace, wherever the hook is. */
    @Override
    public int currentSpeed() {
        return level == null ? 0 : 1;
    }
}
