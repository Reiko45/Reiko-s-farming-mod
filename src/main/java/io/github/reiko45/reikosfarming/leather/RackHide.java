package io.github.reiko45.reikosfarming.leather;

import java.util.function.Supplier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** What's laced into a Tanning Rack, shown in its block state. */
public enum RackHide implements StringRepresentable {
    NONE("none", null),
    /** A raw hide, waiting to be scraped with a Fleshing Knife. */
    RAW("raw", Tanning.RAW_HIDE),
    /** Scraped clean, ready for the vat. */
    SCRAPED("scraped", Tanning.SCRAPED_HIDE),
    /** A wet Tanned Hide, drying into leather. */
    TANNED("tanned", Tanning.TANNED_HIDE),
    /** A wet Tanned Pelt, hair and all, drying into a rug. */
    PELT("pelt", Tanning.TANNED_PELT),
    /** Dry leather, ready to take down. */
    LEATHER("leather", () -> Items.LEATHER),
    /** A dry hide rug, ready to take down. */
    RUG("rug", Tanning.HIDE_RUG_ITEM);

    private final String name;
    @Nullable
    private final Supplier<? extends Item> item;

    RackHide(String name, @Nullable Supplier<? extends Item> item) {
        this.name = name;
        this.item = item;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The item this is as it comes off the rack: one of it (Leather comes off {@code leatherPerHide} at a time). */
    public ItemStack item() {
        return item == null ? ItemStack.EMPTY : new ItemStack(item.get());
    }

    /** What a hide laced in wet turns into once it's dry, or null if it doesn't dry into anything. */
    @Nullable
    public RackHide driesInto() {
        return switch (this) {
            case TANNED -> LEATHER;
            case PELT -> RUG;
            default -> null;
        };
    }

    /** Whether it's finished: dry leather or a dry rug. */
    public boolean isFinished() {
        return this == LEATHER || this == RUG;
    }

    /** What lacing {@code stack} into an empty rack puts there, or null if it doesn't go on a rack. */
    @Nullable
    public static RackHide of(ItemStack stack) {
        for (RackHide hide : new RackHide[] {RAW, SCRAPED, TANNED, PELT}) {
            if (stack.is(hide.item.get())) {
                return hide;
            }
        }
        return null;
    }
}
