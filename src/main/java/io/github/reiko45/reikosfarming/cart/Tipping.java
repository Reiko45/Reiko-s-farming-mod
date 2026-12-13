package io.github.reiko45.reikosfarming.cart;

import io.github.reiko45.reikosfarming.ReikosFarming;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Tipping a load out of a {@link WheelbarrowEntity Wheelbarrow} or a tractor's
 * {@link io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity Front Loader} into something that holds items: a block
 * with an item store (a chest, a barrel, a Produce Crate, a Feeding Trough, a Silo, a stall's manger), or one of the carts
 * in {@link #TAKES_LOADS} (a Farm Trailer, a Farm Wagon, a chest minecart...).
 */
public final class Tipping {
    /** Entities a wheelbarrow or front loader can tip its load into, if they hold items. */
    public static final TagKey<EntityType<?>> TAKES_LOADS = TagKey.create(Registries.ENTITY_TYPE, ReikosFarming.id("takes_loads"));

    private Tipping() {
    }

    /** {@code entity}'s item store, if it's one that takes loads and has one. */
    @Nullable
    public static IItemHandler receiver(Entity entity) {
        if (!entity.isAlive() || !entity.getType().is(TAKES_LOADS)) {
            return null;
        }
        return entity.getCapability(Capabilities.ItemHandler.ENTITY);
    }

    /** Moves as much of what's in {@code from} into {@code into} as fits, in slot order. Returns how many items went. */
    public static int tipInto(Container from, IItemHandler into) {
        int moved = 0;
        for (int slot = 0; slot < from.getContainerSize(); slot++) {
            ItemStack stack = from.getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack left = ItemHandlerHelper.insertItemStacked(into, stack.copy(), false);
            int went = stack.getCount() - left.getCount();
            if (went > 0) {
                moved += went;
                from.setItem(slot, left);
            }
        }
        if (moved > 0) {
            from.setChanged();
        }
        return moved;
    }
}
