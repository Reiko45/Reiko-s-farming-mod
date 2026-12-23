package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A working Farm Dog's work. Once a second, while it has nothing to do, it looks over its field and takes the most
 * pressing job: a rabbit or fox to chase off, then a crop with bugs on it, then a stray to herd into a pen. How big a
 * flock it drives at once, and how fast, comes from its {@link FarmDogEntity.Herder} for the stray's kind.
 */
final class FarmDogWorkGoal extends Goal {
    /** Ticks between looks over the field while there's nothing to do. */
    static final int LOOK_INTERVAL = 20;
    /** How long it chases one pest before giving up on it for a while, in ticks. */
    static final int CHASE_TIME = 300;
    /** How long it sniffs at a crop before barking the bugs away, in ticks. */
    static final int SNIFF_TIME = 30;
    /** How long it spends getting to a crop with bugs on it before giving up on it for a while, in ticks. */
    static final int SHOO_TIME = 400;
    /** How long it spends bringing one stray in before giving up on it for a while, in ticks. */
    static final int HERD_TIME = 1200;
    /** How long it leaves an animal or crop be after giving up on it, in ticks. */
    static final int GIVE_UP_TIME = 1200;
    /** How close it must be to an animal to drive it, in blocks. */
    static final double DRIVE_RANGE = 8.0;
    /** How far behind a driven animal it walks, in blocks. */
    static final double BEHIND = 2.5;
    /** How close it must be to an animal to dart in and nip its heels, in blocks. */
    static final double NIP_RANGE = 3.5;
    /** Ticks between nips at the herd's heels. */
    static final int NIP_INTERVAL = 40;
    /** How close a pest must be for its bark to scare it, in blocks. */
    static final double BARK_RANGE = 5.0;
    /** How far a gate may be for it to nose it open, in blocks. */
    static final double GATE_REACH = 2.5;
    /** How close to a pen's gate a driven animal must be to be at it, in blocks. */
    static final double AT_THE_GATE = 1.8;
    /** How close to a pen's gate the next animal through must be to be driven on in, rather than to the gate, in blocks. */
    static final double GOING_THROUGH = 3.0;
    /** How far out from a pen's gate the rest of the flock waits while one goes through, in blocks. */
    static final int WAITING_DISTANCE = 3;

    private final FarmDogEntity dog;
    @Nullable
    private Job job;
    private int lookCooldown;

    FarmDogWorkGoal(FarmDogEntity dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!dog.isWorking() || !(dog.level() instanceof ServerLevel)) {
            return false;
        }
        if (--lookCooldown > 0) {
            return false;
        }
        lookCooldown = LOOK_INTERVAL;
        job = findJob();
        return job != null;
    }

    @Override
    public boolean canContinueToUse() {
        return job != null && !job.done && dog.isWorking();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        if (job != null) {
            job.start();
        }
    }

    @Override
    public void tick() {
        if (job != null) {
            job.ticks++;
            job.tick();
        }
    }

    @Override
    public void stop() {
        if (job != null) {
            job.stop();
        }
        job = null;
        dog.setAction(FarmDogEntity.ACTION_NONE);
        dog.getNavigation().stop();
        lookCooldown = 0;
    }

    /** The most pressing thing to do in its field, or null if all's well. */
    @Nullable
    private Job findJob() {
        List<Pens.Pen> pens = dog.pens();
        List<PathfinderMob> pests = dog.pests(pens);
        if (!pests.isEmpty()) {
            return new Chase(pests.getFirst());
        }
        List<BlockPos> crops = dog.buggyCrops();
        if (!crops.isEmpty()) {
            return new Shoo(crops.getFirst());
        }
        if (pens.isEmpty()) {
            return null;
        }
        for (PathfinderMob stray : dog.strays(pens)) {
            Pens.Pen pen = penFor(stray, pens);
            if (pen != null) {
                return new Herd(stray, pen, pens);
            }
        }
        return null;
    }

    @Nullable
    private Pens.Pen penFor(PathfinderMob stray, List<Pens.Pen> pens) {
        return Pens.choosePen(dog.level(), stray.getType(), pens, stray.position());
    }

    // ---- jobs

    private abstract class Job {
        int ticks;
        boolean done;

        abstract void start();

        abstract void tick();

        void stop() {
        }
    }

    /** Chasing a rabbit or fox out of the field. */
    private final class Chase extends Job {
        private final PathfinderMob pest;

        Chase(PathfinderMob pest) {
            this.pest = pest;
        }

        @Override
        void start() {
            dog.setAction(FarmDogEntity.ACTION_ON_THE_JOB);
            dog.getNavigation().moveTo(pest, 1.5);
        }

        @Override
        void tick() {
            if (!pest.isAlive() || pest.isRemoved() || !dog.isInField(pest.position())) {
                done = true; // chased off
                return;
            }
            if (ticks > CHASE_TIME) {
                dog.ignore(pest, GIVE_UP_TIME);
                done = true;
                return;
            }
            dog.getLookControl().setLookAt(pest, 30.0F, 30.0F);
            if (ticks % 5 == 0) {
                dog.getNavigation().moveTo(pest, 1.5);
            }
            if (ticks % 15 == 0 && dog.distanceToSqr(pest) < BARK_RANGE * BARK_RANGE) {
                dog.bark();
                Herding.scare(pest, dog.position());
            }
        }

        @Override
        void stop() {
            dog.getNavigation().stop();
        }
    }

    /** Sniffing out bugs on a crop and barking them away. */
    private final class Shoo extends Job {
        private final BlockPos crop;
        private int sniffing;

        Shoo(BlockPos crop) {
            this.crop = crop;
        }

        @Override
        void start() {
            dog.setAction(FarmDogEntity.ACTION_ON_THE_JOB);
            walkTo();
        }

        private void walkTo() {
            dog.getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.2);
        }

        @Override
        void tick() {
            ServerLevel level = (ServerLevel) dog.level();
            if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
                done = true; // sprayed, or eaten, or gone
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(crop);
            double dx = at.x - dog.getX();
            double dz = at.z - dog.getZ();
            boolean there = dx * dx + dz * dz <= 1.6 * 1.6 && Math.abs(at.y - dog.getY()) <= 1.5;
            if (!there) {
                if (ticks > SHOO_TIME) {
                    dog.ignore(crop, GIVE_UP_TIME);
                    done = true;
                } else if (ticks % 10 == 0 || dog.getNavigation().isDone()) {
                    walkTo();
                }
                return;
            }
            dog.getNavigation().stop();
            dog.getLookControl().setLookAt(at.x, at.y, at.z);
            dog.setAction(FarmDogEntity.ACTION_SNIFFING);
            if (sniffing++ % 12 == 0) {
                dog.playSound(Voices.DOG_SNIFF.get(), 1.0F, 1.0F);
            }
            if (sniffing >= SNIFF_TIME) {
                CropDiseases.forget(level, crop);
                level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.4, at.z, 5, 0.25, 0.2, 0.25, 0.0);
                dog.setAction(FarmDogEntity.ACTION_ON_THE_JOB);
                dog.bark();
                done = true;
            }
        }

        @Override
        void stop() {
            dog.getNavigation().stop();
        }
    }

    /** Driving a stray, and any others of its kind by it, into a pen. */
    private final class Herd extends Job {
        private final PathfinderMob lead;
        private final Pens.Pen pen;
        private final List<Pens.Pen> pens;
        private final FarmDogEntity.Herder herder;
        private final Set<PathfinderMob> flock = new LinkedHashSet<>();
        /** Ones already brought in, kept at the back of the pen while the gate's open for the rest. */
        private final Set<PathfinderMob> penned = new LinkedHashSet<>();
        private int blockedTicks;
        private int nipCooldown;
        @Nullable
        private BlockPos gateToOpen;
        /** The gate of a fenced pen it's bringing the flock in by: the one nearest the front of the flock. */
        @Nullable
        private BlockPos flockGate;
        /** Where the ones brought in are kept, out of the way of the rest: the far side of the pen from the gate. */
        @Nullable
        private BlockPos backOfPen;
        @Nullable
        private BlockPos backOfPenFrom;
        /** Where the rest of the flock waits while one goes through the gate: a little way out in front of it. */
        @Nullable
        private BlockPos waitingSpot;
        @Nullable
        private BlockPos waitingSpotFrom;
        /** The one of the flock outside the pen nearest its gate: the next to go through. */
        @Nullable
        private PathfinderMob nextThrough;

        Herd(PathfinderMob lead, Pens.Pen pen, List<Pens.Pen> pens) {
            this.lead = lead;
            this.pen = pen;
            this.pens = pens;
            this.herder = dog.herderFor(lead);
        }

        @Override
        void start() {
            flock.add(lead);
            dog.setAction(FarmDogEntity.ACTION_HERDING);
            dog.bark();
        }

        @Override
        void tick() {
            // A bigger flock takes longer to bring in: it keeps at it a little longer for each extra head.
            int patience = HERD_TIME + Math.max(0, herder.flockSize() - FarmDogEntity.Herder.FARM_DOG.flockSize()) * 100;
            if (!lead.isAlive() || lead.isRemoved() || !Herding.canBeDriven(lead) || ticks > patience) {
                if (ticks > patience) {
                    flock.forEach(animal -> dog.ignore(animal, GIVE_UP_TIME));
                }
                done = true;
                return;
            }
            // Any brought in that slip back out through the open gate join the flock again; ones that are in join the penned.
            penned.removeIf(animal -> !animal.isAlive() || animal.isRemoved() || !Herding.canBeDriven(animal));
            for (PathfinderMob animal : penned) {
                if (!pen.contains(animal)) {
                    flock.add(animal);
                }
            }
            penned.removeIf(animal -> !pen.contains(animal));
            for (PathfinderMob animal : flock) {
                if (animal.isAlive() && pen.contains(animal)) {
                    penned.add(animal);
                }
            }
            flock.removeIf(animal -> !animal.isAlive() || animal.isRemoved() || !Herding.canBeDriven(animal) || pen.contains(animal));
            if (flock.isEmpty()) {
                done = true; // all in
                return;
            }
            for (PathfinderMob animal : penned) {
                Herding.drive(animal, backOfPen(), 40, herder.drivenSpeed());
            }
            PathfinderMob front = flock.contains(lead) ? lead : flock.iterator().next();
            if (ticks % 10 == 0 || flockGate == null) {
                gather(front);
                flockGate = nearestGate(front);
            }

            // Keep the flock moving while it's close behind them: to the pen's gate, then in one at a time.
            nextThrough = nearestTo(flockGate);
            for (PathfinderMob animal : flock) {
                if (dog.distanceToSqr(animal) < DRIVE_RANGE * DRIVE_RANGE) {
                    Herding.drive(animal, waypoint(animal), 40, herder.drivenSpeed());
                }
            }
            // A heeler nips at the heels of the nearest one it can reach, now and then, to hurry it on.
            if (--nipCooldown <= 0 && gateToOpen == null) {
                PathfinderMob heels = nearestHeels();
                if (heels != null) {
                    dog.nip(heels);
                    nipCooldown = NIP_INTERVAL;
                }
            }

            // The next one through at a shut gate, or a shut gate in the way: go and nose it open.
            PathfinderMob atTheFront = nextThrough != null ? nextThrough : front;
            if (gateToOpen == null && flockGate != null && isShut(flockGate) && atGate(atTheFront, flockGate)) {
                gateToOpen = flockGate;
            }
            if (gateToOpen == null && Herding.isBlocked(front)) {
                if (++blockedTicks >= 10) {
                    gateToOpen = nearestShutGate(front);
                    if (gateToOpen == null && blockedTicks > 200) {
                        flock.forEach(animal -> dog.ignore(animal, GIVE_UP_TIME));
                        done = true; // no way in
                        return;
                    }
                }
            } else if (!Herding.isBlocked(front)) {
                blockedTicks = 0;
            }
            if (gateToOpen != null) {
                Vec3 gate = Vec3.atBottomCenterOf(gateToOpen);
                if (dog.position().distanceToSqr(gate) <= GATE_REACH * GATE_REACH) {
                    dog.openGate(gateToOpen, pen.trough());
                    gateToOpen = null;
                    blockedTicks = 0;
                } else if (!isShut(gateToOpen)) {
                    gateToOpen = null;
                } else if (ticks % 10 == 0 || dog.getNavigation().isDone()) {
                    dog.getNavigation().moveTo(gate.x, gate.y, gate.z, 1.4);
                }
                dog.getLookControl().setLookAt(gate.x, gate.y + 0.5, gate.z);
                return;
            }

            // Otherwise walk behind the lead animal, away from where it's going, and hold back once it's at the gate.
            dog.getLookControl().setLookAt(front, 30.0F, 30.0F);
            if (ticks % 10 == 1) {
                Vec3 behind = behind(front);
                if (atTheGate(front) || pen.contains(BlockPos.containing(behind))) {
                    dog.getNavigation().stop();
                } else if (!dog.getNavigation().moveTo(behind.x, behind.y, behind.z, 1.3)) {
                    dog.getNavigation().moveTo(front, 1.3);
                }
            }
            if (ticks % 80 == 40) {
                dog.bark();
            }
        }

        /** Others of the lead's kind by it, also bound for this pen, join the flock. */
        private void gather(PathfinderMob front) {
            if (flock.size() >= herder.flockSize()) {
                return;
            }
            double range = herder.gatherRange();
            for (PathfinderMob other : dog.strays(pens)) {
                if (flock.size() >= herder.flockSize()) {
                    break;
                }
                if (!flock.contains(other) && other.getType() == lead.getType() && other.distanceToSqr(front) < range * range
                        && penFor(other, pens) == pen) {
                    flock.add(other);
                }
            }
        }

        /** The nearest of the flock whose heels it can nip, if it nips their kind and one's in reach and not held up at a gate. */
        @Nullable
        private PathfinderMob nearestHeels() {
            PathfinderMob nearest = null;
            double best = NIP_RANGE * NIP_RANGE;
            for (PathfinderMob animal : flock) {
                double distance = dog.distanceToSqr(animal);
                if (distance < best && dog.nipsHeelsOf(animal) && !Herding.isBlocked(animal) && !pen.contains(animal)) {
                    best = distance;
                    nearest = animal;
                }
            }
            return nearest;
        }

        /** Where to stand to drive {@code animal} on: behind it, on the far side from where it's headed. */
        private Vec3 behind(PathfinderMob animal) {
            Path path = animal.getNavigation().getPath();
            Vec3 ahead = path != null && !path.isDone() ? Vec3.atBottomCenterOf(path.getNextNodePos()) : pen.middle();
            Vec3 away = new Vec3(animal.getX() - ahead.x, 0.0, animal.getZ() - ahead.z);
            if (away.lengthSqr() < 0.01) {
                away = new Vec3(animal.getX() - pen.middle().x, 0.0, animal.getZ() - pen.middle().z);
            }
            if (away.lengthSqr() < 0.01) {
                away = new Vec3(dog.getX() - animal.getX(), 0.0, dog.getZ() - animal.getZ());
            }
            return animal.position().add(away.normalize().scale(BEHIND));
        }

        /**
         * Where to drive {@code animal} next: to the flock's gate while it's outside a fenced pen, and once it's at the gate (or
         * the pen is open, or in already), on to the trough.
         */
        private BlockPos waypoint(PathfinderMob animal) {
            if (flockGate == null || !pen.fenced() || pen.contains(animal)) {
                return pen.trough();
            }
            if (animal == nextThrough) {
                return near(animal, flockGate, GOING_THROUGH) ? pen.trough() : flockGate;
            }
            // The rest wait their turn out in front, so they don't jam the gateway.
            BlockPos waiting = waitingSpot();
            return near(animal, flockGate, GOING_THROUGH) || near(animal, waiting, GOING_THROUGH) ? waiting : flockGate;
        }

        /** The one of the flock outside the pen nearest {@code gate}, or null if there's no gate or none is outside. */
        @Nullable
        private PathfinderMob nearestTo(@Nullable BlockPos gate) {
            if (gate == null || !pen.fenced()) {
                return null;
            }
            PathfinderMob nearest = null;
            double best = Double.MAX_VALUE;
            Vec3 at = Vec3.atBottomCenterOf(gate);
            for (PathfinderMob animal : flock) {
                double distance = animal.position().distanceToSqr(at);
                if (distance < best && !pen.contains(animal)) {
                    best = distance;
                    nearest = animal;
                }
            }
            return nearest;
        }

        /** A few blocks out from the flock's gate, on the side away from the pen. */
        private BlockPos waitingSpot() {
            if (flockGate == null) {
                return pen.trough();
            }
            if (!flockGate.equals(waitingSpotFrom)) {
                waitingSpotFrom = flockGate;
                waitingSpot = flockGate;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (pen.contains(flockGate.relative(side.getOpposite())) && !pen.contains(flockGate.relative(side))) {
                        waitingSpot = flockGate.relative(side, WAITING_DISTANCE);
                        break;
                    }
                }
            }
            return waitingSpot;
        }

        private static boolean near(PathfinderMob animal, BlockPos pos, double reach) {
            double dx = animal.getX() - (pos.getX() + 0.5);
            double dz = animal.getZ() - (pos.getZ() + 0.5);
            return dx * dx + dz * dz < reach * reach && Math.abs(animal.getY() - pos.getY()) < 2.0;
        }

        private static boolean atGate(PathfinderMob animal, BlockPos gate) {
            return near(animal, gate, AT_THE_GATE);
        }

        /** The spot in the pen furthest from the flock's gate, or the trough if the pen has no fence or gate. */
        private BlockPos backOfPen() {
            if (flockGate == null || !pen.fenced()) {
                return pen.trough();
            }
            if (!flockGate.equals(backOfPenFrom)) {
                backOfPenFrom = flockGate;
                backOfPen = pen.trough();
                long best = -1;
                for (long column : pen.area()) {
                    int x = ChunkPos.getX(column);
                    int z = ChunkPos.getZ(column);
                    long dx = x - flockGate.getX();
                    long dz = z - flockGate.getZ();
                    if (dx * dx + dz * dz > best && (x != pen.trough().getX() || z != pen.trough().getZ())) {
                        best = dx * dx + dz * dz;
                        backOfPen = new BlockPos(x, pen.trough().getY(), z);
                    }
                }
            }
            return backOfPen;
        }

        /** The pen's gate nearest {@code animal}, shut or open, or null if it has none. */
        @Nullable
        private BlockPos nearestGate(PathfinderMob animal) {
            BlockPos nearest = null;
            double best = Double.MAX_VALUE;
            for (BlockPos gate : pen.gates()) {
                double distance = animal.position().distanceToSqr(Vec3.atBottomCenterOf(gate));
                if (distance < best) {
                    best = distance;
                    nearest = gate;
                }
            }
            return nearest;
        }

        private boolean atTheGate(PathfinderMob animal) {
            for (BlockPos gate : pen.gates()) {
                if (animal.position().distanceToSqr(Vec3.atBottomCenterOf(gate)) < 2.5 * 2.5) {
                    return true;
                }
            }
            return false;
        }

        @Nullable
        private BlockPos nearestShutGate(PathfinderMob animal) {
            BlockPos nearest = null;
            double best = Double.MAX_VALUE;
            for (BlockPos gate : pen.gates()) {
                double distance = animal.position().distanceToSqr(Vec3.atBottomCenterOf(gate));
                if (isShut(gate) && distance < best) {
                    best = distance;
                    nearest = gate;
                }
            }
            return nearest;
        }

        private boolean isShut(BlockPos gate) {
            BlockState state = dog.level().getBlockState(gate);
            return state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN);
        }

        @Override
        void stop() {
            dog.getNavigation().stop();
            dog.letGatesGo();
        }
    }
}
