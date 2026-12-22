package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.crag.Leaps;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A wild cat that creeps near enough to its prey and then springs on it from where it is, uphill or down: a snow leopard, or one of the
 * small wild cats. Each kind says how near and how far.
 */
public abstract class PouncingCatEntity extends BobcatEntity {
    /** The longest a spring lasts, in ticks. */
    private static final int POUNCE_TIME = 40;
    private static final EntityDataAccessor<Boolean> DATA_POUNCING = SynchedEntityData.defineId(PouncingCatEntity.class, EntityDataSerializers.BOOLEAN);

    private int pounceTicks;
    /** How many times it has sprung on something. Not saved. */
    private int pounces;

    protected PouncingCatEntity(EntityType<? extends PouncingCatEntity> type, Level level) {
        super(type, level);
    }

    /** From how near it springs on its prey, in blocks: any nearer and it just goes for it. */
    protected abstract double pounceNear();

    /** And from how far. */
    protected abstract double pounceFar();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_POUNCING, false);
    }

    /** Near enough, with a clear way through the air: it springs. */
    @Override
    protected boolean pounce(LivingEntity prey) {
        double distance = distanceToSqr(prey);
        if (isPouncing() || !onGround() || distance < pounceNear() * pounceNear() || distance > pounceFar() * pounceFar() || !hasLineOfSight(prey)) {
            return false;
        }
        // Down right beside it, on the near side.
        Vec3 back = position().subtract(prey.position()).multiply(1.0, 0.0, 1.0);
        return springTo(prey.position().add(back.normalize().scale((getBbWidth() + prey.getBbWidth()) * 0.5 + 0.1)));
    }

    /** It springs to {@code landing}, if there's a clear way there through the air that isn't over a fence. Returns whether it did. */
    protected boolean springTo(Vec3 landing) {
        Vec3 spring = Leaps.plan(this, landing, true);
        if (spring == null) {
            return false;
        }
        spring(spring);
        return true;
    }

    /** It's off the ground, going {@code how}, till it lands. */
    protected void spring(Vec3 how) {
        pounceTicks = 0;
        pounces++;
        entityData.set(DATA_POUNCING, true);
        Leaps.spring(this, how);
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
}
