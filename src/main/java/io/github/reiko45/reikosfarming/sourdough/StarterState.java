package io.github.reiko45.reikosfarming.sourdough;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.quality.Quality;
import javax.annotation.Nullable;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * How a Sourdough Starter is doing. Kept on the starter's item when its jar is picked up, so it can be carried home (it doesn't
 * get hungrier in a pocket).
 *
 * @param age      ticks since it was last fed. Time runs at a quarter speed somewhere cold.
 * @param feedings how many times it has been fed, the first mixing of flour and water included
 * @param scoops   how many scoops of levain have been taken since it was last fed
 * @param dead     whether it was left unfed too long and went moldy
 * @param vigor    how strong it is: one more for every feed on time, halved each time it's fed after going hungry. A strong
 *                 starter gives bronze, silver and then gold levain (see {@link #levainQuality}).
 */
public record StarterState(int age, int feedings, int scoops, boolean dead, int vigor) {
    /** Flour and water just mixed in a jar: fed once, and rising. */
    public static final StarterState NEW = new StarterState(0, 1, 0, false, 1);
    /** Stops the age short of overflowing, for a starter left for years. */
    private static final int MAX_AGE = Integer.MAX_VALUE / 2;
    /** Vigor stops growing here, well past gold. */
    public static final int MAX_VIGOR = 1000;

    public static final Codec<StarterState> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(0, MAX_AGE).optionalFieldOf("age", 0).forGetter(StarterState::age),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("feedings", 1).forGetter(StarterState::feedings),
            Codec.intRange(0, 64).optionalFieldOf("scoops", 0).forGetter(StarterState::scoops),
            Codec.BOOL.optionalFieldOf("dead", false).forGetter(StarterState::dead),
            // Starters kept before vigor was counted start from how often they had been fed.
            Codec.intRange(0, MAX_VIGOR).optionalFieldOf("vigor").forGetter(state -> java.util.Optional.of(state.vigor()))
    ).apply(instance, (age, feedings, scoops, dead, vigor) -> new StarterState(age, feedings, scoops, dead,
            vigor.orElse(Math.min(feedings, MAX_VIGOR)))));
    public static final StreamCodec<RegistryFriendlyByteBuf, StarterState> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StarterState::age,
            ByteBufCodecs.VAR_INT, StarterState::feedings,
            ByteBufCodecs.VAR_INT, StarterState::scoops,
            ByteBufCodecs.BOOL, StarterState::dead,
            ByteBufCodecs.VAR_INT, StarterState::vigor,
            StarterState::new);

    /** A starter fed {@code feedings} times, all of them on time, so its vigor is the same. */
    public StarterState(int age, int feedings, int scoops, boolean dead) {
        this(age, feedings, scoops, dead, Math.min(feedings, MAX_VIGOR));
    }

    /** How a starter looks in its jar, which is also how it's doing. */
    public enum Look implements StringRepresentable {
        /** Not awake yet: a flat paste of flour and water, still waiting for its wild yeast. */
        NEW,
        /** Fed, and rising. */
        RISING,
        /** Risen, domed and bubbly: a scoop of levain can be taken. */
        RISEN,
        /** Its levain taken: waiting to be fed. */
        SPENT,
        /** Left unfed a day: sunk, with a layer of grey hooch on top. Feeding brings it back. */
        HUNGRY,
        /** Left unfed too long: moldy, and gone for good. */
        DEAD;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    // --- The config's times

    public static int riseTime() {
        return Config.SOURDOUGH_RISE_TIME.get();
    }

    public static int hungryTime() {
        return Config.SOURDOUGH_HUNGRY_TIME.get();
    }

    /** Ticks unfed before it dies, or 0 if it never does. */
    public static long deathTime() {
        return Config.SOURDOUGH_NEGLECT_DAYS.get() * 24000L;
    }

    public static int wakeFeedings() {
        return Config.SOURDOUGH_WAKE_FEEDINGS.get();
    }

    // --- What it is now

    /** Whether its wild yeast has woken: it has been fed enough times. */
    public boolean awake() {
        return feedings >= wakeFeedings();
    }

    /** How many more feeds it takes to wake. */
    public int feedsToWake() {
        return Math.max(0, wakeFeedings() - feedings);
    }

    /** Whether it has been fed often enough to count as established, and gives two scoops a rise. */
    public boolean established() {
        int needed = Config.SOURDOUGH_ESTABLISHED_FEEDINGS.get();
        return needed > 0 && feedings >= needed;
    }

    /** Scoops of levain it gives each time it rises. */
    public int scoopsPerRise() {
        return established() ? 2 : 1;
    }

    public boolean rising() {
        return age < riseTime();
    }

    public boolean hungry() {
        return !dead && age >= hungryTime();
    }

    /** How far it has risen since it was fed, from 0 to 1. */
    public float risen() {
        return Math.min(1.0F, (float) age / riseTime());
    }

    public Look look() {
        if (dead) {
            return Look.DEAD;
        }
        if (hungry()) {
            return Look.HUNGRY;
        }
        if (!awake()) {
            return Look.NEW;
        }
        if (rising()) {
            return Look.RISING;
        }
        return scoops < scoopsPerRise() ? Look.RISEN : Look.SPENT;
    }

    /** Whether it can be fed now: alive, and not still rising from its last feed. */
    public boolean canFeed() {
        return !dead && !rising();
    }

    /** Whether a scoop of levain can be taken now. */
    public boolean canScoop() {
        return look() == Look.RISEN;
    }

    /** Scoops of levain that can be taken now. */
    public int scoopsLeft() {
        return canScoop() ? scoopsPerRise() - scoops : 0;
    }

    /**
     * How good its levain is, from its vigor: bronze from {@code sourdoughBronzeVigor} feeds on time, silver from
     * {@code sourdoughSilverVigor}, gold from {@code sourdoughGoldVigor}. Plain before that (or with the thresholds at 0).
     */
    @Nullable
    public Quality levainQuality() {
        return levainQuality(vigor);
    }

    /** The quality of the levain a starter of {@code vigor} gives. */
    @Nullable
    public static Quality levainQuality(int vigor) {
        if (reaches(vigor, Config.SOURDOUGH_GOLD_VIGOR.get())) {
            return Quality.GOLD;
        }
        if (reaches(vigor, Config.SOURDOUGH_SILVER_VIGOR.get())) {
            return Quality.SILVER;
        }
        if (reaches(vigor, Config.SOURDOUGH_BRONZE_VIGOR.get())) {
            return Quality.BRONZE;
        }
        return null;
    }

    private static boolean reaches(int vigor, int threshold) {
        return threshold > 0 && vigor >= threshold;
    }

    // --- What happens to it

    /**
     * Fed: it starts rising again, and grows stronger; but a starter fed after it went hungry has lost half its vigor. Check
     * {@link #canFeed} first.
     */
    public StarterState fed() {
        int stronger = hungry() ? vigor / 2 : Math.min(MAX_VIGOR, vigor + 1);
        return new StarterState(0, feedings == Integer.MAX_VALUE ? feedings : feedings + 1, 0, false, stronger);
    }

    /** A scoop of levain taken. Check {@link #canScoop} first. */
    public StarterState scooped() {
        return new StarterState(age, feedings, scoops + 1, dead, vigor);
    }

    /** {@code ticks} later; it dies once it has gone unfed too long. */
    public StarterState aged(int ticks) {
        if (dead || ticks <= 0) {
            return this;
        }
        int older = (int) Math.min(MAX_AGE, (long) age + ticks);
        long death = deathTime();
        return new StarterState(older, feedings, scoops, death > 0 && older >= death, vigor);
    }
}
