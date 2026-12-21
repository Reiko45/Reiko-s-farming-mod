package io.github.reiko45.reikosfarming.leather;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What's in a Tanning Vat, shown in its block state. */
public enum VatLiquor implements StringRepresentable {
    EMPTY("empty"),
    /** Plain water: put Garden Lime or Wood Ash in it for lime water, or Tanbark for tan liquor. */
    WATER("water"),
    /** Lime water: it loosens a scraped hide's hair so it comes away, leaving a Dehaired Hide. */
    LIME("lime"),
    /**
     * Tan liquor, steeped from Tanbark: it tans a Dehaired Hide into a Tanned Hide, a Scraped Hide into a Tanned Pelt, and a Raw
     * Alligator Hide into a Tanned Alligator Hide.
     */
    TAN("tan");

    /** How many hides' worth of strength one Garden Lime or piece of Wood Ash gives lime water. */
    public static final int LIME_STRENGTH = 2;
    /** How many hides' worth of strength one piece of Tanbark gives tan liquor. */
    public static final int BARK_STRENGTH = 1;
    /** The strongest a liquor gets, in hides' worth. */
    public static final int MAX_STRENGTH = 8;

    private final String name;

    VatLiquor(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public Component displayName() {
        return Component.translatable("block.reikosfarming.tanning_vat.liquor." + name);
    }

    /** Whether it's lime water or tan liquor: something that works on hides. */
    public boolean works() {
        return this == LIME || this == TAN;
    }

    /** What {@code hide} turns into after a soak in this, or null if it doesn't change in it (or doesn't belong in it). */
    @Nullable
    public Item result(ItemStack hide) {
        if (this == LIME && hide.is(Tanning.SCRAPED_HIDE.get())) {
            return Tanning.DEHAIRED_HIDE.get();
        }
        if (this == TAN && hide.is(Tanning.DEHAIRED_HIDE.get())) {
            return Tanning.TANNED_HIDE.get();
        }
        if (this == TAN && hide.is(Tanning.SCRAPED_HIDE.get())) {
            return Tanning.TANNED_PELT.get();
        }
        // An alligator's hide has no hair to lime off: it goes straight into the tan liquor.
        if (this == TAN && hide.is(io.github.reiko45.reikosfarming.alligator.Alligators.RAW_ALLIGATOR_HIDE.get())) {
            return io.github.reiko45.reikosfarming.alligator.Alligators.TANNED_ALLIGATOR_HIDE.get();
        }
        return null;
    }

    /** What an agent ({@code stack}) makes of the water, or null if it isn't one. */
    @Nullable
    public static VatLiquor madeBy(ItemStack stack) {
        if (stack.is(Tanning.TANNING_LIMES)) {
            return LIME;
        }
        if (stack.is(Tanning.TANBARKS)) {
            return TAN;
        }
        return null;
    }

    /** How strong one of {@code stack} makes the liquor it makes. */
    public static int strengthOf(ItemStack stack) {
        return madeBy(stack) == LIME ? LIME_STRENGTH : BARK_STRENGTH;
    }
}
