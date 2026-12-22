package io.github.reiko45.reikosfarming.market;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.bakeshop.Customers;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import io.github.reiko45.reikosfarming.compat.EconomyCompat;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import java.util.Locale;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/**
 * Prices at a Market Stall, all in hundredths of an emerald.
 *
 * <ul>
 *   <li><b>What things are worth</b> ({@link #fairValue}): food is worth {@code marketPricePerPoint} (1.5) for every point of
 *       hunger and saturation it fills, and things that aren't food what data map {@code reikosfarming:market_value} says (for
 *       food with an entry there, whichever is more). Bronze is worth half as much again, silver twice as much and gold three
 *       times. Bread gone stale on the stall is worth what Stale Bread is. A Bucket of Koi is worth more the rarer its koi.</li>
 *   <li><b>Who buys</b> ({@link #buyChance}): at the fair price or less, every villager who comes to the stall buys; at a
 *       quarter off or more (a {@link Mood#BARGAIN bargain}) they buy two at once. Dearer than that, fewer do: half at twice
 *       the price, none at three times.</li>
 * </ul>
 */
public final class MarketPrices {
    /** The dearest a stall can ask: 64 emeralds. */
    public static final int MAX_PRICE = 6400;
    /** At this share of the fair price or less, villagers buy two at once. */
    public static final double BARGAIN = 0.75;
    /** At this many times the fair price or more, nobody buys. */
    public static final double TOO_DEAR = 3.0;
    /** The colour of the emerald sign after a price in emeralds. */
    private static final int EMERALD_GREEN = 0x17A84A;

    /** What something that isn't food is worth at market: {@code price} hundredths of an emerald. */
    public record MarketValue(int price) {
        public static final Codec<MarketValue> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.POSITIVE_INT.fieldOf("price").forGetter(MarketValue::price)
        ).apply(instance, MarketValue::new));
    }

    /** How a price looks to the villagers, next to the fair price. */
    public enum Mood {
        /** A quarter off or more: villagers buy two at once. */
        BARGAIN("bargain", 0x2E7D32),
        /** The fair price or a little less: everyone who comes buys. */
        FAIR("fair", 0x404040),
        /** Up to half as much again: most still buy. */
        PRICEY("pricey", 0x8A6D00),
        /** Up to three times: few buy. */
        DEAR("dear", 0xA8501A),
        /** Three times or more: nobody buys. */
        TOO_DEAR("too_dear", 0xB02020);

        private final String key;
        private final int color;

        Mood(String key, int color) {
            this.key = key;
            this.color = color;
        }

        public String key() {
            return key;
        }

        /** The colour a price in this mood is written in, on a stall's screen. */
        public int color() {
            return color;
        }

        public static Mood of(int price, int fair) {
            if (fair <= 0) {
                return TOO_DEAR;
            }
            double ratio = (double) price / fair;
            if (ratio <= MarketPrices.BARGAIN) {
                return BARGAIN;
            }
            if (ratio <= 1.0) {
                return FAIR;
            }
            if (ratio <= 1.5) {
                return PRICEY;
            }
            return ratio < MarketPrices.TOO_DEAR ? DEAR : TOO_DEAR;
        }
    }

    private MarketPrices() {
    }

    private static double pricePerPoint() {
        return Config.SPEC.isLoaded() ? Config.MARKET_PRICE_PER_POINT.get() : Config.MARKET_PRICE_PER_POINT.getDefault();
    }

    /** Whether {@code stack} goes on a Market Stall: anything villagers would buy, food or goods. */
    public static boolean sellable(ItemStack stack) {
        return baseValue(stack) > 0;
    }

    /**
     * What one of {@code stack} is worth to villagers on {@code today}, in hundredths of an emerald: 0 for anything they don't buy.
     */
    public static int fairValue(ItemStack stack, int today) {
        ItemStack sold = Staleness.isStale(stack, today) ? new ItemStack(BreadBoxes.STALE_BREAD.get()) : stack;
        double base = baseValue(sold);
        if (base <= 0) {
            return 0;
        }
        double factor = Customers.qualityFactor(CropQuality.get(sold)) * io.github.reiko45.reikosfarming.beef.BeefGrades.priceFactor(sold)
                * io.github.reiko45.reikosfarming.koi.KoiBucketItem.priceFactor(sold) * io.github.reiko45.reikosfarming.gamefish.GameFish.priceFactor(sold);
        return (int) Math.clamp(Math.round(base * factor), 1, Short.MAX_VALUE);
    }

    /** What a plain one of {@code stack} is worth, before its quality. */
    private static double baseValue(ItemStack stack) {
        if (stack.isEmpty() || stack.is(Market.NOT_MARKET_GOODS)) {
            return 0;
        }
        MarketValue value = stack.getItemHolder().getData(Market.MARKET_VALUE);
        double listed = value == null ? 0 : value.price();
        // A quality crop's food is better than a plain one's, but its quality already sets its price: go by the plain food. The
        // same goes for graded beef.
        FoodProperties food = CropQuality.get(stack) != null || io.github.reiko45.reikosfarming.beef.BeefGrades.get(stack) != null
                ? stack.getItem().components().get(DataComponents.FOOD)
                : stack.get(DataComponents.FOOD);
        double eaten = food != null && food.nutrition() > 0
                ? (food.nutrition() + food.saturation()) * pricePerPoint()
                // A whole cake: all its slices.
                : Customers.hunger(stack) * pricePerPoint();
        // The better of the two: a golden apple is worth its gold, and a crop that's also in a tag of seeds is still food.
        return Math.max(listed, eaten);
    }

    /** How likely a villager is to buy at {@code price}, when it's worth {@code fair}: from 1 at the fair price down to 0. */
    public static double buyChance(int price, int fair) {
        if (fair <= 0 || price <= 0) {
            return 0.0;
        }
        double ratio = (double) price / fair;
        if (ratio <= 1.0) {
            return 1.0;
        }
        return ratio >= TOO_DEAR ? 0.0 : (TOO_DEAR - ratio) / (TOO_DEAR - 1.0);
    }

    /** Whether {@code price} is a bargain for something worth {@code fair}: villagers buy two at once. */
    public static boolean bargain(int price, int fair) {
        return fair > 0 && price > 0 && price <= fair * BARGAIN;
    }

    /**
     * {@code hundredths} of an emerald, as a price: as cash with Reiko's Economy (when its villagers use money), otherwise in
     * emeralds with two decimals and a green emerald sign, such as {@code 0.15◆}.
     */
    public static MutableComponent format(long hundredths) {
        return EconomyCompat.money(hundredths).map(Component::literal).orElseGet(() -> emeralds(hundredths));
    }

    /** {@code hundredths} of an emerald in emeralds, such as {@code 1.25◆}. */
    public static MutableComponent emeralds(long hundredths) {
        long whole = Math.max(0, hundredths);
        return Component.literal(String.format(Locale.ROOT, "%d.%02d", whole / 100, whole % 100))
                .append(Component.literal("◆").withColor(EMERALD_GREEN));
    }

    /** A price written as text without colours, for the tags on a stall. */
    public static String plain(long hundredths) {
        return format(hundredths).getString();
    }
}
