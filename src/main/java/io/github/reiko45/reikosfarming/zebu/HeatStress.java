package io.github.reiko45.reikosfarming.zebu;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;

/**
 * Cattle in the heat. Somewhere hot (a desert, savanna or badlands: see {@link Yaks#climate}), out in the sun by day with no shade
 * and no water to stand in, a cow suffers: it's unhappy until it finds shade (anything over its head), cools off in water, or the
 * sun goes down ({@code cattleHeatStress}).
 *
 * <p>The cattle of the hot lands never feel it: the humped zebu (Brahman, Gir, Nelore) and the great-horned Ankole-Watusi are happy
 * in the heat, as is the fat-tailed Awassi sheep (see {@link Breeds#heatTolerant}). They're tropical cattle, though, and feel the
 * cold where it snows. Cows that spawn somewhere hot are of these breeds, and cows anywhere else never are
 * ({@link Breeds#rollFor(net.minecraft.world.entity.animal.Animal, net.minecraft.world.level.LevelReader)}), so a farm in the savanna starts with them and one elsewhere has to bring them home.
 */
public final class HeatStress {
    /** What being out in the sun somewhere hot does to an ordinary cow's mood. */
    public static final float MOOD_HEAT_STRESS = -15.0F;
    /** What the heat does for a breed at home in it. */
    public static final float MOOD_AT_HOME = 10.0F;
    /** What the cold (where it snows) does to tropical cattle. */
    public static final float MOOD_COLD = -15.0F;

    private HeatStress() {
    }

    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.CATTLE_HEAT_STRESS.get() : Config.CATTLE_HEAT_STRESS.getDefault();
    }

    /** Whether {@code animal} is out in the sun: day, nothing over its head, and not standing in water. */
    public static boolean inTheSun(Level level, Animal animal) {
        return level.isDay() && !animal.isInWater() && level.canSeeSky(animal.blockPosition().above());
    }

    /** What the heat (or the cold) does to {@code animal}'s mood where it is now. */
    public static float moodShift(Level level, Animal animal) {
        if (!feelsTheWeather(animal)) {
            return 0.0F;
        }
        return shift(animal, Yaks.climate(level, animal.blockPosition()), inTheSun(level, animal));
    }

    /**
     * What the heat (or the cold) does to {@code animal}'s mood in {@code climate}, out in the sun or not: an ordinary cow suffers
     * in the sun somewhere hot; a breed at home in the heat is happy there, sun or shade, and tropical cattle are miserable in the
     * snow.
     */
    public static float shift(Animal animal, Yaks.Climate climate, boolean inTheSun) {
        if (Breeds.heatTolerant(animal)) {
            return switch (climate) {
                case HOT -> MOOD_AT_HOME;
                case COLD -> Breeds.feelsTheCold(animal) ? MOOD_COLD : 0.0F;
                case MILD -> 0.0F;
            };
        }
        return animal.getType() == EntityType.COW && climate == Yaks.Climate.HOT && inTheSun && enabled() ? MOOD_HEAT_STRESS : 0.0F;
    }

    /** Whether the heat (or the cold) counts for {@code animal} at all: a cow, or a sheep of a breed at home in the heat. */
    private static boolean feelsTheWeather(Animal animal) {
        return animal.getType() == EntityType.COW || Breeds.heatTolerant(animal);
    }

    /** Why the weather is moving {@code animal}'s mood, for its status. */
    public static void addReasons(Level level, Animal animal, List<Component> reasons) {
        float shift = moodShift(level, animal);
        if (shift == MOOD_HEAT_STRESS && !Breeds.heatTolerant(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.heat_stress"));
        } else if (shift == MOOD_AT_HOME) {
            reasons.add(Component.translatable("care.reikosfarming.reason.at_home_in_heat"));
        } else if (shift == MOOD_COLD) {
            reasons.add(Component.translatable("care.reikosfarming.reason.tropical_cold"));
        }
    }
}
