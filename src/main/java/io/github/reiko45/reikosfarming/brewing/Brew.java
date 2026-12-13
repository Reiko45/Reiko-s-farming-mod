package io.github.reiko45.reikosfarming.brewing;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import java.util.Locale;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

/**
 * What an Ale Cask holds: one of the beers, picked by the wort that went in and the yeast pitched into it, or mead, or sake.
 *
 * <table>
 *   <caption>The beers</caption>
 *   <tr><th>Wort (malt)</th><th>Brewer's Yeast, or none</th><th>Lager Yeast</th></tr>
 *   <tr><td>pale (Malt)</td><td>Ale</td><td>Lager</td></tr>
 *   <tr><td>wheat (Wheat Malt)</td><td>Wheat Beer</td><td>-</td></tr>
 *   <tr><td>dark (Roasted Malt)</td><td>Porter</td><td>Dark Lager</td></tr>
 *   <tr><td>black (Black Malt)</td><td>Stout</td><td>Black Lager</td></tr>
 * </table>
 *
 * <p>Each beer ferments from its wort, and is then drawn off young or left to age, as ale always was. Mead goes in already
 * fermented and only ages. Rice Wine from the Fermentation Crock settles in the cask into clear Sake, which then ages too.
 */
public enum Brew implements StringRepresentable {
    ALE(Wort.PALE, false, () -> Brewing.ALE.get(), () -> Brewing.AGED_ALE.get()),
    LAGER(Wort.PALE, true, () -> Brewing.LAGER.get(), () -> Brewing.AGED_LAGER.get()),
    WHEAT_BEER(Wort.WHEAT, false, () -> Brewing.WHEAT_BEER.get(), () -> Brewing.AGED_WHEAT_BEER.get()),
    PORTER(Wort.DARK, false, () -> Brewing.PORTER.get(), () -> Brewing.AGED_PORTER.get()),
    DARK_LAGER(Wort.DARK, true, () -> Brewing.DARK_LAGER.get(), () -> Brewing.AGED_DARK_LAGER.get()),
    STOUT(Wort.BLACK, false, () -> Brewing.STOUT.get(), () -> Brewing.AGED_STOUT.get()),
    BLACK_LAGER(Wort.BLACK, true, () -> Brewing.BLACK_LAGER.get(), () -> Brewing.AGED_BLACK_LAGER.get()),
    MEAD(null, false, () -> Brewing.MEAD.get(), () -> Brewing.AGED_MEAD.get()),
    SAKE(null, false, () -> SakeBrewing.SAKE.get(), () -> SakeBrewing.AGED_SAKE.get());

    public static final Codec<Brew> CODEC = StringRepresentable.fromEnum(Brew::values);

    @Nullable
    private final Wort wort;
    private final boolean lager;
    private final Supplier<Item> young;
    private final Supplier<Item> aged;

    Brew(@Nullable Wort wort, boolean lager, Supplier<Item> young, Supplier<Item> aged) {
        this.wort = wort;
        this.lager = lager;
        this.young = young;
        this.aged = aged;
    }

    /** The wort it ferments from, or null for mead and sake. */
    @Nullable
    public Wort wort() {
        return wort;
    }

    /** Whether it's a beer, fermented from wort in the cask. */
    public boolean isBeer() {
        return wort != null;
    }

    /** Whether it's a lager, fermented with Lager Yeast: lagers only ferment and age somewhere cold. */
    public boolean isLager() {
        return lager;
    }

    /** What a glass bottle draws off once it's ready, before it has aged. */
    public Item young() {
        return young.get();
    }

    /** What a glass bottle draws off once it has aged. */
    public Item aged() {
        return aged.get();
    }

    /** The ale a wort ferments into with Brewer's Yeast, or with none pitched at all. */
    public static Brew ale(Wort wort) {
        return switch (wort) {
            case PALE -> ALE;
            case WHEAT -> WHEAT_BEER;
            case DARK -> PORTER;
            case BLACK -> STOUT;
        };
    }

    /** The lager this beer's wort ferments into with Lager Yeast, or null if there's none (wheat beer, mead, sake). */
    @Nullable
    public Brew lagered() {
        return switch (this) {
            case ALE, LAGER -> LAGER;
            case PORTER, DARK_LAGER -> DARK_LAGER;
            case STOUT, BLACK_LAGER -> BLACK_LAGER;
            default -> null;
        };
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
