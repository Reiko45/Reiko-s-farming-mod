package io.github.reiko45.reikosfarming.peafowl;

import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Hat plumes: a feather tucked into a hat's band, standing up for all to see. Craft a hat ({@code reikosfarming:plumed_hats}: the
 * Felt Hat, Knit Cap and the helmets) with one feather from {@code reikosfarming:hat_plumes}, and the hat keeps it as its
 * {@code plume} component ({@link Peafowl#PLUME}); craft the hat alone and the feather comes back out (see {@link HatPlumeRecipe}).
 * The plume is drawn on whoever wears the hat, and on an armor stand.
 */
public final class HatPlumes {
    private HatPlumes() {
    }

    /** Whether this hat can take a plume: it's a plumed hat and has none yet. */
    public static boolean canTakePlume(ItemStack hat) {
        return hat.is(Peafowl.PLUMED_HATS) && !hat.has(Peafowl.PLUME.get());
    }

    public static boolean isPlume(ItemStack stack) {
        return stack.is(Peafowl.PLUMES);
    }

    /** The feather in this hat's band, or null. */
    @Nullable
    public static Item plume(ItemStack hat) {
        Holder<Item> plume = hat.get(Peafowl.PLUME.get());
        return plume == null ? null : plume.value();
    }

    /** A copy of the hat with this feather in its band. */
    public static ItemStack withPlume(ItemStack hat, ItemStack feather) {
        ItemStack plumed = hat.copyWithCount(1);
        plumed.set(Peafowl.PLUME.get(), feather.getItemHolder());
        return plumed;
    }

    /** A copy of the hat with its feather taken out. */
    public static ItemStack withoutPlume(ItemStack hat) {
        ItemStack plain = hat.copyWithCount(1);
        plain.remove(Peafowl.PLUME.get());
        return plain;
    }
}
