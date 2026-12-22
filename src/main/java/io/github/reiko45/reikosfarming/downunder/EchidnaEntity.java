package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An echidna: a ball of spines with a long snout at one end, and a longer tongue in that. See {@link DownUnder}.
 *
 * <ul>
 *   <li>Frightened, it doesn't run. It digs itself in and rolls up, and there's nothing to get hold of but spines: hardly a blow gets
 *       through, and whoever lands one with their bare hands or teeth is sorry.</li>
 *   <li>It noses out pests within {@code echidnaRadius} blocks and licks them off the crops, and digs about in the ground round them.
 *       Where it has dug, farmland may be the richer for it.</li>
 *   <li>It lays an egg, and hatches it in a pouch, where the puggle stays till it's grown a few spines of its own.</li>
 *   <li>Now and then a few of them go for a walk nose to tail, in a train.</li>
 * </ul>
 */
public class EchidnaEntity extends MarsupialEntity {
    public static final double SHY_DISTANCE = 5.0;
    /** How long it stays rolled up, in ticks. */
    public static final int CURL_TIME = 140;
    /** How much of a blow gets through its spines, rolled up. */
    public static final float SPINE_ARMOUR = 0.15F;
    public static final float PRICK = 2.0F;
    public static final int DIG_TIME = 50;
    /** How many may walk in one train. */
    public static final int TRAIN = 6;

    private static final List<String> COATS = List.of("brown", "dark", "sandy", "white");
    private static final EntityDimensions PUGGLE_DIMENSIONS = EntityDimensions.scalable(0.35F, 0.28F).withEyeHeight(0.15F);
    private static final EntityDataAccessor<Boolean> DATA_CURLED = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(EchidnaEntity.class, EntityDataSerializers.BOOLEAN);

    private int curlTicks;
    /** The one in front of it in a train, and the one behind. */
    @Nullable
    private EchidnaEntity ahead;
    @Nullable
    private EchidnaEntity behind;
    /** Client side: how rolled up it is, 0 to 1, and how far it has got its nose down. */
    private float curl;
    private float curlO;
    private float dig;
    private float digO;

    public EchidnaEntity(EntityType<? extends EchidnaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.16)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new CurlGoal());
        goalSelector.addGoal(2, new HopInGoal(1.3));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new ForageGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new TrainGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CURLED, false);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Brown, dark or, where it's dry, sandy; and once in a long while a white one. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        if (random.nextInt(40) == 0) {
            return 3;
        }
        return level.getBiome(blockPosition()).value().getBaseTemperature() > 1.0F ? random.nextInt(4) == 0 ? 0 : 2 : random.nextInt(2);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(DownUnder.ECHIDNA_FOOD);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? PUGGLE_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    protected double shyDistance() {
        return SHY_DISTANCE;
    }

    // --- Its spines

    /** Whether it's rolled up. Works on the client too. */
    public boolean isCurled() {
        return entityData.get(DATA_CURLED);
    }

    /** It rolls up for {@code ticks}. */
    public void curlUp(int ticks) {
        if (!isCurled() && !level().isClientSide()) {
            playSound(DownUnder.ECHIDNA_DIG.get(), 0.7F, 1.2F);
        }
        curlTicks = Math.max(curlTicks, ticks);
        entityData.set(DATA_CURLED, true);
        getNavigation().stop();
    }

    /** It doesn't run: it rolls up. */
    @Override
    protected void takeFright(LivingEntity threat) {
        curlUp(CURL_TIME);
    }

    @Override
    protected void onHurtBy(LivingEntity attacker) {
        curlUp(CURL_TIME);
    }

    /** Rolled up, there's nothing to get at but spines, and they stick in whoever tries it at close quarters. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isCurled() && source.getEntity() != null && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            amount *= SPINE_ARMOUR;
        }
        boolean close = source.isDirect() && source.getEntity() instanceof LivingEntity attacker && attacker.getMainHandItem().isEmpty() && !isBaby();
        boolean hurt = super.hurt(source, amount);
        if (hurt && close && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker) {
            attacker.hurt(damageSources().thorns(this), PRICK);
        }
        return hurt;
    }

    // --- Digging

    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    /** It licks up the pests on the crop at {@code crop}, and digs about under it. */
    public void clearPests(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        heal(1.0F);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.2, crop.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        stirUp(level, crop.below());
    }

    /** It has dug about in the ground at {@code ground}: farmland there may be the richer for it. */
    public void stirUp(ServerLevel level, BlockPos ground) {
        playSound(DownUnder.ECHIDNA_DIG.get(), 0.8F, 1.0F);
        if (Soils.isFarmland(level.getBlockState(ground)) && random.nextDouble() < DownUnder.echidnaTillChance()) {
            RichSoil.enrich(level, ground, null);
        }
    }

    // --- In a train

    /** The one it's walking behind, or null. */
    @Nullable
    public EchidnaEntity ahead() {
        return ahead;
    }

    private void leaveTrain() {
        if (ahead != null && ahead.behind == this) {
            ahead.behind = null;
        }
        ahead = null;
    }

    /** How many are in front of it. */
    private int placeInTrain() {
        int place = 0;
        for (EchidnaEntity other = ahead; other != null && place < TRAIN * 2; other = other.ahead) {
            place++;
        }
        return place;
    }

    private boolean isInFrontOf(EchidnaEntity other) {
        EchidnaEntity next = other;
        for (int i = 0; i < TRAIN * 2 && next != null; i++) {
            if (next == this) {
                return true;
            }
            next = next.ahead;
        }
        return false;
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (curlTicks > 0 && --curlTicks == 0) {
            entityData.set(DATA_CURLED, false);
        }
        if (behind != null && (!behind.isAlive() || behind.ahead != this)) {
            behind = null;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            curlO = curl;
            curl = Mth.approach(curl, isCurled() ? 1.0F : 0.0F, 0.15F);
            digO = dig;
            dig = Mth.approach(dig, isDigging() ? 1.0F : 0.0F, 0.12F);
        }
    }

    /** Client side: how rolled up it is, 0 to 1. */
    public float getCurl(float partialTick) {
        return Mth.lerp(partialTick, curlO, curl);
    }

    /** Client side: how far down it has got its nose, 0 to 1. */
    public float getDig(float partialTick) {
        return Mth.lerp(partialTick, digO, dig);
    }

    /** Rolled up and dug in, it won't be shoved. */
    @Override
    public boolean isPushable() {
        return !isCurled() && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!isCurled()) {
            super.knockback(strength, x, z);
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isCurled() ? null : DownUnder.ECHIDNA_SNUFFLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 280;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DownUnder.ECHIDNA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DownUnder.ECHIDNA_HURT.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    // --- Goals

    private final class CurlGoal extends Goal {
        CurlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isCurled() && !isInWater();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** It noses out pests on the crops near by; with none about, it digs for ants wherever the ground's soft. */
    private final class ForageGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private boolean pests;
        private int ticks;
        private int digging;
        private int nextLook;
        private int nextDig = 200;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = 20;
            nextDig -= 40;
            if (isBaby() || isCurled() || isInLove() || !onGround() || isPassenger() || isLeashed()) {
                return false;
            }
            int radius = DownUnder.echidnaRadius();
            spot = !CropDiseases.enabled() || radius <= 0 ? null
                    : CropDiseases.afflictedIn(level, AABB.ofSize(position(), 2.0 * radius + 1.0, 5.0, 2.0 * radius + 1.0), Affliction.PESTS).stream()
                            .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position()))).orElse(null);
            pests = spot != null;
            if (spot == null && nextDig <= 0) {
                nextDig = 1200 + random.nextInt(1200);
                for (int tries = 0; tries < 8 && spot == null; tries++) {
                    BlockPos at = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
                    if (level.getBlockState(at.below()).is(DownUnder.WORMY_GROUND) && level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
                        spot = at;
                    }
                }
            }
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 500 && !isCurled() && !isInLove();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            digging = 0;
        }

        @Override
        public void stop() {
            entityData.set(DATA_DIGGING, false);
            nextLook = ticks >= 500 ? 300 : 20;
            spot = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (spot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(spot);
            getLookControl().setLookAt(at.x, at.y, at.z);
            double away = Mth.square(getX() - at.x) + Mth.square(getZ() - at.z);
            boolean there = away < 0.9 && Math.abs(getY() - at.y) < 1.1 || getNavigation().isDone() && away < 2.6 && ticks > 5;
            if (digging == 0 && !there) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.2);
                }
                return;
            }
            if (digging++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_DIGGING, true);
            }
            BlockState ground = level.getBlockState(spot.below());
            if (digging % 5 == 0 && !ground.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, 4, 0.15, 0.05, 0.15, 0.05);
            }
            if (digging % 15 == 0) {
                playSound(SoundEvents.ROOTED_DIRT_HIT, 0.4F, 1.2F);
            }
            if (digging >= DIG_TIME) {
                if (pests) {
                    clearPests(level, spot);
                } else {
                    stirUp(level, spot.below());
                }
                spot = null;
            }
        }
    }

    /** It falls in behind another, nose to its tail, and goes where it goes. */
    private final class TrainGoal extends Goal {
        private int ticks;

        TrainGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isCurled() || isLeashed() || isPassenger()) {
                return false;
            }
            if (ahead != null) {
                return true; // it has fallen in already
            }
            if (random.nextInt(reducedTickDelay(400)) != 0) {
                return false;
            }
            EchidnaEntity other = level().getEntitiesOfClass(EchidnaEntity.class, getBoundingBox().inflate(10.0, 3.0, 10.0),
                            candidate -> candidate != EchidnaEntity.this && !candidate.isBaby() && !candidate.isCurled() && candidate.behind == null
                                    && !isInFrontOf(candidate) && candidate.placeInTrain() < TRAIN - 1).stream()
                    .min(Comparator.comparingDouble(EchidnaEntity.this::distanceToSqr)).orElse(null);
            if (other == null) {
                return false;
            }
            join(other);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ahead != null && ahead.isAlive() && !ahead.isCurled() && !isCurled() && ticks > 0 && distanceToSqr(ahead) < 256.0;
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(1200 + random.nextInt(1200));
        }

        @Override
        public void stop() {
            leaveTrain();
            getNavigation().stop();
        }

        @Override
        public void tick() {
            ticks--;
            if (ahead == null) {
                return;
            }
            // Right behind its tail, wherever that is now.
            Vec3 tail = ahead.position().subtract(Vec3.directionFromRotation(0.0F, ahead.yBodyRot).scale(0.95));
            getLookControl().setLookAt(ahead);
            double away = Mth.square(getX() - tail.x) + Mth.square(getZ() - tail.z);
            if (away > 6.0) {
                getNavigation().moveTo(tail.x, tail.y, tail.z, 1.4);
            } else {
                getNavigation().stop();
                if (away > 0.06) {
                    getMoveControl().setWantedPosition(tail.x, tail.y, tail.z, away > 0.6 ? 1.3 : 1.0);
                }
            }
        }
    }

    /** It falls in behind {@code other}. */
    public void join(EchidnaEntity other) {
        leaveTrain();
        ahead = other;
        other.behind = this;
    }
}
