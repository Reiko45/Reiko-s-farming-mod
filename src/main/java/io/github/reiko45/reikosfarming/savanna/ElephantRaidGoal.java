package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A wild elephant smells out melons, pumpkins, sugar cane and ripe corn within {@code elephantRaidRadius} blocks and goes over to
 * eat them. It only sets out for what it can walk to, so a fence keeps it out, and it won't go near a beehive: elephants can't
 * stand bees ({@link Savanna#beesNear}).
 */
public class ElephantRaidGoal extends Goal {
    private static final int LOOK_INTERVAL = 160;
    private static final int LOOK_HEIGHT = 3;
    private static final int PATH_TRIES = 4;
    private static final int GIVE_UP_TIME = 400;
    /** How long it reaches out and chews, in ticks. */
    public static final int CHEW_TIME = 40;

    private final ElephantEntity elephant;
    @Nullable
    private BlockPos treat;
    @Nullable
    private Path way;
    private int nextLook;
    private int ticks;
    private int chewing;

    public ElephantRaidGoal(ElephantEntity elephant) {
        this.elephant = elephant;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (--nextLook > 0 || !elephant.onGround() || !elephant.raids() || !(elephant.level() instanceof ServerLevel level)) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + elephant.getRandom().nextInt(40);
        return findTreat(level);
    }

    /** Looks for the nearest treat it can get to that no bees guard, and the way there. Returns whether it found one. */
    public boolean findTreat(ServerLevel level) {
        treat = null;
        way = null;
        int radius = Savanna.elephantRaidRadius();
        BlockPos at = elephant.blockPosition();
        List<BlockPos> treats = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-radius, -LOOK_HEIGHT, -radius), at.offset(radius, LOOK_HEIGHT, radius))) {
            if (pos.distSqr(at) <= (double) radius * radius && Savanna.isTreat(level, pos, level.getBlockState(pos))) {
                treats.add(pos.immutable());
            }
        }
        treats.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        int tries = 0;
        for (BlockPos pos : treats) {
            if (Savanna.beesNear(level, pos)) {
                continue;
            }
            if (tries++ >= PATH_TRIES) {
                break;
            }
            Path path = wayTo(pos);
            if (path != null) {
                treat = pos;
                way = path;
                return true;
            }
        }
        return false;
    }

    /** The way right up to {@code pos}, or null: it has to be able to stand beside it, so it can't reach over a fence. */
    @Nullable
    private Path wayTo(BlockPos pos) {
        Path path = WayThere.planToAny(elephant, WayThere.beside(elephant.level(), pos), 1);
        return path != null && path.canReach() ? path : null;
    }

    /** What it's making for, or null. */
    @Nullable
    public BlockPos treat() {
        return treat;
    }

    @Override
    public boolean canContinueToUse() {
        return treat != null && ticks < GIVE_UP_TIME && elephant.raids()
                && Savanna.isTreat(elephant.level(), treat, elephant.level().getBlockState(treat));
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        chewing = 0;
        if (way != null) {
            elephant.getNavigation().moveTo(way, 1.0);
        }
    }

    @Override
    public void tick() {
        if (treat == null || !(elephant.level() instanceof ServerLevel level)) {
            return;
        }
        ticks++;
        Vec3 at = Vec3.atCenterOf(treat);
        elephant.getLookControl().setLookAt(at.x, at.y, at.z, 30.0F, 40.0F);
        double reach = elephant.getBbWidth() * 0.5 + 2.4;
        double dx = at.x - elephant.getX();
        double dz = at.z - elephant.getZ();
        if (dx * dx + dz * dz > reach * reach) {
            if (elephant.getNavigation().isDone() && !elephant.closeIn(at) && ticks % 20 == 0) {
                elephant.getNavigation().moveTo(wayTo(treat), 1.0);
            }
            return;
        }
        elephant.getNavigation().stop();
        elephant.setHeadDown(true);
        if (++chewing >= CHEW_TIME) {
            elephant.eatTreat(level, treat);
            treat = null;
        }
    }

    @Override
    public void stop() {
        elephant.setHeadDown(false);
        elephant.getNavigation().stop();
        treat = null;
        way = null;
    }
}
