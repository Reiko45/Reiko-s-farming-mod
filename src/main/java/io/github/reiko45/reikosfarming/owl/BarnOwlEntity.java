package io.github.reiko45.reikosfarming.owl;

import io.github.reiko45.reikosfarming.mice.MouseEntity;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A barn owl: a pale, round-headed owl with a white heart-shaped face, dark eyes, a golden-buff back finely flecked with grey,
 * white underparts and long feathered legs. It's a wild bird, never tamed, that lives in an {@link OwlBoxBlock Owl Box}
 * (see {@link BarnOwls}).
 *
 * <ul>
 *   <li>By day it roosts: in its box, asleep (it isn't in the world at all then), or, with no box, sitting still wherever it
 *       is with its eyes shut.</li>
 *   <li>At night it flies about within {@code owlBoxRadius} blocks of its box, hunting by ear: it hears a mouse within
 *       {@value #HEARING} blocks (through walls and all), swoops and catches it, and takes it home. An owl with no box eats
 *       where it is and drops the pellet on the spot.</li>
 *   <li>An owl with no box (from a spawn egg, or whose box was broken) moves into the nearest empty Owl Box within
 *       {@value BarnOwls#BOX_SEARCH} blocks.</li>
 * </ul>
 */
public class BarnOwlEntity extends PathfinderMob implements FlyingAnimal {
    private static final EntityDataAccessor<Boolean> DATA_RESTING = SynchedEntityData.defineId(BarnOwlEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far an owl hears a mouse, in blocks. */
    public static final int HEARING = 16;
    /** The most catches an owl carries home at once; it goes home with the first. */
    public static final int MAX_CATCHES = 3;
    /** How long an owl tries to get home before it finds its way in all the same, in ticks. */
    private static final int HOMING_TIME = 400;
    /** How close to its box an owl must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 24;

    /** The Owl Box it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** Mice it has caught and not yet taken home. */
    private int catchesToTakeHome;

    // Wing flapping, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;

    public BarnOwlEntity(EntityType<? extends BarnOwlEntity> type, Level level) {
        super(type, level);
        moveControl = new FlyingMoveControl(this, 10, false);
        setPathfindingMalus(PathType.DANGER_FIRE, -1.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, -1.0F);
        setPathfindingMalus(PathType.WATER, -1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.FLYING_SPEED, 0.6)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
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
        goalSelector.addGoal(2, new HuntGoal());
        goalSelector.addGoal(3, new RoostGoal());
        goalSelector.addGoal(4, new NightFlightGoal());
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RESTING, false);
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the Owl Box at {@code box} (or nowhere), and keep within hunting reach of it. */
    public void setHome(@Nullable BlockPos box) {
        home = box == null ? null : box.immutable();
        if (home != null) {
            setPersistenceRequired();
            restrictTo(home, BarnOwls.boxRadius());
        } else {
            clearRestriction();
        }
    }

    /** Its Owl Box, if it's loaded and it still lives there. */
    @Nullable
    public OwlBoxBlockEntity homeBox() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof OwlBoxBlockEntity box)) {
            return null;
        }
        return box.isHomeOf(this) ? box : null;
    }

    /** Whether it's out at night now: not roosting. */
    public boolean isOut() {
        return BarnOwls.isNight(level());
    }

    /** Whether it's sitting still with its eyes shut. Works on the client too. */
    public boolean isResting() {
        return entityData.get(DATA_RESTING);
    }

    void setResting(boolean resting) {
        entityData.set(DATA_RESTING, resting);
    }

    public int catchesToTakeHome() {
        return catchesToTakeHome;
    }

    /** Hands over the catches it brought home (its box turns them into pellets), and has none left to carry. */
    int takeCatchesHome() {
        int brought = catchesToTakeHome;
        catchesToTakeHome = 0;
        return brought;
    }

    // --- Hunting

    /** The mouse it hears best: the nearest one within {@value #HEARING} blocks (and within reach of its box), or null. */
    @Nullable
    public MouseEntity hearMouse() {
        int reach = BarnOwls.boxRadius();
        List<MouseEntity> mice = level().getEntitiesOfClass(MouseEntity.class, getBoundingBox().inflate(HEARING),
                mouse -> mouse.isAlive() && !mouse.isLeaving()
                        && (home == null || home.distToCenterSqr(mouse.position()) <= (double) reach * reach));
        MouseEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (MouseEntity mouse : mice) {
            double distance = distanceToSqr(mouse);
            if (distance < best && distance <= HEARING * HEARING) {
                best = distance;
                nearest = mouse;
            }
        }
        return nearest;
    }

    /**
     * Catches {@code mouse} in its talons. With a box, it takes the catch home (its pellet ends up in the box); with none, it
     * eats it where it is and drops the pellet there. Returns whether it caught it.
     */
    public boolean catchMouse(MouseEntity mouse) {
        if (!(level() instanceof ServerLevel level) || !mouse.isAlive()) {
            return false;
        }
        mouse.hurt(damageSources().mobAttack(this), Math.max(mouse.getHealth(), 1.0F) * 4.0F);
        if (mouse.isAlive()) {
            return false;
        }
        level.sendParticles(ParticleTypes.POOF, mouse.getX(), mouse.getY() + 0.1, mouse.getZ(), 3, 0.1, 0.05, 0.1, 0.0);
        OwlBoxBlockEntity box = homeBox();
        if (box != null) {
            box.recordCatch();
            catchesToTakeHome = Math.min(MAX_CATCHES, catchesToTakeHome + 1);
        } else {
            spawnAtLocation(new ItemStack(BarnOwls.OWL_PELLET.get()), 0.0F);
        }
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
    }

    /** Forgets a box that's gone (or someone else's now); an owl with none looks for an empty one nearby. */
    private void checkHome() {
        if (home != null && level().isLoaded(home) && homeBox() == null) {
            setHome(null);
        }
        if (home == null && tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            BarnOwls.emptyBoxNear(level, blockPosition(), BarnOwls.BOX_SEARCH).ifPresent(box -> box.takeIn(this));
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
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0.0) {
            // It glides down on broad, soft wings.
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * 2.0F;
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

    /** Wild owls don't wander off and vanish: they're rare enough. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return !isResting() && super.isPushable();
    }

    // --- Sounds: a long, harsh screech; silent in flight

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isOut() && !isResting() ? BarnOwls.OWL_SCREECH.get() : null;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BarnOwls.OWL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BarnOwls.OWL_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Owls fly without a sound.
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) {
            tag.put("Box", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("Catches", catchesToTakeHome);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setHome(NbtUtils.readBlockPos(tag, "Box").orElse(null));
        catchesToTakeHome = tag.getInt("Catches");
    }

    // --- Goals

    /** At dawn, or with a catch in its talons, it flies home to its box and goes in. */
    private final class GoHomeGoal extends Goal {
        private int tries;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return home != null && (!isOut() || catchesToTakeHome > 0) && homeBox() != null;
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
            OwlBoxBlockEntity box = homeBox();
            if (box == null || home == null) {
                return;
            }
            tries++;
            Vec3 door = BarnOwls.doorOf(home, box.getBlockState().getValue(OwlBoxBlock.FACING));
            double distance = position().add(0.0, getBbHeight() * 0.5, 0.0).distanceToSqr(door);
            // At the hole, it goes in; if it can't find its way there for a while, it gets home all the same.
            if (distance < 1.5 * 1.5 || tries > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH) {
                box.admit(BarnOwlEntity.this);
                return;
            }
            if (tries % 20 == 0 || getNavigation().isDone()) {
                fly();
            }
            getLookControl().setLookAt(door);
        }

        private void fly() {
            OwlBoxBlockEntity box = homeBox();
            if (box == null || home == null) {
                return;
            }
            Direction facing = box.getBlockState().getValue(OwlBoxBlock.FACING);
            Vec3 door = BarnOwls.doorOf(home, facing);
            if (!getNavigation().moveTo(door.x, door.y, door.z, 1.2)) {
                getMoveControl().setWantedPosition(door.x, door.y, door.z, 1.2);
            }
        }
    }

    /** At night it hears a mouse, swoops on it and catches it. */
    private final class HuntGoal extends Goal {
        @Nullable
        private MouseEntity prey;
        private int chased;
        private int nextListen;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || catchesToTakeHome > 0 && homeBox() != null) {
                return false;
            }
            if (--nextListen > 0) {
                return false;
            }
            nextListen = reducedTickDelay(20);
            prey = hearMouse();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && isOut() && chased < 400 && distanceToSqr(prey) < (HEARING + 8) * (HEARING + 8);
        }

        @Override
        public void start() {
            chased = 0;
            setResting(false);
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            chased++;
            getLookControl().setLookAt(prey, 30.0F, 30.0F);
            if (distanceToSqr(prey) < 1.2 * 1.2) {
                catchMouse(prey);
                return;
            }
            if (chased % 10 == 0 || getNavigation().isDone()) {
                // Down on it from above.
                if (!getNavigation().moveTo(prey.getX(), prey.getY() + 0.2, prey.getZ(), 1.4)) {
                    getMoveControl().setWantedPosition(prey.getX(), prey.getY() + 0.2, prey.getZ(), 1.4);
                }
            }
        }
    }

    /** By day, an owl with nowhere to go sits still and sleeps; it drifts down to land first if it's in the air. */
    private final class RoostGoal extends Goal {
        RoostGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut() && homeBox() == null;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void stop() {
            setResting(false);
        }

        @Override
        public void tick() {
            setResting(onGround());
        }
    }

    /** At night it quarters the ground round its box, low and slow, listening. */
    private final class NightFlightGoal extends WaterAvoidingRandomFlyingGoal {
        NightFlightGoal() {
            super(BarnOwlEntity.this, 1.0);
            setInterval(40);
        }

        @Override
        public boolean canUse() {
            return isOut() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && super.canContinueToUse();
        }

        @Override
        public void start() {
            setResting(false);
            super.start();
        }
    }
}
