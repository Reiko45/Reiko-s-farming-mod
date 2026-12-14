package io.github.reiko45.reikosfarming.greywater;

import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BannerPatternLayers;

/**
 * What a Kitchen Sink or a Wash Tub washes, the way a cauldron of water does: the dye out of dyed leather, knitwear and Dye
 * Vat cloth and wool, and the top pattern off a banner.
 */
public final class Washing {
    private Washing() {
    }

    /** {@code stack} washed, or empty if there's nothing to wash out of it. */
    public static ItemStack washed(ItemStack stack) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (Dyeing.colorOf(stack) != null) {
            return Dyeing.washed(stack);
        }
        if (stack.is(ItemTags.DYEABLE) && stack.has(DataComponents.DYED_COLOR)) {
            ItemStack copy = stack.copy();
            copy.remove(DataComponents.DYED_COLOR);
            return copy;
        }
        if (stack.getItem() instanceof BannerItem) {
            BannerPatternLayers patterns = stack.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
            if (!patterns.layers().isEmpty()) {
                ItemStack copy = stack.copyWithCount(1);
                copy.set(DataComponents.BANNER_PATTERNS, patterns.removeLast());
                return copy;
            }
        }
        return ItemStack.EMPTY;
    }

    /** How many of {@code stack} one wash takes: a banner one at a time, anything else the whole stack. */
    public static int washedAtOnce(ItemStack stack) {
        return stack.getItem() instanceof BannerItem ? 1 : stack.getCount();
    }
}
