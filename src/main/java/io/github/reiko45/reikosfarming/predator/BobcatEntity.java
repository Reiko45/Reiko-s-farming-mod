package io.github.reiko45.reikosfarming.predator;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.gamefence.GameFences;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A bobcat: a stocky, spotted wild cat with tufted ears, a ruff round its face and a bobbed tail. See {@link Predators} for how
 * it hunts.
 *
 * <ul>
 *   <li>It hunts alone, and an ordinary fence is nothing to it: with no way in on foot it leaps the fence nearest its prey (as
 *       long as {@code fenceLeaping} is on), and when it's done, or something sees it off, it leaps back out the same way. A Game
 *       Fence, a second fence on top, or a roof over the pen stops it.</li>
 *   <li>Raw chicken or rabbit in a Live Trap draws it in at night, and it can be let go again far from the henhouse.</li>
 * </ul>
 */
public class BobcatEntity extends PredatorEntity {
    /** How far round it looks for a fence to leap, in blocks. */
    public static final int FENCE_SEARCH = 12;
    /** How many of the likeliest fences it tries a path to. */
    private static final int FENCE_TRIES = 6;
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(BobcatEntity.class, EntityDataSerializers.BOOLEAN);
    private static final List<String> COATS = List.of("tawny", "grey", "russet");

    private final FenceLeaper leaper = new FenceLeaper(this);
    /** The way back over the fence it last leapt in by, or null if it's outside. */
    @Nullable
    private FenceLeaper.Leap wayOut;

    public BobcatEntity(EntityType<? extends BobcatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(0, new LeapOutGoal());
        super.addOwnGoals(goals);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LEAPING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Tawny mostly, a third greyer, and some a warm russet. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 15 ? 2 : roll < 45 ? 1 : 0;
    }

    /** Whether it's in the air over a fence. Works on the client too. */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    public FenceLeaper leaper() {
        return leaper;
    }

    /** Whether it has leapt into somewhere it hasn't leapt out of yet. */
    public boolean isInside() {
        return wayOut != null;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        leaper.tick();
        if (isLeaping() != leaper.isLeaping()) {
            entityData.set(DATA_LEAPING, leaper.isLeaping());
        }
    }

    // --- Getting in

    @Override
    protected boolean isBusy() {
        return leaper.isBusy();
    }

    @Override
    protected boolean canGetTo(LivingEntity prey) {
        return !leaper.isBusy() && leapToward(prey) != null;
    }

    /** No way in on foot: over the fence. */
    @Override
    protected boolean goRound(LivingEntity prey) {
        FenceLeaper.Leap leap = leapToward(prey);
        if (leap == null) {
            return false;
        }
        wayOut = new FenceLeaper.Leap(leap.barrier(), leap.direction().getOpposite(), leap.landing(), leap.approach(), leap.top());
        leaper.begin(leap, 1.0);
        return true;
    }

    /**
     * The best fence within {@value #FENCE_SEARCH} blocks to leap to get nearer {@code prey}: one it can walk up to and clear, with
     * nothing over it to bump its head on, whose far side is nearer the prey. Null if there's none.
     */
    @Nullable
    public FenceLeaper.Leap leapToward(LivingEntity prey) {
        if (!GameFences.enabled() || !(level() instanceof ServerLevel level) || !onGround()) {
            return null;
        }
        record Way(FenceLeaper.Leap leap, double length) {
        }
        List<Way> ways = new ArrayList<>();
        BlockPos feet = blockPosition();
        Vec3 there = prey.position();
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-FENCE_SEARCH, -1, -FENCE_SEARCH), feet.offset(FENCE_SEARCH, 1, FENCE_SEARCH))) {
            if (!GameFences.canClear(level, pos) || !level.getBlockState(pos.above(2)).getCollisionShape(level, pos.above(2)).isEmpty()) {
                continue;
            }
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos approach = pos.relative(direction.getOpposite());
                BlockPos landing = pos.relative(direction);
                double before = Vec3.atBottomCenterOf(approach).distanceTo(there);
                double after = Vec3.atBottomCenterOf(landing).distanceTo(there);
                // From the ground right in front of it, so the upper of two fences isn't taken for one it can clear.
                if (after >= before || level.getBlockState(approach.below()).getCollisionShape(level, approach.below()).isEmpty()
                        || !GameFences.canStandAt(level, this, approach) || !GameFences.canStandAt(level, this, landing)) {
                    continue;
                }
                double length = Vec3.atBottomCenterOf(approach).distanceTo(position()) + after;
                ways.add(new Way(new FenceLeaper.Leap(pos.immutable(), direction, approach.immutable(), landing.immutable(),
                        pos.getY() + GameFences.topOf(level, pos)), length));
            }
        }
        ways.sort(Comparator.comparingDouble(Way::length));
        for (Way way : ways.subList(0, Math.min(FENCE_TRIES, ways.size()))) {
            Path path = WayThere.plan(this, way.leap().approach(), 0);
            if (path != null && path.canReach()) {
                return way.leap();
            }
        }
        return null;
    }

    // --- Traps

    @Override
    public boolean isBait(ItemStack stack) {
        return stack.is(Predators.BOBCAT_BAIT);
    }

    @Override
    public boolean wantsBait() {
        return super.wantsBait() && !isBaby() && !leaper.isBusy();
    }

    // --- The rest

    @Override
    protected SoundEvent getAlarmSound() {
        return Predators.BOBCAT_HISS.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : Predators.BOBCAT_GROWL.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Predators.BOBCAT_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Predators.BOBCAT_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.05F, 1.3F); // padded paws
    }

    /** Inside a pen, its supper eaten, or running from something, it leaps back out the way it came. */
    private final class LeapOutGoal extends Goal {
        private int tries;
        private int before;

        LeapOutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (wayOut == null || leaper.isBusy() || leaper.leaptWithin(20) || !onGround() || hasKill() || !isFleeing() && hunts()) {
                return false;
            }
            Path walk = WayThere.plan(BobcatEntity.this, wayOut.landing(), 0);
            if (walk != null && walk.canReach()) {
                wayOut = null; // someone left the gate open
                return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return leaper.isBusy();
        }

        @Override
        public void start() {
            before = leaper.leaps();
            tries++;
            leaper.begin(wayOut, isFleeing() ? 1.5 : 1.1);
        }

        @Override
        public void stop() {
            if (leaper.leaps() > before || tries >= 5) {
                wayOut = null; // it's out, or it's no use
                tries = 0;
            }
        }
    }
}
