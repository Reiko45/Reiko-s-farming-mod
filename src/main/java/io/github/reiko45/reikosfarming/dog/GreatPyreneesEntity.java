package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Great Pyrenees, the great white dog that lives with the herd. It doesn't herd them; it looks after them.
 *
 * <ul>
 *   <li>Told to work, it settles in with the farm animals round it ({@link WorkingDogs#GUARDED}). By day it lies down among them, one
 *       eye open; by night it walks round and round them, with a woof into the dark now and then. When the herd moves on to other grass, it
 *       moves its spot along with them ({@code guardianDogsFollowHerd}).</li>
 *   <li>Anything that hunts ({@link WorkingDogs#GUARDIAN_SEES_OFF}) within {@code guardianDogRadius} blocks of its spot, it runs at,
 *       barking. Foxes and coyotes turn tail; wolves, big cats and bears have to be bitten first, and it's big enough to do it.</li>
 *   <li>Hunters know better than to touch an animal in its care ({@link WorkingDogs#isGuarded}).</li>
 * </ul>
 */
public class GreatPyreneesEntity extends FarmDogEntity {
    /** How far from its spot the middle of the herd has to be before it moves its spot, and how often it looks, in ticks. */
    public static final double DRIFT = 5.0;
    public static final int DRIFT_INTERVAL = 100;
    /** How far off it'll go and lie down by one of its herd. */
    public static final double LIE_RANGE = 12.0;
    /** How far from its spot it walks its rounds at night, at most. */
    public static final double ROUND = 10.0;
    private static final List<DogCoat> COATS = List.of(DogCoat.WHITE, DogCoat.BADGER);
    private static final EntityDataAccessor<Boolean> DATA_LYING = SynchedEntityData.defineId(GreatPyreneesEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many it has seen off. */
    private int seenOff;

    public GreatPyreneesEntity(EntityType<? extends GreatPyreneesEntity> type, Level level) {
        super(type, level);
    }

    /** Big, slow and hard to hurt, in all that fur. */
    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new SeeOffGoal(this, this::findIntruder, intruder -> seenOff++));
        goalSelector.addGoal(6, new LieWithHerdGoal());
        goalSelector.addGoal(6, new WalkRoundsGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LYING, false);
    }

    @Override
    public int fieldRadius() {
        return WorkingDogs.guardianRadius();
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    /** One in three has a badger's markings. */
    @Override
    protected DogCoat randomCoat(RandomSource random) {
        return random.nextInt(3) == 0 ? DogCoat.BADGER : DogCoat.WHITE;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.great_pyrenees";
    }

    // --- The herd

    /** The animals in its care: the farm animals within its field. */
    public List<LivingEntity> herd() {
        return getHome() == null ? List.of() : level().getEntitiesOfClass(LivingEntity.class, field(),
                animal -> animal.isAlive() && animal.getType().is(WorkingDogs.GUARDED));
    }

    /** If the herd has moved on from its spot, it moves its spot to the one of them nearest the middle. Returns whether it did. */
    public boolean followHerd() {
        BlockPos home = getHome();
        List<LivingEntity> herd = herd();
        if (home == null || herd.isEmpty()) {
            return false;
        }
        Vec3 middle = Vec3.ZERO;
        for (LivingEntity animal : herd) {
            middle = middle.add(animal.position());
        }
        Vec3 centre = middle.scale(1.0 / herd.size());
        LivingEntity heart = herd.stream().min(Comparator.comparingDouble((LivingEntity animal) -> animal.distanceToSqr(centre))).orElseThrow();
        if (Vec3.atBottomCenterOf(home).distanceToSqr(heart.position()) <= DRIFT * DRIFT) {
            return false;
        }
        var way = WayThere.plan(this, heart.blockPosition(), 1);
        if (way == null || !way.canReach()) {
            return false; // they're where it can't get to, in a pen it isn't in
        }
        setHome(heart.blockPosition());
        return true;
    }

    /** The nearest thing in its field that hunts, that isn't running from it already, or null. */
    @Nullable
    public Mob findIntruder() {
        return level().getEntitiesOfClass(Mob.class, field(), mob -> mob.getType().is(WorkingDogs.GUARDIAN_SEES_OFF) && WorkingDogs.isStranger(mob)
                        && !WorkingDogs.isSeenOff(mob) && !isIgnored(mob) && !isFastAsleep(mob))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It lets sleeping cats lie. */
    private static boolean isFastAsleep(Mob mob) {
        return mob instanceof NightCritter critter && critter.isAsleep() || mob instanceof SafariAnimal animal && animal.isAsleep() || mob.isSleeping();
    }

    /** How many it has seen off. */
    public int seenOff() {
        return seenOff;
    }

    @Override
    protected Component workStatus() {
        int herd = herd().size();
        return herd == 0 ? Component.translatable("dog.reikosfarming.status.guardian.nobody", getDisplayName())
                : Component.translatable("dog.reikosfarming.status.guardian", getDisplayName(), herd, seenOff);
    }

    // --- Lying down

    /** Whether it's lying down with the herd. Works on the client too. */
    public boolean isLyingDown() {
        return entityData.get(DATA_LYING);
    }

    void setLyingDown(boolean lying) {
        if (lying != isLyingDown()) {
            entityData.set(DATA_LYING, lying);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        setLyingDown(false);
        return super.hurt(source, amount);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if ((tickCount + getId()) % 20 == 0 || tickCount == 1) {
            WorkingDogs.setOnDuty(this, isWorking() && !isRemoved());
        }
        if ((tickCount + getId()) % DRIFT_INTERVAL == 0 && isWorking() && !isOnTheJob() && WorkingDogs.guardiansFollowHerd()) {
            followHerd();
        }
    }

    @Override
    public void setMode(Mode mode) {
        super.setMode(mode);
        setLyingDown(false);
        if (!level().isClientSide()) {
            WorkingDogs.setOnDuty(this, isWorking());
        }
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        WorkingDogs.setOnDuty(this, false);
    }

    // --- The rest

    @Override
    public void bark() {
        super.bark();
        setLyingDown(false);
    }

    @Override
    protected SoundEvent getBarkSound() {
        return WorkingDogs.GUARDIAN_BARK.get();
    }

    /** A deep, slow voice. */
    @Override
    protected float pitchScale() {
        return 0.75F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SeenOff", seenOff);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        seenOff = tag.getInt("SeenOff");
    }

    // --- Goals

    /** By day it lies down beside one of the herd, and stays there while they do. */
    private final class LieWithHerdGoal extends Goal {
        @Nullable
        private LivingEntity friend;
        private int nextLook;
        private int ticks;
        private int lieFor;

        LieWithHerdGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isWorking() || level().isNight() || !onGround() || isInWater()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(100));
            friend = level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(LIE_RANGE, 3.0, LIE_RANGE),
                            animal -> animal.isAlive() && animal.getType().is(WorkingDogs.GUARDED) && isInField(animal.position()))
                    .stream().min(Comparator.comparingDouble(GreatPyreneesEntity.this::distanceToSqr)).orElse(null);
            return friend != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && isWorking() && !level().isNight() && !isInWater()
                    && (isLyingDown() ? ticks < lieFor && distanceToSqr(friend) <= LIE_RANGE * LIE_RANGE : ticks < 200);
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
            if (friend == null) {
                return;
            }
            ticks++;
            if (isLyingDown()) {
                if (ticks % 80 < 30) {
                    getLookControl().setLookAt(friend, 10.0F, 20.0F);
                }
                return;
            }
            double near = 2.5 + friend.getBbWidth();
            if (distanceToSqr(friend) <= near * near && onGround()) {
                getNavigation().stop();
                setLyingDown(true);
                ticks = 0;
                lieFor = 600 + random.nextInt(1200);
            } else if (ticks % 20 == 1) {
                getNavigation().moveTo(friend, 0.9);
            }
        }

        @Override
        public void stop() {
            setLyingDown(false);
            getNavigation().stop();
            friend = null;
        }
    }

    /** By night it walks round and round them. */
    private final class WalkRoundsGoal extends Goal {
        private double angle;
        private int ticks;
        private int nextRound;

        WalkRoundsGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextRound > 0 || !isWorking() || !level().isNight() || getHome() == null) {
                return false;
            }
            angle = Math.atan2(getZ() - getHome().getZ() - 0.5, getX() - getHome().getX() - 0.5);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return isWorking() && level().isNight() && getHome() != null && ticks < 1200;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            ticks++;
            BlockPos home = getHome();
            if (home == null || !getNavigation().isDone()) {
                return;
            }
            // On to the next bit of the round; round whatever's in the way if there's no getting there.
            angle += 0.6;
            double reach = Math.min(ROUND, fieldRadius() * 0.6);
            double x = home.getX() + 0.5 + Mth.cos((float) angle) * reach;
            double z = home.getZ() + 0.5 + Mth.sin((float) angle) * reach;
            getNavigation().moveTo(x, home.getY(), z, 0.85);
            if (random.nextInt(24) == 0) {
                bark();
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            nextRound = reducedTickDelay(200 + random.nextInt(200));
        }
    }
}
