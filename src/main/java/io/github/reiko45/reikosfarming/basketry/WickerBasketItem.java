package io.github.reiko45.reikosfarming.basketry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** A Wicker Basket, picked up with what's in it. Like a shulker box, it won't go inside another basket. */
public class WickerBasketItem extends BlockItem {
    public WickerBasketItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canFitInsideContainerItems() {
        return false;
    }
}
