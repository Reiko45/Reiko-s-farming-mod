package io.github.reiko45.reikosfarming.textiles;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/** What a Weaving Loom shows woven on its warp: nothing, linen (pale flax) or cotton (white). */
public enum LoomCloth implements StringRepresentable {
    NONE("none"),
    LINEN("linen"),
    COTTON("cotton");

    private final String name;

    LoomCloth(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** How cloth that weaves into {@code result} looks on the loom. Anything a data pack adds looks like linen. */
    public static LoomCloth of(ItemStack result) {
        if (result.isEmpty()) {
            return NONE;
        }
        return result.is(Textiles.COTTON_CLOTH.get()) ? COTTON : LINEN;
    }
}
