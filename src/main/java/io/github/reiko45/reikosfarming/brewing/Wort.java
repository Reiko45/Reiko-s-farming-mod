package io.github.reiko45.reikosfarming.brewing;

import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The kind of wort a Brew Kettle boils, chosen by the malt that goes in: plain Malt boils pale wort, Wheat Malt wheat wort,
 * Roasted Malt dark wort and Black Malt black wort. In an Ale Cask each ferments into its own beer, an ale unless Lager Yeast
 * is pitched into it (see {@link Brew}).
 */
public enum Wort implements StringRepresentable {
    PALE(() -> Brewing.WORT_BUCKET.get()),
    WHEAT(() -> Brewing.WHEAT_WORT_BUCKET.get()),
    DARK(() -> Brewing.DARK_WORT_BUCKET.get()),
    BLACK(() -> Brewing.BLACK_WORT_BUCKET.get());

    private final Supplier<Item> bucket;

    Wort(Supplier<Item> bucket) {
        this.bucket = bucket;
    }

    /** The bucket a kettle's wort of this kind is scooped into. */
    public Item bucket() {
        return bucket.get();
    }

    /** The wort a malt boils into: black, roasted and wheat malt by their tags, anything else pale. */
    public static Wort ofMalt(ItemStack malt) {
        if (malt.is(Brewing.BLACK_MALTS)) {
            return BLACK;
        }
        if (malt.is(Brewing.ROASTED_MALTS)) {
            return DARK;
        }
        return malt.is(Brewing.WHEAT_MALTS) ? WHEAT : PALE;
    }

    /** The wort in a bucket, or null if {@code stack} isn't a bucket of wort. */
    @Nullable
    public static Wort ofBucket(ItemStack stack) {
        for (Wort wort : values()) {
            if (stack.is(wort.bucket())) {
                return wort;
            }
        }
        return null;
    }

    /** By name, or {@link #PALE} if the name is unknown (as in casks and kettles saved before there were kinds of wort). */
    public static Wort byName(String name) {
        for (Wort wort : values()) {
            if (wort.getSerializedName().equals(name)) {
                return wort;
            }
        }
        return PALE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
