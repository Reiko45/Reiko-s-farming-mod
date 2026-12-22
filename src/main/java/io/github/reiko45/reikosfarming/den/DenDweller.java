package io.github.reiko45.reikosfarming.den;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * An animal that lives in a den: a chipmunk in its burrow, a prairie dog in its mound, a lizard or a garden snake in a Rock Pile.
 * See {@link DenBlockEntity}.
 */
public interface DenDweller {
    /** The den it lives in, or null if it has none. */
    @Nullable
    BlockPos getDenPos();

    /** Makes it live in the den at {@code den}, or in none. The den itself is told by {@link DenBlockEntity#settle}. */
    void setDenPos(@Nullable BlockPos den);

    /** Its den, if it's loaded and it's still one of those that live there. */
    @Nullable
    default DenBlockEntity den() {
        BlockPos pos = getDenPos();
        Entity self = (Entity) this;
        return pos != null && self.level().isLoaded(pos) && self.level().getBlockEntity(pos) instanceof DenBlockEntity den
                && den.isResident(self.getUUID()) ? den : null;
    }
}
