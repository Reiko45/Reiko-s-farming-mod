package io.github.reiko45.reikosfarming.savanna;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Round dawn and dusk an animal walks down to its watering hole, finds a place on the bank, and has a long drink. */
public class DrinkGoal extends Goal {
    /** How long a drink takes at least, and at most how much longer, in ticks. */
    public static final int DRINK_TIME = 100;
    public static final int LINGER = 80;
    /** How often it thinks about a drink, and how long it waits when there's none to be had, in ticks. */
    private static final int LOOK_INTERVAL = 40;
    private static final int NO_WATER_WAIT = 400;
    private static final int GIVE_UP_TIME = 1200;

    private final SafariAnimal animal;
    @Nullable
    private WateringHoles.Bank bank;
    private int nextLook;
    private int ticks;
    private int drinking;
    private int thirst;
    private int refused;

    public DrinkGoal(SafariAnimal animal) {
        this.animal = animal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isFree() {
        return !animal.isAsleep() && !animal.isFleeing() && animal.getTarget() == null && !animal.isPassenger() && !animal.isLeashed()
                && !animal.isInLove();
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !animal.isThirsty() || !isFree() || !animal.onGround() && !animal.isInWater()) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL + animal.getRandom().nextInt(LOOK_INTERVAL));
        BlockPos hole = WateringHoles.holeFor(animal);
        bank = hole == null ? null : WateringHoles.bankFor(animal, hole);
        if (bank == null) {
            nextLook = reducedTickDelay(NO_WATER_WAIT);
            if (hole != null && ++refused >= 3) {
                // It can't get to its old watering hole any more: it'll look for another.
                animal.setWateringHole(null);
                refused = 0;
            }
        } else {
            refused = 0;
        }
        return bank != null;
    }

    @Override
    public boolean canContinueToUse() {
        return bank != null && isFree() && ticks < GIVE_UP_TIME && WateringHoles.isOpenWater(animal.level(), bank.water());
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        drinking = 0;
        thirst = DRINK_TIME + animal.getRandom().nextInt(LINGER);
        if (bank != null) {
            animal.getNavigation().moveTo(bank.way(), 1.0);
        }
    }

    @Override
    public void tick() {
        if (bank == null || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        Vec3 water = Vec3.atCenterOf(bank.water()).add(0.0, 0.4, 0.0);
        double reach = animal.getBbWidth() * 0.5 + 1.7;
        double dx = water.x - animal.getX();
        double dz = water.z - animal.getZ();
        if (drinking == 0 && dx * dx + dz * dz > reach * reach) {
            if (animal.getNavigation().isDone()) {
                if (ticks % 20 == 0) {
                    animal.getNavigation().moveTo(bank.stand().getX() + 0.5, bank.stand().getY(), bank.stand().getZ() + 0.5, 1.0);
                }
            }
            return;
        }
        animal.getNavigation().stop();
        animal.getLookControl().setLookAt(water.x, water.y, water.z, 20.0F, 40.0F);
        animal.setYBodyRot(animal.yHeadRot);
        animal.setHeadDown(true);
        drinking++;
        if (drinking % 16 == 0) {
            animal.playSound(SoundEvents.GENERIC_DRINK, 0.6F, animal.isBaby() ? 1.1F : 0.7F);
            level.sendParticles(ParticleTypes.SPLASH, water.x - dx * 0.2, bank.water().getY() + 0.95, water.z - dz * 0.2, 5, 0.12, 0.0, 0.12, 0.0);
        }
        if (drinking >= thirst) {
            animal.drink(level, bank.water());
            bank = null;
        }
    }

    @Override
    public void stop() {
        animal.setHeadDown(false);
        animal.getNavigation().stop();
        bank = null;
    }
}
