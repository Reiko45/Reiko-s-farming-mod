package io.github.reiko45.reikosfarming.cookie;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/** The cookies and biscuits: their dough, cut and baked. */
public enum CookieKind {
    /** Flour, butter and sugar: pale, crumbly and rich. */
    SHORTBREAD("shortbread", 3, 0.4F),
    /** Flour, butter, molasses and ginger (or cinnamon), iced with white piping once baked. */
    GINGERBREAD("gingerbread", 3, 0.3F),
    /** Oats, flour, butter and sugar: chewy and filling. */
    OAT("oat_cookie", 3, 0.5F);

    private final String id;
    private final int nutrition;
    private final float saturation;

    CookieKind(String id, int nutrition, float saturation) {
        this.id = id;
        this.nutrition = nutrition;
        this.saturation = saturation;
    }

    /** The baked cookie's id: {@code shortbread}, {@code gingerbread} or {@code oat_cookie}. */
    public String id() {
        return id;
    }

    public int nutrition() {
        return nutrition;
    }

    public float saturation() {
        return saturation;
    }

    /** The dough, rolled out to cut: {@code <id>_dough}. */
    public DeferredItem<Item> dough() {
        return Cookies.DOUGHS.get(this);
    }

    /** Cut dough of one shape, ready for the oven: {@code unbaked_<id>}. */
    public DeferredItem<CookieItem> unbaked() {
        return Cookies.UNBAKED.get(this);
    }

    /** The baked cookie. */
    public DeferredItem<CookieItem> baked() {
        return Cookies.BAKED.get(this);
    }
}
