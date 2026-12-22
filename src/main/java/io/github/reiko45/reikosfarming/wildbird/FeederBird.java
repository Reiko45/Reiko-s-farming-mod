package io.github.reiko45.reikosfarming.wildbird;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** A {@link WildBird} whose home is a {@link FeederBlockEntity feeder} it comes to for its meals: a hummingbird or a woodpecker. */
public abstract class FeederBird extends WildBird {
    /** How far one with no feeder looks for one with food in it and room, in blocks. */
    public static final int FEEDER_SEARCH = 32;

    /** When it's next hungry, in game time. */
    private long nextMeal = NEVER;

    protected FeederBird(EntityType<? extends FeederBird> type, Level level) {
        super(type, level);
    }

    /** The feeders of its sort within {@code radius} blocks of {@code pos}, nearest first. */
    protected abstract List<? extends FeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius);

    /** How long between its meals at the feeder, in ticks (and up to half as long again). */
    protected abstract int mealInterval();

    /** Its feeder, if it's loaded and it still comes to it. */
    @Nullable
    public FeederBlockEntity homeFeeder() {
        BlockPos home = getHome();
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof FeederBlockEntity feeder)) {
            return null;
        }
        return feeder.isHomeOf(this) ? feeder : null;
    }

    @Override
    protected boolean checkHome(ServerLevel level) {
        if (getHome() != null && level.isLoaded(getHome()) && homeFeeder() == null) {
            setHome(null);
        }
        FeederBlockEntity feeder = homeFeeder();
        if (feeder == null && tickCount % 100 == 0) {
            feedersNear(level, blockPosition(), FEEDER_SEARCH).stream()
                    .filter(found -> found.hasRoom() && !found.isEmpty())
                    .findFirst()
                    .ifPresent(found -> found.takeIn(this));
            feeder = homeFeeder();
        }
        if (feeder != null && tickCount % 100 == 0) {
            feeder.saw(this);
        }
        return feeder != null && !feeder.isEmpty();
    }

    @Override
    public void leaveHome() {
        FeederBlockEntity feeder = homeFeeder();
        if (feeder != null) {
            feeder.forget(getUUID());
        }
    }

    /** Whether it's ready for a meal at its feeder. */
    public boolean isHungry() {
        return nextMeal == NEVER || level().getGameTime() >= nextMeal;
    }

    /** Makes it hungry now, or not for a while. */
    public void setHungry(boolean hungry) {
        nextMeal = hungry ? NEVER : level().getGameTime() + mealInterval() + random.nextInt(mealInterval() / 2);
    }

    /** It has a serving at {@code feeder}, if there's any. Returns whether it did; then it isn't hungry again for a while. */
    public boolean eatAt(FeederBlockEntity feeder) {
        if (!feeder.feed(this)) {
            return false;
        }
        setHungry(false);
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (nextMeal != NEVER) {
            tag.putLong("NextMeal", nextMeal);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextMeal = tag.contains("NextMeal") ? tag.getLong("NextMeal") : NEVER;
    }
}
