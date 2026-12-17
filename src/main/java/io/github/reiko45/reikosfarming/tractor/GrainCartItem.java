package io.github.reiko45.reikosfarming.tractor;

import net.minecraft.world.entity.EntityType;

/**
 * A Grain Cart, ready to use: right-click a Farm Tractor with it to hitch it on, or the ground to park it there, as with a Farm
 * Trailer. One that was picked up keeps its load, and shows it in the tooltip.
 */
public class GrainCartItem extends FarmTrailerItem {
    public GrainCartItem(Properties properties) {
        super(properties);
    }

    @Override
    public EntityType<? extends FarmTrailerEntity> entityType() {
        return GrainCarts.ENTITY.get();
    }
}
