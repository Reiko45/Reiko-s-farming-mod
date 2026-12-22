package io.github.reiko45.reikosfarming.crawly;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Itchy, from the hairs a {@link TarantulaEntity tarantula} kicked in your face: you can't leave off scratching, and nothing goes as
 * quickly as it should. It wears off, or it washes off: get in some water, or stand in the rain.
 */
public class ItchyEffect extends MobEffect {
    /** Sore and pink. */
    public static final int COLOR = 0xD98A78;
    /** How often it has to be scratched, in ticks. */
    public static final int SCRATCH = 20;
    public static final double SLOWER = -0.2;

    public ItchyEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
        addAttributeModifier(Attributes.ATTACK_SPEED, ReikosFarming.id("effect.itchy"), SLOWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.BLOCK_BREAK_SPEED, ReikosFarming.id("effect.itchy"), SLOWER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ReikosFarming.id("effect.itchy"), SLOWER / 2.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 5 == 0;
    }

    /** Scratch, scratch; and it's over as soon as it has been washed off. */
    @Override
    public boolean applyEffectTick(LivingEntity entity, int amplifier) {
        if (entity.isInWaterRainOrBubble()) {
            return false;
        }
        if (entity.level() instanceof ServerLevel level && level.getGameTime() % SCRATCH < 5) {
            entity.swing(level.getRandom().nextBoolean() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND, true);
            level.sendParticles(ParticleTypes.CRIT, entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
        }
        return true;
    }
}
