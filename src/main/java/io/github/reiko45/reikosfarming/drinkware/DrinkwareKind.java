package io.github.reiko45.reikosfarming.drinkware;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * The glasses drinks are served in, what each one takes, and how big it stands on a table.
 *
 * <ul>
 *   <li>A Mug takes beer, ale, cider, perry and mead ({@code reikosfarming:mug_drinks}).</li>
 *   <li>A Wine Glass takes wine ({@code reikosfarming:wine_glass_drinks}).</li>
 *   <li>A Shot Glass takes spirits, liqueurs and sake ({@code reikosfarming:shot_glass_drinks}).</li>
 *   <li>A Cocktail Glass holds a cocktail poured on a Bar Counter. It has no filled form of its own: the cocktail is.</li>
 *   <li>A Teacup takes tea, coffee and cocoa ({@code reikosfarming:teacup_drinks}), poured from a Teapot.</li>
 * </ul>
 */
public enum DrinkwareKind implements StringRepresentable {
    MUG(() -> Drinkware.MUG.get(), () -> Drinkware.FILLED_MUG.get(), Drinkware.MUG_DRINKS, 6.0F),
    WINE_GLASS(() -> Drinkware.WINE_GLASS.get(), () -> Drinkware.FILLED_WINE_GLASS.get(), Drinkware.WINE_GLASS_DRINKS, 8.5F),
    SHOT_GLASS(() -> Drinkware.SHOT_GLASS.get(), () -> Drinkware.FILLED_SHOT_GLASS.get(), Drinkware.SHOT_GLASS_DRINKS, 3.0F),
    COCKTAIL_GLASS(() -> Cocktails.COCKTAIL_GLASS.get(), null, Cocktails.COCKTAILS, 6.0F),
    TEACUP(() -> TeaHouse.TEACUP.get(), () -> TeaHouse.FILLED_TEACUP.get(), TeaHouse.TEACUP_DRINKS, 4.0F);

    public static final Codec<DrinkwareKind> CODEC = StringRepresentable.fromEnum(DrinkwareKind::values);

    private final Supplier<Item> empty;
    @Nullable
    private final Supplier<Item> filled;
    private final TagKey<Item> drinks;
    private final float height;

    DrinkwareKind(Supplier<Item> empty, @Nullable Supplier<Item> filled, TagKey<Item> drinks, float height) {
        this.empty = empty;
        this.filled = filled;
        this.drinks = drinks;
        this.height = height;
    }

    /** The empty glass. */
    public Item empty() {
        return empty.get();
    }

    /** The glass with a drink poured in it, or null for the Cocktail Glass (cocktails are their own items). */
    @Nullable
    public Item filled() {
        return filled == null ? null : filled.get();
    }

    /** Whether drinks are poured into this glass from a bottle, a keg or a tap (not the Cocktail Glass). */
    public boolean isPouredInto() {
        return filled != null;
    }

    /** The drinks this glass takes. */
    public TagKey<Item> drinks() {
        return drinks;
    }

    /** How tall it stands, in sixteenths of a block. */
    public float height() {
        return height;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
