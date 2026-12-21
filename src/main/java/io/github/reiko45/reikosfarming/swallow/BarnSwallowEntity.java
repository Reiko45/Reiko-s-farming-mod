package io.github.reiko45.reikosfarming.swallow;

import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A barn swallow: a small, slim bird with a glossy steel-blue back and wings, a rusty-red forehead and throat over a thin blue
 * breast band, a warm buff belly, long pointed wings and a deeply forked tail with long outer streamers. It's a wild bird, never
 * tamed, that lives in a {@link SwallowNestBlock Swallow Nest} (see {@link BarnSwallows}).
 *
 * <ul>
 *   <li>By day, in fine weather, it's on the wing: skimming low over the ground within {@code swallowRadius} blocks of its nest,
 *       fast and twisting. It sees an animal pestered by {@link Flies flies} up to {@value #FLY_SIGHT} blocks off, swoops in over
 *       its back and snaps the flies up.</li>
 *   <li>At dusk and in the rain it goes in to roost in its nest (out of the world). With no nest, it drops down and sits where
 *       it lands until it's fine again.</li>
 *   <li>With chicks in the nest, it carries home what it catches (a beakful from the air now and then, two from a fly-pestered
 *       animal) and feeds them, until they fledge.</li>
 *   <li>One with no nest (from a spawn egg, or whose nest was broken) moves into the nearest nest with room within
 *       {@value BarnSwallows#NEST_SEARCH} blocks. A young one fresh from the nest that finds none flies off after a day to find a
 *       barn of its own.</li>
 * </ul>
 */
public class BarnSwallowEntity extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(BarnSwallowEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_YOUNG = SynchedEntityData.defineId(BarnSwallowEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far a swallow sees an animal pestered by flies, in blocks. */
    public static final int FLY_SIGHT = 20;
    /** The most bugs it carries home to its chicks at once, in beakfuls. */
    public static final int MAX_BEAKFUL = 4;
    /** How many beakfuls it carries home at a time: once it has this many, it takes them to the chicks. */
    public static final int FEEDING_TRIP = 2;
    /** How long it takes to catch a beakful of bugs out of the air, in ticks of flying. */
    public static final int FORAGE_TIME = 900;
    /** How long a young swallow with no nest stays about before it flies off to find a barn of its own, in ticks: a day. */
    public static final int WANDER_TIME = 24000;
    /** How close to the point over an animal's back it must come to snap up its flies, in blocks. */
    public static final double SNAP_REACH = 1.6;
    /** How long a swallow tries to get home before it finds its way in all the same, in ticks. */
    private static final int HOMING_TIME = 400;
    /** How close to its nest a swallow must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 24;

    /** The Swallow Nest it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** Beakfuls of bugs it's carrying home to its chicks. */
    private int beakful;
    /** Ticks of flying towards its next beakful from the air. */
    private int foraging;
    /** How long it's been about with no nest, in ticks (only counted for young ones). */
    private int homeless;

    // Wing flapping, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;

    public BarnSwallowEntity(EntityType<? extends BarnSwallowEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 20, true);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 32.0);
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
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GoHomeGoal());
        goalSelector.addGoal(2, new HuntFliesGoal());
        goalSelector.addGoal(3, new PerchGoal());
        goalSelector.addGoal(4, new SkimGoal());
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RESTING, false);
        builder.define(DATA_YOUNG, false);
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the Swallow Nest at {@code nest} (or nowhere), and keep within hunting reach of it. */
    public void setHome(@Nullable BlockPos nest) {
        home = nest == null ? null : nest.immutable();
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, BarnSwallows.nestRadius());
            homeless = 0;
        } else {
            clearRestriction();
        }
    }

    /** Its Swallow Nest, if it's loaded and it still lives there. */
    @Nullable
    public SwallowNestBlockEntity homeNest() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof SwallowNestBlockEntity nest)) {
            return null;
        }
        return nest.isHomeOf(this) ? nest : null;
    }

    /** Whether it's out on the wing now: by day, in fine weather. */
    public boolean isOut() {
        return BarnSwallows.isOutTime(level());
    }

    /** Whether it's a young one just out of the nest, with no nest of its own yet: duller, with short tail streamers. */
    public boolean isYoung() {
        return entityData.get(DATA_YOUNG);
    }

    /** Whether it looks like a young one. Works on the client too. */
    public boolean isYoungLooking() {
        return isYoung();
    }

    void setYoung(boolean young) {
        entityData.set(DATA_YOUNG, young);
        homeless = 0;
    }

    /** Whether it's sitting still. Works on the client too. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    public int beakful() {
        return beakful;
    }

    /** Hands over the bugs it's carrying (to the chicks), and has none left. */
    int dropBeakful() {
        int carried = beakful;
        beakful = 0;
        return carried;
    }

    /** Whether there are chicks at home waiting to be fed. */
    public boolean hasChicksToFeed() {
        SwallowNestBlockEntity nest = homeNest();
        return nest != null && nest.brood() == Brood.CHICKS;
    }

    /** Catches {@code beakfuls} more bugs for its chicks, if it has any to take them to (if not, it eats them itself). */
    private void gather(int beakfuls) {
        if (hasChicksToFeed()) {
            beakful = Math.min(MAX_BEAKFUL, beakful + beakfuls);
        }
    }

    // --- Hunting flies

    /**
     * The animal pestered by flies it goes for: the nearest one it can see within {@value #FLY_SIGHT} blocks (and within reach of
     * its nest), or null.
     */
    @Nullable
    public Animal spotFlies() {
        int reach = BarnSwallows.nestRadius();
        List<Animal> animals = level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(FLY_SIGHT, 8.0, FLY_SIGHT),
                animal -> animal.isAlive() && Flies.hasFlies(animal)
                        && (home == null || home.distToCenterSqr(animal.position()) <= (double) reach * reach));
        Animal nearest = null;
        double best = Double.MAX_VALUE;
        for (Animal animal : animals) {
            double distance = distanceToSqr(animal);
            if (distance < best && distance <= FLY_SIGHT * FLY_SIGHT) {
                best = distance;
                nearest = animal;
            }
        }
        return nearest;
    }

    /** Where it swoops to catch {@code animal}'s flies: just over its back. */
    public static Vec3 overBackOf(Animal animal) {
        return animal.position().add(0.0, animal.getBbHeight() + 0.4, 0.0);
    }

    /**
     * Snaps up the flies round {@code animal}: they're gone, its nest counts the catch, and (with chicks at home) it has two
     * beakfuls more to take them. Returns whether there were any.
     */
    public boolean catchFlies(Animal animal) {
        if (!(level() instanceof ServerLevel level) || !Flies.remove(animal)) {
            return false;
        }
        Vec3 at = overBackOf(animal);
        level.sendParticles(BarnSwallows.FLY.get(), at.x, at.y - 0.3, at.z, 4, 0.3, 0.2, 0.3, 0.0);
        playSound(BarnSwallows.SWALLOW_TWITTER.get(), 0.5F, getVoicePitch() * 1.1F);
        SwallowNestBlockEntity nest = homeNest();
        if (nest != null) {
            nest.recordCatch();
        }
        gather(2);
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        calculateFlapping();
        if (!level().isClientSide() && tickCount % 20 == 0) {
            checkHome();
        }
        if (!level().isClientSide() && isOut() && isFlying() && home != null && ++foraging >= FORAGE_TIME) {
            foraging = 0;
            gather(1);
        }
    }

    /**
     * Forgets a nest that's gone (or someone else's now); a swallow with none looks for one with room nearby, and a young one
     * that's found none for a day flies off to find a barn of its own (once no one's about to see it go).
     */
    private void checkHome() {
        if (home != null && level().isLoaded(home) && homeNest() == null) {
            setHome(null);
        }
        if (home != null || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (tickCount % 100 == 0) {
            BarnSwallows.nestWithRoomNear(level, blockPosition(), BarnSwallows.NEST_SEARCH).ifPresent(nest -> nest.takeIn(this));
        }
        if (home == null && isYoung()) {
            homeless += 20;
            if (homeless >= WANDER_TIME && level.getNearestPlayer(this, 24.0) == null) {
                discard();
            }
        }
    }

    private void calculateFlapping() {
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isPassenger() ? -1 : 4) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        flap += flapping * 2.6F;
    }

    @Override
    public boolean isFlying() {
        return !onGround();
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** Wild swallows don't wander off and vanish: they come back to the same barn. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !isResting() && super.isPushable();
    }

    // --- Sounds: a twittering chatter on the wing

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && !isResting() ? BarnSwallows.SWALLOW_TWITTER.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BarnSwallows.SWALLOW_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BarnSwallows.SWALLOW_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Nest", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("Beakful", beakful);
        tag.putBoolean("Young", isYoung());
        tag.putInt("Homeless", homeless);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(NbtUtils.readBlockPos(tag, "Nest").orElse(null));
        beakful = tag.getInt("Beakful");
        entityData.set(DATA_YOUNG, tag.getBoolean("Young"));
        homeless = tag.getInt("Homeless");
    }

    // --- Goals

    /** At dusk and in the rain it flies home and goes in; with a beakful for its chicks, it takes it to them. */
    private final class GoHomeGoal extends Goal {
        private int tries;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return home != null && (!isOut() || beakful >= FEEDING_TRIP && hasChicksToFeed()) && homeNest() != null;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            tries = 0;
            setResting(false);
            fly();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            SwallowNestBlockEntity nest = homeNest();
            if (nest == null || home == null) {
                return;
            }
            tries++;
            Vec3 door = BarnSwallows.doorOf(home, nest.facing());
            double distance = position().add(0.0, getBbHeight() * 0.5, 0.0).distanceToSqr(door);
            // At the nest, it goes in (or feeds the chicks); if it can't find its way there for a while, it gets home all the same.
            if (distance < 1.2 * 1.2 || tries > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH) {
                if (isOut()) {
                    nest.feed(dropBeakful());
                    playSound(BarnSwallows.SWALLOW_TWITTER.get(), 0.5F, 1.6F);
                } else {
                    nest.admit(BarnSwallowEntity.this);
                }
                return;
            }
            if (tries % 20 == 0 || getNavigation().isDone()) {
                fly();
            }
            getLookControl().setLookAt(door);
        }

        private void fly() {
            SwallowNestBlockEntity nest = homeNest();
            if (nest == null || home == null) {
                return;
            }
            Vec3 door = BarnSwallows.doorOf(home, nest.facing());
            if (!getNavigation().moveTo(door.x, door.y, door.z, 1.3)) {
                getMoveControl().setWantedPosition(door.x, door.y, door.z, 1.3);
            }
        }
    }

    /** By day it spots an animal pestered by flies, swoops in over its back and snaps them up. */
    private final class HuntFliesGoal extends Goal {
        @Nullable
        private Animal pestered;
        private int chased;
        private int nextLook;

        HuntFliesGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            pestered = spotFlies();
            return pestered != null;
        }

        @Override
        public boolean canContinueToUse() {
            return pestered != null && pestered.isAlive() && Flies.hasFlies(pestered) && isOut() && chased < 400
                    && distanceToSqr(pestered) < (FLY_SIGHT + 8) * (FLY_SIGHT + 8);
        }

        @Override
        public void start() {
            chased = 0;
            setResting(false);
        }

        @Override
        public void stop() {
            pestered = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (pestered == null) {
                return;
            }
            chased++;
            Vec3 over = overBackOf(pestered);
            getLookControl().setLookAt(over.x, over.y, over.z);
            if (position().add(0.0, getBbHeight() * 0.5, 0.0).distanceToSqr(over) < SNAP_REACH * SNAP_REACH) {
                catchFlies(pestered);
                return;
            }
            if (chased % 10 == 0 || getNavigation().isDone()) {
                if (!getNavigation().moveTo(over.x, over.y, over.z, 1.5)) {
                    getMoveControl().setWantedPosition(over.x, over.y, over.z, 1.5);
                }
            }
        }
    }

    /** At night or in the rain, a swallow with nowhere to go drops down and sits where it lands. */
    private final class PerchGoal extends Goal {
        PerchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut() && homeNest() == null;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void stop() {
            setResting(false);
            setNoGravity(false);
        }

        @Override
        public void tick() {
            setNoGravity(false);
            setResting(onGround());
        }
    }

    /** On the wing: skimming low and fast over the ground round its nest, twisting this way and that after insects. */
    private final class SkimGoal extends Goal {
        SkimGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isOut() && getNavigation().isDone() && random.nextInt(reducedTickDelay(5)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && getNavigation().isInProgress();
        }

        @Override
        public void start() {
            setResting(false);
            Vec3 to = skimSpot();
            if (to != null) {
                getNavigation().moveTo(to.x, to.y, to.z, 1.1);
            }
        }

        /** A spot 4 to 12 blocks off, a block or a few over the ground, within reach of its nest. */
        @Nullable
        private Vec3 skimSpot() {
            int radius = BarnSwallows.nestRadius();
            for (int tries = 0; tries < 6; tries++) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                double distance = 4.0 + random.nextDouble() * 8.0;
                double x = getX() + Mth.cos(angle) * distance;
                double z = getZ() + Mth.sin(angle) * distance;
                if (home != null) {
                    double dx = x - (home.getX() + 0.5);
                    double dz = z - (home.getZ() + 0.5);
                    if (dx * dx + dz * dz > (double) radius * radius) {
                        continue;
                    }
                }
                BlockPos column = BlockPos.containing(x, getY(), z);
                if (!level().isLoaded(column)) {
                    continue;
                }
                int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
                // Low over the fields, or under the roof it's flying about in.
                double y = Math.min(ground + 1.2 + random.nextDouble() * 3.0, getY() + 3.0);
                Vec3 spot = new Vec3(x, Math.max(y, getY() - 3.0), z);
                if (level().noCollision(BarnSwallowEntity.this, getBoundingBox().move(spot.subtract(position())))) {
                    return spot;
                }
            }
            return home != null ? Vec3.atCenterOf(home).add(random.nextDouble() * 6.0 - 3.0, -1.5, random.nextDouble() * 6.0 - 3.0) : null;
        }
    }
}
