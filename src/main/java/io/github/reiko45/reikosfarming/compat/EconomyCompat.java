package io.github.reiko45.reikosfarming.compat;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Optional;
import net.neoforged.fml.ModList;

/**
 * Optional integration with Reiko's Economy: when it's installed and villagers there trade for money, prices this mod shows (a
 * Market Stall's) are written as cash, at the economy's own rate for an emerald, instead of in emeralds. What's paid is still
 * emeralds.
 *
 * <p>Nothing here refers to the economy's classes at compile time: they're looked up by name the first time they're needed, so
 * the mod loads and works without it. If anything about them doesn't match, prices simply stay in emeralds.
 */
public final class EconomyCompat {
    public static final String MOD_ID = "reikoeconomy";
    private static final String API = "com.reiko.economy.api.EconomyApi";
    private static final String CONFIG = "com.reiko.economy.config.EconomyConfig";

    private static boolean looked;
    private static MethodHandle getApi;
    private static MethodHandle format;
    private static MethodHandle emeraldValue;
    private static MethodHandle villagersUseMoney;

    private EconomyCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }

    /**
     * {@code hundredths} of an emerald written as cash (say "$1.30" when an emerald is worth $10), or nothing when prices are
     * in emeralds: without Reiko's Economy, or when its villagers don't use money.
     */
    public static Optional<String> money(long hundredths) {
        if (!isLoaded() || !lookUp()) {
            return Optional.empty();
        }
        try {
            if (!(boolean) villagersUseMoney.invoke()) {
                return Optional.empty();
            }
            long perEmerald = (long) emeraldValue.invoke();
            long money = Math.round(hundredths * (double) perEmerald / 100.0);
            return Optional.of((String) format.invoke(getApi.invoke(), money));
        } catch (Throwable e) {
            give(e);
            return Optional.empty();
        }
    }

    private static synchronized boolean lookUp() {
        if (!looked) {
            looked = true;
            try {
                MethodHandles.Lookup lookup = MethodHandles.publicLookup();
                Class<?> api = Class.forName(API);
                Class<?> config = Class.forName(CONFIG);
                getApi = lookup.findStatic(api, "get", MethodType.methodType(api));
                format = lookup.findVirtual(api, "format", MethodType.methodType(String.class, long.class));
                emeraldValue = lookup.findStatic(config, "emeraldValue", MethodType.methodType(long.class));
                villagersUseMoney = lookup.findStatic(config, "villagersUseMoney", MethodType.methodType(boolean.class));
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                give(e);
            }
        }
        return format != null;
    }

    /** Stops trying: prices stay in emeralds from now on. */
    private static synchronized void give(Throwable e) {
        if (format != null) {
            ReikosFarming.LOGGER.warn("Couldn't show prices as Reiko's Economy cash, so they stay in emeralds", e);
        }
        format = null;
        looked = true;
    }
}
