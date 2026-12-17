package io.github.reiko45.reikosfarming.guinea;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A guinea fowl foraging: every couple of seconds it looks within {@code guineaForageRadius} blocks (and 3 up or down) for
 * livestock with ticks on them ({@link Ticks}) and crops with bugs on them, goes to the nearest, and pecks until they're gone.
 * It leaves the animal and the crop be, and blight too. Each one is a snack, which cheers it up. Anything it can't get to it
 * leaves alone for a while.
 */
public class GuineaForageGoal extends Goal {
    /** How often it looks for something to eat, in ticks. */
    private static final int LOOK_INTERVAL = 40;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 3;
    /** How long it pecks before the ticks or bugs are all eaten, in ticks. */
    public static final int PECK_TIME = 30;
    /** How long it tries to get there before giving up, in ticks. */
    private static final int GIVE_UP_TIME = 200;
    /** How long it leaves something it couldn't reach, in ticks. */
    private static final int IGNORE_TIME = 600;
    /** How close to a crop it has to be to peck, across: its path ends beside the crop. */
    private static final double CROP_REACH = 1.6;
    /** How close to an animal's side it has to be to peck its legs and belly. */
    private static final double ANIMAL_REACH = 1.0;

    private final GuineaFowlEntity guinea;
    private final Map<Object, Long> ignored = new HashMap<>();
    @Nullable
    private BlockPos crop;
    @Nullable
    private Animal animal;
    private int ticks;
    private int pecking;
    private int nextLook;
    private boolean done;

    public GuineaForageGoal(GuineaFowlEntity guinea) {
        this.guinea = guinea;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (guinea.isBaby() || guinea.isInLove() || guinea.isRoosting() || !(guinea.level() instanceof ServerLevel level)) {
            return false;
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + guinea.getRandom().nextInt(20);
        return findSomething(level);
    }

    /** Picks the nearest ticky animal or buggy crop in reach that it isn't leaving be. Returns whether it found one. */
    public boolean findSomething(ServerLevel level) {
        crop = null;
        animal = null;
        int radius = GuineaFowl.forageRadius();
        long now = level.getGameTime();
        ignored.values().removeIf(until -> until < now);
        AABB around = guinea.getBoundingBox().inflate(radius, LOOK_HEIGHT, radius);
        Vec3 at = guinea.position();
        double best = Double.MAX_VALUE;
        for (Animal ticky : level.getEntitiesOfClass(Animal.class, around, other -> other.isAlive() && Ticks.hasTicks(other))) {
            double distance = ticky.distanceToSqr(at);
            if (distance < best && !ignored.containsKey(ticky.getUUID())) {
                best = distance;
                animal = ticky;
            }
        }
        if (CropDiseases.enabled()) {
            for (BlockPos pos : CropDiseases.afflictedIn(level, around, Affliction.PESTS)) {
                double distance = Vec3.atBottomCenterOf(pos).distanceToSqr(at);
                if (distance < best && !ignored.containsKey(pos.asLong())) {
                    best = distance;
                    crop = pos;
                    animal = null;
                }
            }
        }
        return crop != null || animal != null;
    }

    /** What it's going for: an animal, or a crop. */
    @Nullable
    public Object target() {
        return animal != null ? animal : crop;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && (crop != null || animal != null) && !guinea.isRoosting();
    }

    @Override
    public void start() {
        ticks = 0;
        pecking = 0;
        done = false;
        walkTo();
    }

    private void walkTo() {
        if (animal != null) {
            guinea.getNavigation().moveTo(animal, 1.1);
        } else if (crop != null) {
            guinea.getNavigation().moveTo(crop.getX() + 0.5, crop.getY(), crop.getZ() + 0.5, 1.1);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!(guinea.level() instanceof ServerLevel level)) {
            done = true;
            return;
        }
        boolean stillThere = animal != null ? animal.isAlive() && Ticks.hasTicks(animal)
                : crop != null && CropDiseases.getAffliction(level, crop) == Affliction.PESTS;
        if (!stillThere) {
            done = true; // brushed, sprayed, shooed off, or gone
            return;
        }
        ticks++;
        Vec3 at;
        boolean there;
        if (animal != null) {
            at = animal.position();
            // Close enough to its side (or under it, for a big animal) to peck at its legs.
            double reach = ANIMAL_REACH + (animal.getBbWidth() + guinea.getBbWidth()) / 2.0;
            double dx = at.x - guinea.getX();
            double dz = at.z - guinea.getZ();
            there = dx * dx + dz * dz <= reach * reach && Math.abs(at.y - guinea.getY()) <= 1.5;
        } else {
            at = Vec3.atBottomCenterOf(crop);
            double dx = at.x - guinea.getX();
            double dz = at.z - guinea.getZ();
            there = dx * dx + dz * dz <= CROP_REACH * CROP_REACH && Math.abs(at.y - guinea.getY()) <= 1.5;
        }
        if (!there) {
            if (ticks > GIVE_UP_TIME) {
                ignored.put(animal != null ? animal.getUUID() : crop.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (ticks % 10 == 0 || guinea.getNavigation().isDone()) {
                walkTo();
            }
            return;
        }
        guinea.getNavigation().stop();
        guinea.getLookControl().setLookAt(at.x, at.y + 0.3, at.z);
        if (pecking % GuineaFowlEntity.PECK_TICKS == 0) {
            guinea.peck();
        }
        if (++pecking >= PECK_TIME) {
            if (animal != null) {
                pickTicks(level, animal);
            } else {
                eatBugs(level, crop);
            }
            done = true;
        }
    }

    /** Pecks the ticks off {@code ticky}: they're gone, and the guinea fowl has had a snack. */
    public void pickTicks(ServerLevel level, Animal ticky) {
        Ticks.remove(ticky);
        level.sendParticles(ParticleTypes.POOF, ticky.getX(), ticky.getY() + ticky.getBbHeight() * 0.4, ticky.getZ(), 4,
                ticky.getBbWidth() * 0.3, 0.15, ticky.getBbWidth() * 0.3, 0.0);
        guinea.playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.6F);
        AnimalCare.snack(guinea);
    }

    /** Eats the bugs on {@code pos}: they're gone, and the guinea fowl has had a snack. */
    public void eatBugs(ServerLevel level, BlockPos pos) {
        CropDiseases.forget(level, pos);
        level.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 4, 0.2, 0.15, 0.2, 0.0);
        guinea.playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.6F);
        AnimalCare.snack(guinea);
    }

    @Override
    public void stop() {
        guinea.getNavigation().stop();
        crop = null;
        animal = null;
    }
}
