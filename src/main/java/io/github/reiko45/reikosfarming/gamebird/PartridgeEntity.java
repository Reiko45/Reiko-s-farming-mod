package io.github.reiko45.reikosfarming.gamebird;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A partridge (see {@link GameBirds}): a small, round game bird of open country that keeps with its covey, and goes up with
 * the rest of it when one is flushed.
 */
public class PartridgeEntity extends GameBirdEntity {
    /** How far round it the rest of its covey goes up with it, in blocks. */
    public static final double COVEY_REACH = 10.0;
    /** How far it strays from the middle of its covey before it runs back, in blocks. */
    public static final double COVEY_SPREAD = 6.0;

    /** A partridge's plumage. */
    public enum Variant {
        /** The grey partridge: grey, with an orange face, chestnut-barred flanks and a dark horseshoe on the belly. */
        GREY("grey"),
        /** The red-legged partridge: plain brown back, a white throat edged with a black necklace, and red legs and bill. */
        RED_LEGGED("red_legged"),
        /** The chukar: like the red-legged, but greyer, its necklace bolder and its flanks barred black and chestnut. */
        CHUKAR("chukar");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : GREY;
        }
    }

    public PartridgeEntity(EntityType<? extends PartridgeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    public Variant getVariant() {
        return Variant.byId(getVariantId());
    }

    public void setVariant(Variant variant) {
        setVariantId(variant.ordinal());
    }

    @Override
    protected int variantCount() {
        return Variant.values().length;
    }

    @Override
    public String variantName(int id) {
        return Variant.byId(id).getSerializedName();
    }

    @Override
    protected int randomVariant(RandomSource random) {
        float roll = random.nextFloat();
        return (roll < 0.5F ? Variant.GREY : roll < 0.8F ? Variant.RED_LEGGED : Variant.CHUKAR).ordinal();
    }

    @Override
    public Item eggItem() {
        return GameBirds.PARTRIDGE_EGG.get();
    }

    @Override
    protected SoundEvent callSound() {
        return GameBirds.PARTRIDGE_CALL.get();
    }

    @Override
    protected int nextEggTime(RandomSource random) {
        return random.nextInt(9000) + 9000; // a partridge lays big clutches
    }

    /** The rest of the covey within {@value #COVEY_REACH} blocks goes up with it, each a moment apart. */
    @Override
    protected void onFlushed(@Nullable Entity by) {
        for (PartridgeEntity other : covey(COVEY_REACH)) {
            if (!other.isFlushing() && !other.isBaby()) {
                other.flush(by != null ? by : this);
            }
        }
    }

    /** The other grown partridges within {@code reach} blocks. */
    public List<PartridgeEntity> covey(double reach) {
        return level().getEntitiesOfClass(PartridgeEntity.class, getBoundingBox().inflate(reach), other -> other != this && other.isAlive());
    }

    @Override
    protected void registerFlockGoals() {
        goalSelector.addGoal(7, new KeepWithCoveyGoal());
    }

    /** Strayed from its covey, it runs back to the middle of it. */
    private final class KeepWithCoveyGoal extends Goal {
        private int cooldown;
        @Nullable
        private Vec3 middle;

        KeepWithCoveyGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 40 + random.nextInt(40);
            List<PartridgeEntity> others = covey(COVEY_REACH * 2.0);
            if (others.isEmpty()) {
                return false;
            }
            Vec3 sum = Vec3.ZERO;
            for (PartridgeEntity other : others) {
                sum = sum.add(other.position());
            }
            middle = sum.scale(1.0 / others.size());
            return distanceToSqr(middle) > COVEY_SPREAD * COVEY_SPREAD;
        }

        @Override
        public void start() {
            if (middle != null) {
                getNavigation().moveTo(middle.x, middle.y, middle.z, 1.1);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone() && !isFlushing();
        }
    }
}
