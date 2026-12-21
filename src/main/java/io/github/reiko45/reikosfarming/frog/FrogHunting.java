package io.github.reiko45.reikosfarming.frog;

import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Frogs eating the bugs off crops. Every couple of seconds a frog looks for crops with pests on them within
 * {@code frogPestRadius} blocks (and 2 up or down), hops over to the nearest, and snaps the bugs up with its tongue from a
 * couple of blocks off. The crop is left alone, and so is blight. A crop it can't get to is given up on for now.
 *
 * <p>Vanilla frogs think with a brain rather than goals, so this runs beside it, from the frog's tick: it only ever sets
 * the frog's walk target, which the brain then walks to, and plays its tongue.
 */
public final class FrogHunting {
    /** How often a frog looks for bugs, in ticks. */
    public static final int LOOK_INTERVAL = 40;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 2;
    /** How far its tongue reaches, across. */
    public static final double TONGUE_REACH = 2.5;
    /** How long its tongue is out, in ticks (vanilla's tongue animation). */
    private static final int TONGUE_TICKS = 10;
    /** How long it tries to reach a crop before giving up on it, in ticks. */
    private static final int GIVE_UP_TIME = 200;

    /** What each frog is after. Frogs on the server only; they're let go of when they're gone. */
    private static final Map<Frog, Hunt> HUNTS = new WeakHashMap<>();

    private FrogHunting() {
    }

    private static final class Hunt {
        @Nullable
        BlockPos crop;
        int ticks;
        int nextLook;
        int tongue;
    }

    static void onEntityTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Frog frog && frog.level() instanceof ServerLevel level && frog.isAlive()) {
            tick(frog, level);
        }
    }

    /** One tick of {@code frog}'s hunting. */
    public static void tick(Frog frog, ServerLevel level) {
        int radius = FrogPonds.pestRadius();
        if (radius <= 0 || !CropDiseases.enabled()) {
            return;
        }
        Hunt hunt = HUNTS.computeIfAbsent(frog, key -> new Hunt());
        if (hunt.tongue > 0) {
            if (--hunt.tongue == 0 && frog.getPose() == Pose.USING_TONGUE) {
                frog.setPose(Pose.STANDING);
            }
            return;
        }
        if (hunt.crop == null) {
            if (--hunt.nextLook > 0) {
                return;
            }
            hunt.nextLook = LOOK_INTERVAL + frog.getRandom().nextInt(20);
            hunt.crop = nearestBuggyCrop(level, frog, radius);
            hunt.ticks = 0;
            if (hunt.crop == null) {
                return;
            }
        }
        BlockPos crop = hunt.crop;
        if (CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            hunt.crop = null; // sprayed, eaten by someone else, or the crop's gone
            return;
        }
        hunt.ticks++;
        if (inTongueReach(frog, crop)) {
            snap(frog, level, crop);
            hunt.crop = null;
            hunt.tongue = TONGUE_TICKS;
        } else if (hunt.ticks > GIVE_UP_TIME) {
            hunt.crop = null;
        } else if (hunt.ticks % 20 == 1) {
            frog.getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(crop, 1.0F, 1));
        }
    }

    /** The nearest crop with bugs on it within {@code radius} of {@code frog}. */
    @Nullable
    public static BlockPos nearestBuggyCrop(ServerLevel level, Frog frog, int radius) {
        AABB around = frog.getBoundingBox().inflate(radius, LOOK_HEIGHT, radius);
        Vec3 at = frog.position();
        return CropDiseases.afflictedIn(level, around, Affliction.PESTS).stream()
                .min(Comparator.comparingDouble(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(at)))
                .orElse(null);
    }

    /** Whether {@code crop} is close enough for {@code frog}'s tongue. */
    public static boolean inTongueReach(Frog frog, BlockPos crop) {
        Vec3 at = Vec3.atBottomCenterOf(crop);
        double dx = at.x - frog.getX();
        double dz = at.z - frog.getZ();
        return dx * dx + dz * dz <= TONGUE_REACH * TONGUE_REACH && Math.abs(at.y - frog.getY()) <= 1.5;
    }

    /** {@code frog} turns to {@code crop} and snaps the bugs off it with its tongue. */
    static void snap(Frog frog, ServerLevel level, BlockPos crop) {
        Vec3 at = Vec3.atBottomCenterOf(crop).add(0.0, 0.3, 0.0);
        float yaw = (float) (Mth.atan2(at.z - frog.getZ(), at.x - frog.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        frog.setYRot(yaw);
        frog.setYHeadRot(yaw);
        frog.yBodyRot = yaw;
        frog.getNavigation().stop();
        frog.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
        frog.setPose(Pose.USING_TONGUE);
        CropDiseases.forget(level, crop);
        level.playSound(null, frog.blockPosition(), SoundEvents.FROG_TONGUE, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.playSound(null, frog.blockPosition(), SoundEvents.FROG_EAT, SoundSource.NEUTRAL, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 3, 0.15, 0.1, 0.15, 0.0);
    }
}
