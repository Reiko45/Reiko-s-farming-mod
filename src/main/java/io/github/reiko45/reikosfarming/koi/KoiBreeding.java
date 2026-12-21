package io.github.reiko45.reikosfarming.koi;

import io.github.reiko45.reikosfarming.Config;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;

/**
 * What variety a koi fry hatches as, from its parents' varieties.
 *
 * <ul>
 *   <li><b>Two of a variety</b> mostly hatch that variety. A common pair now and then ({@code koiRareChance}, 1 in 12) hatches
 *       its rare sport: Tancho from Kohaku, Ogon from Chagoi, Shusui from Asagi; and a pair of Ogon now and then hatches a
 *       Platinum Ogon.</li>
 *   <li><b>Rare koi don't always breed true</b>: a pair of rare (or legendary) koi hatches the variety they came from a
 *       quarter of the time ({@value #THROWBACK_CHANCE}): Tancho throw back to Kohaku, Ogon to Chagoi, Shusui to Asagi and
 *       Platinum to Ogon.</li>
 *   <li><b>Two varieties</b> hatch one parent's variety or the other's, but a pair that crosses ({@code koiCrossChance}, a
 *       quarter of the time) hatches the crossed variety: Kohaku and Bekko make Sanke, and Sanke and Bekko make Showa.</li>
 * </ul>
 */
public final class KoiBreeding {
    /** The chance a pair of rare koi hatches the variety they were bred from. */
    public static final double THROWBACK_CHANCE = 0.25;

    private static final Map<KoiVariety, KoiVariety> SPORTS = new EnumMap<>(Map.of(
            KoiVariety.KOHAKU, KoiVariety.TANCHO,
            KoiVariety.CHAGOI, KoiVariety.OGON,
            KoiVariety.ASAGI, KoiVariety.SHUSUI,
            KoiVariety.OGON, KoiVariety.PLATINUM));
    private static final Map<KoiVariety, KoiVariety> THROWBACKS = new EnumMap<>(Map.of(
            KoiVariety.TANCHO, KoiVariety.KOHAKU,
            KoiVariety.OGON, KoiVariety.CHAGOI,
            KoiVariety.SHUSUI, KoiVariety.ASAGI,
            KoiVariety.PLATINUM, KoiVariety.OGON));
    private static final List<Cross> CROSSES = List.of(
            new Cross(KoiVariety.KOHAKU, KoiVariety.BEKKO, KoiVariety.SANKE),
            new Cross(KoiVariety.SANKE, KoiVariety.BEKKO, KoiVariety.SHOWA));

    private KoiBreeding() {
    }

    /** A variety a fry might hatch as, and how likely it is. */
    public record Outcome(KoiVariety variety, double chance) {
    }

    /** Two varieties that cross into a third. */
    private record Cross(KoiVariety first, KoiVariety second, KoiVariety result) {
        boolean matches(KoiVariety a, KoiVariety b) {
            return first == a && second == b || first == b && second == a;
        }
    }

    /** The rare variety a pair of {@code variety} now and then hatches, or null if it has none. */
    @Nullable
    public static KoiVariety sport(KoiVariety variety) {
        return SPORTS.get(variety);
    }

    /** The variety a pair of {@code variety} throws back to, or null if it breeds true. */
    @Nullable
    public static KoiVariety throwback(KoiVariety variety) {
        return THROWBACKS.get(variety);
    }

    /** The variety {@code a} and {@code b} cross into, or null if they don't. */
    @Nullable
    public static KoiVariety cross(KoiVariety a, KoiVariety b) {
        return CROSSES.stream().filter(cross -> cross.matches(a, b)).map(Cross::result).findFirst().orElse(null);
    }

    /** Everything a fry of {@code a} and {@code b} might hatch as, with its chance; the chances add up to 1. */
    public static List<Outcome> outcomes(KoiVariety a, KoiVariety b) {
        List<Outcome> outcomes = new ArrayList<>();
        double left = 1.0;
        if (a == b) {
            KoiVariety sport = sport(a);
            if (sport != null) {
                double chance = rareChance();
                outcomes.add(new Outcome(sport, chance));
                left -= chance;
            }
            KoiVariety throwback = throwback(a);
            if (throwback != null && left > 0.0) {
                double chance = Math.min(THROWBACK_CHANCE, left);
                outcomes.add(new Outcome(throwback, chance));
                left -= chance;
            }
            if (left > 0.0) {
                outcomes.add(new Outcome(a, left));
            }
            return outcomes;
        }
        KoiVariety crossed = cross(a, b);
        if (crossed != null) {
            double chance = crossChance();
            outcomes.add(new Outcome(crossed, chance));
            left -= chance;
        }
        if (left > 0.0) {
            outcomes.add(new Outcome(a, left / 2.0));
            outcomes.add(new Outcome(b, left / 2.0));
        }
        return outcomes;
    }

    /** The variety a fry of {@code a} and {@code b} hatches as, at random by {@link #outcomes}. */
    public static KoiVariety child(KoiVariety a, KoiVariety b, RandomSource random) {
        List<Outcome> outcomes = outcomes(a, b);
        double roll = random.nextDouble();
        for (Outcome outcome : outcomes) {
            roll -= outcome.chance();
            if (roll < 0.0) {
                return outcome.variety();
            }
        }
        return outcomes.getLast().variety();
    }

    public static double rareChance() {
        return Config.SPEC.isLoaded() ? Config.KOI_RARE_CHANCE.get() : Config.KOI_RARE_CHANCE.getDefault();
    }

    public static double crossChance() {
        return Config.SPEC.isLoaded() ? Config.KOI_CROSS_CHANCE.get() : Config.KOI_CROSS_CHANCE.getDefault();
    }
}
