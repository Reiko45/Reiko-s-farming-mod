package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A cheetah: long legs, a small head, and two black lines running down from its eyes.
 *
 * <ul>
 *   <li>It hunts by day and sleeps at night. It creeps up to within {@value #SPRINT_DISTANCE} blocks and then nothing on four legs
 *       can outrun it, for {@value #SPRINT_TIME} ticks. After that it's done in, and lies about panting for a good while.</li>
 *   <li>It only takes on what it can manage: gazelles, warthogs, and the young of bigger game.</li>
 *   <li>It likes to look the country over from the top of a Termite Mound ({@link LookoutGoal}), and sees much further from up
 *       there.</li>
 *   <li>It's no fighter. It keeps clear of people, lions, leopards and hyenas, chirps like a bird, and purrs.</li>
 * </ul>
 */
public class CheetahEntity extends BigCatEntity {
    /** The king cheetah's blotches run together into stripes: one in twenty. */
    public static final List<String> COATS = List.of("golden", "pale", "king");
    public static final int KING_IN = 20;
    public static final double SPRINT_DISTANCE = 16.0;
    public static final int SPRINT_TIME = 110;
    public static final double SPRINT_SPEED = 2.7;
    public static final int PANT_TIME = 1200;
    /** How far it keeps from lions, leopards, hyenas and the like. */
    public static final float RIVAL_RANGE = 12.0F;
    /** The widest prey it takes on, unless it's young. */
    private static final float WIDEST = 0.95F;
    /** How far off it goes to a Termite Mound, how much further it sees from up there, and how long it stays, in ticks. */
    public static final int LOOKOUT_SEARCH = 12;
    public static final int LOOKOUT_BONUS = 12;
    public static final int LOOKOUT_TIME = 500;

    private static final EntityDataAccessor<Boolean> DATA_SPRINTING = SynchedEntityData.defineId(CheetahEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_PANTING = SynchedEntityData.defineId(CheetahEntity.class, EntityDataSerializers.BOOLEAN);

    /** How often it has climbed up for a look round. Not saved. */
    private int lookouts;
    /** Client side: how far it is into a gallop, and into panting. */
    private final Ease sprint = new Ease(0.2F);
    private final Ease pant = new Ease(0.05F);

    public CheetahEntity(EntityType<? extends CheetahEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(22.0, 0.27, 7.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(4, new AvoidEntityGoal<>(this, BigCatEntity.class, RIVAL_RANGE, 1.1, 1.5, CheetahEntity::isRival));
        goalSelector.addGoal(8, new LookoutGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPRINTING, false);
        builder.define(DATA_PANTING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    /** It never faces anyone down: it's gone before they see it. */
    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return true;
    }

    /** Whether {@code one} is another hunter it steers clear of, up and about. */
    public static boolean isRival(LivingEntity one) {
        return one instanceof BigCatEntity other && !(other instanceof CheetahEntity) && !other.isBaby() && !other.isAsleep();
    }

    // --- The hunt

    /** It's a day hunter, unlike the rest. */
    @Override
    protected boolean isUpAndAbout() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time < 12500 || time >= 23000;
    }

    @Override
    protected boolean fancies(LivingEntity one) {
        return one.isBaby() || one.getBbWidth() <= WIDEST;
    }

    @Override
    protected double rushDistance() {
        return SPRINT_DISTANCE;
    }

    @Override
    protected int rushTime() {
        return SPRINT_TIME;
    }

    @Override
    protected double rushSpeed() {
        return SPRINT_SPEED;
    }

    @Override
    protected int windedTime() {
        return PANT_TIME;
    }

    @Override
    protected boolean isSpentByRunning() {
        return true;
    }

    @Override
    protected int huntRadius() {
        return super.huntRadius() + (isOnLookout() ? LOOKOUT_BONUS : 0);
    }

    @Override
    protected SoundEvent getRushSound() {
        return Plains.CHEETAH_CHIRP.get();
    }

    @Override
    protected void rushed() {
        entityData.set(DATA_SPRINTING, true);
    }

    @Override
    protected void huntOver() {
        entityData.set(DATA_SPRINTING, false);
    }

    /** Whether it's at full stretch after something. Works on the client too. */
    public boolean isAtFullStretch() {
        return entityData.get(DATA_SPRINTING);
    }

    /** Whether it's getting its breath back. Works on the client too. */
    public boolean isPanting() {
        return entityData.get(DATA_PANTING);
    }

    // --- Its lookout

    /** Whether it's standing on top of a Termite Mound. */
    public boolean isOnLookout() {
        return onGround() && level().getBlockState(getOnPos()).is(Plains.TERMITE_MOUND);
    }

    /** How often it has climbed up for a look round. Not saved. */
    public int lookouts() {
        return lookouts;
    }

    /** The top of the nearest Termite Mound it could jump up on, or null. */
    @Nullable
    public BlockPos findLookout() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-LOOKOUT_SEARCH, -3, -LOOKOUT_SEARCH), at.offset(LOOKOUT_SEARCH, 5, LOOKOUT_SEARCH))) {
            if (level().getBlockState(pos).is(Plains.TERMITE_MOUND) && level().getBlockState(pos.above()).isAir() && level().getBlockState(pos.above(2)).isAir()
                    && (best == null || pos.distSqr(at) < best.distSqr(at))) {
                best = pos.immutable();
            }
        }
        return best;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            sprint.tick(isAtFullStretch());
            pant.tick(isPanting());
        } else {
            entityData.set(DATA_PANTING, isWinded() && !isFleeing() && !isAsleep());
        }
    }

    /** How far into a gallop it is, 0 to 1. Client side. */
    public float getSprint(float partialTick) {
        return sprint.at(partialTick);
    }

    /** How hard it's panting, 0 to 1. Client side. */
    public float getPant(float partialTick) {
        return pant.at(partialTick);
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return random.nextInt(KING_IN) == 0 ? "king" : random.nextInt(4) == 0 ? "pale" : "golden";
    }

    @Override
    protected int litter() {
        return 3;
    }

    @Override
    protected SoundEvent getAwakeSound() {
        return isBaby() || random.nextInt(3) != 0 ? Plains.CHEETAH_CHIRP.get() : Plains.CHEETAH_PURR.get();
    }

    /** By day, with nothing in sight, it climbs a Termite Mound for a look round. */
    private final class LookoutGoal extends Goal {
        /** How hard it jumps for each block it has to get up, and how close to the mound it jumps from. */
        private static final double[] JUMPS = {0.42, 0.46, 0.62, 0.78, 0.9};
        private static final double JUMP_REACH = 1.6;

        @Nullable
        private BlockPos top;
        private int nextLook;
        private int ticks;
        private int up;
        private int tries;

        LookoutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean isFree() {
            return isUpAndAbout() && !isAsleep() && !isFleeing() && !isBaby() && killSpot() == null && prey() == null;
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree() || !onGround()) {
                return false;
            }
            nextLook = reducedTickDelay(300 + random.nextInt(300));
            top = findLookout();
            return top != null;
        }

        @Override
        public boolean canContinueToUse() {
            return top != null && isFree() && ticks < 400 && up < LOOKOUT_TIME && tries < 4 && level().getBlockState(top).is(Plains.TERMITE_MOUND);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            up = 0;
            tries = 0;
        }

        @Override
        public void tick() {
            if (top == null) {
                return;
            }
            Vec3 spot = Vec3.atBottomCenterOf(top.above());
            if (onGround() && getY() > spot.y - 0.4 && isOnLookout()) {
                if (up++ == 0) {
                    lookouts++;
                    getNavigation().stop();
                }
                return;
            }
            ticks++;
            double dx = spot.x - getX();
            double dz = spot.z - getZ();
            double away = Math.sqrt(dx * dx + dz * dz);
            if (!onGround()) {
                // On its way up: once it's high enough, over onto the top.
                if (getY() > spot.y - 0.12) {
                    setDeltaMovement(dx * 0.25, getDeltaMovement().y, dz * 0.25);
                }
                return;
            }
            if (away > JUMP_REACH) {
                if (getNavigation().isDone() && !closeIn(spot) || ticks % 20 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(groundBeside(), 1), 0.9);
                }
                return;
            }
            int rise = Mth.clamp(Mth.ceil(spot.y - getY()), 0, JUMPS.length - 1);
            getNavigation().stop();
            tries++;
            setDeltaMovement(0.0, JUMPS[rise], 0.0);
            hasImpulse = true;
        }

        /** The ground at the foot of the mound. */
        private BlockPos groundBeside() {
            BlockPos foot = top;
            while (level().getBlockState(foot.below()).is(Plains.TERMITE_MOUND)) {
                foot = foot.below();
            }
            return foot;
        }

        @Override
        public void stop() {
            top = null;
            getNavigation().stop();
        }
    }
}
