package io.github.reiko45.reikosfarming.genetics;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.herd.HerdBooks;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Animal genetics: every farm animal (those in {@code reikosfarming:cared_for}) carries genes, stars from 0 to
 * {@value Genes#MAX} in each {@link AnimalTrait}, and passes them on to its young, so a farmer who keeps breeding from their
 * best animals builds a better herd over the generations.
 *
 * <ul>
 *   <li><b>Where genes come from.</b> An animal that spawns in the world (or from a spawn egg) has a few stars here and
 *       there: most traits none or one, now and then two, rarely three. Animals already in a world from before get theirs
 *       the same way the first time they're loaded. A young one takes each trait from one parent or the other, at random,
 *       and then may be a star better ({@code geneImproveChance}, more when both parents are happy) or, less often, a star
 *       worse. So breeding the best to the best, and keeping the best of their young, raises a line star by star.</li>
 *   <li><b>Yield</b>: each star is a {@value #YIELD_PER_STAR_PERCENT}% chance of more: an extra egg when a hen (or duck,
 *       goose, turkey, quail...) lays, an extra wool, fiber or hair at a shearing, or a pail of milk a quality step
 *       richer.</li>
 *   <li><b>Hardiness</b>: each star makes it {@value #HARDINESS_PER_STAR_PERCENT}% less likely to fall sick.</li>
 *   <li><b>Growth</b>: each star makes its young grow up a fifth faster (twice as fast at five stars).</li>
 *   <li><b>Temper</b>: each star lifts the mood it settles at by {@value #TEMPER_PER_STAR}, so it's happier with the same
 *       care (and gives more for it).</li>
 * </ul>
 *
 * <p>An animal with no stars does just what it would without genetics. A young one also remembers its parents and its
 * generation ({@link Lineage}), which the Herd Book shows. All of it can be turned off ({@code animalGenetics}): then
 * genes do nothing, though animals keep them.
 */
public final class Genetics {
    // ---- tuning

    /** The chance of a little more, for each star of Yield. */
    public static final double YIELD_PER_STAR = 0.1;
    static final int YIELD_PER_STAR_PERCENT = 10;
    /** How much less likely to fall sick, for each star of Hardiness. */
    public static final double HARDINESS_PER_STAR = 0.15;
    static final int HARDINESS_PER_STAR_PERCENT = 15;
    /** The chance each {@value #GROWTH_INTERVAL} ticks a young one gets an extra second of growing up, for each star of Growth. */
    public static final double GROWTH_PER_STAR = 0.2;
    /** How much higher the mood it settles at, for each star of Temper. */
    public static final float TEMPER_PER_STAR = 2.0F;
    /** How often a young one's growing up is sped along, in ticks. */
    public static final int GROWTH_INTERVAL = 20;
    /** The chance a young one comes out a star worse than the parent it takes a trait from. */
    public static final double WORSEN_CHANCE = 0.1;
    /** How much likelier a young one is to come out a star better when both its parents are happy. */
    public static final double HAPPY_PARENTS_BONUS = 0.1;

    // ---- registry entries

    /** An animal's genes. Saved with it; the client never needs them (the Herd Book is sent what it shows). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Genes>> GENES =
            ModRegistries.ATTACHMENT_TYPES.register("genes", () -> AttachmentType.builder(() -> Genes.NONE).serialize(Genes.CODEC).build());

    /** An animal's parents, generation and birthday. Saved with it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Lineage>> LINEAGE =
            ModRegistries.ATTACHMENT_TYPES.register("lineage", () -> AttachmentType.builder(() -> Lineage.FOUNDER).serialize(Lineage.CODEC).build());

    private Genetics() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Genetics::onFinalizeSpawn);
        NeoForge.EVENT_BUS.addListener(Genetics::onEntityJoinLevel);
        // Late, so it sees the baby other listeners may have swapped in (and the breed Breeds gave it).
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Genetics::onBabySpawn);
        NeoForge.EVENT_BUS.addListener(Genetics::onEntityTick);
    }

    // ---- an animal's genes

    /** Whether genes do anything. */
    public static boolean enabled() {
        return Config.SPEC.isLoaded() ? Config.ANIMAL_GENETICS.get() : Config.ANIMAL_GENETICS.getDefault();
    }

    /** Whether {@code entity} is a farm animal, which carries genes. */
    public static boolean carriesGenes(Entity entity) {
        return AnimalCare.isCaredFor(entity);
    }

    /** {@code animal}'s genes as they count: none when genetics is turned off. */
    public static Genes genes(Animal animal) {
        return enabled() ? storedGenes(animal) : Genes.NONE;
    }

    /** {@code animal}'s genes, whether or not they count right now. */
    public static Genes storedGenes(Animal animal) {
        Genes genes = animal.getExistingDataOrNull(GENES);
        return genes == null ? Genes.NONE : genes;
    }

    public static void setGenes(Animal animal, Genes genes) {
        animal.setData(GENES, genes);
    }

    /** Where {@code animal} came from: {@link Lineage#FOUNDER} if its parents aren't known. */
    public static Lineage lineage(Animal animal) {
        Lineage lineage = animal.getExistingDataOrNull(LINEAGE);
        return lineage == null ? Lineage.FOUNDER : lineage;
    }

    /** Genes for an animal found in the world: most traits none or one star, now and then two, rarely three. */
    public static Genes roll(RandomSource random) {
        Genes genes = Genes.NONE;
        for (AnimalTrait trait : AnimalTrait.values()) {
            int roll = random.nextInt(20);
            genes = genes.with(trait, roll < 8 ? 0 : roll < 16 ? 1 : roll < 19 ? 2 : 3);
        }
        return genes;
    }

    /**
     * A young one's genes, from its parents': each trait one parent's or the other's, then perhaps a star better (more
     * likely if they were both {@code happy}) or a star worse.
     */
    public static Genes inherit(Genes a, Genes b, boolean happy, RandomSource random) {
        double better = improveChance() + (happy ? HAPPY_PARENTS_BONUS : 0.0);
        Genes genes = Genes.NONE;
        for (AnimalTrait trait : AnimalTrait.values()) {
            int stars = random.nextBoolean() ? a.stars(trait) : b.stars(trait);
            double roll = random.nextDouble();
            if (roll < better) {
                stars++;
            } else if (roll < better + WORSEN_CHANCE) {
                stars--;
            }
            genes = genes.with(trait, stars);
        }
        return genes;
    }

    private static double improveChance() {
        return Config.SPEC.isLoaded() ? Config.GENE_IMPROVE_CHANCE.get() : Config.GENE_IMPROVE_CHANCE.getDefault();
    }

    // ---- where genes come from

    /** A farm animal spawning in the world (or from a spawn egg or a command) has a few stars. */
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        MobSpawnType type = event.getSpawnType();
        if (type == MobSpawnType.BREEDING || type == MobSpawnType.CONVERSION || !(event.getEntity() instanceof Animal animal)
                || !carriesGenes(animal)) {
            return; // (a chick hatching from an egg, or a young one born, gets its genes elsewhere)
        }
        setGenes(animal, roll(animal.getRandom()));
    }

    /**
     * A farm animal from before genetics was in the mod gets its genes the first time it's loaded. Any other that joins the
     * world without them (hatched from an egg, or made by some other mod) has none.
     */
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal) || animal.hasData(GENES)
                || !carriesGenes(animal)) {
            return;
        }
        setGenes(animal, event.loadedFromDisk() ? roll(animal.getRandom()) : Genes.NONE);
    }

    /** A young one takes after its parents, and remembers them (and is entered in their Herd Book, if they're in one). */
    public static void onBabySpawn(BabyEntitySpawnEvent event) {
        AgeableMob child = event.getChild();
        if (!(child instanceof Animal baby) || !(baby.level() instanceof ServerLevel level) || !carriesGenes(baby)) {
            return;
        }
        Animal parentA = event.getParentA() instanceof Animal animal ? animal : null;
        Animal parentB = event.getParentB() instanceof Animal animal ? animal : null;
        Genes a = parentA != null ? storedGenes(parentA) : Genes.NONE;
        Genes b = parentB != null ? storedGenes(parentB) : a;
        boolean happy = isHappy(parentA) && isHappy(parentB);
        setGenes(baby, inherit(a, b, happy, baby.getRandom()));
        int generation = Math.max(parentA != null ? lineage(parentA).generation() : 1, parentB != null ? lineage(parentB).generation() : 1) + 1;
        baby.setData(LINEAGE, new Lineage(uuidOf(parentA), uuidOf(parentB), generation, FarmLedger.today(level)));
        HerdBooks.onBorn(level, baby, parentA, parentB);
    }

    /** Whether {@code parent} is happy and well (gives more than the usual): its young are likelier to come out better. */
    private static boolean isHappy(@Nullable Animal parent) {
        if (parent == null) {
            return false;
        }
        AnimalCare.Produce produce = AnimalCare.produce(parent);
        return produce == AnimalCare.Produce.GOOD || produce == AnimalCare.Produce.BEST;
    }

    private static Optional<UUID> uuidOf(@Nullable Animal animal) {
        return animal == null ? Optional.empty() : Optional.of(animal.getUUID());
    }

    // ---- what genes do

    /** Young ones with stars in Growth grow up faster. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Animal animal) || (animal.tickCount + animal.getId()) % GROWTH_INTERVAL != 0
                || animal.level().isClientSide() || !animal.isBaby() || !animal.isAlive()) {
            return;
        }
        growUp(animal, animal.getRandom().nextDouble());
    }

    /** Speeds {@code baby} along a second if {@code roll} (from 0 to 1) falls within its Growth. Returns whether it did. */
    public static boolean growUp(Animal baby, double roll) {
        int growth = genes(baby).growth();
        if (growth <= 0 || !baby.isBaby() || roll >= growth * GROWTH_PER_STAR) {
            return false;
        }
        baby.ageUp(GROWTH_INTERVAL / 20);
        return true;
    }

    /** How many more {@code animal} gives this time for its Yield: one, a star's worth of the time, else none. */
    public static int extraYield(Animal animal) {
        int yield = genes(animal).yield();
        return yield > 0 && animal.getRandom().nextDouble() < yield * YIELD_PER_STAR ? 1 : 0;
    }

    /** Whether this pail of {@code animal}'s milk comes out a quality step richer for its Yield. */
    public static boolean richerMilk(Animal animal) {
        return extraYield(animal) > 0;
    }

    /** How many times the usual chance {@code animal} has of falling sick, for its Hardiness. */
    public static double sicknessFactor(Animal animal) {
        return Math.max(0.0, 1.0 - genes(animal).hardiness() * HARDINESS_PER_STAR);
    }

    /** How much higher the mood {@code animal} settles at, for its Temper. */
    public static float moodShift(Animal animal) {
        return genes(animal).temper() * TEMPER_PER_STAR;
    }
}
