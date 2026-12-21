package io.github.reiko45.reikosfarming.ranch;

import io.github.reiko45.reikosfarming.elk.BigDeerEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The game of the dry plains, mule deer and pronghorn: wary wild animals living in herds, won over by hand like the other deer.
 * See {@link RangeGame}.
 *
 * <ul>
 *   <li>A wild one keeps away from anyone within its {@link #shyDistance() shy distance} without its food in hand, but half as
 *       far the day it's had its salt at a Salt Lick.</li>
 *   <li>Hurt, it bolts, and so does every one of its kind within {@link #herdAlarm()} ({@link RangeFleeGoal}).</li>
 * </ul>
 */
public abstract class RangeGameEntity extends BigDeerEntity {
    /** How long a bolt lasts once the herd takes fright, in ticks. */
    public static final int BOLT_TIME = 100;

    /** Until when (game time) it runs with the herd, and from where. */
    private long boltUntil;
    @Nullable
    private Vec3 boltFrom;

    protected RangeGameEntity(EntityType<? extends RangeGameEntity> type, Level level) {
        super(type, level);
    }

    /** How far off a wild one notices someone coming, in blocks. */
    public abstract float shyDistance();

    /** How far round a frightened one the herd takes fright with it, in blocks. */
    public abstract double herdAlarm();

    // ---- shyness

    /**
     * Whether this wild one keeps away from {@code entity}: someone who isn't holding food for it (or flying round in creative),
     * and, the day it's had its salt, only once they're within half its shy distance.
     */
    public boolean scares(LivingEntity entity) {
        if (isTame() || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) || entity instanceof Player player && holdsFood(player)) {
            return false;
        }
        if (RangeGame.saltedToday(this)) {
            float near = shyDistance() * RangeGame.SALTED_SHYNESS;
            return distanceToSqr(entity) < near * near;
        }
        return true;
    }

    private boolean holdsFood(Player player) {
        return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
    }

    /** Where the nearest person scaring this wild one is, or null if nobody is. */
    @Nullable
    public Vec3 scaredOf() {
        if (isTame()) {
            return null;
        }
        Player player = level().getNearestPlayer(this, shyDistance());
        return player != null && scares(player) ? player.position() : null;
    }

    // ---- the herd

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (boltFrom != null && !isBolting()) {
            boltFrom = null;
        }
    }

    /** Hurt, it bolts, and so does the herd round it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            bolt(attacker.position());
            alarmHerd(attacker.position());
        }
        return hurt;
    }

    /** Sets every free one of its kind within {@link #herdAlarm()} blocks running from {@code from}. Returns how many bolted. */
    public int alarmHerd(Vec3 from) {
        List<RangeGameEntity> herd = level().getEntitiesOfClass(RangeGameEntity.class, getBoundingBox().inflate(herdAlarm()),
                other -> other != this && other.getType() == getType() && other.isAlive() && !other.isPassenger());
        for (RangeGameEntity other : herd) {
            other.bolt(from);
        }
        return herd.size();
    }

    /** Sets it running from {@code from} for {@value #BOLT_TIME} ticks. */
    public void bolt(Vec3 from) {
        boltFrom = from;
        boltUntil = level().getGameTime() + BOLT_TIME;
    }

    /** Whether it's running with its herd from something that frightened one of them. */
    public boolean isBolting() {
        return boltFrom != null && level().getGameTime() < boltUntil;
    }

    /** Where the herd is running from, while it bolts; null when it doesn't. */
    @Nullable
    public Vec3 boltingFrom() {
        return isBolting() ? boltFrom : null;
    }
}
