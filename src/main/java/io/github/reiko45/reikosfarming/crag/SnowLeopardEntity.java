package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.predator.BobcatEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A snow leopard: smoky white with open black rosettes, pale green eyes, great furry paws and a tail as long as itself, that it
 * wraps round its nose to sleep. See {@link CragAnimals}.
 *
 * <p>It hunts at night as a bobcat does, and goes over an ordinary fence as easily (a Game Fence or a roof stops it), but it's after
 * bigger game: sheep and goats, tame or wild, and marmots. Having crept near enough it springs, {@value #POUNCE_FAR} blocks at a
 * bound, uphill or down. One kill does it for {@code snowLeopardHuntDays} days. It's a ghost: it never harms people, and it's off if
 * a dog, a guard animal or a marmot's whistle gives it away.
 */
public class SnowLeopardEntity extends BobcatEntity {
    /** From how near, and how far, it springs on its prey, in blocks. */
    public static final double POUNCE_NEAR = 2.5;
    public static final double POUNCE_FAR = 7.0;
    /** The longest a spring lasts, in ticks. */
    private static final int POUNCE_TIME = 40;
    private static final List<String> COATS = List.of("smoke", "pale", "golden");
    private static final EntityDataAccessor<Boolean> DATA_POUNCING = SynchedEntityData.defineId(SnowLeopardEntity.class, EntityDataSerializers.BOOLEAN);

    /** The day of its last kill. */
    private long lastKillDay = Long.MIN_VALUE;
    private int pounceTicks;
    /** How many times it has sprung on something. Not saved. */
    private int pounces;

    public SnowLeopardEntity(EntityType<? extends SnowLeopardEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 14.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POUNCING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Smoky grey mostly, some paler, a few with gold in it. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 12 ? 2 : roll < 40 ? 1 : 0;
    }

    @Override
    public int getMaxFallDistance() {
        return CragAnimal.DROP;
    }

    // --- Hunting

    @Override
    public boolean isPrey(LivingEntity entity) {
        return Predators.isFairGame(entity) && entity.getType().is(CragAnimals.SNOW_LEOPARD_PREY);
    }

    /** Not again till it's hungry: every {@code snowLeopardHuntDays} days. */
    @Override
    public boolean hunts() {
        return super.hunts() && (lastKillDay == Long.MIN_VALUE || Badgers.dayOf(level()) - lastKillDay >= CragAnimals.leopardHuntDays());
    }

    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        lastKillDay = Badgers.dayOf(level());
    }

    /** Near enough, with a clear way through the air: it springs. */
    @Override
    protected boolean pounce(LivingEntity prey) {
        double distance = distanceToSqr(prey);
        if (isPouncing() || !onGround() || distance < POUNCE_NEAR * POUNCE_NEAR || distance > POUNCE_FAR * POUNCE_FAR || !hasLineOfSight(prey)) {
            return false;
        }
        // Down right beside it, on the near side.
        Vec3 back = position().subtract(prey.position()).multiply(1.0, 0.0, 1.0);
        Vec3 landing = prey.position().add(back.normalize().scale((getBbWidth() + prey.getBbWidth()) * 0.5 + 0.1));
        Vec3 spring = Leaps.plan(this, landing, true);
        if (spring == null) {
            return false;
        }
        pounceTicks = 0;
        pounces++;
        entityData.set(DATA_POUNCING, true);
        Leaps.spring(this, spring);
        return true;
    }

    /** Whether it's in the air after its prey. Works on the client too. */
    public boolean isPouncing() {
        return entityData.get(DATA_POUNCING);
    }

    public int pounces() {
        return pounces;
    }

    @Override
    public boolean isLeaping() {
        return super.isLeaping() || isPouncing();
    }

    @Override
    protected boolean isBusy() {
        return super.isBusy() || isPouncing();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isPouncing() && (++pounceTicks > 2 && onGround() || pounceTicks > POUNCE_TIME || isInWater())) {
            entityData.set(DATA_POUNCING, false);
            Leaps.land(this);
        }
    }

    /** Far too big for a Live Trap, and too canny. */
    @Override
    public boolean isBait(ItemStack stack) {
        return false;
    }

    // --- The rest

    @Override
    protected SoundEvent getAlarmSound() {
        return CragAnimals.SNOW_LEOPARD_CHUFF.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : CragAnimals.SNOW_LEOPARD_CHUFF.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return CragAnimals.SNOW_LEOPARD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return CragAnimals.SNOW_LEOPARD_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (lastKillDay != Long.MIN_VALUE) {
            tag.putLong("LastKillDay", lastKillDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastKillDay = tag.contains("LastKillDay") ? tag.getLong("LastKillDay") : Long.MIN_VALUE;
    }
}
