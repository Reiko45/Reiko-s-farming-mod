package io.github.reiko45.reikosfarming.critter;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;

/** A little hunter runs down the nearest small thing it eats, and that's the end of it. */
public class CatchGoal extends Goal {
    private static final int GIVE_UP_TIME = 400;

    private final PathfinderMob mob;
    private final IntSupplier radius;
    private final BooleanSupplier upForIt;
    private final Predicate<LivingEntity> prey;
    private final Consumer<LivingEntity> caught;
    @Nullable
    private LivingEntity quarry;
    private int ticks;
    private int nextLook;

    /** It looks {@code radius} blocks round for {@code prey} while it's {@code upForIt}. {@code caught} is told of each one it catches. */
    public CatchGoal(PathfinderMob mob, IntSupplier radius, BooleanSupplier upForIt, Predicate<LivingEntity> prey, Consumer<LivingEntity> caught) {
        this.mob = mob;
        this.radius = radius;
        this.upForIt = upForIt;
        this.prey = prey;
        this.caught = caught;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** The nearest it can get to, or null. */
    @Nullable
    private LivingEntity find() {
        int reach = radius.getAsInt();
        List<LivingEntity> near = mob.level().getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(reach, 4.0, reach),
                entity -> entity != mob && entity.isAlive() && prey.test(entity));
        near.sort(Comparator.comparingDouble(mob::distanceToSqr));
        for (LivingEntity one : near.subList(0, Math.min(4, near.size()))) {
            Path way = WayThere.plan(mob, one.blockPosition(), 0);
            if (way != null && way.canReach()) {
                return one;
            }
        }
        return null;
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !mob.onGround() || !upForIt.getAsBoolean()) {
            return false;
        }
        nextLook = reducedTickDelay(30) + mob.getRandom().nextInt(10);
        quarry = find();
        return quarry != null;
    }

    @Override
    public boolean canContinueToUse() {
        return quarry != null && quarry.isAlive() && ticks < GIVE_UP_TIME && upForIt.getAsBoolean() && prey.test(quarry);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public void tick() {
        ticks++;
        if (quarry == null) {
            return;
        }
        mob.getLookControl().setLookAt(quarry, 30.0F, 30.0F);
        double reach = mob.getBbWidth() * 0.5 + quarry.getBbWidth() * 0.5 + 0.6;
        if (mob.distanceToSqr(quarry) <= reach * reach) {
            mob.swing(InteractionHand.MAIN_HAND);
            quarry.hurt(mob.damageSources().mobAttack(mob), quarry.getMaxHealth() * 2.0F);
            if (!quarry.isAlive()) {
                caught.accept(quarry);
                quarry = null;
            }
        } else if (ticks % 8 == 1) {
            mob.getNavigation().moveTo(mob.getNavigation().createPath(quarry, 0), 1.45);
        }
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        quarry = null;
        nextLook = reducedTickDelay(60);
    }
}
