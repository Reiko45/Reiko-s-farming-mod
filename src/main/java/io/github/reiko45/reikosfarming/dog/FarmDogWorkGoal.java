package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A working Farm Dog's work. Once a second, while it has nothing to do, it looks over its field and takes the most
 * pressing job: a rabbit or fox to chase off, then a crop with bugs on it, then a stray to herd into a pen.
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
    /** The most animals it drives into a pen at once. */
    static final int FLOCK_SIZE = 6;
    /** How close a pest must be for its bark to scare it, in blocks. */
    static final double BARK_RANGE = 5.0;
    /** How far a gate may be for it to nose it open, in blocks. */
    static final double GATE_REACH = 2.5;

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
                dog.playSound(SoundEvents.FOX_SNIFF, 1.0F, 1.1F);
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
        private final Set<PathfinderMob> flock = new LinkedHashSet<>();
        private int blockedTicks;
        @Nullable
        private BlockPos gateToOpen;

        Herd(PathfinderMob lead, Pens.Pen pen, List<Pens.Pen> pens) {
            this.lead = lead;
            this.pen = pen;
            this.pens = pens;
        }

        @Override
        void start() {
            flock.add(lead);
            dog.setAction(FarmDogEntity.ACTION_ON_THE_JOB);
            dog.bark();
        }

        @Override
        void tick() {
            if (!lead.isAlive() || lead.isRemoved() || !Herding.canBeDriven(lead) || ticks > HERD_TIME) {
                if (ticks > HERD_TIME) {
                    flock.forEach(animal -> dog.ignore(animal, GIVE_UP_TIME));
                }
                done = true;
                return;
            }
            flock.removeIf(animal -> !animal.isAlive() || animal.isRemoved() || !Herding.canBeDriven(animal) || pen.contains(animal));
            if (flock.isEmpty()) {
                done = true; // all in
                return;
            }
            PathfinderMob front = flock.contains(lead) ? lead : flock.iterator().next();
            if (ticks % 10 == 0) {
                gather(front);
            }

            // Keep the flock moving while it's close behind them.
            long now = dog.level().getGameTime();
            for (PathfinderMob animal : flock) {
                if (dog.distanceToSqr(animal) < DRIVE_RANGE * DRIVE_RANGE) {
                    Herding.drive(animal, pen.trough(), 40);
                }
            }

            // A shut gate in the way: go and nose it open.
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
            if (flock.size() >= FLOCK_SIZE) {
                return;
            }
            for (PathfinderMob other : dog.strays(pens)) {
                if (flock.size() >= FLOCK_SIZE) {
                    break;
                }
                if (!flock.contains(other) && other.getType() == lead.getType() && other.distanceToSqr(front) < 16.0
                        && penFor(other, pens) == pen) {
                    flock.add(other);
                }
            }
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
