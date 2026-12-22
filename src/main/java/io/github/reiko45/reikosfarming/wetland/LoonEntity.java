package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A loon (see {@link WetlandBirds}): checkered like a chessboard, red-eyed, and at home on lonely lakes.
 *
 * <ul>
 *   <li>At night it wails, and the others answer ({@link WailGoal}). Whoever hears it sleeps easy without a bed: phantoms leave them be
 *       another while ({@code loonsCalmPhantoms}).</li>
 *   <li>Its legs are set so far back that it can hardly walk, and it can only take off from water: a long run, pattering across the
 *       lake. Its chicks ride on its back.</li>
 *   <li>A pair comes to a {@link LoonRaftBlock Loon Raft} on open water.</li>
 * </ul>
 */
public class LoonEntity extends DivingBird {
    public static final String COMMON = "common";
    public static final String RED_THROATED = "red_throated";
    public static final String PACIFIC = "pacific";
    public static final List<String> KINDS = List.of(COMMON, RED_THROATED, PACIFIC);
    /** How far its wail carries, and how long it lasts, in blocks and ticks. */
    public static final double WAIL_RANGE = 48.0;
    public static final int WAIL_TIME = 70;
    /** How long it runs over the water before it's up, in ticks. */
    public static final int RUN_UP = 34;
    /** How many chicks fit on its back, and how long they stay, in ticks. */
    public static final int RIDERS = 2;
    public static final int RIDE_TIME = 1200;

    private int rideLeft;
    private boolean answers;
    /** Not saved. */
    private int wails;

    public LoonEntity(EntityType<? extends LoonEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new WailGoal());
        goalSelector.addGoal(4, new RideGoal());
        goalSelector.addGoal(5, new DiveGoal());
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(7, new ToWaterGoal());
        goalSelector.addGoal(8, new RoamGoal(3600) {
            @Override
            protected Vec3 homeSpot() {
                BlockPos water = getHome() == null ? null : LoonRaftBlock.beside(level(), getHome());
                return water == null ? null : Vec3.atBottomCenterOf(water).add(0.0, 0.65, 0.0);
            }

            @Override
            protected boolean suits(BlockPos pos) {
                return Shores.isWater(level(), pos);
            }
        });
        goalSelector.addGoal(9, new PaddleGoal());
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected double flushRadius() {
        return 5.0;
    }

    @Override
    protected double cruise() {
        return 0.46;
    }

    /** Its run-up: it hardly leaves the water at first. */
    @Override
    protected double climb() {
        return flightTicks() < RUN_UP ? 0.015 : 0.24;
    }

    @Override
    protected SoundEvent call() {
        return WetlandBirds.LOON_TREMOLO.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 1600;
    }

    /** It can only take off from water; and not with chicks on its back. */
    @Override
    public boolean canFly() {
        return super.canFly() && getPassengers().isEmpty() && (isFlying() || isInWater() || !onGround());
    }

    /** It's up day and night. */
    @Override
    public boolean isOut() {
        return true;
    }

    public int wails() {
        return wails;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (isFlying() && getY() < getWaterTop() + 0.9 && level() instanceof ServerLevel level) {
            // Its feet slap the water as it runs.
            level.sendParticles(ParticleTypes.SPLASH, getX(), getWaterTop() + 0.05, getZ(), 6, 0.25, 0.0, 0.25, 0.1);
            if (tickCount % 4 == 0) {
                playSound(net.minecraft.sounds.SoundEvents.GENERIC_SPLASH, 0.12F, 1.9F);
            }
        }
        if (!level().isClientSide() && !getPassengers().isEmpty() && (--rideLeft <= 0 || !isInWater() || isBaby() || hurtTime > 0)) {
            ejectPassengers();
        }
    }

    /** The top of the water just under it, or far down if there's none. */
    private double getWaterTop() {
        BlockPos at = blockPosition();
        for (int down = 0; down < 2; down++) {
            if (Shores.isSurface(level(), at.below(down))) {
                return at.getY() - down + 0.9;
            }
        }
        return -1000.0;
    }

    // --- Fishing

    @Override
    protected boolean wantsToFish() {
        return isHungry() || random.nextInt(60) == 0;
    }

    /** It swallows it as it comes up. */
    @Override
    protected void cameUpWith(ServerLevel level, ItemStack fish) {
        carry(fish);
        eatCarried();
    }

    // --- Calling

    /** It wails, and is heard. Returns how many people rest easier for it. */
    public int wail(ServerLevel level) {
        setAction(Action.WAILING);
        wails++;
        level.playSound(null, this, WetlandBirds.LOON_WAIL.get(), getSoundSource(), (float) (WAIL_RANGE / 16.0), 0.95F + random.nextFloat() * 0.12F);
        if (!WetlandBirds.loonsCalmPhantoms()) {
            return 0;
        }
        int heard = 0;
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) < WAIL_RANGE * WAIL_RANGE) {
                player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
                heard++;
            }
        }
        return heard;
    }

    /** Its head low over the water, then up, and that cry. */
    private final class WailGoal extends Goal {
        private int time;

        WailGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && !isBaby() && !isFlying() && !isDiving() && isInWater() && getAction() == Action.NONE
                    && random.nextInt(reducedTickDelay(answers ? 60 : 1400)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !isFlying();
        }

        @Override
        public void start() {
            time = reducedTickDelay(WAIL_TIME);
            boolean first = !answers;
            answers = false;
            if (level() instanceof ServerLevel level) {
                wail(level);
                if (first) {
                    level.getEntitiesOfClass(LoonEntity.class, getBoundingBox().inflate(WAIL_RANGE), other -> other != LoonEntity.this && !other.isBaby())
                            .forEach(other -> other.answers = true);
                }
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.WAILING) {
                setAction(Action.NONE);
            }
        }
    }

    // --- Chicks on its back

    /** Whether {@code rider} is a chick it can take on its back now. */
    public boolean hasRoomFor(Entity rider) {
        return rider instanceof LoonEntity chick && chick.isBaby() && !isBaby() && isAlive() && isInWater() && !isDiving() && !isFlying()
                && getPassengers().size() < RIDERS && !hasPassenger(rider);
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return hasRoomFor(passenger);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        rideLeft = RIDE_TIME;
    }

    /** It goes where it likes: a chick on its back doesn't steer it. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        int index = Math.max(0, getPassengers().indexOf(passenger));
        return new Vec3(0.0, dimensions.height() * 0.62, index == 0 ? 0.02 : -0.26).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** A chick swims to a grown loon close by and climbs up on its back. */
    private final class RideGoal extends Goal {
        @Nullable
        private LoonEntity parent;
        private int ticks;

        RideGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isBaby() || isPassenger() || isLeashed() || !isInWater() || random.nextInt(reducedTickDelay(80)) != 0) {
                return false;
            }
            parent = null;
            for (LoonEntity loon : level().getEntitiesOfClass(LoonEntity.class, getBoundingBox().inflate(8.0), loon -> loon.hasRoomFor(LoonEntity.this))) {
                if (parent == null || loon.distanceToSqr(LoonEntity.this) < parent.distanceToSqr(LoonEntity.this)) {
                    parent = loon;
                }
            }
            return parent != null;
        }

        @Override
        public boolean canContinueToUse() {
            return parent != null && !isPassenger() && ticks < 200 && parent.hasRoomFor(LoonEntity.this);
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (parent == null) {
                return;
            }
            getMoveControl().setWantedPosition(parent.getX(), getY(), parent.getZ(), 1.2);
            if (parent.position().subtract(position()).horizontalDistance() < 0.9) {
                startRiding(parent);
            }
        }

        @Override
        public void stop() {
            parent = null;
        }
    }

    // --- Ashore

    /** On land it shuffles back to the water on its belly. */
    private final class ToWaterGoal extends Goal {
        @Nullable
        private BlockPos water;

        ToWaterGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isInWater() || isFlying() || isPassenger() || !onGround() || random.nextInt(reducedTickDelay(60)) != 0) {
                return false;
            }
            water = Shores.waterNear(level(), blockPosition(), 16, 1);
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !isInWater() && !getNavigation().isDone();
        }

        @Override
        public void start() {
            if (water != null) {
                getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 0.9);
            }
        }
    }

    // --- Its raft

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(WetlandBirds.LOON_RAFT.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos raft : Shores.blocksNear(level, WetlandBirds.LOON_RAFT_POI.getKey(), blockPosition(), RANGE)) {
                if (LoonRaftBlock.residents(level, raft).size() < LoonRaftBlock.PAIR) {
                    setHome(raft);
                    break;
                }
            }
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        int roll = level.getRandom().nextInt(10);
        PairData pair = groupData instanceof PairData data ? data : new PairData(roll < 6 ? COMMON : roll < 8 ? RED_THROATED : PACIFIC);
        setKind(pair.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, pair);
    }

    private static final class PairData extends AgeableMob.AgeableMobGroupData {
        private final String kind;

        PairData(String kind) {
            super(0.1F);
            this.kind = kind;
        }
    }
}
