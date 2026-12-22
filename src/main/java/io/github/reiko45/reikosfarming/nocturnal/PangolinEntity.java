package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.rainforest.PestGoal;
import io.github.reiko45.reikosfarming.rainforest.Rainforest;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A pangolin: a pine cone on its hind legs, with its hands folded in front of it.
 *
 * <ul>
 *   <li>Frightened, it doesn't run: it {@linkplain #roll rolls up into a ball} of scales. Next to nothing gets through them, and
 *       whatever was after it gives up. On a slope the ball rolls off down it ({@code pangolinsRollDownhill}).</li>
 *   <li>Its pup rides on its tail, and is rolled up inside the ball along with it.</li>
 *   <li>It's up at night, eating termites, silverfish, and the pests on crops near ({@code pangolinPestRadius}). It has the silverfish
 *       out of infested stone too, which leaves it plain stone ({@code pangolinsCleanStone}).</li>
 *   <li>By day it sleeps, in a ball, down an Aardvark Burrow with room if there's one near.</li>
 *   <li>Its scales are its own. It leaves none behind, whatever anyone does to it.</li>
 * </ul>
 */
public class PangolinEntity extends NightForager implements DenDweller {
    public static final List<String> COATS = List.of("ground", "white_bellied");
    public static final float SHY_DISTANCE = 4.0F;
    /** How long it stays rolled up after a fright, in ticks, and how near something frightening has to be to keep it so. */
    public static final int ROLL_TIME = 100;
    private static final double WATCH_RANGE = 5.0;
    /** How much of a blow gets through its scales. */
    public static final float THROUGH_SCALES = 0.1F;
    /** How fast the ball picks up speed on a slope, how well it keeps it, and how fast it gets, in blocks a tick. */
    private static final double DOWNHILL = 0.06;
    private static final double ROLLS_ON = 1.62;
    private static final double TOP_SPEED = 0.45;
    /** How far off it goes for silverfish, and how close it has to be to lick one up. */
    public static final int VERMIN_SEARCH = 8;
    private static final double VERMIN_REACH = 1.8;
    /** How long it licks at infested stone, in ticks. */
    public static final int STONE_TIME = 50;
    /** Up to what age a pup rides on its mother's tail. */
    private static final int RIDING_AGE = -6000;
    private static final int DEN_SEARCH = 24;

    private static final EntityDataAccessor<Boolean> DATA_ROLLED = SynchedEntityData.defineId(PangolinEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos den;
    private int rollTicks;
    /** Crops it has cleaned, stone it has cleaned and silverfish it has eaten. Not saved. */
    private int cropsCleaned;
    private int stonesCleaned;
    private int verminEaten;
    /** Client side: how far rolled up it is, and how far the ball has turned, in radians. */
    private final Ease ball = new Ease(0.2F);
    private float turned;
    private float oldTurned;

    public PangolinEntity(EntityType<? extends PangolinEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(5, new VerminGoal());
        goalSelector.addGoal(7, new EnterDenGoal<>(this, this::isBedtime, this::den, () -> 1.1, () -> 0L));
        goalSelector.addGoal(7, new PestGoal(this, Nocturnals::pangolinPestRadius, () -> isAtEase() && !isBaby() && level().isNight(), () -> {
            setLapping(true);
            playSound(getLapSound(), 0.7F, getVoicePitch());
        }, () -> {
            cropsCleaned++;
            setLapping(false);
            heal(1.0F);
        }));
        goalSelector.addGoal(8, new CleanStoneGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ROLLED, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Nocturnals.PANGOLIN_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    // --- The ball

    /** Whether it's rolled up out of fright. Works on the client too. */
    public boolean isRolled() {
        return entityData.get(DATA_ROLLED);
    }

    /** Whether it's a ball just now: frightened, or asleep. Works on the client too. */
    public boolean isBall() {
        return isRolled() || isAsleep();
    }

    /** It rolls up into a ball for {@code ticks}, and for as long after that as whatever frightened it hangs about. */
    public void roll(int ticks) {
        if (level().isClientSide()) {
            return;
        }
        if (!isRolled()) {
            playSound(Nocturnals.PANGOLIN_ROLL.get(), 0.9F, getVoicePitch());
            getNavigation().stop();
        }
        setHeadDown(false);
        setLapping(false);
        setAsleep(false);
        rollTicks = Math.max(rollTicks, ticks);
        entityData.set(DATA_ROLLED, true);
        for (Entity pup : getPassengers()) {
            if (pup instanceof PangolinEntity small) {
                small.roll(ticks);
            }
        }
    }

    /** It has a look round, and unrolls. */
    public void unroll() {
        rollTicks = 0;
        entityData.set(DATA_ROLLED, false);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isRolled();
    }

    /** It never runs from anything: up into a ball it goes. */
    @Override
    public void startle(Vec3 from, int ticks) {
        roll(Mth.clamp(ticks, ROLL_TIME, ROLL_TIME * 2));
    }

    /** A big cat gets a mouthful of scales. */
    @Override
    public boolean slips(SafariAnimal hunter) {
        roll(ROLL_TIME);
        hunter.playSound(SoundEvents.SHIELD_BLOCK, 0.6F, 1.4F);
        return true;
    }

    /** There's nothing to get hold of on a ball, so nothing goes for one. */
    @Override
    public boolean isHidden() {
        return isBall();
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !isBall() && super.canBeSeenAsEnemy();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (getVehicle() instanceof PangolinEntity mother && mother.isBall()) {
            return false; // it's inside
        }
        boolean blow = isBall() && !source.is(DamageTypeTags.BYPASSES_ARMOR);
        if (blow) {
            amount *= THROUGH_SCALES;
            playSound(SoundEvents.SHIELD_BLOCK, 0.6F, 1.5F);
        }
        boolean hurt = super.hurt(source, amount);
        if (!level().isClientSide() && isAlive()) {
            if (blow && source.getEntity() instanceof Mob attacker && attacker.getTarget() == this) {
                attacker.setTarget(null);
            }
            if (hurt) {
                roll(ROLL_TIME);
            }
        }
        return hurt;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance, isBall() ? multiplier * 0.2F : multiplier, source);
    }

    /** What keeps it rolled up: a hunter near, or somebody running about. */
    private boolean isWatched() {
        return level() instanceof ServerLevel level && !level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(WATCH_RANGE, 3.0, WATCH_RANGE),
                other -> other != this && other.isAlive() && !other.isSpectator()
                        && (other.getType().is(Nocturnals.THREATS) || other instanceof Player player && player.isSprinting() && !isTrusting())).isEmpty();
    }

    /** Which way it's downhill from here for a ball, or null on the level. */
    @Nullable
    private Direction downhill() {
        BlockPos at = blockPosition();
        Direction best = null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = at.relative(side);
            if (isOpen(next) && isOpen(next.below()) && !isOpen(next.below(2))) {
                if (best == null || getDeltaMovement().dot(Vec3.atLowerCornerOf(side.getNormal())) > getDeltaMovement().dot(Vec3.atLowerCornerOf(best.getNormal()))) {
                    best = side;
                }
            }
        }
        return best;
    }

    private boolean isOpen(BlockPos pos) {
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty();
    }

    /** A ball on a slope gathers speed, and keeps it for a while after. */
    private void rollAlong() {
        if (!onGround() || isInWater()) {
            return;
        }
        Vec3 moving = getDeltaMovement();
        double x = moving.x * ROLLS_ON;
        double z = moving.z * ROLLS_ON;
        Direction down = downhill();
        if (down != null) {
            x += down.getStepX() * DOWNHILL;
            z += down.getStepZ() * DOWNHILL;
        }
        double speed = Math.sqrt(x * x + z * z);
        if (speed < 0.01) {
            return;
        }
        if (speed > TOP_SPEED) {
            x *= TOP_SPEED / speed;
            z *= TOP_SPEED / speed;
        }
        setDeltaMovement(x, moving.y, z);
        if (speed > 0.05) {
            setYRot((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
        }
    }

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
    }

    private boolean isBedtime() {
        return !level().isNight() && !isLeashed() && !isInLove() && !isPassenger();
    }

    /** With a burrow to go to, it sleeps in that. */
    @Override
    protected boolean canSleepHere() {
        return super.canSleepHere() && den() == null;
    }

    /** It moves in with an aardvark near by, if there's room. */
    private void lookForDen(ServerLevel level) {
        for (DenBlockEntity burrow : Nocturnals.burrowsNear(level, blockPosition(), DEN_SEARCH)) {
            if (burrow.settle(this)) {
                return;
            }
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            ball.tick(isBall());
            oldTurned = turned;
            turned += (float) Math.sqrt(Mth.square(getX() - xo) + Mth.square(getZ() - zo)) / (getBbWidth() * 0.5F);
            if (!isRolled()) {
                turned = 0.0F;
                oldTurned = 0.0F;
            }
            return;
        }
        if (isRolled()) {
            if (Nocturnals.pangolinsRollDownhill()) {
                rollAlong();
            }
            if (--rollTicks <= 0) {
                if ((tickCount + getId()) % 10 == 0 && !isWatched() && getDeltaMovement().horizontalDistanceSqr() < 0.004) {
                    unroll();
                }
            }
        } else if (!isAsleep() && (tickCount + getId()) % 10 == 0 && !isTrusting() && isWatched()) {
            roll(ROLL_TIME);
        }
        if (isBaby()) {
            rideMother();
        } else if (getVehicle() instanceof PangolinEntity) {
            stopRiding();
        }
        if (!isTrusting() && !isPassenger() && (tickCount + getId()) % 200 == 0 && den() == null) {
            lookForDen(level);
        }
    }

    /** A pup lies along its mother's tail. */
    private void rideMother() {
        if (getVehicle() instanceof PangolinEntity mother) {
            if (getAge() > RIDING_AGE || mother.isInWater()) {
                stopRiding();
            }
            return;
        }
        if (isPassenger() || isLeashed() || getAge() > RIDING_AGE || (tickCount + getId()) % 20 != 0) {
            return;
        }
        level().getEntitiesOfClass(PangolinEntity.class, getBoundingBox().inflate(1.5),
                        other -> !other.isBaby() && !other.isMale() && other.isAlive() && !other.isVehicle() && !other.isInWater())
                .stream().findFirst().ifPresent(this::startRiding);
    }

    /** On the root of its tail, not in the middle of its back. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        return new Vec3(0.0, dimensions.height() * 0.55, -dimensions.width() * 0.95).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        super.positionRider(passenger, move);
        if (passenger instanceof PangolinEntity pup) {
            pup.setYRot(yBodyRot);
            pup.yBodyRot = yBodyRot;
            pup.yHeadRot = yBodyRot;
        }
    }

    /** How far rolled up it is, 0 to 1. Client side. */
    public float getBall(float partialTick) {
        return ball.at(partialTick);
    }

    /** How far the ball has rolled round, in radians. Client side. */
    public float getTurned(float partialTick) {
        return Mth.lerp(partialTick, oldTurned, turned);
    }

    // --- Vermin

    public int cropsCleaned() {
        return cropsCleaned;
    }

    public int stonesCleaned() {
        return stonesCleaned;
    }

    public int verminEaten() {
        return verminEaten;
    }

    /** It licks up {@code bug}, whole. */
    private void lickUp(ServerLevel level, LivingEntity bug) {
        verminEaten++;
        playSound(getLapSound(), 0.8F, getVoicePitch());
        playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.3F);
        level.sendParticles(ParticleTypes.POOF, bug.getX(), bug.getY() + 0.2, bug.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
        bug.discard();
        heal(3.0F);
    }

    /** It has the silverfish out of the stone at {@code pos}. Returns whether there were any. */
    public boolean cleanStone(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof InfestedBlock infested)) {
            return false;
        }
        level.setBlock(pos, infested.hostStateByInfested(state), Block.UPDATE_ALL);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.4, 0.4, 0.4, 0.0);
        playSound(SoundEvents.SILVERFISH_HURT, 0.5F, 1.4F);
        stonesCleaned++;
        heal(3.0F);
        return true;
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBall() ? null : Nocturnals.PANGOLIN_HUFF.get();
    }

    @Override
    protected SoundEvent getLapSound() {
        return Nocturnals.AARDVARK_SNUFFLE.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Nocturnals.PANGOLIN_HUFF.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Nocturnals.PANGOLIN_HUFF.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Nocturnals.PANGOLIN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Nocturnals.PANGOLIN_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!isBall()) {
            playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.3F);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
    }

    // --- Goals

    /** It trundles after silverfish and licks them up. */
    private final class VerminGoal extends Goal {
        @Nullable
        private LivingEntity bug;
        private int ticks;
        private int nextLook;

        VerminGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isAtEase() || isBaby()) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            bug = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(VERMIN_SEARCH, 3.0, VERMIN_SEARCH),
                            other -> other.isAlive() && other.getType().is(Rainforest.ANTEATERS_EAT) && !other.hasCustomName() && hasLineOfSight(other))
                    .stream().min(Comparator.comparingDouble(PangolinEntity.this::distanceToSqr)).orElse(null);
            return bug != null;
        }

        @Override
        public boolean canContinueToUse() {
            return bug != null && bug.isAlive() && isAtEase() && ticks < 200;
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
            if (bug == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            getLookControl().setLookAt(bug, 30.0F, 30.0F);
            if (distanceToSqr(bug) < VERMIN_REACH * VERMIN_REACH) {
                lickUp(level, bug);
                bug = null;
            } else if (ticks++ % 10 == 0) {
                getNavigation().moveTo(bug, 1.4);
            }
        }

        @Override
        public void stop() {
            bug = null;
            getNavigation().stop();
        }
    }

    /** It can hear silverfish through stone, and has them out. */
    private final class CleanStoneGoal extends Goal {
        private static final int GIVE_UP_TIME = 240;

        @Nullable
        private BlockPos stone;
        @Nullable
        private Path path;
        private int ticks;
        private int licked;
        private int nextLook;

        CleanStoneGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isUpForIt() {
            return isAtEase() && !isBaby() && level().isNight() && Nocturnals.pangolinsCleanStone();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isUpForIt()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            int tries = 0;
            for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), VERMIN_SEARCH, 2, VERMIN_SEARCH)) {
                if (level().getBlockState(pos).getBlock() instanceof InfestedBlock) {
                    Path way = WayThere.planBeside(PangolinEntity.this, pos.immutable(), 1);
                    if (way != null && way.canReach()) {
                        stone = pos.immutable();
                        path = way;
                        return true;
                    }
                    if (++tries >= 3) {
                        break;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return stone != null && ticks < GIVE_UP_TIME && isUpForIt();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            licked = 0;
            getNavigation().moveTo(path, 1.0);
        }

        @Override
        public void tick() {
            if (stone == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(stone);
            getLookControl().setLookAt(middle);
            if (licked == 0 && new AABB(stone).inflate(0.9).distanceToSqr(getEyePosition()) > 0.3 && !getNavigation().isDone()) {
                return;
            }
            if (licked++ == 0) {
                getNavigation().stop();
                setLapping(true);
            }
            if (licked % 20 == 1) {
                playSound(getLapSound(), 0.7F, getVoicePitch());
            }
            if (licked >= STONE_TIME) {
                cleanStone(level, stone);
                stone = null;
                nextLook = 0;
            }
        }

        @Override
        public void stop() {
            stone = null;
            path = null;
            setLapping(false);
            getNavigation().stop();
        }
    }
}
