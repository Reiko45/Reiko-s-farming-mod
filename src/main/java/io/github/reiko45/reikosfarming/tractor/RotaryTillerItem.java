package io.github.reiko45.reikosfarming.tractor;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

/** The Rotary Tiller, ready to hitch to a Farm Tractor. One that came off keeps the compost in its hopper, and shows it. */
public class RotaryTillerItem extends AttachmentItem {
    public RotaryTillerItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties, entityType);
    }

    /** Seven rows with the wings out. */
    @Override
    protected int wingedRows() {
        return (int) Math.round(RotaryTillerEntity.WINGED_TILLER_HALF_WIDTH * 2.0) + 1;
    }
}
