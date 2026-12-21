package io.github.reiko45.reikosfarming.swan;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * A grown swan seeing trouble off the young pond birds round it. It goes for:
 *
 * <ul>
 *   <li>whatever a call duck's alarm sent it after ({@link SwanEntity#answerAlarm});</li>
 *   <li>a predator ({@link Swans#isPredator}: a fox, wolf or wild cat) within {@code swanGuardRadius} blocks of it that is near a
 *       duckling, gosling or cygnet, or near the swan itself;</li>
 *   <li>anything, a player too, that has just hurt one of the young pond birds within {@code swanGuardRadius} blocks, or the
 *       swan itself.</li>
 * </ul>
 *
 * <p>It arches its wings and hisses (busking), charges, and strikes with its wings, falling back a little after each blow, until
 * the trouble is dead or well away.
 */
public class SwanGuardGoal extends Goal {
    /** Ticks between looks round for trouble. */
    private static final int SCAN_INTERVAL = 10;
    /** How near a young pond bird a predator has to come to be trouble, in blocks. */
    public static final double NEAR_YOUNG = 8.0;
    /** How near the swan itself a predator has to come to be trouble, in blocks. */
    public static final double NEAR_SWAN = 6.0;
    /** How long ago something can have hurt a young one (or the swan) for the swan to still go after it, in ticks. */
    public static final int HURT_MEMORY = 100;
    /** How long it keeps after something that isn't a predator (a player who hurt a cygnet, say), in ticks. */
    private static final int GRUDGE_TICKS = 200;
    /** How fast it charges, as a share of its own speed. */
    private static final double CHARGE_SPEED = 1.5;
    /** Ticks between strikes of the wings. */
    private static final int STRIKE_INTERVAL = 20;
    /** Ticks it falls back after a strike before it comes on again. */
    private static final int FALL_BACK_TICKS = 12;

    private final SwanEntity swan;
    @Nullable
    private LivingEntity trouble;
    private int scanCooldown;
    private int hissCooldown;
    private int strikeCooldown;
    private int fallBackTicks;
    private int repathTicks;
    private int ticks;

    public SwanGuardGoal(SwanEntity swan) {
        this.swan = swan;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (swan.isBaby() || swan.isPassenger() || Swans.guardRadius() <= 0) {
            return false;
        }
        if (scanCooldown > 0) {
            scanCooldown--;
            return false;
        }
        scanCooldown = reducedTickDelay(SCAN_INTERVAL);
        trouble = findTrouble(swan);
        return trouble != null;
    }

    /** What {@code swan} would go for just now (see the class notes), or null. */
    @Nullable
    public static LivingEntity findTrouble(SwanEntity swan) {
        LivingEntity alarm = swan.alarmTarget();
        if (alarm != null && canGoAfter(alarm)) {
            return alarm;
        }
        double radius = Swans.guardRadius();
        List<Animal> young = Swans.youngPondBirdsNear(swan, radius);
        // Whatever has just hurt a young one, or the swan itself.
        LivingEntity attacker = recentAttacker(swan, swan);
        if (attacker != null) {
            return attacker;
        }
        for (Animal bird : young) {
            attacker = recentAttacker(bird, swan);
            if (attacker != null) {
                return attacker;
            }
        }
        // A predator near a young one, or near the swan.
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity predator : swan.level().getEntitiesOfClass(LivingEntity.class, swan.getBoundingBox().inflate(radius, 4.0, radius),
                Swans::isPredator)) {
            double distance = predator.distanceToSqr(swan);
            if (distance > radius * radius || distance >= best) {
                continue;
            }
            boolean threatening = distance <= NEAR_SWAN * NEAR_SWAN
                    || young.stream().anyMatch(bird -> bird.distanceToSqr(predator) <= NEAR_YOUNG * NEAR_YOUNG);
            if (threatening) {
                best = distance;
                nearest = predator;
            }
        }
        return nearest;
    }

    /** What hurt {@code victim} in the last {@value #HURT_MEMORY} ticks, if {@code swan} may go after it and it's near, or null. */
    @Nullable
    private static LivingEntity recentAttacker(LivingEntity victim, SwanEntity swan) {
        LivingEntity attacker = victim.getLastHurtByMob();
        if (attacker == null || attacker == swan || attacker instanceof SwanEntity || !canGoAfter(attacker)
                || victim.tickCount - victim.getLastHurtByMobTimestamp() > HURT_MEMORY) {
            return null;
        }
        double reach = Swans.guardRadius() + 4.0;
        return attacker.distanceToSqr(swan) <= reach * reach ? attacker : null;
    }

    /** Whether a swan may go after {@code entity}: it's alive, and not a player in creative or spectator mode. */
    private static boolean canGoAfter(LivingEntity entity) {
        return entity.isAlive() && !entity.isRemoved() && !(entity instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    @Override
    public boolean canContinueToUse() {
        if (trouble == null || !canGoAfter(trouble)) {
            return false;
        }
        if (!Swans.isPredator(trouble) && ticks > GRUDGE_TICKS) {
            return false; // it's made its point
        }
        double reach = Math.max(Swans.guardRadius(), trouble == swan.alarmTarget() ? Swans.alarmRadius() : 0) + 8.0;
        return swan.distanceToSqr(trouble) <= reach * reach;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        hissCooldown = 0;
        strikeCooldown = STRIKE_INTERVAL / 2;
        fallBackTicks = 0;
        repathTicks = 0;
        swan.setGuarding(true);
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = trouble;
        if (target == null) {
            return;
        }
        swan.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (--hissCooldown <= 0) {
            swan.playSound(Swans.SWAN_HISS.get(), 1.2F, swan.getVoicePitch());
            hissCooldown = 40 + swan.getRandom().nextInt(40);
        }
        if (strikeCooldown > 0) {
            strikeCooldown--;
        }
        if (fallBackTicks > 0) {
            fallBackTicks--;
            return;
        }
        if (swan.isWithinMeleeAttackRange(target) && swan.hasLineOfSight(target)) {
            if (strikeCooldown <= 0) {
                swan.strike(target);
                strikeCooldown = STRIKE_INTERVAL;
                fallBackTicks = FALL_BACK_TICKS;
                fallBack(target);
            }
        } else if (--repathTicks <= 0 || swan.getNavigation().isDone()) {
            swan.getNavigation().moveTo(target, CHARGE_SPEED);
            repathTicks = 10;
        }
    }

    /** Backs off a few blocks from {@code target}. */
    private void fallBack(LivingEntity target) {
        Vec3 away = DefaultRandomPos.getPosAway(swan, 3, 2, target.position());
        if (away != null) {
            swan.getNavigation().moveTo(away.x, away.y, away.z, CHARGE_SPEED);
        } else {
            swan.getNavigation().stop();
        }
    }

    @Override
    public void stop() {
        trouble = null;
        swan.setGuarding(false);
        swan.getNavigation().stop();
    }

    /** What it's seeing off just now, or null. */
    @Nullable
    public LivingEntity trouble() {
        return trouble;
    }
}
