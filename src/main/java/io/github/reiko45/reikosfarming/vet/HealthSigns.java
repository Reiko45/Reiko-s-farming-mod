package io.github.reiko45.reikosfarming.vet;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.care.CareState;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import net.minecraft.world.entity.animal.Animal;

/**
 * What can be seen of a farm animal's health at a glance: how hurt it is, its mood and appetite, and whatever ails it. Read the
 * same way on the server and on the client (which only knows what it's sent: see {@link VetRecord}), so the Vet Bench's board
 * and the Stethoscope show what the server would treat.
 */
public record HealthSigns(float health, float maxHealth, CareState.Mood mood, CareState.Hunger hunger, boolean sick, boolean wounded,
        boolean bandaged, boolean lame, boolean splinted, boolean ticks, boolean worms, boolean vaccinated, boolean dewormed) {

    /** How {@code animal} is doing. */
    public static HealthSigns of(Animal animal) {
        CareState care = AnimalCare.state(animal);
        VetRecord record = Injuries.record(animal);
        boolean caredFor = AnimalCare.enabled() && AnimalCare.isCaredFor(animal);
        boolean client = animal.level().isClientSide();
        boolean ticks = caredFor && (client ? record.hasTicks() : Ticks.hasTicks(animal));
        boolean worms = caredFor && (client ? record.hasWorms() : RotationalGrazing.hasWorms(animal));
        return new HealthSigns(animal.getHealth(), animal.getMaxHealth(),
                caredFor ? care.moodLevel() : CareState.Mood.CONTENT, caredFor ? care.hungerLevel() : CareState.Hunger.FED,
                AnimalCare.isSick(animal), Injuries.isWounded(animal), Injuries.isWounded(animal) && record.isBandaged(),
                Injuries.isLame(animal), Injuries.isLame(animal) && record.isSplinted(), ticks, worms, Injuries.isVaccinated(animal),
                Injuries.isDewormed(animal));
    }

    public boolean hurt() {
        return health < maxHealth;
    }

    public boolean openWound() {
        return wounded && !bandaged;
    }

    public boolean needsSplint() {
        return lame && !splinted;
    }

    public boolean hungry() {
        return hunger == CareState.Hunger.HUNGRY || hunger == CareState.Hunger.STARVING;
    }

    /** Whether something ails it that a vet could see to: sickness, an open wound, a lame leg, ticks or worms. */
    public boolean ailing() {
        return sick || openWound() || needsSplint() || ticks || worms;
    }

    /** How badly it needs seeing to, to put the neediest at the top of the board: 0 when it's in fine fettle. */
    public int need() {
        int need = 0;
        if (sick) {
            need += 100;
        }
        if (openWound()) {
            need += 60;
        } else if (wounded) {
            need += 5;
        }
        if (needsSplint()) {
            need += 50;
        } else if (lame) {
            need += 5;
        }
        if (hunger == CareState.Hunger.STARVING) {
            need += 40;
        } else if (hunger == CareState.Hunger.HUNGRY) {
            need += 15;
        }
        if (worms) {
            need += 30;
        }
        if (ticks) {
            need += 25;
        }
        if (mood == CareState.Mood.UNHAPPY) {
            need += 10;
        }
        if (maxHealth > 0.0F) {
            need += Math.round(40.0F * (1.0F - health / maxHealth));
        }
        return need;
    }
}
