package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.goat.Goat;

/**
 * Grazing: what a feed does for a grown animal besides breeding. A sheared sheep grows its wool back
 * (as it does when it eats grass), and a milked goat has milk again. Feed from a Feeding Trough or by
 * hand counts, so a pen with a trough keeps its sheep woolly and its goats in milk without any grass.
 */
public final class Grazing {
    private Grazing() {
    }

    /** Whether a feed would give {@code animal} back its wool or milk. */
    public static boolean needsGrazing(Animal animal) {
        if (!animal.isAlive() || animal.isBaby()) {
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

    /** Lets {@code animal} graze: gives it back its wool or milk. Returns false, changing nothing, if it needed neither. */
    public static boolean graze(Animal animal) {
        if (!needsGrazing(animal)) {
            return false;
        }
        if (animal instanceof Sheep sheep) {
            sheep.ate(); // what eating grass does: the wool grows back
        } else if (animal instanceof Goat goat) {
            GoatMilking.refill(goat);
        }
        return true;
    }
}
