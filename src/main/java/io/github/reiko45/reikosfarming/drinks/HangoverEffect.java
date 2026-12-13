package io.github.reiko45.reikosfarming.drinks;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Hungover: the morning after too much to drink. Slower on your feet (as much as Slowness), slower at breaking blocks and slower
 * to swing, more so at level II. {@link Hangovers} gives it once the drink has worn off or been slept off; coffee or a hearty
 * meal cures it, and so does milk, as it cures every effect.
 */
public class HangoverEffect extends MobEffect {
    /** A queasy grey-green. */
    public static final int COLOR = 0x8C9A6A;
    /** How much slower you walk at each level, as a fraction. */
    public static final double SPEED = -0.15;
    /** How much slower you break blocks at each level. */
    public static final double MINING = -0.2;
    /** How much slower you swing at each level. */
    public static final double ATTACK = -0.1;

    public HangoverEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ReikosFarming.id("effect.hangover.speed"), SPEED,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, ReikosFarming.id("effect.hangover.mining"), MINING,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.ATTACK_SPEED, ReikosFarming.id("effect.hangover.attack"), ATTACK,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
