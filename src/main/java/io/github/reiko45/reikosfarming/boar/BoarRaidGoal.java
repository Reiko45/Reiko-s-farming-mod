package io.github.reiko45.reikosfarming.boar;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * A wild boar raiding the fields at night. Every few seconds it looks for ripe crops within {@link #LOOK_RADIUS} blocks (and
 * {@link #LOOK_HEIGHT} up or down), picks the nearest it can actually walk to (so a field fenced all round is safe), trots
 * over, noses at it a moment and eats it, roots and all. Once it has eaten its fill ({@code wildBoarAppetite} crops) it
 * stops for the night. A crop it can't get to is left be for a while.
 */
public class BoarRaidGoal extends Goal {
    /** How often it looks for a crop, in ticks. */
    private static final int LOOK_INTERVAL = 80;
    /** How far across it smells out ripe crops. */
    public static final int LOOK_RADIUS = 12;
    /** How far up and down it looks. */
    private static final int LOOK_HEIGHT = 3;
    /** How many of the nearest crops it tries a path to before giving up on this look. */
    private static final int PATH_TRIES = 4;
    /** How long it tries to reach a crop before giving up on it, in ticks. */
    private static final int GIVE_UP_TIME = 300;
    /** How long it leaves a crop it couldn't reach, in ticks. */
    private static final int IGNORE_TIME = 1200;
    /** How close it has to be to eat, across. */
    public static final double REACH = 1.8;

    private final WildBoarEntity boar;
    private final Map<Long, Long> ignored = new HashMap<>();
    @Nullable
    private BlockPos crop;
    @Nullable
    private Path path;
    private int ticks;
    private int nosing;
    private int nextLook;
    private boolean done;

    public BoarRaidGoal(WildBoarEntity boar) {
        this.boar = boar;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Whether {@code state} is a crop worth raiding: a ripe one. */
    public static boolean isRipe(BlockState state) {
        return state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    @Override
    public boolean canUse() {
        if (!boar.raids() || boar.mealsLeft() <= 0 || boar.isInLove() || !(boar.level() instanceof ServerLevel level)) {
            return false;
        }
        if (!boar.onGround() && !boar.isInLiquid()) {
            return false; // no way can be planned from mid-air
        }
        if (--nextLook > 0) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL) + boar.getRandom().nextInt(20);
        return findCrop(level);
    }

    /** Looks for the nearest ripe crop it can get to, and the way there. Returns whether it found one. */
    public boolean findCrop(ServerLevel level) {
        long now = level.getGameTime();
        ignored.values().removeIf(until -> until < now);
        BlockPos at = boar.blockPosition();
        List<BlockPos> ripe = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-LOOK_RADIUS, -LOOK_HEIGHT, -LOOK_RADIUS),
                at.offset(LOOK_RADIUS, LOOK_HEIGHT, LOOK_RADIUS))) {
            if (!ignored.containsKey(pos.asLong()) && pos.distSqr(at) <= (double) LOOK_RADIUS * LOOK_RADIUS
                    && isRipe(level.getBlockState(pos))) {
                ripe.add(pos.immutable());
            }
        }
        ripe.sort(Comparator.comparingDouble(pos -> pos.distSqr(at)));
        for (int i = 0; i < Math.min(PATH_TRIES, ripe.size()); i++) {
            BlockPos pos = ripe.get(i);
            Path way = boar.getNavigation().createPath(pos, 1);
            if (way == null) {
                continue; // no way could be planned just now (off the ground, say): it may be fine later
            }
            if (way.canReach()) {
                crop = pos;
                path = way;
                return true;
            }
            ignored.put(pos.asLong(), now + IGNORE_TIME);
        }
        crop = null;
        path = null;
        return false;
    }

    @Override
    public boolean canContinueToUse() {
        return !done && crop != null && boar.raids() && boar.mealsLeft() > 0;
    }

    @Override
    public void start() {
        ticks = 0;
        nosing = 0;
        done = false;
        if (path != null) {
            boar.getNavigation().moveTo(path, 1.1);
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (crop == null || !(boar.level() instanceof ServerLevel level)) {
            done = true;
            return;
        }
        if (!isRipe(level.getBlockState(crop))) {
            done = true; // harvested, trampled or eaten by another of the sounder
            return;
        }
        ticks++;
        Vec3 at = Vec3.atBottomCenterOf(crop);
        double dx = at.x - boar.getX();
        double dz = at.z - boar.getZ();
        boolean there = dx * dx + dz * dz <= REACH * REACH && Math.abs(at.y - boar.getY()) <= 1.5;
        if (!there) {
            if (ticks > GIVE_UP_TIME) {
                ignored.put(crop.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (boar.getNavigation().isDone() && ticks % 10 == 0) {
                boar.getNavigation().moveTo(boar.getNavigation().createPath(crop, 1), 1.1);
            }
            return;
        }
        boar.getNavigation().stop();
        boar.getLookControl().setLookAt(at.x, at.y + 0.2, at.z);
        if (nosing == 0) {
            boar.nose();
        }
        if (++nosing >= WildBoarEntity.NOSE_TIME) {
            boar.eatCrop(level, crop);
            done = true;
        }
    }

    @Override
    public void stop() {
        boar.getNavigation().stop();
        crop = null;
        path = null;
    }
}
