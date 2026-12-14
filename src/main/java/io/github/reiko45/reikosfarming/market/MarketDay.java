package io.github.reiko45.reikosfarming.market;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breadbox.Staleness;
import net.minecraft.world.level.Level;

/**
 * When the market's on. Every {@code marketDayInterval} days (3) is a market day, counting from the world's first day, which
 * is one. Stalls open on a market day from dawn to dusk, while villagers are up and about.
 */
public final class MarketDay {
    private MarketDay() {
    }

    public static int interval() {
        return Config.SPEC.isLoaded() ? Config.MARKET_DAY_INTERVAL.get() : Config.MARKET_DAY_INTERVAL.getDefault();
    }

    /** Whether {@code day} (the world's day, counted from 0) is a market day. */
    public static boolean isMarketDay(int day) {
        int interval = interval();
        return interval <= 1 || Math.floorMod(day, interval) == 0;
    }

    /** Days from {@code day} to the next market day: 0 when it's market day already. */
    public static int daysUntil(int day) {
        int interval = interval();
        return interval <= 1 ? 0 : Math.floorMod(-day, interval);
    }

    /** Whether stalls in {@code level} are open now: it's a market day, and daytime. */
    public static boolean isOpen(Level level) {
        return isMarketDay(Staleness.today(level)) && level.isDay();
    }
}
