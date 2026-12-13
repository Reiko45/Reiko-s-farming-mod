package io.github.reiko45.reikosfarming.tavern;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.drinks.DrinkQuality;
import io.github.reiko45.reikosfarming.drinks.Tipsiness;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * The rare yeasts a Barkeep sells. Pitched into a batch (right-click with one), a rare yeast makes everything the batch
 * turns into better: one quality step (plain to silver, silver to gold), or two for Heirloom Yeast. In a Fermentation Crock it
 * also ferments {@code rareYeastSpeed} times as fast. Each is used up by the batch it's pitched into, and none of them leaves
 * any behind to skim off: they're too fussy to keep going on a farm, so the Barkeep is the only place to get more.
 *
 * <ul>
 *   <li>{@link #CHAMPAGNE Champagne Yeast}: a crock of anything that ferments into a drink with alcohol in it: wine, sparkling
 *       wine, cider, perry, mead and rice wine.</li>
 *   <li>{@link #DISTILLERS Distiller's Yeast}: a crock of mash or wash for the Copper Still, so the spirit comes out better.</li>
 *   <li>{@link #ABBEY Abbey Yeast}: wort fermenting in an Ale Cask, whatever beer it's turning into. It goes in beside any
 *       Brewer's or Lager Yeast, and every bottle drawn off is a step better.</li>
 *   <li>{@link #HEIRLOOM Heirloom Yeast}: any of those, two steps better.</li>
 * </ul>
 */
public enum RareYeast implements StringRepresentable {
    CHAMPAGNE("champagne_yeast", 1, true, false, false),
    DISTILLERS("distillers_yeast", 1, false, true, false),
    ABBEY("abbey_yeast", 1, false, false, true),
    HEIRLOOM("heirloom_yeast", 2, true, true, true);

    public static final Codec<RareYeast> CODEC = StringRepresentable.fromEnum(RareYeast::values);

    private final String name;
    private final int steps;
    private final boolean drinks;
    private final boolean mashes;
    private final boolean wort;

    RareYeast(String name, int steps, boolean drinks, boolean mashes, boolean wort) {
        this.name = name;
        this.steps = steps;
        this.drinks = drinks;
        this.mashes = mashes;
        this.wort = wort;
    }

    /** What pitching a rare yeast did. */
    public enum Pitch {
        /** The yeast went in. */
        PITCHED,
        /** There's nothing fermenting to pitch it into. */
        NOTHING_FERMENTING,
        /** This yeast isn't for what's fermenting (Distiller's Yeast into wine, say). */
        WRONG_BATCH,
        /** A rare yeast was pitched into this batch already. */
        ALREADY
    }

    /** The item id, which is also the name it's saved by. */
    @Override
    public String getSerializedName() {
        return name;
    }

    /** Its item. */
    public Item item() {
        return switch (this) {
            case CHAMPAGNE -> Tavern.CHAMPAGNE_YEAST.get();
            case DISTILLERS -> Tavern.DISTILLERS_YEAST.get();
            case ABBEY -> Tavern.ABBEY_YEAST.get();
            case HEIRLOOM -> Tavern.HEIRLOOM_YEAST.get();
        };
    }

    /** How many quality steps better it makes a batch. */
    public int steps() {
        return steps;
    }

    /** Whether it goes into wort fermenting in an Ale Cask. */
    public boolean suitsWort() {
        return wort;
    }

    /** Whether it goes into a Fermentation Crock at all. */
    public boolean suitsCrock() {
        return drinks || mashes;
    }

    /** Whether it goes into a Fermentation Crock batch that turns into {@code result}. */
    public boolean suitsCrock(ItemStack result) {
        return drinks && Tipsiness.isAlcoholic(result) || mashes && DrinkQuality.carriesQuality(result.getItem());
    }

    /** {@code made} as a batch with this yeast pitched in makes it: {@link #steps} better (gold at best). */
    public ItemStack improve(ItemStack made) {
        return DrinkQuality.withQuality(made, DrinkQuality.ofLevel(DrinkQuality.level(CropQuality.get(made)) + steps));
    }

    /** The rare yeast {@code stack} is, or null. */
    @Nullable
    public static RareYeast of(ItemStack stack) {
        return stack.getItem() instanceof RareYeastItem item ? item.yeast() : null;
    }

    /** The rare yeast saved as {@code name}, or null for anything else (none). */
    @Nullable
    public static RareYeast byName(String name) {
        for (RareYeast yeast : values()) {
            if (yeast.name.equals(name)) {
                return yeast;
            }
        }
        return null;
    }

    /** How many times as fast a crock batch ferments with a rare yeast pitched in. */
    public static double crockSpeed() {
        return Config.RARE_YEAST_SPEED.get();
    }
}
