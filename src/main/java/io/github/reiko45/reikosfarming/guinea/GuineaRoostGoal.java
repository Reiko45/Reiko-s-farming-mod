package io.github.reiko45.reikosfarming.guinea;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A guinea fowl going to roost. At night a grown guinea fowl looks for a perch ({@code reikosfarming:guinea_fowl_perches}:
 * fences, walls, leaves) within {@value #SEARCH_RADIUS} blocks whose top is a block to two and a half above the ground beside
 * it, walks to the foot of it, and flutters up. There it settles for the night, feathers fluffed up, watching for trouble
 * further than it can from the ground ({@link GuineaFowlEntity#watchRadius}). In the morning, or if it's knocked off, it
 * flutters back down.
 *
 * <p>Peafowl roost the same way, up on their own perches ({@code reikosfarming:peafowl_perches}): any bird that can say whether it's
 * roosting ({@link Roosting}) can use it.
 */
public class GuineaRoostGoal extends Goal {
    /** A bird that roosts at night, and shows it. */
    public interface Roosting {
        boolean isRoosting();

        void setRoosting(boolean roosting);
    }

    /** How far round it looks for a perch, in blocks. */
    public static final int SEARCH_RADIUS = 8;
    /** How far above and below its feet it looks. */
    private static final int SEARCH_UP = 3;
    private static final int SEARCH_DOWN = 2;
    /** How high above the ground beside it a perch's top may be: a block to two and a half. */
    public static final double MIN_LIFT = 0.9;
    public static final double MAX_LIFT = 2.6;
    /** How long it may take to get to the foot of its perch, in ticks. */
    private static final int APPROACH_TIME = 200;
    /** How long a flutter up may last, in ticks. */
    private static final int FLUTTER_TIME = 40;
    /** How many times it tries the flutter before it gives up on a perch. */
    private static final int TRIES = 3;
    /** How fast it carries on over onto the perch, in blocks a tick. */
    private static final double CARRY = 0.15;

    /** Where to roost: the perch block, the spot at its foot to fly up from, and the height of its top. */
    public record Perch(BlockPos perch, BlockPos launch, double top) {
        /** How high the top is above the ground at its foot. */
        public double lift() {
            return top - launch.getY();
        }
    }

    private enum Phase {
        GO,
        FLUTTER,
        ROOST
    }

    private final PathfinderMob guinea;
    private final Roosting bird;
    private final TagKey<Block> perches;
    @Nullable
    private Perch perch;
    private Phase phase = Phase.GO;
    private int ticks;
    private int tries;
    private int cooldown;
    private boolean done;

    public GuineaRoostGoal(GuineaFowlEntity guinea) {
        this(guinea, GuineaFowl.PERCHES);
    }

    /** The goal for {@code bird}, which roosts on the blocks in {@code perches}. */
    public <T extends PathfinderMob & Roosting> GuineaRoostGoal(T bird, TagKey<Block> perches) {
        this.guinea = bird;
        this.bird = bird;
        this.perches = perches;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    /** Whether it's roosting time for {@code guinea}: night, and it's grown and free to go. */
    private boolean roostingTime() {
        return !guinea.isBaby() && !guinea.isLeashed() && !guinea.isPassenger() && GuineaFowl.isNight(guinea.level());
    }

    @Override
    public boolean canUse() {
        if (!roostingTime() || --cooldown > 0) {
            return false;
        }
        cooldown = reducedTickDelay(40) + guinea.getRandom().nextInt(20);
        perch = onAPerch();
        if (perch != null) {
            phase = Phase.ROOST;
            return true;
        }
        perch = findPerch(guinea.level(), guinea.blockPosition());
        phase = Phase.GO;
        return perch != null;
    }

    /** The perch it's standing on now, if it is on one. */
    @Nullable
    private Perch onAPerch() {
        if (!guinea.onGround()) {
            return null;
        }
        BlockPos on = guinea.getOnPos();
        BlockState state = guinea.level().getBlockState(on);
        if (!state.is(perches)) {
            return null;
        }
        return new Perch(on, on, topOf(guinea.level(), on));
    }

    /** The height of the top of the block at {@code pos}, or NaN if it has nothing to stand on. */
    private static double topOf(Level level, BlockPos pos) {
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
        return shape.isEmpty() ? Double.NaN : pos.getY() + shape.max(Direction.Axis.Y);
    }

    /** The nearest perch round {@code from} it could fly up onto, or null. */
    @Nullable
    public Perch findPerch(Level level, BlockPos from) {
        Perch best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-SEARCH_RADIUS, -SEARCH_DOWN, -SEARCH_RADIUS),
                from.offset(SEARCH_RADIUS, SEARCH_UP, SEARCH_RADIUS))) {
            if (!level.getBlockState(pos).is(perches)) {
                continue;
            }
            double top = topOf(level, pos);
            if (Double.isNaN(top) || !roomToSit(level, pos, top)) {
                continue;
            }
            double distance = pos.distSqr(from);
            if (distance >= bestDistance) {
                continue;
            }
            BlockPos launch = launchSpot(level, pos, top);
            if (launch != null) {
                best = new Perch(pos.immutable(), launch, top);
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Whether a guinea fowl fits on top of the perch at {@code pos}. */
    private boolean roomToSit(Level level, BlockPos pos, double top) {
        AABB box = guinea.getDimensions(guinea.getPose()).makeBoundingBox(pos.getX() + 0.5, top + 0.01, pos.getZ() + 0.5);
        return level.noCollision(guinea, box);
    }

    /** A spot beside the perch at {@code pos}, on firm ground and in the open, low enough to fly up from; or null. */
    @Nullable
    private BlockPos launchSpot(Level level, BlockPos pos, double top) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int down = 0; down <= 3; down++) {
                BlockPos spot = pos.relative(side).below(down);
                double floor = topOf(level, spot.below());
                if (Double.isNaN(floor) || floor < spot.getY() - 0.01) {
                    continue; // nothing solid to stand on here: look lower
                }
                AABB box = guinea.getDimensions(guinea.getPose()).makeBoundingBox(spot.getX() + 0.5, spot.getY() + 0.01, spot.getZ() + 0.5);
                double lift = top - spot.getY();
                if (level.noCollision(guinea, box) && lift >= MIN_LIFT && lift <= MAX_LIFT) {
                    return spot.immutable();
                }
                break;
            }
        }
        return null;
    }

    /** Where it's going to roost, or null. */
    @Nullable
    public Perch perch() {
        return perch;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && perch != null && roostingTime();
    }

    @Override
    public void start() {
        ticks = 0;
        tries = 0;
        done = false;
        if (phase == Phase.GO && perch != null) {
            walkToLaunch();
        }
    }

    private void walkToLaunch() {
        BlockPos launch = perch.launch();
        guinea.getNavigation().moveTo(guinea.getNavigation().createPath(launch, 0), 1.0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (perch == null) {
            done = true;
            return;
        }
        ticks++;
        switch (phase) {
            case GO -> approach();
            case FLUTTER -> flutter();
            case ROOST -> roost();
        }
    }

    private void approach() {
        Vec3 spot = Vec3.atBottomCenterOf(perch.launch());
        double dx = spot.x - guinea.getX();
        double dz = spot.z - guinea.getZ();
        double flat = dx * dx + dz * dz;
        if (guinea.onGround() && flat <= 0.36 && Math.abs(spot.y - guinea.getY()) < 0.5) {
            springUp();
            return;
        }
        if (flat <= 4.0 && Math.abs(spot.y - guinea.getY()) < 0.5) {
            // Close by, on the same level: step straight there.
            guinea.getNavigation().stop();
            guinea.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.0);
        } else if (ticks % 20 == 0 && guinea.getNavigation().isDone()) {
            walkToLaunch();
        }
        if (ticks > APPROACH_TIME) {
            done = true;
        }
    }

    /** Springs up off the ground, wings going, hard enough to clear the perch's top. */
    private void springUp() {
        phase = Phase.FLUTTER;
        ticks = 0;
        tries++;
        guinea.getNavigation().stop();
        face();
        guinea.setDeltaMovement(0.0, 0.42 + 0.12 * perch.lift(), 0.0);
        guinea.hasImpulse = true;
        guinea.resetFallDistance();
    }

    private void flutter() {
        guinea.getNavigation().stop();
        guinea.getMoveControl().setWantedPosition(guinea.getX(), guinea.getY(), guinea.getZ(), 0.0);
        face();
        Vec3 target = new Vec3(perch.perch().getX() + 0.5, perch.top(), perch.perch().getZ() + 0.5);
        double dx = target.x - guinea.getX();
        double dz = target.z - guinea.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        Vec3 motion = guinea.getDeltaMovement();
        if (guinea.getY() >= perch.top() - 0.05 && distance > 0.05) {
            double carry = Math.min(CARRY, distance);
            guinea.setDeltaMovement(dx / distance * carry, motion.y, dz / distance * carry);
        } else {
            guinea.setDeltaMovement(0.0, motion.y, 0.0);
        }
        if (ticks > 2 && guinea.onGround()) {
            if (onAPerch() != null) {
                perch = onAPerch();
                phase = Phase.ROOST;
                bird.setRoosting(true);
            } else if (tries < TRIES) {
                phase = Phase.GO; // fell short: try again from the foot of it
                ticks = 0;
            } else {
                done = true;
            }
        } else if (ticks > FLUTTER_TIME) {
            done = true;
        }
    }

    private void roost() {
        if (!guinea.onGround() || onAPerch() == null) {
            if (!guinea.onGround() && ticks < 10) {
                return; // still settling
            }
            done = true; // knocked off, or the perch is gone
            return;
        }
        bird.setRoosting(true);
        guinea.getNavigation().stop();
        guinea.getMoveControl().setWantedPosition(guinea.getX(), guinea.getY(), guinea.getZ(), 0.0);
    }

    /** Turns it to face its perch. */
    private void face() {
        Vec3 at = Vec3.atBottomCenterOf(perch.perch());
        guinea.getLookControl().setLookAt(at.x, perch.top() + 0.5, at.z);
        float yaw = (float) Math.toDegrees(Math.atan2(at.z - guinea.getZ(), at.x - guinea.getX())) - 90.0F;
        if (Math.abs(at.x - guinea.getX()) + Math.abs(at.z - guinea.getZ()) > 0.1) {
            guinea.setYRot(yaw);
            guinea.yBodyRot = yaw;
        }
    }

    @Override
    public void stop() {
        boolean wasRoosting = bird.isRoosting();
        bird.setRoosting(false);
        if (wasRoosting && guinea.onGround() && onAPerch() != null) {
            // Morning: a hop off the roost, out into the open, and a flutter down.
            Vec3 look = Vec3.directionFromRotation(0.0F, guinea.getYRot());
            guinea.setDeltaMovement(look.x * 0.25, 0.3, look.z * 0.25);
            guinea.hasImpulse = true;
        }
        perch = null;
        phase = Phase.GO;
        cooldown = reducedTickDelay(100);
    }
}
