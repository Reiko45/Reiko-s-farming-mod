package io.github.reiko45.reikosfarming.koi;

import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;

/**
 * The colour varieties of koi, from the common ones traders sell to the rare ones you breed for (see {@link KoiBreeding}).
 *
 * <ul>
 *   <li>Common: Chagoi (bronze-brown), Kohaku (white with red), Bekko (white with black spots) and Asagi (blue-grey netted
 *       scales over red sides).</li>
 *   <li>Uncommon, from crossing two varieties: Sanke (Kohaku's red with Bekko's black) and Showa (black with red and white).</li>
 *   <li>Rare, from a pair of one variety now and then: Tancho (pure white with one red crown), Ogon (metallic gold) and Shusui
 *       (scaleless blue over red).</li>
 *   <li>Legendary: Platinum Ogon, now and then from a pair of Ogon.</li>
 * </ul>
 *
 * <p>Rarer koi sell for more at a Market Stall ({@link Rarity#priceFactor}).
 */
public enum KoiVariety implements StringRepresentable {
    CHAGOI(Rarity.COMMON),
    KOHAKU(Rarity.COMMON),
    BEKKO(Rarity.COMMON),
    ASAGI(Rarity.COMMON),
    SANKE(Rarity.UNCOMMON),
    SHOWA(Rarity.UNCOMMON),
    TANCHO(Rarity.RARE),
    OGON(Rarity.RARE),
    SHUSUI(Rarity.RARE),
    PLATINUM(Rarity.LEGENDARY);

    /** The varieties traders sell, and that koi from a spawn egg or a trader's bucket come in. */
    public static final List<KoiVariety> COMMON = List.of(CHAGOI, KOHAKU, BEKKO, ASAGI);

    private final Rarity rarity;

    KoiVariety(Rarity rarity) {
        this.rarity = rarity;
    }

    public Rarity rarity() {
        return rarity;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Its name, such as "Tancho". */
    public MutableComponent displayName() {
        return Component.translatable("koi.reikosfarming.variety." + getSerializedName());
    }

    /** The variety called {@code name}, or null if there's none. */
    @Nullable
    public static KoiVariety byName(String name) {
        for (KoiVariety variety : values()) {
            if (variety.getSerializedName().equals(name)) {
                return variety;
            }
        }
        return null;
    }

    /** A common variety, at random. */
    public static KoiVariety randomCommon(RandomSource random) {
        return COMMON.get(random.nextInt(COMMON.size()));
    }

    /** How rare a variety is, and so what it fetches at market. */
    public enum Rarity {
        COMMON(1.0, ChatFormatting.WHITE),
        UNCOMMON(3.0, ChatFormatting.YELLOW),
        RARE(8.0, ChatFormatting.AQUA),
        LEGENDARY(20.0, ChatFormatting.LIGHT_PURPLE);

        private final double priceFactor;
        private final ChatFormatting color;

        Rarity(double priceFactor, ChatFormatting color) {
            this.priceFactor = priceFactor;
            this.color = color;
        }

        /** How many times a common koi's price a koi this rare fetches at market. */
        public double priceFactor() {
            return priceFactor;
        }

        public ChatFormatting color() {
            return color;
        }

        /** Its name, such as "Rare", in its colour. */
        public MutableComponent displayName() {
            return Component.translatable("koi.reikosfarming.rarity." + name().toLowerCase(Locale.ROOT)).withStyle(color);
        }
    }
}
