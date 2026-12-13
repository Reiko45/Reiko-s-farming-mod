package io.github.reiko45.reikosfarming.drinks;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Tipsy: had a little too much. It does nothing on its own; {@link Tipsiness} gives and takes it as a player's units of alcohol
 * rise and wear off, and the client sways the view and the player's steps while it's on (see {@code TipsyClient}). Milk cures
 * it, as it cures every effect, and milk clears the units too.
 */
public class TipsyEffect extends MobEffect {
    /** A rosy wine colour. */
    public static final int COLOR = 0xC2506E;

    public TipsyEffect() {
        super(MobEffectCategory.NEUTRAL, COLOR);
    }
}
