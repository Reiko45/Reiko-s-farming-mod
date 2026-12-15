package io.github.reiko45.reikosfarming.tractor;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

/** The grain combine, ready to hitch to a Farm Tractor. One that came off keeps the sacks on its platform, and shows them. */
public class CombineItem extends AttachmentItem {
    public CombineItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType) {
        super(properties, entityType);
    }

    /** Seven rows with the wings out. */
    @Override
    protected int wingedRows() {
        return (int) Math.round(CombineEntity.WINGED_HEADER_HALF_WIDTH * 2.0) + 1;
    }
}
