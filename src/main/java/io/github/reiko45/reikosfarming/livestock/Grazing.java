package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Grazing: what a feed does for a grown animal besides breeding. A sheared sheep grows its wool back
 * (as it does when it eats grass), a milked goat has milk again, and a farm animal that isn't well fed
 * gets a meal (see {@link AnimalCare}). Feed from a Feeding Trough or by hand counts, so a pen with a
 * trough keeps its sheep woolly, its goats in milk and every animal fed without any grass. A sick
 * animal still eats, but its wool and milk wait until it's better.
 */
public final class Grazing {
    private Grazing() {
    }

    /** Whether a feed would give {@code animal} back its wool or milk, or fill it up. */
    public static boolean needsGrazing(Animal animal) {
        if (!animal.isAlive() || animal.isBaby()) {
            return false;
        }
        return regrows(animal) || AnimalCare.wantsFeeding(animal);
    }

    /** Whether a feed would give {@code animal} back its wool or milk. */
    private static boolean regrows(Animal animal) {
        if (AnimalCare.isSick(animal)) {
            return false;
        }
        if (animal instanceof Sheep sheep) {
            return sheep.isSheared();
        }
        if (animal instanceof Goat goat) {
            return !GoatMilking.hasMilk(goat);
        }
        return false;
    }

    /**
     * Lets {@code animal} graze: gives it back its wool or milk, and a meal if it wasn't well fed. Returns false,
     * changing nothing, if it needed none of that.
     */
    public static boolean graze(Animal animal) {
        if (!needsGrazing(animal)) {
            return false;
        }
        if (regrows(animal)) {
            if (animal instanceof Sheep sheep) {
                sheep.ate(); // what eating grass does: the wool grows back
            } else if (animal instanceof Goat goat) {
                GoatMilking.refill(goat);
            }
        }
        AnimalCare.feed(animal, AnimalCare.MEAL);
        return true;
    }
}
