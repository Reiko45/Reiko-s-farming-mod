package io.github.reiko45.reikosfarming.kingfisher;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A kingfisher: a big-headed, dagger-billed little bird that lives by the water (see {@link Kingfishers}).
 *
 * <ul>
 *   <li>By day it sits on its perch watching the water, and every so often dives into it bill first ({@link DiveGoal}). It comes up
 *       with a minnow now and then, flies back, beats it on the perch and swallows it. It only takes minnows, never your fish.</li>
 *   <li>Between dives it flits off to another perch by the water and back, rattling as it goes.</li>
 *   <li>At night it sleeps on its perch ({@link RoostGoal}).</li>
 *   <li>One with no {@link KingfisherPerchBlock Kingfisher Perch} takes the nearest with room within
 *       {@value Kingfishers#PERCH_SEARCH} blocks.</li>
 * </ul>
 */
public class KingfisherEntity extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(KingfisherEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FEMALE = SynchedEntityData.defineId(KingfisherEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(KingfisherEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(KingfisherEntity.class, EntityDataSerializers.ITEM_STACK);

    /** How long it watches the water between dives, in ticks (and up to as long again). */
    public static final int DIVE_INTERVAL = 500;
    /** How far from it it dives, in blocks. */
    public static final int DIVE_REACH = 6;
    /** How long it beats a fish on its perch before it swallows it, in ticks. */
    public static final int BEAT_TIME = 50;
    /** How fast it dives, in blocks a tick. */
    private static final double DIVE_SPEED = 0.6;

    /** A kind of kingfisher. */
    public enum Kind {
        /** A belted kingfisher: slate blue with a shaggy crest and a white collar (she wears a rusty band, too). It rattles. */
        BELTED("belted"),
        /** A common kingfisher: brilliant blue above and orange below. It whistles. */
        COMMON("common");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            return id == 1 ? COMMON : BELTED;
        }

        static Kind byName(String name) {
            return COMMON.name.equals(name) ? COMMON : BELTED;
        }
    }

    /** What it's doing: sitting or flying, diving, beating a fish on its perch, or asleep. */
    public enum Action {
        NONE, DIVING, BEATING, ROOSTING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** The Kingfisher Perch it lives at, or null. */
    @Nullable
    private BlockPos home;
    /** Which end of the perch is its own: 0 is the top of the post, 1 the branch. */
    private int seat;
    private int nextDive;
    /** Dives it has made and minnows it has caught and eaten. Not saved. */
    private int dives;
    private int caught;
    private int eaten;

    // Wings, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;

    public KingfisherEntity(EntityType<? extends KingfisherEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
        nextDive = 40 + random.nextInt(DIVE_INTERVAL);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.FLYING_SPEED, 0.7)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    /** Kingfishers live where there's water to fish, close by. */
    public static boolean checkKingfisherSpawnRules(EntityType<KingfisherEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        return level.getRawBrightness(pos, 0) > 8 && Shores.waterNear(level, pos, 6, 1) != null;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation navigation = new FlyingPathNavigation(this, level);
        navigation.setCanOpenDoors(false);
        navigation.setCanFloat(true);
        navigation.setCanPassDoors(true);
        return navigation;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new DiveGoal());
        goalSelector.addGoal(1, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return getAction() != Action.DIVING && super.canUse();
            }
        });
        goalSelector.addGoal(2, new PanicGoal(this, 1.4));
        goalSelector.addGoal(3, new RoostGoal());
        goalSelector.addGoal(4, new EatGoal());
        goalSelector.addGoal(5, new PerchGoal());
        goalSelector.addGoal(6, new WanderGoal());
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_FEMALE, false);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    /** Whether it's a hen: a belted hen has a rusty band across her breast. */
    public boolean isFemale() {
        return entityData.get(DATA_FEMALE);
    }

    public void setFemale(boolean female) {
        entityData.set(DATA_FEMALE, female);
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** The minnow in its bill, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public int dives() {
        return dives;
    }

    public int caught() {
        return caught;
    }

    public int eaten() {
        return eaten;
    }

    /** Whether it's up and about: by day. */
    public boolean isOut() {
        return !level().isNight();
    }

    /** Makes it dive as soon as it's able to. */
    public void readyToDive() {
        nextDive = 0;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(level.getRandom().nextInt(5) < 3 ? Kind.BELTED : Kind.COMMON);
        setFemale(level.getRandom().nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its perch

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public int getSeat() {
        return seat;
    }

    /** Makes it live at the Kingfisher Perch at {@code perch} (or nowhere), on its own end of it. */
    public void setHome(@Nullable BlockPos perch, int seat) {
        home = perch == null ? null : perch.immutable();
        this.seat = seat;
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, Kingfishers.RANGE);
        } else {
            clearRestriction();
        }
    }

    /** Where it sits on its perch, or null if it hasn't one. */
    @Nullable
    public Vec3 homeSeat() {
        if (home == null || !level().isLoaded(home)) {
            return null;
        }
        BlockState state = level().getBlockState(home);
        return state.is(Kingfishers.PERCH.get()) ? KingfisherPerchBlock.seat(home, state, seat) : null;
    }

    /** Whether it's sitting on its perch. */
    public boolean isOnPerch() {
        Vec3 at = homeSeat();
        return at != null && position().distanceToSqr(at) < 0.3 * 0.3;
    }

    /** Forgets a perch that's gone, and looks for one with room. */
    private void checkHome(ServerLevel level) {
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(Kingfishers.PERCH.get())) {
            setHome(null, 0);
        }
        if (home == null && tickCount % 100 == 0) {
            for (BlockPos perch : Shores.blocksNear(level, Kingfishers.PERCH_POI.getKey(), blockPosition(), Kingfishers.PERCH_SEARCH)) {
                if (Kingfishers.takeIn(level, perch, this)) {
                    break;
                }
            }
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isPassenger() ? -1 : 4) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        flap += flapping * 2.6F;
        if (level() instanceof ServerLevel level) {
            if (tickCount % 20 == 0) {
                checkHome(level);
            }
            if (nextDive > 0) {
                nextDive--;
            }
        }
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    /** Diving, it goes where it's thrown itself; nothing slows it. */
    @Override
    public void travel(Vec3 travelVector) {
        if (isControlledByLocalInstance() && getAction() == Action.DIVING) {
            move(MoverType.SELF, getDeltaMovement());
        } else {
            super.travel(travelVector);
        }
    }

    // --- Being a small wild bird

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (!isOut() || getAction() != Action.NONE) {
            return null;
        }
        return getKind() == Kind.BELTED ? Kingfishers.RATTLE.get() : Kingfishers.WHISTLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Kingfishers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Kingfishers.DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("Female", isFemale());
        if (home != null) {
            tag.put("Perch", NbtUtils.writeBlockPos(home));
            tag.putInt("Seat", seat);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setFemale(tag.getBoolean("Female"));
        setHome(NbtUtils.readBlockPos(tag, "Perch").orElse(null), tag.getInt("Seat"));
    }

    // --- Flying about

    /** Flies to {@code to}: by a path if there is one, else straight at it. */
    void flyTo(Vec3 to, double speed) {
        if (!getNavigation().moveTo(to.x, to.y + 0.1, to.z, speed)) {
            getMoveControl().setWantedPosition(to.x, to.y + 0.1, to.z, speed);
        }
    }

    /** It settles at {@code at}, stock still. */
    void settleAt(Vec3 at) {
        getNavigation().stop();
        setPos(at.x, at.y, at.z);
        setNoGravity(false);
        setDeltaMovement(0.0, -0.1, 0.0); // its weight on the wood: it's sitting, not hovering
    }

    /** One step of the way to its seat on its perch. Returns whether it's sitting there. */
    private boolean goToSeat(int ticks) {
        Vec3 at = homeSeat();
        if (at == null) {
            return onGround();
        }
        double distance = position().distanceToSqr(at);
        if (distance < 0.45 * 0.45) {
            settleAt(at);
            return true;
        }
        if (distance < 2.5 * 2.5) {
            getNavigation().stop();
            getMoveControl().setWantedPosition(at.x, at.y + 0.05, at.z, 0.8);
        } else if (ticks % 20 == 0 || getNavigation().isDone()) {
            flyTo(at, 1.0);
        }
        return false;
    }

    /** Open water within {@value #DIVE_REACH} blocks, lower than it is, with a clear way down to it. Or null. */
    @Nullable
    public Vec3 diveSpot() {
        for (int tries = 0; tries < 16; tries++) {
            int x = getBlockX() + random.nextInt(2 * DIVE_REACH + 1) - DIVE_REACH;
            int z = getBlockZ() + random.nextInt(2 * DIVE_REACH + 1) - DIVE_REACH;
            for (int y = getBlockY(); y >= getBlockY() - DIVE_REACH; y--) {
                BlockPos at = new BlockPos(x, y, z);
                if (!level().isLoaded(at) || !Shores.isWater(level(), at) && !Shores.isOpen(level(), at)) {
                    break;
                }
                if (Shores.isSurface(level(), at)) {
                    Vec3 surface = Vec3.atBottomCenterOf(at).add(0.0, 0.7, 0.0);
                    if (surface.subtract(position()).horizontalDistance() >= 1.5 && hasClearWayTo(surface)) {
                        return surface;
                    }
                    break;
                }
            }
        }
        return null;
    }

    private boolean hasClearWayTo(Vec3 to) {
        Vec3 from = position().add(0.0, 0.5, 0.0);
        int steps = Mth.ceil(from.distanceTo(to) * 2.0);
        for (int i = 1; i < steps; i++) {
            BlockPos at = BlockPos.containing(from.lerp(to, (double) i / steps));
            if (!at.equals(home) && !level().getBlockState(at).getCollisionShape(level(), at).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** It hits the water: a splash, and maybe a minnow in its bill ({@code kingfisherCatchChance}). */
    private void plunge() {
        dives++;
        playSound(Kingfishers.DIVE.get(), 0.9F, 0.95F + random.nextFloat() * 0.1F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, getX(), Math.floor(getY()) + 1.0, getZ(), 16, 0.15, 0.05, 0.15, 0.15);
        }
        if (random.nextDouble() < Kingfishers.catchChance()) {
            carry(new ItemStack(Items.COD));
            caught++;
        }
    }

    /** It swallows the minnow in its bill. */
    void swallow() {
        ItemStack fish = getCarried();
        if (fish.isEmpty()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fish), getX(), getEyeY(), getZ(), 3, 0.05, 0.05, 0.05, 0.02);
        }
        carry(ItemStack.EMPTY);
        heal(1.0F);
        eaten++;
    }

    /** Somewhere else to sit by the water {@code min} to {@code max} blocks off: a branch, a log, a fence, or the bank. Or null. */
    @Nullable
    private Vec3 perchSpot(int min, int max) {
        for (int tries = 0; tries < 16; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            double distance = min + random.nextDouble() * (max - min);
            int x = Mth.floor(getX() + Mth.cos(angle) * distance);
            int z = Mth.floor(getZ() + Mth.sin(angle) * distance);
            if (!level().isLoaded(new BlockPos(x, getBlockY(), z))) {
                continue;
            }
            int top = level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1;
            BlockPos block = new BlockPos(x, top, z);
            BlockState state = level().getBlockState(block);
            boolean perch = state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.FENCES);
            if (!state.getFluidState().isEmpty() || hasRestriction() && !isWithinRestriction(block) || Math.abs(top - getY()) > 12
                    || !perch && !Shores.isWatersEdge(level(), block.above())) {
                continue;
            }
            double height = state.getCollisionShape(level(), block).max(Direction.Axis.Y);
            return new Vec3(x + 0.5, top + (height > 0 ? height : 1.0), z + 0.5);
        }
        return null;
    }

    // --- Goals

    /** From a perch over the water it stares down, drops bill first into it, bobs up again and flies back. */
    private final class DiveGoal extends Goal {
        private static final int STARE = 20;
        @Nullable
        private Vec3 target;
        private int ticks;
        /** Ticks since it hit the water, or -1. */
        private int wet = -1;

        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (nextDive > 0 || !isOut() || !onGround() || !getCarried().isEmpty() || isInWater() || (tickCount + getId()) % 10 != 0) {
                return false;
            }
            target = diveSpot();
            if (target == null) {
                nextDive = 100;
            }
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && ticks < 200;
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            wet = -1;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) {
                return;
            }
            ticks++;
            if (ticks <= STARE) {
                getLookControl().setLookAt(target.x, target.y, target.z, 30.0F, 80.0F);
                return;
            }
            if (wet < 0) {
                if (ticks == STARE + 1) {
                    setAction(Action.DIVING);
                    setNoGravity(true);
                    setPos(getX(), getY() + 0.3, getZ());
                }
                Vec3 way = target.subtract(position());
                setDeltaMovement(way.lengthSqr() < DIVE_SPEED * DIVE_SPEED ? way : way.normalize().scale(DIVE_SPEED));
                face(way);
                if (isInWater() || way.lengthSqr() < 0.04) {
                    wet = 0;
                    plunge();
                } else if (ticks > STARE + 60) {
                    target = null; // something got in the way
                }
                return;
            }
            wet++;
            if (wet < 5) {
                setDeltaMovement(0.0, -0.1, 0.0);
            } else if (wet < 9) {
                setDeltaMovement(0.0, 0.05, 0.0);
            } else if (wet < 24 && (isInWater() || wet < 16)) {
                setDeltaMovement(0.0, 0.3, 0.0); // up and out
            } else {
                target = null;
            }
        }

        private void face(Vec3 way) {
            float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
        }

        @Override
        public void stop() {
            target = null;
            setAction(Action.NONE);
            setNoGravity(false);
            setXRot(0.0F);
            nextDive = DIVE_INTERVAL + random.nextInt(DIVE_INTERVAL);
        }
    }

    /** With a minnow in its bill it flies back to its perch, beats it on the wood, and swallows it. */
    private final class EatGoal extends Goal {
        private int ticks;
        private int beating;

        EatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            beating = 0;
        }

        @Override
        public void tick() {
            ticks++;
            if (beating == 0 && !goToSeat(ticks) && ticks < 400) {
                if (homeSeat() == null && ticks % 40 == 1) {
                    Vec3 bank = perchSpot(1, 8);
                    if (bank != null) {
                        flyTo(bank, 1.0);
                    }
                }
                return;
            }
            setAction(Action.BEATING);
            if (++beating >= BEAT_TIME) {
                swallow();
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.BEATING) {
                setAction(Action.NONE);
            }
        }
    }

    /** At night it flies to its perch and sleeps there until morning. */
    private final class RoostGoal extends Goal {
        private int ticks;

        RoostGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut();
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
            ticks++;
            boolean there = goToSeat(ticks) || ticks > 600 && onGround();
            if (there != (getAction() == Action.ROOSTING)) {
                setAction(there ? Action.ROOSTING : Action.NONE);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.ROOSTING) {
                setAction(Action.NONE);
            }
        }
    }

    /** By day it goes back to its perch and sits there watching the water. */
    private final class PerchGoal extends Goal {
        private int ticks;
        private int sitting;

        PerchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return homeSeat() != null && random.nextInt(reducedTickDelay(isOnPerch() ? 1 : 40)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return homeSeat() != null && ticks < 400 && sitting > 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            sitting = 200 + random.nextInt(400);
        }

        @Override
        public void tick() {
            if (goToSeat(ticks + 1)) {
                sitting--;
            } else {
                ticks++;
            }
        }
    }

    /** Now and then it flits off to sit somewhere else by the water. */
    private final class WanderGoal extends Goal {
        @Nullable
        private Vec3 to;
        private int ticks;

        WanderGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(onGround() ? 160 : 20)) != 0) {
                return false;
            }
            to = perchSpot(4, 12);
            return to != null;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && ticks < 200;
        }

        @Override
        public void start() {
            ticks = 0;
            if (to != null) {
                flyTo(to, 1.0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (to == null) {
                return;
            }
            ticks++;
            double distance = position().distanceToSqr(to);
            if (distance < 0.45 * 0.45) {
                settleAt(to);
                to = null;
            } else if (distance < 2.5 * 2.5) {
                getNavigation().stop();
                getMoveControl().setWantedPosition(to.x, to.y + 0.05, to.z, 0.8);
            } else if (getNavigation().isDone()) {
                flyTo(to, 1.0);
            }
        }

        @Override
        public void stop() {
            to = null;
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        Entity attacker = source.getEntity();
        if (hurt && isAlive() && attacker != null && !level().isClientSide()) {
            Vec3 away = position().subtract(attacker.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 0.01 ? new Vec3(1.0, 0.0, 0.0) : away.normalize();
            flyTo(position().add(away.scale(8.0)).add(0.0, 4.0, 0.0), 1.4);
        }
        return hurt;
    }

    /** The other kingfishers at its perch. */
    public List<KingfisherEntity> neighbours() {
        return home != null && level() instanceof ServerLevel level
                ? Kingfishers.residents(level, home).stream().filter(bird -> bird != this).toList() : List.of();
    }
}
