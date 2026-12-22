package io.github.reiko45.reikosfarming.bigcat;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A lion: the only cat that keeps company. A pride hunts together ({@link #rally}) and shares its kill, and as the sun goes down,
 * and again before it comes up, one of them roars and the others answer. A lion has a mane once he's grown; the older the darker.
 */
public class LionEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("tawny", "golden", "dark");
    public static final double WARN_RANGE = 7.0;
    public static final double CUB_RANGE = 10.0;
    /** How far off the rest of the pride joins in a hunt, or answers a roar. */
    public static final double PRIDE_RANGE = 32.0;
    /** How far from the others one strays. */
    private static final double SPREAD = 14.0;
    private static final float ROAR_VOLUME = 4.0F;

    /** Which roar of the day it last gave (two a day), and when it's due to answer another's, as a game time, or 0. */
    private long lastRoar = Long.MIN_VALUE;
    private long answerAt;

    public LionEntity(EntityType<? extends LionEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(40.0, 0.26, 9.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(9, new KeepWithPrideGoal());
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CUB_RANGE;
    }

    @Override
    public boolean huntsLargePrey() {
        return true;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return false;
    }

    /** Whether he's grown a mane. */
    public boolean hasMane() {
        return isMale() && !isBaby();
    }

    // --- The pride

    /** The rest of its pride: every lion within {@value #PRIDE_RANGE} blocks. */
    public List<LionEntity> pride() {
        return family().stream().filter(LionEntity.class::isInstance).map(LionEntity.class::cast).toList();
    }

    /** It has found {@code quarry}, and the rest of the pride that's up and hungry goes after it too. */
    @Override
    protected void rally(LivingEntity quarry) {
        for (LionEntity other : pride()) {
            if (other.prey() == null && other.hunts()) {
                other.goAfter(quarry);
            }
        }
    }

    /** What one kills, they all eat. */
    @Override
    protected void shareKill(Vec3 pos) {
        super.shareKill(pos);
        pride().forEach(other -> other.callToKill(pos));
    }

    // --- Roaring

    /** Which roar it's time for, counted from the world's first, or -1: as the sun goes down, and before it comes up. */
    public static long roarTime(Level level) {
        long day = Math.floorDiv(level.getDayTime(), 24000L);
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time >= 12000 && time < 14500 ? day * 2 : time >= 21500 && time < 23500 ? day * 2 + 1 : -1L;
    }

    /** It roars, for miles around to hear, and the others of its pride answer one by one. */
    public void roar() {
        lastRoar = roarTime(level());
        answerAt = 0;
        call(BigCats.LION_ROAR.get(), ROAR_VOLUME);
        int wait = 35;
        for (LionEntity other : pride()) {
            if (!other.isBaby() && !other.isAsleep() && other.lastRoar != other.roarNow() && other.answerAt == 0) {
                other.answerAt = level().getGameTime() + wait + random.nextInt(20);
                wait += 35;
            }
        }
    }

    private long roarNow() {
        return roarTime(level());
    }

    /** Whether it has roared, or answered another's roar, since the sun last went down or was about to come up. */
    public boolean hasRoared() {
        return lastRoar != Long.MIN_VALUE && lastRoar == roarNow();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || isBaby() || isAsleep() || prey() != null) {
            return;
        }
        long now = level().getGameTime();
        boolean due = roarNow() >= 0 && roarNow() != lastRoar;
        if (answerAt > 0 && now >= answerAt || due && answerAt == 0 && random.nextInt(600) == 0) {
            roar();
        }
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        int roll = random.nextInt(10);
        return roll < 5 ? "tawny" : roll < 8 ? "golden" : "dark";
    }

    /** A pride is led by a male, and the rest are nearly all lionesses. */
    @Override
    protected boolean isMaleInGroup(int index) {
        return index == 0 || random.nextInt(6) == 0;
    }

    @Override
    protected int litter() {
        return 3;
    }

    @Nullable
    @Override
    protected SoundEvent getAwakeSound() {
        return BigCats.LION_AMBIENT.get();
    }

    /** Lions keep together. */
    private final class KeepWithPrideGoal extends Goal {
        @Nullable
        private LionEntity friend;
        private int nextLook;
        private int repath;

        KeepWithPrideGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(40));
            friend = pride().stream().filter(other -> !other.isBaby() && other.getId() < getId())
                    .min(Comparator.comparingInt(LionEntity::getId)).orElse(null);
            return friend != null && distanceToSqr(friend) > SPREAD * SPREAD;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && distanceToSqr(friend) > 5.0 * 5.0 && !getNavigation().isStuck();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (friend != null && --repath <= 0) {
                repath = adjustedTickDelay(20);
                getNavigation().moveTo(friend, 1.0);
            }
        }

        @Override
        public void stop() {
            friend = null;
            getNavigation().stop();
        }
    }
}
