package io.github.reiko45.reikosfarming.sewing;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Well Rested: up fresh after a night on a Down Pillow. Mining, digging and chopping go a fifth faster, and you're a little
 * quicker on your feet.
 */
public class WellRestedEffect extends MobEffect {
    /** A soft morning blue. */
    public static final int COLOR = 0x9CC8E8;
    /** How much faster you break blocks, as a share. */
    public static final double BREAK_SPEED = 0.2;
    /** How much faster you walk, as a share. */
    public static final double WALK_SPEED = 0.05;

    public WellRestedEffect() {
        super(MobEffectCategory.BENEFICIAL, COLOR);
        addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, ReikosFarming.id("effect.well_rested.break_speed"), BREAK_SPEED,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ReikosFarming.id("effect.well_rested.speed"), WALK_SPEED,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
