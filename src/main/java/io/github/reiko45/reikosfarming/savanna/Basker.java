package io.github.reiko45.reikosfarming.savanna;

import net.minecraft.world.entity.Entity;

/** An animal of the water that lies out on the bank in the sun: a crocodile, or a gharial. See {@link BankBaskGoal}. */
public interface Basker {
    /** How long it basks at least, and waits before it does again, in ticks. */
    int BASK_TIME = 1200;
    int BASK_INTERVAL = 2400;

    /** Whether it's lying out. */
    boolean isBasking();

    /** It lies down where it is to bask for {@code ticks}, or (0) stops. */
    void setBasking(int ticks);

    /** The game time before which it doesn't bask again. */
    long nextBask();

    /** Whether it's a fine day for a bask. */
    default boolean isSunny() {
        Entity self = (Entity) this;
        long time = Math.floorMod(self.level().getDayTime(), 24000L);
        return time >= 1000 && time < 11500 && !self.level().isRaining();
    }
}
