package io.github.reiko45.reikosfarming.knitting;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Warmth: warm all through from a hot drink or a bowl of soup. It does nothing by itself; {@link ColdWeather} counts each
 * level as {@value ColdWeather#WARMTH_PER_LEVEL} warmth against the cold, like a warm sweater.
 */
public class WarmthEffect extends MobEffect {
    /** A glowing ember orange. */
    public static final int COLOR = 0xF08A3C;

    public WarmthEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
    }
}
