package io.github.reiko45.reikosfarming.livestock;

import io.github.reiko45.reikosfarming.breed.Mohair;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.yak.YakEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.horse.Llama;

/**
 * Grazing: what a feed does for a grown animal besides breeding. A sheared sheep grows its wool back
 * (as it does when it eats grass), a milked dairy sheep or goat has milk again (and a shorn Angora its coat), a shorn llama or yak grows its fleece back, a
 * cow resting after a Milking Machine milked her is ready again, and a farm animal that isn't well fed
 * gets a meal (see {@link AnimalCare}). Feed from a Feeding Trough or by hand counts, so a pen with a
 * trough keeps its sheep woolly, its goats and cows in milk and every animal fed without any grass. A sick
 * animal still eats, but its wool, fleece and milk wait until it's better.
 */
public final class Grazing {
    private Grazing() {
    }

    /** Whether a feed would give {@code animal} back its wool, fleece or milk, or fill it up. */
    public static boolean needsGrazing(Animal animal) {
        if (!animal.isAlive() || animal.isBaby()) {
            return false;
        }
        return regrows(animal) || AnimalCare.wantsFeeding(animal);
    }

    /** Whether a feed would give {@code animal} back its wool, fleece or milk. */
    private static boolean regrows(Animal animal) {
        if (AnimalCare.isSick(animal)) {
            return false;
        }
        if (animal instanceof Sheep sheep) {
            return sheep.isSheared() || io.github.reiko45.reikosfarming.dairysheep.SheepMilking.needsGrazing(sheep);
        }
        if (animal instanceof Goat goat) {
            return !GoatMilking.hasMilk(goat) || Mohair.needsRegrowing(goat);
        }
        if (animal instanceof Llama llama && LlamaFleece.isFleecy(llama)) {
            return !LlamaFleece.hasFleece(llama);
        }
        if (animal instanceof YakEntity yak && yak.isShorn()) {
            return true;
        }
        if (animal instanceof io.github.reiko45.reikosfarming.alpaca.AlpacaEntity alpaca && alpaca.isShorn()) {
            return true;
        }
        if (animal instanceof Camel camel) {
            return Camels.needsGrazing(camel);
        }
        return MilkingParlor.isResting(animal);
    }

    /**
     * Lets {@code animal} graze: gives it back its wool, fleece or milk, and a meal if it wasn't well fed. Returns false,
     * changing nothing, if it needed none of that.
     */
    public static boolean graze(Animal animal) {
        if (!needsGrazing(animal)) {
            return false;
        }
        if (regrows(animal)) {
            if (animal instanceof Sheep sheep) {
                sheep.ate(); // what eating grass does: the wool grows back (and a dairy sheep's milk comes back)
            } else if (animal instanceof Goat goat) {
                GoatMilking.refill(goat);
                Mohair.regrow(goat); // a shorn Angora's coat grows back too
            } else if (animal instanceof Llama llama && LlamaFleece.isFleecy(llama)) {
                LlamaFleece.regrow(llama);
            } else if (animal instanceof Camel camel) {
                Camels.graze(camel);
            } else if (animal instanceof io.github.reiko45.reikosfarming.alpaca.AlpacaEntity alpaca) {
                alpaca.regrowFleece();
            } else {
                if (animal instanceof YakEntity yak) {
                    yak.regrowFiber();
                }
                MilkingParlor.refill(animal);
            }
        }
        AnimalCare.feed(animal, AnimalCare.MEAL);
        return true;
    }
}
