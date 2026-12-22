package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.bear.Bears;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A herd that never stays anywhere for good: wildebeest on the savanna, saigas on the steppe. Every few days ({@link #migrationDays()}) a
 * wild herd moves on to another watering hole, if there's one in reach: in a long line behind the leader ({@link #migrateTo}).
 */
public abstract class MigratingHerdAnimal extends HerdAnimal {
    /** How far off a new watering hole has to be to be worth the walk, and how far from the old one it's looked for. */
    public static final int MOVE_AT_LEAST = 40;
    private static final int LOOK_OUT = 64;
    private static final int LOOK_ROUND = 20;
    /** How near its new watering hole the walk is over, how close behind each other they walk, and when the leader waits. */
    public static final double ARRIVED = 12.0;
    private static final double IN_LINE = 3.5;
    private static final double STRAGGLER = 18.0;

    /** The day it last moved on, and where it's walking to, or null. */
    private long movedDay = Long.MIN_VALUE;
    @Nullable
    private BlockPos pasture;

    protected MigratingHerdAnimal(EntityType<? extends MigratingHerdAnimal> type, Level level) {
        super(type, level);
    }

    /** How many days a herd stays at one watering hole; 0 for good. */
    protected abstract int migrationDays();

    /** What the leader calls as they set off. */
    protected abstract SoundEvent moveOnCall();

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(8, new MigrateGoal());
    }

    /** Where it's walking to, or null if it's staying where it is. */
    @Nullable
    public BlockPos pasture() {
        return pasture;
    }

    /** Another watering hole at least {@value #MOVE_AT_LEAST} blocks from the herd's, in country that's loaded, or null. */
    @Nullable
    public BlockPos findPasture(ServerLevel level) {
        BlockPos home = wateringHole() != null ? wateringHole() : blockPosition();
        int turn = random.nextInt(8);
        for (int i = 0; i < 8; i++) {
            double angle = (turn + i) * Math.PI / 4.0;
            BlockPos spot = home.offset(Mth.floor(Math.cos(angle) * LOOK_OUT), 0, Mth.floor(Math.sin(angle) * LOOK_OUT));
            if (!level.isLoaded(spot)) {
                continue;
            }
            BlockPos hole = WateringHoles.nearest(level, level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spot), LOOK_ROUND);
            if (hole != null && hole.distSqr(home) >= MOVE_AT_LEAST * MOVE_AT_LEAST) {
                return hole;
            }
        }
        return null;
    }

    /** The herd sets off for the watering hole at {@code hole}. */
    public void migrateTo(BlockPos hole) {
        call(moveOnCall(), 3.0F);
        setOut(hole);
        for (HerdAnimal other : herd()) {
            if (other instanceof MigratingHerdAnimal one && !one.isTrusting()) {
                one.setOut(hole);
            }
        }
    }

    private void setOut(BlockPos hole) {
        movedDay = Bears.dayOf(level());
        pasture = hole.immutable();
        clearRestriction();
        setWateringHole(pasture);
    }

    /** Those of the herd that are on their way, in the order they walk in. */
    private List<MigratingHerdAnimal> line() {
        return Stream.concat(Stream.of(this), herd().stream().filter(MigratingHerdAnimal.class::isInstance).map(MigratingHerdAnimal.class::cast))
                .filter(other -> other.pasture != null)
                .sorted((one, other) -> one == other ? 0 : leads(one, other) ? -1 : 1).toList();
    }

    @Nullable
    @Override
    public SafariAnimal newDay(ServerLevel level) {
        SafariAnimal calf = super.newDay(level);
        long day = Bears.dayOf(level);
        pasture = null; // if it isn't there by now it never will be
        if (movedDay == Long.MIN_VALUE) {
            movedDay = day - random.nextInt(2);
        } else if (migrationDays() > 0 && day - movedDay >= migrationDays() && !isTrusting() && !isBaby() && leader() == this) {
            BlockPos next = findPasture(level);
            if (next != null) {
                migrateTo(next);
            }
        }
        return calf;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (movedDay != Long.MIN_VALUE) {
            tag.putLong("MovedDay", movedDay);
        }
        if (pasture != null) {
            tag.put("Pasture", NbtUtils.writeBlockPos(pasture));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        movedDay = tag.contains("MovedDay") ? tag.getLong("MovedDay") : Long.MIN_VALUE;
        pasture = NbtUtils.readBlockPos(tag, "Pasture").orElse(null);
    }

    /** The herd moves on in a long line: each behind the one ahead, and the leader waits for those that fall behind. */
    private final class MigrateGoal extends Goal {
        /** How long the leader waits for stragglers, in looks round. */
        private static final int PATIENCE = 12;

        private int nextStep;
        private int waited;

        MigrateGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return pasture != null && !isTrusting() && !isLeashed() && !isPassenger() && !isFleeing();
        }

        @Override
        public void start() {
            nextStep = 0;
            waited = 0;
        }

        @Override
        public void tick() {
            if (pasture == null || --nextStep > 0) {
                return;
            }
            nextStep = adjustedTickDelay(20);
            Vec3 there = Vec3.atBottomCenterOf(pasture);
            if (distanceToSqr(there) <= ARRIVED * ARRIVED) {
                pasture = null;
                return;
            }
            List<MigratingHerdAnimal> line = line();
            int place = line.indexOf(MigratingHerdAnimal.this);
            if (place > 0) {
                MigratingHerdAnimal ahead = line.get(place - 1);
                double gap = distanceToSqr(ahead);
                if (gap > IN_LINE * IN_LINE) {
                    getNavigation().moveTo(ahead, gap > 100.0 ? 1.3 : 1.05);
                } else {
                    getNavigation().stop();
                }
                return;
            }
            if (waited < PATIENCE && line.stream().anyMatch(other -> distanceToSqr(other) > STRAGGLER * STRAGGLER)) {
                waited++;
                getNavigation().stop();
                return;
            }
            waited = 0;
            if (getNavigation().isDone()) {
                Vec3 step = LandRandomPos.getPosTowards(MigratingHerdAnimal.this, 14, 7, there);
                if (step == null) {
                    step = DefaultRandomPos.getPosTowards(MigratingHerdAnimal.this, 10, 7, there, Math.PI / 2.0);
                }
                if (step != null) {
                    getNavigation().moveTo(step.x, step.y, step.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }
}
