package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.shore.Shores;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A bird that nests in a hole in a tree: a hornbill, a cockatoo or a kookaburra. A {@link NestHollowBlock Nest Hollow} is as good. */
public abstract class HollowBird extends LandBird {
    protected HollowBird(EntityType<? extends HollowBird> type, Level level) {
        super(type, level);
    }

    /** Whether it's sitting on its own Nest Hollow. */
    public boolean isAtHome() {
        return getHome() != null && position().distanceToSqr(NestHollowBlock.perch(getHome())) < 2.0;
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(ShowyBirds.NEST_HOLLOW.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos hollow : Shores.blocksNear(level, ShowyBirds.NEST_HOLLOW_POI.getKey(), blockPosition(), RANGE)) {
                if (NestHollowBlock.hasRoomFor(level, hollow, this)) {
                    setHome(hollow);
                    break;
                }
            }
        }
    }

    /** Round about its hollow, and back onto it for the night. */
    protected class HollowFlitGoal extends FlitGoal {
        public HollowFlitGoal(int interval) {
            super(interval);
        }

        @Override
        protected Vec3 homeSpot() {
            return getHome() == null ? null : NestHollowBlock.perch(getHome());
        }
    }
}
