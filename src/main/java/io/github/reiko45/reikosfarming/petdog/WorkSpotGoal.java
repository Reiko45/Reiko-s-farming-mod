package io.github.reiko45.reikosfarming.petdog;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * A pet dog goes to a block that wants seeing to, and works away at it for a while: a fire to stamp out, snow to dig off, a sett to go
 * down. What it looks for, and what comes of it, is up to the breed. One it can't get to it leaves alone for a bit.
 */
abstract class WorkSpotGoal extends Goal {
    private static final int WALK_TIME = 240;
    private static final int GIVE_UP_TIME = 1200;

    protected final PetDogEntity dog;
    private final BooleanSupplier when;
    private final PetDogEntity.Doing doing;
    private final int lookEvery;
    private final int workTime;
    private final double reach;
    private final double speed;
    @Nullable
    protected BlockPos spot;
    @Nullable
    private BlockPos gaveUp;
    private long gaveUpUntil;
    private int nextLook;
    private int walked;
    private int worked;

    /**
     * @param when      whether it works at all just now
     * @param doing     how it looks while it's at it
     * @param lookEvery how long it is between looks for something to do, in ticks
     * @param workTime  how long it works at a spot, in ticks
     * @param reach     how near the middle of the block it must be, in blocks
     */
    WorkSpotGoal(PetDogEntity dog, BooleanSupplier when, PetDogEntity.Doing doing, int lookEvery, int workTime, double reach, double speed) {
        this.dog = dog;
        this.when = when;
        this.doing = doing;
        this.lookEvery = lookEvery;
        this.workTime = workTime;
        this.reach = reach;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** The next block to see to, but not {@code skip}; or null. */
    @Nullable
    protected abstract BlockPos find(ServerLevel level, @Nullable BlockPos skip);

    /** Whether {@code pos} still wants seeing to. */
    protected abstract boolean stillThere(ServerLevel level, BlockPos pos);

    /** Each tick at it. */
    protected void working(ServerLevel level, BlockPos pos, int ticks) {
    }

    /** It's done. */
    protected abstract void finish(ServerLevel level, BlockPos pos);

    /** It has something to do, and sets off. */
    protected void setOff() {
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !when.getAsBoolean() || !(dog.level() instanceof ServerLevel level)) {
            return false;
        }
        nextLook = reducedTickDelay(lookEvery);
        spot = find(level, level.getGameTime() < gaveUpUntil ? gaveUp : null);
        return spot != null;
    }

    @Override
    public boolean canContinueToUse() {
        return spot != null && walked < WALK_TIME && when.getAsBoolean() && dog.level() instanceof ServerLevel level && stillThere(level, spot);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        walked = 0;
        worked = 0;
        dog.workingAt(true);
        setOff();
    }

    @Override
    public void tick() {
        if (spot == null || !(dog.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(spot);
        dog.getLookControl().setLookAt(at.x, at.y + 0.2, at.z, 30.0F, 40.0F);
        double aside = Math.sqrt(dog.position().subtract(at).multiply(1.0, 0.0, 1.0).lengthSqr());
        if (aside > reach || Math.abs(dog.getY() - at.y) > 1.6) {
            dog.setDoing(PetDogEntity.Doing.NOTHING);
            if (walked++ % 8 == 0 || dog.getNavigation().isDone()) {
                if (aside < 2.5) {
                    dog.getMoveControl().setWantedPosition(at.x, at.y, at.z, speed); // a path may stop short of it
                } else {
                    dog.getNavigation().moveTo(at.x, at.y, at.z, speed);
                }
            }
            return;
        }
        dog.getNavigation().stop();
        dog.setDoing(doing);
        working(level, spot, ++worked);
        if (worked >= workTime) {
            BlockPos done = spot;
            spot = null;
            finish(level, done);
        }
    }

    @Override
    public void stop() {
        if (spot != null && walked >= WALK_TIME) {
            gaveUp = spot;
            gaveUpUntil = dog.level().getGameTime() + GIVE_UP_TIME;
        }
        nextLook = spot == null ? 0 : reducedTickDelay(lookEvery); // done: straight on to the next
        spot = null;
        dog.setDoing(PetDogEntity.Doing.NOTHING);
        dog.workingAt(false);
        dog.getNavigation().stop();
    }
}
