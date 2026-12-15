package io.github.reiko45.reikosfarming.tractor;

import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;

/** An attachment that works more rows than the plow's three: its tooltip tells how many it works once its wings are on. */
public class WideAttachmentItem extends AttachmentItem {
    private final int wingedRows;

    public WideAttachmentItem(Properties properties, Supplier<? extends EntityType<? extends AttachmentEntity>> entityType, int wingedRows) {
        super(properties, entityType);
        this.wingedRows = wingedRows;
    }

    @Override
    protected int wingedRows() {
        return wingedRows;
    }
}
