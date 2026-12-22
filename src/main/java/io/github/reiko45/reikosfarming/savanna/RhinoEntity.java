package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A rhino: two tons of bad temper with poor eyes, and a little bird that sees for it.
 *
 * <ul>
 *   <li>By itself it only notices someone within {@value #WARN_RANGE} blocks. The oxpecker many carry on their backs spots them
 *       {@value #BIRD_RANGE} blocks off, flies up scolding, and has the rhino on its guard for a while. (It doesn't mind anyone
 *       creeping up quietly.)</li>
 *   <li>Its charge goes dead straight at where you were when it set off, through anything in the way, and on for a few blocks past:
 *       step aside and it thunders by. After {@value #CHARGES} it lets you be.</li>
 *   <li>In the heat of the day it looks for mud and has a good wallow, and wears it, healing as it dries, for the rest of the
 *       day.</li>
 * </ul>
 */
public class RhinoEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("white", "black");
    /** How near someone can come before it notices, on its own, and once its bird has warned it, and near its calf. */
    public static final double WARN_RANGE = 5.0;
    public static final double ALERT_RANGE = 9.0;
    public static final double CALF_RANGE = 8.0;
    /** How far off its oxpecker spots someone, how long the rhino's on its guard then, and how long the bird stays away, in ticks. */
    public static final double BIRD_RANGE = 12.0;
    public static final int ALERT_TIME = 300;
    public static final int BIRD_AWAY_TIME = 1200;
    /** How many charges it makes. */
    public static final int CHARGES = 2;
    /** How long it paws the ground first, how long it can keep up a charge, and how long it takes to turn round again, in ticks. */
    public static final int WINDUP = 14;
    public static final int CHARGE_TIME = 45;
    public static final int TURN_TIME = 25;
    /** How far past its mark it runs before it can stop, and how fast it goes, in blocks (a tick). */
    public static final double OVERSHOOT = 5.0;
    public static final double CHARGE_SPEED = 0.45;
    /** How far off it goes for mud, how long it wallows, and how long the mud stays on, in ticks. */
    public static final int WALLOW_SEARCH = 14;
    public static final int WALLOW_TIME = 140;
    public static final long MUD_TIME = 18000L;

    private static final EntityDataAccessor<Boolean> DATA_MUDDY = SynchedEntityData.defineId(RhinoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BIRD = SynchedEntityData.defineId(RhinoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WALLOWING = SynchedEntityData.defineId(RhinoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CHARGING = SynchedEntityData.defineId(RhinoEntity.class, EntityDataSerializers.BOOLEAN);

    /** Until when it's caked in mud: a game time. */
    private long muddyUntil;
    /** Whether an oxpecker keeps it company, and when that comes back after it's flown off. */
    private boolean companion;
    private long birdBackAt;
    private long alertUntil;
    private int chargesLeft;
    /** Client side: how far off its bird has flown, and how far it is into a wallow and a charge. */
    private final Ease birdGone = new Ease(0.03F);
    private final Ease wallow = new Ease(0.06F);
    private final Ease charge = new Ease(0.2F);

    public RhinoEntity(EntityType<? extends RhinoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.8)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(8, new WallowGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MUDDY, false);
        builder.define(DATA_BIRD, false);
        builder.define(DATA_WALLOWING, false);
        builder.define(DATA_CHARGING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Savanna.RHINO_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 0.0F;
    }

    @Override
    protected boolean fearsCats() {
        return isBaby();
    }

    @Override
    public double warnDistance() {
        return isAlert() ? ALERT_RANGE : WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CALF_RANGE;
    }

    @Override
    protected boolean charges() {
        return !isBaby() && Savanna.bigOnesCharge();
    }

    // --- Its bird

    /** Whether its oxpecker is on its back just now. Works on the client too. */
    public boolean hasBird() {
        return entityData.get(DATA_BIRD);
    }

    /** Gives it an oxpecker, or takes it away for good. */
    public void setBird(boolean bird) {
        companion = bird;
        entityData.set(DATA_BIRD, bird);
    }

    /** Whether its bird has just told it somebody's about. */
    public boolean isAlert() {
        return level().getGameTime() < alertUntil;
    }

    /** Which of {@code players} its oxpecker sees coming, or null: not one who's creeping, or whom the rhino wouldn't mind. */
    @Nullable
    public Player birdSees(List<? extends Player> players) {
        if (!hasBird()) {
            return null;
        }
        for (Player player : players) {
            if (player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && !player.isCrouching() && minds(player)
                    && distanceToSqr(player) <= BIRD_RANGE * BIRD_RANGE) {
                return player;
            }
        }
        return null;
    }

    /** Its oxpecker flies up scolding at {@code player}, and has it on its guard. */
    public void flushBird(Player player) {
        long now = level().getGameTime();
        entityData.set(DATA_BIRD, false);
        birdBackAt = now + BIRD_AWAY_TIME;
        alertUntil = now + ALERT_TIME;
        getLookControl().setLookAt(player);
        playSound(Savanna.OXPECKER_CALL.get(), 1.2F, 0.95F + random.nextFloat() * 0.1F);
    }

    // --- Mud

    /** Whether it's caked in mud. Works on the client too. */
    public boolean isMuddy() {
        return entityData.get(DATA_MUDDY);
    }

    /** Whether it's rolling about in the mud. Works on the client too. */
    public boolean isWallowing() {
        return entityData.get(DATA_WALLOWING);
    }

    public void setWallowing(boolean wallowing) {
        entityData.set(DATA_WALLOWING, wallowing);
    }

    /** It gets up from its wallow, muddy for {@value #MUD_TIME} ticks. */
    public void getMuddy() {
        muddyUntil = level().getGameTime() + MUD_TIME;
        entityData.set(DATA_MUDDY, true);
    }

    /** Whether it's hot enough for a wallow, and it hasn't had one. */
    public boolean wantsMud() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return !isMuddy() && time > 3500 && time < 11000 && !level().isRaining() && !isFleeing() && getTarget() == null && !isLeashed();
    }

    /** The nearest mud it can walk to within {@value #WALLOW_SEARCH} blocks, or null. */
    @Nullable
    public BlockPos findMud(ServerLevel level) {
        List<BlockPos> mud = new ArrayList<>();
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-WALLOW_SEARCH, -4, -WALLOW_SEARCH), at.offset(WALLOW_SEARCH, 2, WALLOW_SEARCH))) {
            if (level.getBlockState(pos).is(Savanna.WALLOWS) && level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    && level.getFluidState(pos.above(2)).isEmpty()) {
                mud.add(pos.immutable());
            }
        }
        mud.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (BlockPos pos : mud.subList(0, Math.min(3, mud.size()))) {
            Path way = WayThere.plan(this, pos.above(), 1);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    // --- Its charge

    /** Whether it's in full charge. Works on the client too. */
    public boolean isCharging() {
        return entityData.get(DATA_CHARGING);
    }

    @Override
    public void chargeAfterWarning(LivingEntity target) {
        super.chargeAfterWarning(target);
        chargesLeft = CHARGES;
    }

    /** Where a charge at {@code target} ends up: straight on past where they're standing now. */
    public Vec3 aimAt(LivingEntity target) {
        Vec3 line = target.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        Vec3 way = line.lengthSqr() < 1.0E-4 ? getForward().multiply(1.0, 0.0, 1.0).normalize() : line.normalize();
        return target.position().add(way.scale(OVERSHOOT));
    }

    /** Hits everyone in its path, except its own kind, once a charge. */
    private void ram(List<LivingEntity> hit) {
        for (LivingEntity other : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.35, 0.0, 0.35),
                other -> other != this && other.isAlive() && other.getType() != getType() && !hit.contains(other)
                        && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(other))) {
            hit.add(other);
            doHurtTarget(other);
            other.setDeltaMovement(other.getDeltaMovement().add(0.0, 0.25, 0.0));
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            birdGone.tick(!hasBird());
            wallow.tick(isWallowing());
            charge.tick(isCharging());
            return;
        }
        if (isMuddy()) {
            if (level().getGameTime() >= muddyUntil) {
                entityData.set(DATA_MUDDY, false);
            } else if (tickCount % 200 == 0) {
                heal(1.0F);
            }
        }
        if (companion && !isBaby() && (tickCount + getId()) % 10 == 0) {
            if (hasBird()) {
                Player player = birdSees(level().players());
                if (player != null) {
                    flushBird(player);
                }
            } else if (level().getGameTime() >= birdBackAt && getTarget() == null) {
                entityData.set(DATA_BIRD, true);
            }
        }
    }

    /** How far off its bird has flown, 0 (on its back) to 1 (gone). Client side. */
    public float getBirdGone(float partialTick) {
        return birdGone.at(partialTick);
    }

    /** How far down in the mud it is, 0 to 1. Client side. */
    public float getWallow(float partialTick) {
        return wallow.at(partialTick);
    }

    /** How low its horn is, charging, 0 to 1. Client side. */
    public float getCharge(float partialTick) {
        return charge.at(partialTick);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        setBird(!isBaby() && random.nextInt(3) != 0);
        return data;
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Savanna.RHINO_AMBIENT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Savanna.RHINO_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Savanna.RHINO_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Savanna.RHINO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Savanna.RHINO_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, isCharging() ? 0.5F : 0.12F, 1.1F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Companion", companion);
        if (isMuddy()) {
            tag.putLong("MuddyUntil", muddyUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBird(tag.getBoolean("Companion"));
        muddyUntil = tag.getLong("MuddyUntil");
        entityData.set(DATA_MUDDY, muddyUntil > level().getGameTime());
    }

    // --- Goals

    /** It paws the ground, puts its head down, and comes, dead straight. */
    private final class ChargeGoal extends Goal {
        private final List<LivingEntity> hit = new ArrayList<>();
        private Vec3 way = Vec3.ZERO;
        private double toGo;
        private int ticks;
        private boolean running;

        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return charges() && getTarget() != null && onGround();
        }

        @Override
        public boolean canContinueToUse() {
            return running || charges() && getTarget() != null && getTarget().isAlive() && chargesLeft > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            chargesLeft = Math.max(1, chargesLeft);
            ticks = 0;
            running = false;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            ticks++;
            LivingEntity target = getTarget();
            if (!running) {
                if (target == null) {
                    return;
                }
                getLookControl().setLookAt(target, 40.0F, 30.0F);
                setYBodyRot(yHeadRot);
                if (ticks == 1) {
                    setWarning(true);
                    playSound(getWarningSound(), 1.5F, getVoicePitch());
                }
                if (ticks >= WINDUP) {
                    Vec3 mark = aimAt(target);
                    Vec3 line = mark.subtract(position()).multiply(1.0, 0.0, 1.0);
                    toGo = line.length();
                    way = line.normalize();
                    running = true;
                    ticks = 0;
                    hit.clear();
                    setWarning(false);
                    entityData.set(DATA_CHARGING, true);
                }
                return;
            }
            float yaw = (float) Math.toDegrees(Math.atan2(-way.x, way.z));
            setYRot(yaw);
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            setDeltaMovement(way.x * CHARGE_SPEED, getDeltaMovement().y, way.z * CHARGE_SPEED);
            hasImpulse = true;
            toGo -= CHARGE_SPEED;
            ram(hit);
            if (level() instanceof ServerLevel level && ticks % 2 == 0) {
                BlockState ground = getBlockStateOn();
                if (!ground.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.1, getZ(), 6, 0.6, 0.1, 0.6, 0.05);
                }
            }
            if (toGo <= 0.0 || ticks >= CHARGE_TIME || horizontalCollision) {
                running = false;
                ticks = -TURN_TIME;
                entityData.set(DATA_CHARGING, false);
                if (--chargesLeft <= 0) {
                    setTarget(null);
                    appease();
                }
            }
        }

        @Override
        public void stop() {
            running = false;
            setWarning(false);
            entityData.set(DATA_CHARGING, false);
        }
    }

    /** In the heat of the day it finds some mud and rolls about in it. */
    private final class WallowGoal extends Goal {
        @Nullable
        private BlockPos mud;
        private int nextLook;
        private int ticks;
        private int wallowing;

        WallowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !wantsMud() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(200 + random.nextInt(100));
            mud = findMud(level);
            return mud != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mud != null && ticks < 600 && !isFleeing() && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            wallowing = 0;
            walk();
        }

        private void walk() {
            if (mud != null) {
                getNavigation().moveTo(mud.getX() + 0.5, mud.getY() + 1.0, mud.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void tick() {
            if (mud == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            double dx = mud.getX() + 0.5 - getX();
            double dz = mud.getZ() + 0.5 - getZ();
            if (wallowing == 0 && dx * dx + dz * dz > 1.8 * 1.8) {
                if (getNavigation().isDone() && !closeIn(Vec3.atBottomCenterOf(mud.above())) && ticks % 10 == 0) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            setWallowing(true);
            if (wallowing++ % 12 == 0) {
                playSound(SoundEvents.MUD_STEP, 1.0F, 0.7F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(mud)), getX(), getY() + 0.3, getZ(), 16, 0.8,
                        0.2, 0.8, 0.1);
            }
            if (wallowing >= WALLOW_TIME) {
                getMuddy();
                mud = null;
            }
        }

        @Override
        public void stop() {
            setWallowing(false);
            getNavigation().stop();
            mud = null;
        }
    }
}
