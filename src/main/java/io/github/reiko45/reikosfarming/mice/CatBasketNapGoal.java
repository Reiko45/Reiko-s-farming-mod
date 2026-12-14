package io.github.reiko45.reikosfarming.mice;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.level.LevelReader;

/**
 * A barn cat's nap: now and then it goes back to its Cat Basket, curls up in it and purrs for a minute or two. A mouse
 * coming by wakes it (the hunt comes first).
 */
public class CatBasketNapGoal extends MoveToBlockGoal {
    private final Cat cat;

    public CatBasketNapGoal(Cat cat) {
        super(cat, 1.0, 1, 1);
        this.cat = cat;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return BarnCats.isHoused(cat) && !cat.isOrderedToSit() && !cat.isLying() && super.canUse();
    }

    @Override
    protected int nextStartTick(PathfinderMob creature) {
        return reducedTickDelay(100 + creature.getRandom().nextInt(300));
    }

    /** Its own basket, and no other. */
    @Override
    protected boolean findNearestBlock() {
        BlockPos home = BarnCats.home(cat);
        if (home == null || !isValidTarget(cat.level(), home)) {
            return false;
        }
        blockPos = home;
        return true;
    }

    @Override
    protected boolean isValidTarget(LevelReader level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CatBasketBlockEntity basket && basket.isFor(cat);
    }

    /** The basket is low: the cat lies in it, not on top of the block above. */
    @Override
    protected BlockPos getMoveToTarget() {
        return blockPos;
    }

    @Override
    public double acceptedDistance() {
        return 0.75;
    }

    @Override
    protected void moveMobToBlock() {
        mob.getNavigation().moveTo(blockPos.getX() + 0.5, blockPos.getY(), blockPos.getZ() + 0.5, speedModifier);
    }

    @Override
    public void start() {
        super.start();
        cat.setInSittingPose(false);
    }

    @Override
    public void stop() {
        super.stop();
        cat.setLying(false);
    }

    @Override
    public void tick() {
        super.tick();
        cat.setInSittingPose(false);
        if (!isReachedTarget()) {
            cat.setLying(false);
        } else {
            if (!cat.isLying()) {
                cat.setLying(true);
            }
            // Settle in the middle of the basket.
            cat.getNavigation().stop();
        }
    }
}
