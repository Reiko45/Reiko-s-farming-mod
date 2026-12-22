package io.github.reiko45.reikosfarming.arctic;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A narwhal: a mottled grey whale of the frozen ocean with, on most of the bulls and a few of the cows, a tusk as long as it is,
 * twisted like a stick of barley sugar (see {@link ArcticLife}).
 *
 * <ul>
 *   <li>It takes one fish, and a flick of its tusk stuns the rest of the shoal ({@link #stunShoal}): they hang there for the taking.</li>
 *   <li>Two tusked ones that meet come up nose to nose, raise their tusks out of the water and cross them ({@link #tusk}). Sometimes
 *       ({@code narwhalTuskChance}) the tip of one snaps off, and grows back: a Narwhal Tusk Tip, for an Alicorn Cup.</li>
 *   <li>One that's been fed goes ahead of your boat through the ice, and breaks you a way ({@link LeadGoal}).</li>
 * </ul>
 */
public class NarwhalEntity extends IceWhale {
    private static final EntityDataAccessor<Boolean> DATA_TUSK = SynchedEntityData.defineId(NarwhalEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_OLD = SynchedEntityData.defineId(NarwhalEntity.class, EntityDataSerializers.BOOLEAN);

    /** How far off the shoal feels its tusk, in blocks, and how long it's stunned, in ticks. */
    public static final double STUN_REACH = 3.5;
    public static final int STUN_TIME = 200;
    /** How long two cross tusks, in ticks, and how far apart they are to do it, in blocks. */
    public static final int TUSKING_TIME = 160;
    public static final double TUSKING_GAP = 2.9;
    /** How far it sees another to cross tusks with, in blocks. */
    public static final double TUSKING_RANGE = 16.0;
    /** How far off it sees a friend's boat, and how far ahead of it it swims, in blocks. */
    public static final double LEAD_RANGE = 20.0;
    public static final double LEAD = 4.5;

    /** What it's doing: nothing in particular, breathing, crossing tusks or jabbing at a shoal. */
    public enum Action {
        NONE, BREATHING, TUSKING, STUNNING
    }

    /** The one it's crossing tusks with. */
    @Nullable
    private NarwhalEntity rival;
    /** It looks for another to cross tusks with as soon as it can. */
    private boolean eager;
    /** Not saved. */
    private int stunned;
    private int tuskings;

    public NarwhalEntity(EntityType<? extends NarwhalEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreatheGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.2));
        goalSelector.addGoal(3, new TuskingGoal());
        goalSelector.addGoal(4, new LeadGoal());
        goalSelector.addGoal(5, new FeedGoal(5));
        goalSelector.addGoal(6, new HuntGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new PodGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TUSK, false);
        builder.define(DATA_OLD, false);
    }

    // --- What it is and what it's doing

    /** Whether it has a tusk, or will have when it's grown. */
    public boolean hasTusk() {
        return entityData.get(DATA_TUSK);
    }

    public void setTusk(boolean tusk) {
        entityData.set(DATA_TUSK, tusk);
    }

    /** Old ones have gone nearly white. */
    public boolean isOld() {
        return entityData.get(DATA_OLD);
    }

    public void setOld(boolean old) {
        entityData.set(DATA_OLD, old);
    }

    /** The name of its skin's texture. */
    public String coat() {
        return "narwhal/" + (isBaby() ? "calf" : isOld() ? "old" : "mottled");
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Override
    protected int breathingAction() {
        return Action.BREATHING.ordinal();
    }

    @Override
    protected SoundEvent voice() {
        return ArcticLife.NARWHAL_CLICKS.get();
    }

    /** How many fish it has stunned. */
    public int stunned() {
        return stunned;
    }

    public int tuskings() {
        return tuskings;
    }

    public void setEager(boolean eager) {
        this.eager = eager;
    }

    // --- Fishing

    @Override
    protected void caught(Entity prey) {
        if (hasTusk()) {
            stunShoal();
        }
    }

    /** A jab of its tusk, and every wild fish close by is stunned. Returns how many. */
    public int stunShoal() {
        act(Action.STUNNING.ordinal(), 14);
        playSound(ArcticLife.TUSK_CLACK.get(), 0.9F, 0.8F);
        List<Mob> shoal = level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(STUN_REACH), Shores::isWildFish);
        for (Mob fish : shoal) {
            fish.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_TIME, 6), this);
            fish.getNavigation().stop();
            fish.setDeltaMovement(Vec3.ZERO);
            spray(ParticleTypes.CRIT, fish.position().add(0.0, fish.getBbHeight() + 0.2, 0.0), 4, 0.15, 0.1, 0.05);
        }
        stunned += shoal.size();
        return shoal.size();
    }

    // --- Crossing tusks

    private boolean canTusk() {
        return hasTusk() && !isBaby() && isInWater() && rival == null && getAction() == Action.NONE && !isInLove();
    }

    /** Its tusk clacks against {@code other}'s for the last time, and sometimes ({@code narwhalTuskChance}) the tip of one comes off. Returns it, or null. */
    @Nullable
    public ItemEntity tusk(NarwhalEntity other) {
        tuskings++;
        other.tuskings++;
        if (random.nextDouble() >= ArcticLife.tuskChance()) {
            return null;
        }
        NarwhalEntity loser = random.nextBoolean() ? this : other;
        Vec3 at = position().lerp(other.position(), 0.5).add(0.0, getBbHeight() + 0.6, 0.0);
        ItemEntity tip = new ItemEntity(level(), at.x, at.y, at.z, new ItemStack(ArcticLife.TUSK_TIP.get()));
        tip.setExtendedLifetime(); // someone has to find it first
        level().addFreshEntity(tip);
        loser.playSound(ArcticLife.TUSK_SNAP.get(), 1.0F, 1.0F);
        return tip;
    }

    // --- Calves

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        NarwhalEntity calf = ArcticLife.NARWHAL.get().create(level);
        if (calf != null) {
            calf.setTusk(random.nextInt(100) < 57);
            calf.setTrusting(true);
        }
        return calf;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        // The bulls, and one cow in seven.
        setTusk(level.getRandom().nextInt(100) < 57);
        setOld(level.getRandom().nextInt(4) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Tusk", hasTusk());
        tag.putBoolean("Old", isOld());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTusk(tag.getBoolean("Tusk"));
        setOld(tag.getBoolean("Old"));
    }

    // --- Goals

    /** Two of them meet at the top of the water, rise up in front of each other and rub their tusks together, gently. */
    private final class TuskingGoal extends Goal {
        private Vec3 place = Vec3.ZERO;
        private int ticks;
        private int crossed;

        TuskingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (rival != null) {
                return rival.isAlive();
            }
            if (!canTusk() || !eager && random.nextInt(reducedTickDelay(3600)) != 0) {
                return false;
            }
            NarwhalEntity other = nearest(NarwhalEntity.class, TUSKING_RANGE, found -> found.canTusk() && isClearTo(found.position()));
            if (other == null) {
                return false;
            }
            rival = other;
            other.rival = NarwhalEntity.this;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return rival != null && rival.isAlive() && rival.rival == NarwhalEntity.this && ticks < 900 && crossed < TUSKING_TIME && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            crossed = 0;
            eager = false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (rival == null) {
                return;
            }
            ticks++;
            // Halfway between them, each its half of the gap back from it, at the top.
            Vec3 middle = position().lerp(rival.position(), 0.5);
            Vec3 way = rival.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            way = way.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, getYRot()) : way.normalize();
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.2, getZ()));
            place = new Vec3(middle.x, top - getBbHeight() * 0.95, middle.z).subtract(way.scale(TUSKING_GAP / 2.0));
            if (position().distanceToSqr(place) > 0.5) {
                swimTo(place, 1.1);
            } else {
                setDeltaMovement(getDeltaMovement().scale(0.7).add(0.0, (place.y - getY()) * 0.05, 0.0));
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 8.0F));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
            boolean ready = position().distanceToSqr(rival.position()) < Mth.square(TUSKING_GAP + 1.0);
            if (!ready && crossed == 0) {
                return;
            }
            setAction(Action.TUSKING);
            crossed++;
            boolean leads = getId() < rival.getId();
            if (leads && crossed % 16 == 8) {
                playSound(ArcticLife.TUSK_CLACK.get(), 0.8F, 0.9F + random.nextFloat() * 0.25F);
                spray(ParticleTypes.SPLASH, new Vec3(middle.x, top, middle.z), 8, 0.4, 0.05, 0.1);
            }
            if (leads && crossed == TUSKING_TIME) {
                tusk(rival);
            }
        }

        @Override
        public void stop() {
            rival = null;
            setAction(Action.NONE);
        }
    }

    /** With a friend in a boat close by, it goes on ahead of them, and breaks the ice in their way. */
    private final class LeadGoal extends Goal {
        @Nullable
        private Player friend;
        private int ticks;

        LeadGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (!isTrusting() || isBaby() || !isInWater() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            friend = nearest(Player.class, LEAD_RANGE, player -> !player.isSpectator() && player.getVehicle() instanceof Boat);
            return friend != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && friend.getVehicle() instanceof Boat && distanceToSqr(friend) < Mth.square(LEAD_RANGE * 1.5);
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
            Entity boat = friend == null ? null : friend.getVehicle();
            if (boat == null) {
                return;
            }
            ticks++;
            Vec3 ahead = boat.position().add(Vec3.directionFromRotation(0.0F, boat.getYRot()).scale(LEAD));
            double far = position().subtract(ahead).horizontalDistance();
            swimTo(new Vec3(ahead.x, boat.getY() - getBbHeight() - 0.4, ahead.z), Mth.clamp(far * 0.45, 0.5, 2.6));
            if (ticks % 5 == 0) {
                clearWay(boat);
            }
        }
    }

    /** Breaks the ice between it and {@code boat}, a boat's width across. Returns how many blocks of it. */
    public int clearWay(Entity boat) {
        int broken = 0;
        Vec3 to = position().subtract(boat.position()).multiply(1.0, 0.0, 1.0);
        double far = Math.min(to.length(), LEAD + 2.0);
        if (far < 0.5) {
            return 0;
        }
        Vec3 way = to.normalize();
        for (double along = 0.5; along <= far; along += 0.75) {
            Vec3 at = boat.position().add(way.scale(along));
            for (int side = -1; side <= 1; side++) {
                for (int up = -1; up <= 0; up++) {
                    BlockPos pos = BlockPos.containing(at.x - way.z * side, boat.getY() + 0.1 + up, at.z + way.x * side);
                    if (level().getBlockState(pos).is(Blocks.ICE) && breakIce(pos)) {
                        broken++;
                    }
                }
            }
        }
        return broken;
    }

    /** For all its tusk, it's no fighter. */
    @Override
    public boolean canAttack(LivingEntity target) {
        return false;
    }
}
