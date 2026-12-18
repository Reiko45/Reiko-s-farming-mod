package io.github.reiko45.reikosfarming.genetics;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * What a farm animal's genes are good for, each from 0 to {@value Genes#MAX} stars (see {@link Genetics}).
 *
 * <ul>
 *   <li><b>Yield</b>: more of what it gives: now and then an extra egg, an extra wool, fiber or hair at a shearing, or a pail
 *       of milk a quality step richer.</li>
 *   <li><b>Hardiness</b>: less likely to fall sick.</li>
 *   <li><b>Growth</b>: its young grow up faster.</li>
 *   <li><b>Temper</b>: a calm, easy-going animal, happier with the same care.</li>
 * </ul>
 */
public enum AnimalTrait implements StringRepresentable {
    YIELD,
    HARDINESS,
    GROWTH,
    TEMPER;

    private final String name;

    AnimalTrait() {
        this.name = name().toLowerCase(Locale.ROOT);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** "Yield", from {@code trait.reikosfarming.yield}. */
    public String translationKey() {
        return "trait.reikosfarming." + name;
    }

    /** What each star of it does, for the Herd Book: {@code trait.reikosfarming.yield.desc}. */
    public String descriptionKey() {
        return translationKey() + ".desc";
    }
}
