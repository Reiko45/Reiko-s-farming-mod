package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.Shorebirds;
import io.github.reiko45.reikosfarming.shorebird.TrustingBird;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;

/**
 * A bird of the wetlands: a crane, a stork, a shoebill, a cormorant or a loon (see {@link WetlandBirds}). It flies, wades or floats like
 * the birds of the shore, and takes its food from the hand.
 */
public abstract class MarshBird extends TrustingBird {
    /** What it's doing. Each bird does some of these. */
    public enum Action {
        NONE,
        /** Poking about for something to eat, head down. */
        PROBING,
        /** Standing on one leg, half asleep. */
        RESTING,
        /** A pair of cranes dancing. */
        DANCING,
        /** A stork throwing its head back and clattering its bill. */
        CLATTERING,
        /** A shoebill bowing to someone. */
        BOWING,
        /** A shoebill staring something down, or lunging at a fish. */
        STARING, STRIKING,
        /** A cormorant holding its wings out to dry. */
        DRYING,
        /** Swimming under water. */
        SWIMMING,
        /** A loon calling, its head up. */
        WAILING
    }

    protected MarshBird(EntityType<? extends MarshBird> type, Level level) {
        super(type, level);
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    protected void setAction(Action action) {
        setActionId(action.ordinal());
    }

    // --- Goals they share

    /** Whether it could stand at {@code pos}, dry or in water one block deep. */
    public static boolean isFooting(Level level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && Shores.isOpen(level, pos.above())
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    /** It walks off a little way and pokes about there for something to eat; in the shallows, if there are any. */
    protected class ProbeGoal extends Goal {
        private final int interval;
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int time;

        /** {@code interval}: how often, in ticks, on average. */
        public ProbeGoal(int interval) {
            this.interval = interval;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlying() || isPassenger() || !isOut() || getAction() != Action.NONE
                    || random.nextInt(reducedTickDelay(isHungry() ? interval / 3 : interval)) != 0) {
                return false;
            }
            spot = Shores.nearest(level(), blockPosition(), 9, 3, pos -> Shores.isWater(level(), pos) && isFooting(level(), pos) && random.nextInt(6) == 0);
            if (spot == null) {
                spot = Shores.nearest(level(), blockPosition(), 7, 2, pos -> isFooting(level(), pos) && random.nextInt(12) == 0);
            }
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && time > 0 && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            time = 60 + random.nextInt(100);
            if (spot != null) {
                getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.8);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (!getNavigation().isDone()) {
                return;
            }
            setAction(Action.PROBING);
            if (--time % 25 == 0 && isInWater()) {
                playSound(Shorebirds.DABBLE.get(), 0.3F, 0.9F);
            }
            if (time <= 0) {
                fed();
            }
        }

        @Override
        public void stop() {
            spot = null;
            if (getAction() == Action.PROBING) {
                setAction(Action.NONE);
            }
        }
    }

    /** It stands about on one leg for a good while; all night if it's dark. */
    protected class RestGoal extends Goal {
        private int time;

        public RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isFlying() && !isPassenger() && getAction() == Action.NONE && getNavigation().isDone() && (onGround() || isInWater())
                    && random.nextInt(reducedTickDelay(isOut() ? 1000 : 60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && (--time > 0 || !isOut());
        }

        @Override
        public void start() {
            time = 100 + random.nextInt(240);
            getNavigation().stop();
            setAction(Action.RESTING);
        }

        @Override
        public void stop() {
            if (getAction() == Action.RESTING) {
                setAction(Action.NONE);
            }
        }
    }
}
