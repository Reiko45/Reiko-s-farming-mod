package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** An animal that eats insects goes to a crop with bugs on it near by, and licks them off: that cures it. */
public final class PestGoal extends Goal {
    /** How long it licks at a crop, and how long the crop stays free of bugs after, in ticks. */
    public static final int LICK_TIME = 30;
    public static final long CLEAN_TIME = 6000L;
    private static final int GIVE_UP_TIME = 240;

    private final PathfinderMob mob;
    private final IntSupplier radius;
    private final BooleanSupplier upForIt;
    private final Runnable licking;
    private final Runnable done;
    @Nullable
    private BlockPos crop;
    @Nullable
    private Path path;
    private int ticks;
    private int licked;
    private int nextLook;

    /** {@code licking} is run once as it starts on a crop, {@code eaten} as it has had the bugs. */
    public PestGoal(PathfinderMob mob, IntSupplier radius, BooleanSupplier upForIt, Runnable licking, Runnable eaten) {
        this.mob = mob;
        this.radius = radius;
        this.upForIt = upForIt;
        this.licking = licking;
        this.done = eaten;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !(mob.level() instanceof ServerLevel level) || radius.getAsInt() <= 0 || !upForIt.getAsBoolean()) {
            return false;
        }
        nextLook = reducedTickDelay(40 + mob.getRandom().nextInt(20));
        List<BlockPos> sick = CropDiseases.afflictedIn(level, new AABB(mob.blockPosition()).inflate(radius.getAsInt(), 4.0, radius.getAsInt()), Affliction.PESTS);
        for (BlockPos pos : sick.stream().sorted(Comparator.comparingDouble(pos -> pos.distSqr(mob.blockPosition()))).limit(3).toList()) {
            Path way = WayThere.planBeside(mob, pos, 1);
            if (way != null && way.canReach()) {
                crop = pos;
                path = way;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return crop != null && ticks < GIVE_UP_TIME && upForIt.getAsBoolean() && CropDiseases.getAffliction(mob.level(), crop) == Affliction.PESTS;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        licked = 0;
        mob.getNavigation().moveTo(path, 1.1);
    }

    @Override
    public void tick() {
        if (crop == null || !(mob.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        Vec3 middle = Vec3.atCenterOf(crop);
        mob.getLookControl().setLookAt(middle);
        double reach = 1.3 + mob.getBbWidth() * 0.5;
        if (licked == 0 && Mth.square(middle.x - mob.getX()) + Mth.square(middle.z - mob.getZ()) > reach * reach) {
            if (mob.getNavigation().isDone()) {
                mob.getMoveControl().setWantedPosition(middle.x, crop.getY(), middle.z, 1.0);
            }
            return;
        }
        if (licked == 0) {
            mob.getNavigation().stop();
            licking.run();
        }
        if (++licked >= LICK_TIME) {
            CropDiseases.cureAndProtect(level, crop, CLEAN_TIME);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, middle.x, middle.y, middle.z, 6, 0.3, 0.2, 0.3, 0.0);
            level.playSound(null, crop, SoundEvents.FROG_EAT, SoundSource.NEUTRAL, 0.5F, 1.4F);
            crop = null; // whether to go on is only asked every other tick
            nextLook = 0;
            done.run();
        }
    }

    @Override
    public void stop() {
        crop = null;
        path = null;
        mob.getNavigation().stop();
    }
}
