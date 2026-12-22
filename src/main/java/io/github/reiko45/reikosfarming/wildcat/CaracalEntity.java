package io.github.reiko45.reikosfarming.wildcat;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A caracal: a plain, sleek, brick-red cat with a pale belly, black marks down its face and long black tassels on its ears. It knocks birds out
 * of the air, straight up from where it stands ({@code caracalLeapHeight}); and at night that goes for phantoms and vexes over your farm just as
 * well. See {@link WildCats}.
 */
public class CaracalEntity extends SmallCatEntity {
    /** How hard it swats something out of the air, and how near it has to get. */
    public static final float SWAT_DAMAGE = 10.0F;
    public static final double SWAT_REACH = 2.0;
    /** How far off, across the ground, it notices something in the air, and from how near it leaps at it. */
    public static final int SWAT_RANGE = 16;
    private static final double LEAP_FROM = 4.5;
    /** How long it takes a breather after a leap, in ticks. */
    public static final int SWAT_REST = 40;
    private static final double GRAVITY = 0.08;
    private static final List<String> COATS = List.of("red", "sand", "grey");

    private long nextSwat;
    /** How many things it has knocked out of the air. Not saved. */
    private int swats;

    public CaracalEntity(EntityType<? extends CaracalEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.31)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 16.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(2, new SwatGoal());
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Brick red mostly, sandier in dry country, and now and then grey. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(10);
        return roll == 0 ? 2 : roll < 4 ? 1 : 0;
    }

    @Override
    protected TagKey<EntityType<?>> smallGame() {
        return WildCats.CARACAL_PREY;
    }

    @Override
    protected double pounceNear() {
        return 1.6;
    }

    @Override
    protected double pounceFar() {
        return 6.0;
    }

    // --- Swatting things out of the air

    public int swats() {
        return swats;
    }

    /** Whether it'd leap at something in the air just now: grown, awake, and not told to sit. */
    public boolean isWatchingTheSky() {
        return WildCats.caracalLeapHeight() > 0 && !isAsleep() && !isBaby() && !isSitting() && !isFleeing() && !isPassenger() && !isLeashed() && !isInLove()
                && level().getGameTime() >= nextSwat;
    }

    /** The nearest thing over it that wants swatting, or null. */
    @Nullable
    public LivingEntity findFlyer() {
        int high = WildCats.caracalLeapHeight();
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWAT_RANGE, 2.0, SWAT_RANGE).expandTowards(0.0, high, 0.0), this::wantsSwatting)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public boolean wantsSwatting(LivingEntity flyer) {
        return flyer.isAlive() && flyer.getType().is(WildCats.CARACAL_SWATS) && !flyer.isInvulnerable() && !flyer.hasCustomName()
                && !(flyer instanceof OwnableEntity pet && pet.getOwnerUUID() != null) && flyer.getY() - getY() <= WildCats.caracalLeapHeight() + 0.5;
    }

    /** Straight up at {@code flyer}, so as to meet it at the top. */
    public void leapAt(LivingEntity flyer) {
        double rise = Math.max(0.5, flyer.getY(0.3) - getY() - getBbHeight() * 0.5);
        double up = Math.sqrt(2.0 * GRAVITY * Math.min(rise + 0.4, WildCats.caracalLeapHeight() + 0.5));
        double ticks = Math.max(2.0, up / GRAVITY);
        Vec3 there = flyer.position().add(flyer.getDeltaMovement().scale(ticks * 0.5)).subtract(position()).multiply(1.0, 0.0, 1.0);
        double carry = Math.min(0.6, there.length() / ticks);
        Vec3 along = there.lengthSqr() < 1.0E-4 ? Vec3.ZERO : there.normalize().scale(carry);
        spring(new Vec3(along.x, up, along.z));
        nextSwat = level().getGameTime() + SWAT_REST;
        playSound(SoundEvents.GOAT_LONG_JUMP, 0.6F, 1.5F);
    }

    /** It bats {@code flyer} out of the air with a paw. */
    public void swat(LivingEntity flyer) {
        swing(InteractionHand.MAIN_HAND);
        swats++;
        flyer.hurt(damageSources().mobAttack(this), SWAT_DAMAGE);
        flyer.setDeltaMovement(flyer.getDeltaMovement().multiply(0.2, 0.0, 0.2).add(0.0, -0.9, 0.0));
        flyer.hurtMarked = true;
        playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 1.3F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, flyer.getX(), flyer.getY(0.5), flyer.getZ(), 10, 0.3, 0.2, 0.3, 0.2);
        }
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return WildCats.CAT_HISS.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : isTrusting() ? WildCats.CAT_PURR.get() : WildCats.CARACAL_GROWL.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildCats.CAT_YOWL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildCats.CAT_YOWL.get();
    }

    /** It gets underneath whatever's flying about, gathers itself, and goes up. */
    private final class SwatGoal extends Goal {
        @Nullable
        private LivingEntity flyer;
        private int nextLook;
        private int ticks;
        private boolean up;
        private boolean swatted;

        SwatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!onGround() || --nextLook > 0 || !isWatchingTheSky()) {
                return false;
            }
            nextLook = reducedTickDelay(10);
            flyer = findFlyer();
            return flyer != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isPouncing() || !up && flyer != null && wantsSwatting(flyer) && isWatchingTheSky() && ticks < 200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            up = false;
            swatted = false;
        }

        @Override
        public void tick() {
            ticks++;
            if (flyer == null) {
                return;
            }
            getLookControl().setLookAt(flyer, 60.0F, 80.0F);
            if (up) {
                if (!swatted && distanceToSqr(flyer.getX(), flyer.getY(0.5) - getBbHeight() * 0.5, flyer.getZ()) <= SWAT_REACH * SWAT_REACH) {
                    swatted = true;
                    swat(flyer);
                }
                return;
            }
            Vec3 across = flyer.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            if (across.length() <= LEAP_FROM && onGround() && hasLineOfSight(flyer)) {
                setStalking(false);
                leapAt(flyer);
                up = true;
            } else if (ticks % 5 == 1) {
                getNavigation().moveTo(flyer.getX(), getY(), flyer.getZ(), 1.4);
            }
        }

        @Override
        public void stop() {
            flyer = null;
            getNavigation().stop();
        }
    }
}
