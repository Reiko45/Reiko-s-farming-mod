package io.github.reiko45.reikosfarming.savanna;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** On a fine day it hauls out onto the bank and lies there in the sun. */
public final class BankBaskGoal<T extends SafariAnimal & Basker> extends Goal {
    private final T animal;
    private final RandomSource random;
    @Nullable
    private BlockPos bank;
    private int nextLook;
    private int ticks;

    public BankBaskGoal(T animal) {
        this.animal = animal;
        this.random = animal.getRandom();
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
    }

    private boolean isFree() {
        return animal.isSunny() && !animal.isFleeing() && animal.getTarget() == null && !animal.isVehicle() && !animal.isPassenger();
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !isFree() || animal.level().getGameTime() < animal.nextBask() || animal.isBaby()) {
            return false;
        }
        nextLook = reducedTickDelay(200 + random.nextInt(200));
        bank = findBank();
        return bank != null;
    }

    /** Dry ground in the sun, a step or two from the water. */
    @Nullable
    private BlockPos findBank() {
        Level level = animal.level();
        BlockPos at = animal.blockPosition();
        for (int tries = 0; tries < 30; tries++) {
            BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.offset(random.nextInt(17) - 8, 0, random.nextInt(17) - 8));
            if (Math.abs(pos.getY() - at.getY()) > 3 || !level.getFluidState(pos.below()).isEmpty() || !level.canSeeSky(pos)
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP) || !hasWaterBeside(level, pos)) {
                continue;
            }
            Path way = animal.getNavigation().createPath(pos, 0);
            if (way != null && way.canReach()) {
                return pos;
            }
        }
        return null;
    }

    private static boolean hasWaterBeside(Level level, BlockPos pos) {
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, -1, 2))) {
            if (WateringHoles.isOpenWater(level, near)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return isFree() && (animal.isBasking() || bank != null && ticks < 300);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        if (bank != null) {
            animal.getNavigation().moveTo(animal.getNavigation().createPath(bank, 0), 1.0);
        }
    }

    @Override
    public void tick() {
        ticks++;
        if (bank == null) {
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(bank);
        double dx = at.x - animal.getX();
        double dz = at.z - animal.getZ();
        double away = dx * dx + dz * dz;
        if ((away <= 0.8 || away <= 2.6 && animal.getNavigation().isDone() && ticks > 100) && !animal.isInWater() && animal.onGround()) {
            animal.setBasking(Basker.BASK_TIME + random.nextInt(Basker.BASK_TIME));
            bank = null;
        } else if (animal.getNavigation().isDone()) {
            animal.closeIn(at);
        }
    }

    @Override
    public void stop() {
        if (animal.isBasking()) {
            animal.setBasking(0);
        } else if (bank != null) {
            nextLook = reducedTickDelay(20); // it didn't get there: somewhere else, then
        }
        bank = null;
        animal.getNavigation().stop();
    }
}
