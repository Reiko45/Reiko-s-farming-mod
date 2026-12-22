package io.github.reiko45.reikosfarming.plains;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A hippo: a barrel on four short legs, with a mouth like a car boot.
 *
 * <ul>
 *   <li>It spends the day in the water ({@link SoakGoal}): afloat with nothing but its eyes, ears and nostrils showing where it's
 *       deep, lying down where it isn't. After dark it comes out to graze.</li>
 *   <li>It won't be crowded. Come too close, on foot or in a boat, and it gapes at you with those tusks for three seconds, and then
 *       it charges ({@code hipposCharge}). A boat it tips over ({@code hipposTipBoats}).</li>
 *   <li>A whole melon goes down in one crunch, and does far more to win it over than anything else.</li>
 *   <li>Each morning a wild one may leave Manure on the bank ({@code hippoManureChance}).</li>
 * </ul>
 */
public class HippoEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("grey", "rosy", "dusky");
    /** How near someone can come to it on land, in the water, and to its calf. */
    public static final double WARN_RANGE = 5.0;
    public static final double WATER_WARN_RANGE = 6.5;
    public static final double CALF_RANGE = 9.0;
    /** How much more a whole melon does to win it over. */
    public static final double MELON_BONUS = 3.0;
    /** How far it goes for a soak, in blocks, and how long it stays in one place in the water, in ticks. */
    public static final int POOL_SEARCH = 32;
    private static final int SETTLE_TIME = 500;
    /** When it goes into the water, and when it comes out. */
    private static final long BATH_START = 500L;
    private static final long BATH_END = 12500L;

    private static final EntityDataAccessor<Boolean> DATA_LYING = SynchedEntityData.defineId(HippoEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many boats it has tipped over. Not saved. */
    private int boatsTipped;
    /** Client side: how far it has lain down. */
    private final Ease lying = new Ease(0.05F);

    public HippoEntity(EntityType<? extends HippoEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.4)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new AttackGoal());
        goalSelector.addGoal(8, new SoakGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LYING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Plains.HIPPO_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 0.0F;
    }

    @Override
    public boolean isGiant() {
        return true;
    }

    @Override
    protected boolean fearsCats() {
        return isBaby();
    }

    @Override
    public double warnDistance() {
        return isInWater() ? WATER_WARN_RANGE : WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CALF_RANGE;
    }

    @Override
    protected boolean charges() {
        return !isBaby() && Plains.hipposCharge();
    }

    // --- Won over

    @Override
    protected double trustChance(ItemStack food) {
        double chance = super.trustChance(food);
        return food.is(Plains.HIPPO_TREATS) ? Math.min(1.0, chance * MELON_BONUS) : chance;
    }

    /** What it's given goes down in one crunch. */
    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        if (level() instanceof ServerLevel level) {
            blow();
            boolean treat = stack.is(Plains.HIPPO_TREATS);
            playSound(treat ? SoundEvents.WOOD_BREAK : SoundEvents.GENERIC_EAT, 1.0F, treat ? 0.7F : 0.6F);
            Vec3 mouth = position().add(getForward().multiply(1.0, 0.0, 1.0).normalize().scale(getBbWidth() * 0.8)).add(0.0, getBbHeight() * 0.6, 0.0);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copyWithCount(1)), mouth.x, mouth.y, mouth.z, treat ? 24 : 8,
                    0.2, 0.15, 0.2, 0.08);
        }
        super.usePlayerItem(player, hand, stack);
    }

    // --- In the water

    /** Whether it's lying down. Works on the client too. */
    public boolean isLying() {
        return entityData.get(DATA_LYING);
    }

    public void setLying(boolean lying) {
        entityData.set(DATA_LYING, lying);
    }

    /** Whether it's the time of day to be in the water. */
    public boolean isBathTime() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time >= BATH_START && time < BATH_END;
    }

    /** It floats low, with its eyes just out of the water. */
    @Override
    public double getFluidJumpThreshold() {
        return getEyeHeight() - 0.06;
    }

    /** It gets about in the water as well as on land. */
    @Override
    protected float getWaterSlowDown() {
        return 0.93F;
    }

    /** How many blocks of water there are at {@code pos}, from the top down; 3 is as many as it cares about. */
    private static int depth(Level level, BlockPos pos) {
        int depth = 0;
        while (depth < 3 && level.getFluidState(pos.below(depth)).is(FluidTags.WATER)) {
            depth++;
        }
        return depth;
    }

    /**
     * Where it would like to soak: open water all round it, in the pool it knows or the nearest one, deep rather than shallow, and
     * not on top of another. Null if there's nowhere it can get to.
     */
    @Nullable
    public BlockPos findSoak() {
        Level level = level();
        BlockPos pool = wateringHole();
        if (pool == null || !level.isLoaded(pool) || !WateringHoles.isOpenWater(level, pool) || pool.distSqr(blockPosition()) > ROAM * ROAM) {
            pool = WateringHoles.nearest(level, blockPosition(), POOL_SEARCH);
        }
        if (pool == null) {
            return null;
        }
        List<HerdAnimal> others = herd();
        record Spot(BlockPos pos, double cost) {
        }
        List<Spot> spots = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(pool.offset(-7, -1, -7), pool.offset(7, 1, 7))) {
            if (!level.isLoaded(pos) || !WateringHoles.isOpenWater(level, pos)) {
                continue;
            }
            int sides = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (WateringHoles.isOpenWater(level, pos.relative(side))) {
                    sides++;
                }
            }
            if (sides < 2) {
                continue;
            }
            Vec3 at = Vec3.atBottomCenterOf(pos);
            double cost = at.distanceTo(position()) * 0.5 - depth(level, pos) * 3.0 + random.nextDouble() * 5.0;
            if (sides < 4) {
                cost += 15.0; // right by the bank half of it would be left lying on that
            }
            for (HerdAnimal other : others) {
                if (other.distanceToSqr(at) < 4.0) {
                    cost += 10.0;
                }
            }
            spots.add(new Spot(pos.immutable(), cost));
        }
        spots.sort(Comparator.comparingDouble(Spot::cost));
        for (Spot spot : spots.subList(0, Math.min(4, spots.size()))) {
            Path way = getNavigation().createPath(spot.pos(), 1);
            if (way != null && way.canReach()) {
                return spot.pos();
            }
        }
        return null;
    }

    // --- Its temper

    /** Someone who didn't heed the warning gets a mouthful of tusks; if they're in a boat, it's the boat that gets it. */
    @Override
    public boolean doHurtTarget(Entity target) {
        playSound(Plains.HIPPO_ROAR.get(), 1.5F, getVoicePitch());
        if (target.getVehicle() instanceof Boat boat && Plains.hipposTipBoats()) {
            tip(boat);
            blow();
            setTarget(null);
            appease();
            return true;
        }
        return super.doHurtTarget(target);
    }

    /** It comes up under {@code boat}, and everyone in it is in the water. */
    public void tip(Boat boat) {
        List<Entity> crew = List.copyOf(boat.getPassengers());
        boat.ejectPassengers();
        Vec3 off = boat.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        Vec3 way = off.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : off.normalize();
        boat.setDeltaMovement(way.x * 0.3, 0.5, way.z * 0.3);
        boat.hasImpulse = true;
        boat.hurtMarked = true;
        for (Entity one : crew) {
            one.setDeltaMovement(way.x * 0.35, 0.35, way.z * 0.35);
            one.hurtMarked = true;
        }
        boatsTipped++;
        playSound(SoundEvents.GENERIC_SPLASH, 1.5F, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, boat.getX(), boat.getY() + 0.3, boat.getZ(), 60, 0.8, 0.2, 0.8, 0.2);
        }
    }

    /** How many boats it has tipped over. Not saved. */
    public int boatsTipped() {
        return boatsTipped;
    }

    // --- Each day, and each tick

    /** Each morning a grown one may have left Manure where it was grazing. */
    @Nullable
    @Override
    public SafariAnimal newDay(ServerLevel level) {
        if (!isBaby() && random.nextDouble() < Plains.hippoManureChance()) {
            spawnAtLocation(Composting.MANURE.get());
        }
        return super.newDay(level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            lying.tick(isLying());
        } else if (isInWater() && !isBaby() && getTarget() == null && !isWarning() && random.nextInt(1400) == 0) {
            call(Plains.HIPPO_GRUNT.get(), 2.5F); // a great yawn, and the rest of the pool has to hear about it
        }
    }

    /** How far it has lain down, 0 to 1. Client side. */
    public float getLying(float partialTick) {
        return lying.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Plains.HIPPO_GRUNT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Plains.HIPPO_ROAR.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Plains.HIPPO_GRUNT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Plains.HIPPO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Plains.HIPPO_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.RAVAGER_STEP, 0.1F, 0.9F);
    }

    // --- Goals

    /** It runs down whoever didn't heed its warning, faster than you'd think, on land and in the water. */
    private final class AttackGoal extends MeleeAttackGoal {
        AttackGoal() {
            super(HippoEntity.this, 1.8, true);
        }

        @Override
        public boolean canUse() {
            return charges() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return charges() && super.canContinueToUse();
        }
    }

    /** By day it's in the water. */
    private final class SoakGoal extends Goal {
        @Nullable
        private BlockPos soak;
        private int nextLook;
        private int walking;
        private int settled;

        SoakGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isFree() {
            return isBathTime() && !isFleeing() && getTarget() == null && !isLeashed() && !isPassenger() && !isInLove();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree()) {
                return false;
            }
            soak = findSoak();
            nextLook = reducedTickDelay(soak == null ? 400 : 60);
            return soak != null;
        }

        @Override
        public boolean canContinueToUse() {
            return soak != null && isFree() && walking < 600 && WateringHoles.isOpenWater(level(), soak);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            settled = 0;
            walking = 0;
            walk();
        }

        private void walk() {
            if (soak != null) {
                getNavigation().moveTo(getNavigation().createPath(soak, 1), 1.0);
            }
        }

        @Override
        public void tick() {
            if (soak == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(soak);
            double dx = at.x - getX();
            double dz = at.z - getZ();
            if (settled == 0 && (dx * dx + dz * dz > 1.0 || !isInWater())) {
                walking++;
                if (getNavigation().isDone() && !closeIn(at) && walking % 20 == 0) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            if (settled++ == 0) {
                if (wateringHole() == null) {
                    setWateringHole(soak);
                }
                setLying(depth(level(), soak) < 2);
            }
            if (settled > SETTLE_TIME && random.nextInt(400) == 0) {
                soak = null; // it finds itself another place
            }
        }

        @Override
        public void stop() {
            setLying(false);
            getNavigation().stop();
            soak = null;
        }
    }
}
