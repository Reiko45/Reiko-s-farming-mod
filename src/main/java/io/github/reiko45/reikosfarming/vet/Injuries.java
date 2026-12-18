package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Injuries and how farm animals get over them (see {@link Vet}).
 *
 * <ul>
 *   <li><b>Wounds.</b> A bite, blow, arrow or blast ({@code reikosfarming:wounds_animals}) of {@value #WOUNDING_DAMAGE} damage or
 *       more that doesn't kill a farm animal leaves it wounded. An open wound sours its mood, may fester (it falls sick twice as
 *       easily) and keeps it from healing. It closes by itself after {@code woundHealTime} ticks; a Bandage dresses it, which
 *       heals {@value #BANDAGE_HEALING} health at once, stops it festering, lets the animal heal again and closes it four times
 *       sooner.</li>
 *   <li><b>Lameness.</b> A fall of {@value #LAMING_FALL} damage or more lames it: it limps (moves three tenths slower) and is
 *       out of sorts until it mends, after {@code lameHealTime} ticks. A Splint, set at a Vet Bench, eases the limp and the
 *       mood and mends it four times sooner.</li>
 *   <li><b>Healing.</b> A farm animal that isn't hungry, sick or nursing an open wound heals by itself: one health (half a
 *       heart) every {@code animalHealTime} ticks.</li>
 *   <li><b>Prevention.</b> A vaccinated animal doesn't fall sick, and a dewormed one picks up no worms, for a few days.</li>
 * </ul>
 *
 * <p>Every {@value #CHECK_INTERVAL} ticks each animal is looked in on (between animal care's looks): wounds and legs mend, it
 * heals a little, and what the client shows is brought up to date.
 */
public final class Injuries {
    public static final int CHECK_INTERVAL = AnimalCare.CHECK_INTERVAL;
    /** How hard a bite, blow, arrow or blast has to hit a farm animal to wound it. */
    public static final float WOUNDING_DAMAGE = 2.0F;
    /** How much damage a fall has to do to lame one: a fall of five blocks or so. */
    public static final float LAMING_FALL = 2.0F;
    /** What dressing a wound heals at once. */
    public static final float BANDAGE_HEALING = 4.0F;
    /** How much an open wound, or a lame leg, sours an animal's mood. */
    public static final float MOOD_WOUND = -15.0F;
    public static final float MOOD_LAME = -15.0F;
    /** How much a dressed wound, or a leg in a splint, still does. */
    public static final float MOOD_TREATED = -5.0F;
    /** How much more easily an animal with an open wound falls sick. */
    public static final double WOUND_SICKNESS = 2.0;
    /** How much slower a lame animal moves, and one with its leg in a splint. */
    public static final double LIMP = -0.3;
    public static final double SPLINTED_LIMP = -0.15;
    /** How many times sooner a dressed wound or a splinted leg mends. */
    public static final int TREATED_MENDING = 4;

    private static final ResourceLocation LAME_SLOWNESS = ReikosFarming.id("lame");

    private Injuries() {
    }

    // ---- settings

    /** Whether farm animals get wounded and go lame. Needs animal care. */
    public static boolean enabled() {
        return AnimalCare.enabled() && (Config.SPEC.isLoaded() ? Config.ANIMAL_INJURIES.get() : Config.ANIMAL_INJURIES.getDefault());
    }

    // ---- reading an animal's record

    /** {@code animal}'s vet record. On the client it holds only what the server sends (see {@link VetRecord}). */
    public static VetRecord record(Animal animal) {
        return animal.getData(Vet.RECORD);
    }

    public static boolean isWounded(Animal animal) {
        return enabled() && AnimalCare.isCaredFor(animal) && record(animal).isWounded();
    }

    /** Whether {@code animal} has a wound that isn't dressed: it festers and keeps the animal from healing. */
    public static boolean hasOpenWound(Animal animal) {
        return isWounded(animal) && !record(animal).bandaged;
    }

    public static boolean isLame(Animal animal) {
        return enabled() && AnimalCare.isCaredFor(animal) && record(animal).isLame();
    }

    /** Whether {@code animal} is lame and its leg not yet set. */
    public static boolean needsSplint(Animal animal) {
        return isLame(animal) && !record(animal).splinted;
    }

    /** Whether a vaccine still keeps {@code animal} from falling sick. */
    public static boolean isVaccinated(Animal animal) {
        return AnimalCare.enabled() && AnimalCare.isCaredFor(animal) && record(animal).isVaccinated(animal.level().getGameTime());
    }

    /** Whether a dewormer still keeps worms off {@code animal}. */
    public static boolean isDewormed(Animal animal) {
        return AnimalCare.enabled() && AnimalCare.isCaredFor(animal) && record(animal).isDewormed(animal.level().getGameTime());
    }

    /** Ticks until {@code animal}'s wound closes by itself, as things stand; 0 if it has none. */
    public static long woundMendsIn(Animal animal) {
        VetRecord record = record(animal);
        if (!isWounded(animal)) {
            return 0L;
        }
        return Math.max(0L, record.woundedAt + Vet.woundHealTime() / (record.bandaged ? TREATED_MENDING : 1) - animal.level().getGameTime());
    }

    /** Ticks until {@code animal}'s lame leg mends, as things stand; 0 if it isn't lame. */
    public static long legMendsIn(Animal animal) {
        VetRecord record = record(animal);
        if (!isLame(animal)) {
            return 0L;
        }
        return Math.max(0L, record.lameAt + Vet.lameHealTime() / (record.splinted ? TREATED_MENDING : 1) - animal.level().getGameTime());
    }

    /** Ticks a vaccine still keeps {@code animal} well; 0 if it isn't vaccinated. */
    public static long vaccinatedFor(Animal animal) {
        return isVaccinated(animal) ? record(animal).vaccinatedUntil - animal.level().getGameTime() : 0L;
    }

    /** Ticks a dewormer still keeps worms off {@code animal}; 0 if it isn't dewormed. */
    public static long dewormedFor(Animal animal) {
        return isDewormed(animal) ? record(animal).dewormedUntil - animal.level().getGameTime() : 0L;
    }

    // ---- what injuries do (see AnimalCare)

    /** How much {@code animal}'s wound and lame leg move the mood it drifts towards. */
    public static float moodShift(Animal animal) {
        float shift = 0.0F;
        if (isWounded(animal)) {
            shift += record(animal).bandaged ? MOOD_TREATED : MOOD_WOUND;
        }
        if (isLame(animal)) {
            shift += record(animal).splinted ? MOOD_TREATED : MOOD_LAME;
        }
        return shift;
    }

    /** What {@code animal}'s record does to its chance of falling sick: none while vaccinated, twice with an open wound. */
    public static double sicknessFactor(Animal animal) {
        if (isVaccinated(animal)) {
            return 0.0;
        }
        return hasOpenWound(animal) ? WOUND_SICKNESS : 1.0;
    }

    /** Adds why {@code animal}'s record makes it feel the way it does to its status. */
    public static void addReasons(Animal animal, List<Component> reasons) {
        if (isWounded(animal)) {
            reasons.add(Component.translatable(record(animal).bandaged ? "care.reikosfarming.reason.wound_dressed"
                    : "care.reikosfarming.reason.wound"));
        }
        if (isLame(animal)) {
            reasons.add(Component.translatable(record(animal).splinted ? "care.reikosfarming.reason.splinted"
                    : "care.reikosfarming.reason.lame"));
        }
        if (isVaccinated(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.vaccinated"));
        }
        if (isDewormed(animal)) {
            reasons.add(Component.translatable("care.reikosfarming.reason.dewormed"));
        }
    }

    // ---- injuring and treating

    /** Wounds {@code animal} (a new wound on a dressed one takes the dressing off). Returns whether it could be wounded. */
    public static boolean wound(Animal animal) {
        if (!enabled() || !AnimalCare.isCaredFor(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.woundedAt = animal.level().getGameTime();
        record.bandaged = false;
        changed(animal, record);
        return true;
    }

    /** Lames {@code animal}, or lames it again. Returns whether it could be lamed. */
    public static boolean lame(Animal animal) {
        if (!enabled() || !AnimalCare.isCaredFor(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.lameAt = animal.level().getGameTime();
        record.splinted = false;
        updateLimp(animal, record);
        changed(animal, record);
        return true;
    }

    /** Dresses {@code animal}'s wound: it heals {@value #BANDAGE_HEALING} at once. Returns false if it has no open wound. */
    public static boolean bandage(Animal animal) {
        if (!hasOpenWound(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.bandaged = true;
        animal.heal(BANDAGE_HEALING);
        changed(animal, record);
        return true;
    }

    /** Sets {@code animal}'s lame leg in a splint. Returns false if it isn't lame, or its leg is set already. */
    public static boolean splint(Animal animal) {
        if (!needsSplint(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.splinted = true;
        updateLimp(animal, record);
        changed(animal, record);
        return true;
    }

    /** Doses {@code animal} with a dewormer: no worms for {@code dewormerTime} ticks. Returns false if it's dewormed already. */
    public static boolean deworm(Animal animal) {
        if (!AnimalCare.enabled() || !AnimalCare.isCaredFor(animal) || isDewormed(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.dewormedUntil = animal.level().getGameTime() + Vet.dewormerTime();
        record.worms = false;
        changed(animal, record);
        return true;
    }

    /** Vaccinates {@code animal}: it won't fall sick for {@code vaccineTime} ticks. Returns false if it's vaccinated already. */
    public static boolean vaccinate(Animal animal) {
        if (!AnimalCare.enabled() || !AnimalCare.isCaredFor(animal) || isVaccinated(animal)) {
            return false;
        }
        VetRecord record = record(animal);
        record.vaccinatedUntil = animal.level().getGameTime() + Vet.vaccineTime();
        changed(animal, record);
        return true;
    }

    /** Takes {@code animal}'s wound and lame leg away, as if they'd mended. */
    public static void mend(Animal animal) {
        VetRecord record = record(animal);
        record.woundedAt = VetRecord.NEVER;
        record.bandaged = false;
        record.lameAt = VetRecord.NEVER;
        record.splinted = false;
        updateLimp(animal, record);
        changed(animal, record);
    }

    /** Has {@code animal}'s wound and lame leg come about {@code ticks} sooner, as if that much time had gone by (for tests and commands). */
    public static void backdate(Animal animal, long ticks) {
        VetRecord record = record(animal);
        if (record.isWounded()) {
            record.woundedAt -= ticks;
        }
        if (record.isLame()) {
            record.lameAt -= ticks;
        }
    }

    /** Brings what the client knows of {@code animal}'s ticks and worms up to date, after one was treated. */
    public static void refresh(Animal animal) {
        VetRecord record = record(animal);
        record.ticks = Ticks.hasTicks(animal);
        record.worms = RotationalGrazing.hasWorms(animal);
        changed(animal, record);
    }

    // ---- looking in on each animal

    /** Looks in on every farm animal every {@value #CHECK_INTERVAL} ticks, a quarter of the way between animal care's looks. */
    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if ((entity.tickCount + entity.getId() + CHECK_INTERVAL / 4) % CHECK_INTERVAL != 0 || !(entity.level() instanceof ServerLevel level)
                || !(entity instanceof Animal animal) || !animal.isAlive() || !AnimalCare.isCaredFor(animal) || !AnimalCare.enabled()) {
            return;
        }
        checkOn(level, animal);
    }

    /**
     * One look in on {@code animal}: a wound or lame leg that's had its time mends, it heals a little if it's fed and well, and
     * what the client shows is brought up to date.
     */
    public static void checkOn(ServerLevel level, Animal animal) {
        VetRecord record = record(animal);
        long now = level.getGameTime();
        record.ticks = Ticks.hasTicks(animal);
        record.worms = RotationalGrazing.hasWorms(animal);

        if (!enabled()) {
            // Injuries turned off: whatever it had is gone.
            if (record.isWounded() || record.isLame()) {
                mend(animal);
            }
            record.mending = 0;
            changed(animal, record);
            return;
        }
        if (record.isWounded() && (now < record.woundedAt
                || now - record.woundedAt >= Vet.woundHealTime() / (record.bandaged ? TREATED_MENDING : 1))) {
            record.woundedAt = VetRecord.NEVER;
            record.bandaged = false;
        }
        if (record.isLame() && (now < record.lameAt
                || now - record.lameAt >= Vet.lameHealTime() / (record.splinted ? TREATED_MENDING : 1))) {
            record.lameAt = VetRecord.NEVER;
            record.splinted = false;
        }
        updateLimp(animal, record);

        int healTime = Vet.healTime();
        if (healTime > 0 && animal.getHealth() < animal.getMaxHealth() && canHeal(animal)) {
            record.mending += CHECK_INTERVAL;
            if (record.mending >= healTime) {
                record.mending = 0;
                animal.heal(1.0F);
                if (animal.getRandom().nextInt(3) == 0) {
                    level.sendParticles(ParticleTypes.HEART, animal.getX(), animal.getY() + animal.getBbHeight(), animal.getZ(), 1,
                            0.2, 0.1, 0.2, 0.0);
                }
            }
        } else {
            record.mending = 0;
        }
        changed(animal, record);
    }

    /** Whether {@code animal} is well enough to heal by itself: not hungry, not sick, and no open wound. */
    public static boolean canHeal(Animal animal) {
        return AnimalCare.state(animal).fullness() >= AnimalCare.HUNGRY && !AnimalCare.isSick(animal) && !hasOpenWound(animal);
    }

    /** A hard enough bite, blow, arrow or blast wounds a farm animal, and a hard enough fall lames it. */
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || !(entity instanceof Animal animal) || !enabled() || !AnimalCare.isCaredFor(animal)
                || animal.isDeadOrDying()) {
            return;
        }
        injure(animal, event.getSource(), event.getNewDamage());
    }

    /** Wounds or lames {@code animal} if {@code damage} from {@code source} is enough to. Returns whether it did. */
    public static boolean injure(Animal animal, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FALL)) {
            return damage >= LAMING_FALL && lame(animal);
        }
        return source.is(Vet.WOUNDING) && damage >= WOUNDING_DAMAGE && wound(animal);
    }

    // ---- keeping things up to date

    /** Slows a lame animal down (less with its leg in a splint), and lets it move freely again once it's mended. */
    private static void updateLimp(Animal animal, VetRecord record) {
        AttributeInstance speed = animal.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (record.isLame() && enabled()) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(LAME_SLOWNESS, record.splinted ? SPLINTED_LIMP : LIMP,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else if (speed.hasModifier(LAME_SLOWNESS)) {
            speed.removeModifier(LAME_SLOWNESS);
        }
    }

    /** Tells the client, if what it shows changed. */
    static void changed(Animal animal, VetRecord record) {
        if (animal.level().isClientSide()) {
            return;
        }
        int view = record.view();
        if (view != record.syncedView || record.vaccinatedUntil != record.syncedVaccine || record.dewormedUntil != record.syncedDewormer) {
            record.syncedView = view;
            record.syncedVaccine = record.vaccinatedUntil;
            record.syncedDewormer = record.dewormedUntil;
            animal.syncData(Vet.RECORD);
        }
    }
}
