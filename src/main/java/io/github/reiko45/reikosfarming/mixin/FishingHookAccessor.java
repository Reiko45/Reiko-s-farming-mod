package io.github.reiko45.reikosfarming.mixin;

import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets a game fish that has come to a bobber be the one that bites. */
@Mixin(FishingHook.class)
public interface FishingHookAccessor {
    /** Ticks left to reel in what's on the hook, or 0 with nothing on it. */
    @Accessor("nibble")
    int reikosfarming$nibble();

    @Accessor("timeUntilLured")
    int reikosfarming$timeUntilLured();

    @Accessor("timeUntilLured")
    void reikosfarming$setTimeUntilLured(int ticks);

    @Accessor("timeUntilHooked")
    void reikosfarming$setTimeUntilHooked(int ticks);
}
