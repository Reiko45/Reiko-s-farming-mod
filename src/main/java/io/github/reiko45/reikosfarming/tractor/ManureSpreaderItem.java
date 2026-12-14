package io.github.reiko45.reikosfarming.tractor;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

/** The Manure Spreader, ready to hitch to a Farm Tractor. One that came off keeps what's in its box, and shows it. */
public class ManureSpreaderItem extends AttachmentItem {
    public ManureSpreaderItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties, entityType);
    }

    /** Thirteen rows with the spread vanes out. */
    @Override
    protected int wingedRows() {
        return (int) Math.round(ManureSpreaderEntity.WINGED_SPREAD_HALF_WIDTH * 2.0) + 1;
    }
}
