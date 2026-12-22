package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A gazelle: small, light and quick on its feet, with a dark stripe along its side.
 *
 * <ul>
 *   <li>It sees a hunter from {@value #WATCH_RANGE} blocks off (one creeping up on it from {@value #CREEPER_RANGE}), and doesn't
 *       run straight away. It stots: it springs up and down on the spot on four stiff legs, to show how fit it is ({@link StotGoal}).
 *       Half the time ({@code gazelleStotChance}) the hunter takes the hint and gives up the hunt. If not, the herd's off.</li>
 *   <li>Running, it jumps aside as a hunter strikes ({@link #slips}), {@value #DODGE_CHANCE} of the time. A cheetah's harder to
 *       fool.</li>
 *   <li>It leaps an ordinary fence to get away. It takes a Game Fence to hold it.</li>
 * </ul>
 */
public class GazelleEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("thomsons", "grants", "springbok");
    public static final float SHY_DISTANCE = 12.0F;
    public static final double WATCH_RANGE = 20.0;
    public static final double CREEPER_RANGE = 12.0;
    /** How often it springs up in a stot, how hard, and how long before it does it again, in ticks. */
    public static final int SPRINGS = 5;
    public static final double SPRING = 0.5;
    public static final int STOT_INTERVAL = 1200;
    /** The chance it jumps clear of a hunter that strikes at it on the run, and of a cheetah. */
    public static final float DODGE_CHANCE = 0.45F;
    public static final float CHEETAH_DODGE_CHANCE = 0.2F;

    private static final EntityDataAccessor<Boolean> DATA_STOTTING = SynchedEntityData.defineId(GazelleEntity.class, EntityDataSerializers.BOOLEAN);

    private final FenceLeaper leaper = new FenceLeaper(this);
    private long nextStot;
    /** How often it has stotted, and dodged. Not saved. */
    private int stots;
    private int dodges;

    public GazelleEntity(EntityType<? extends GazelleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new FenceLeapGoal(this, this::fenceLeaper, this::fleeingFrom));
        goalSelector.addGoal(2, new StotGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STOTTING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Plains.GAZELLE_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected double runSpeed() {
        return 1.85;
    }

    @Override
    protected int herdFull() {
        return 10;
    }

    // --- Leaping

    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
    }

    /** Whether it's springing up and down on stiff legs. Works on the client too. */
    public boolean isStotting() {
        return entityData.get(DATA_STOTTING);
    }

    /** How often it has stotted, and jumped clear of a hunter. Not saved. */
    public int stots() {
        return stots;
    }

    public int dodges() {
        return dodges;
    }

    /** The nearest hunter it has its eye on: awake, and in plain sight, or creeping up on it and nearer. Null if there's none. */
    @Nullable
    public SafariAnimal watches() {
        return level().getEntitiesOfClass(SafariAnimal.class, getBoundingBox().inflate(WATCH_RANGE, 6.0, WATCH_RANGE), other -> {
            double range = other.isCrouched() ? CREEPER_RANGE : WATCH_RANGE;
            return other.isHunter() && other.isAlive() && !other.isBaby() && !other.isAsleep() && distanceToSqr(other) <= range * range
                    && hasLineOfSight(other);
        }).stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** On the run, it jumps aside just as {@code hunter} gets to it. */
    @Override
    public boolean slips(SafariAnimal hunter) {
        return isFleeing() && random.nextFloat() < (hunter instanceof CheetahEntity ? CHEETAH_DODGE_CHANCE : DODGE_CHANCE) && dodge(hunter.position());
    }

    /** It jumps aside from something coming at it from {@code from}. Always true. */
    public boolean dodge(Vec3 from) {
        Vec3 line = position().subtract(from).multiply(1.0, 0.0, 1.0);
        Vec3 on = line.lengthSqr() < 1.0E-4 ? getForward().multiply(1.0, 0.0, 1.0).normalize() : line.normalize();
        double side = random.nextBoolean() ? 1.0 : -1.0;
        setDeltaMovement(on.x * 0.2 - on.z * side * 0.5, 0.42, on.z * 0.2 + on.x * side * 0.5);
        hasImpulse = true;
        getNavigation().stop();
        dodges++;
        return true;
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Plains.GAZELLE_BLEAT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.GAZELLE_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Plains.GAZELLE_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.GAZELLE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.GAZELLE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.12F, 1.2F);
    }

    /** It springs up and down where it stands, in full view of whatever's after it. */
    private final class StotGoal extends Goal {
        @Nullable
        private SafariAnimal hunter;
        private int springs;
        private int wait;

        StotGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 10 != 0 || isBaby() || isFleeing() || isLeashed() || !onGround() || level().getGameTime() < nextStot) {
                return false;
            }
            hunter = watches();
            return hunter != null;
        }

        @Override
        public boolean canContinueToUse() {
            return hunter != null && hunter.isAlive() && !isFleeing() && (springs > 0 || !onGround());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            springs = SPRINGS;
            wait = 0;
            stots++;
            getNavigation().stop();
            setHeadDown(false);
            entityData.set(DATA_STOTTING, true);
            playSound(Plains.GAZELLE_SNORT.get(), 1.0F, getVoicePitch());
            // One showing off is enough.
            nextStot = level().getGameTime() + STOT_INTERVAL;
            for (HerdAnimal other : herd()) {
                if (other instanceof GazelleEntity gazelle) {
                    gazelle.nextStot = Math.max(gazelle.nextStot, level().getGameTime() + STOT_INTERVAL / 4);
                }
            }
        }

        @Override
        public void tick() {
            if (hunter == null) {
                return;
            }
            getLookControl().setLookAt(hunter, 30.0F, 30.0F);
            if (onGround() && --wait <= 0 && springs > 0) {
                springs--;
                wait = 3;
                Vec3 off = position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0).normalize().scale(0.06);
                setDeltaMovement(off.x, SPRING, off.z);
                hasImpulse = true;
                playSound(SoundEvents.GOAT_LONG_JUMP, 0.35F, 1.3F);
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_STOTTING, false);
            if (hunter != null && hunter.isAlive() && !isFleeing() && springs == 0) {
                showOff(hunter);
            }
            hunter = null;
        }
    }

    /** It has shown {@code hunter} what it's made of: either that's the hunt off, or the herd's off. Returns whether it worked. */
    public boolean showOff(SafariAnimal hunter) {
        if (random.nextDouble() < Plains.stotChance()) {
            hunter.spotted(position());
            return true;
        }
        alarmHerd(hunter.position());
        return false;
    }
}
