package io.github.reiko45.reikosfarming.savanna;

import net.minecraft.util.Mth;

/** A pose an animal eases into and out of: 0 when it isn't in it, 1 when it is, and somewhere between while it gets there. */
public final class Ease {
    private final float step;
    private float now;
    private float old;

    /** One that takes {@code 1 / step} ticks to get there, and as long to get back. */
    public Ease(float step) {
        this.step = step;
    }

    /** Goes a tick further into the pose while {@code on}, or out of it. */
    public void tick(boolean on) {
        old = now;
        now = Mth.clamp(now + (on ? step : -step), 0.0F, 1.0F);
    }

    /** How far into the pose it is, starting and stopping gently. */
    public float at(float partialTick) {
        float t = Mth.lerp(partialTick, old, now);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Goes all the way there, or back, at once. */
    public void set(boolean on) {
        now = on ? 1.0F : 0.0F;
        old = now;
    }
}
