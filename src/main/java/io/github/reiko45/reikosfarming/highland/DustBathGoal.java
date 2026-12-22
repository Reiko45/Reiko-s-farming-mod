package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Once a day an animal that likes a {@link DustBathBlock Dust Bath} goes to the nearest one with dust in it, gets in and rolls about:
 * a chinchilla by night, a farm bird by day. What comes of it is up to {@link Highlands#bathed}.
 */
public class DustBathGoal extends Goal {
    /** Where it goes among a farm bird's goals: after panic, breeding and food in a hand, before wandering. */
    public static final int PRIORITY = 4;
    /** One look round in this many (goal) ticks. */
    public static final int LOOK_CHANCE = 50;
    /** How far off it knows of one, in blocks. */
    public static final int REACH = 14;
    /** How long a bath takes, in ticks. */
    public static final int BATH_TIME = 90;
    private static final int GIVE_UP = 500;

    private final Animal animal;
    @Nullable
    private BlockPos bath;
    private int ticks;
    private int bathing;

    public DustBathGoal(Animal animal) {
        this.animal = animal;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isTime() {
        return animal instanceof ChinchillaEntity chinchilla ? chinchilla.isOut() && !chinchilla.isAsleep() && !chinchilla.isFleeing()
                : animal.level().isDay();
    }

    @Override
    public boolean canUse() {
        if (!(animal.level() instanceof ServerLevel level) || animal.getRandom().nextInt(reducedTickDelay(LOOK_CHANCE)) != 0 || !isTime()
                || animal.isPassenger() || animal.isLeashed() || animal.isInLove() || !animal.onGround() || Highlands.bathedToday(animal)) {
            return false;
        }
        bath = Highlands.nearestBath(level, animal.blockPosition(), REACH);
        if (bath == null) {
            return false;
        }
        Path way = WayThere.plan(animal, bath, 1);
        return way != null && way.canReach();
    }

    @Override
    public boolean canContinueToUse() {
        return bath != null && ticks < GIVE_UP && isTime() && !Highlands.bathedToday(animal) && DustBathBlock.hasDust(animal.level().getBlockState(bath));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        bathing = 0;
        walk();
    }

    private void walk() {
        if (bath != null) {
            animal.getNavigation().moveTo(bath.getX() + 0.5, bath.getY(), bath.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public void tick() {
        if (bath == null || Highlands.bathedToday(animal) || !(animal.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        Vec3 middle = Vec3.atBottomCenterOf(bath).add(0.0, 1.0 / 16.0, 0.0);
        Vec3 to = middle.subtract(animal.position());
        if (bathing == 0 && (to.horizontalDistanceSqr() > 0.09 || Math.abs(to.y) > 0.5)) {
            if (to.horizontalDistanceSqr() < 4.0 && animal.getNavigation().isDone()) {
                animal.getMoveControl().setWantedPosition(middle.x, middle.y, middle.z, 1.0);
            } else if (ticks % 20 == 0) {
                walk();
            }
            return;
        }
        if (bathing++ == 0) {
            animal.getNavigation().stop();
            if (animal instanceof ChinchillaEntity chinchilla) {
                chinchilla.setBathing(true);
            }
        }
        animal.setDeltaMovement(to.x * 0.2, animal.getDeltaMovement().y, to.z * 0.2);
        // Round and round it goes.
        animal.setYRot(animal.getYRot() + 18.0F);
        animal.yBodyRot = animal.getYRot();
        if (bathing % 6 == 0) {
            DustBathBlock.puff(level, bath);
        }
        if (bathing % 18 == 1) {
            animal.playSound(Highlands.DUST_BATH_SOUND.get(), 0.6F, 0.9F + animal.getRandom().nextFloat() * 0.2F);
        }
        if (bathing >= BATH_TIME) {
            DustBathBlock.use(level, bath);
            Highlands.bathed(animal);
        }
    }

    @Override
    public void stop() {
        if (animal instanceof ChinchillaEntity chinchilla) {
            chinchilla.setBathing(false);
        }
        bath = null;
        animal.getNavigation().stop();
    }
}
