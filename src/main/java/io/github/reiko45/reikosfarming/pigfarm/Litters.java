package io.github.reiko45.reikosfarming.pigfarm;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;

/**
 * Litters: pigs have several piglets at a time, and some breeds more babies than one.
 *
 * <ul>
 *   <li>Two pigs that breed have {@code pigLitterMin} to {@code pigLitterMax} piglets (two or three, by default), a piglet more
 *       with a Large White parent, and another if a parent lives at a bedded Pigsty. Never more than {@value #MAX_LITTER}.</li>
 *   <li>Boer goats often have twins (see {@link Breeds#extraBabies}).</li>
 * </ul>
 *
 * <p>Every extra baby goes through its own {@link BabyEntitySpawnEvent}, as if it were bred on its own, so it takes after its
 * parents the same way (its breed, and anything else other listeners give it), and counts in the Farm Ledger.
 */
public final class Litters {
    /** The most babies in one litter. */
    public static final int MAX_LITTER = 6;

    /** True while this class posts the event for an extra baby, so that baby doesn't have a litter of its own. */
    private static boolean addingExtra;

    private Litters() {
    }

    static void register(IEventBus modEventBus) {
        // Last, once the first baby has its breed and any other listener has had its say (or called the birth off).
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Litters::onBabySpawn);
    }

    /** How many babies {@code mother} and {@code father} have this time, the one vanilla breeds among them. */
    public static int litterSize(Animal mother, Animal father, RandomSource random) {
        int size = 1;
        if (PigFarming.isPig(mother) && PigFarming.isPig(father)) {
            int min = Config.SPEC.isLoaded() ? Config.PIG_LITTER_MIN.get() : Config.PIG_LITTER_MIN.getDefault();
            int max = Config.SPEC.isLoaded() ? Config.PIG_LITTER_MAX.get() : Config.PIG_LITTER_MAX.getDefault();
            size = min + (max > min ? random.nextInt(max - min + 1) : 0);
            if (PigFarming.isHoused(mother) || PigFarming.isHoused(father)) {
                size++; // farrowed in a bedded sty
            }
        }
        size += Breeds.extraBabies(Breeds.breed(mother), Breeds.breed(father), random);
        return Math.max(1, Math.min(MAX_LITTER, size));
    }

    /** When two animals have a baby, a litter's worth more come with it. */
    private static void onBabySpawn(BabyEntitySpawnEvent event) {
        if (addingExtra || !(event.getChild() instanceof Animal baby) || !(baby.level() instanceof ServerLevel level)
                || !(event.getParentA() instanceof Animal mother) || !(event.getParentB() instanceof Animal father)) {
            return;
        }
        int extra = litterSize(mother, father, level.getRandom()) - 1;
        for (int i = 0; i < extra; i++) {
            addBaby(level, mother, father);
        }
    }

    /** Breeds one more baby to {@code mother} and {@code father}, next to her. Returns whether one was born. */
    public static boolean addBaby(ServerLevel level, Animal mother, Animal father) {
        AgeableMob more = mother.getBreedOffspring(level, father);
        if (more == null) {
            return false;
        }
        BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(mother, father, more);
        boolean cancelled;
        addingExtra = true;
        try {
            cancelled = NeoForge.EVENT_BUS.post(event).isCanceled();
        } finally {
            addingExtra = false;
        }
        more = event.getChild();
        if (cancelled || more == null) {
            return false;
        }
        RandomSource random = level.getRandom();
        more.setBaby(true);
        more.moveTo(mother.getX() + (random.nextDouble() - 0.5) * 0.6, mother.getY(), mother.getZ() + (random.nextDouble() - 0.5) * 0.6,
                random.nextFloat() * 360.0F, 0.0F);
        level.addFreshEntityWithPassengers(more);
        return true;
    }
}
