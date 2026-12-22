package io.github.reiko45.reikosfarming.predator;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A coyote: a lean, long-legged wild dog with big ears, a grizzled coat and a drooping, black-tipped tail. See
 * {@link Predators} for how it hunts, and {@link PackPredatorEntity} for how it keeps with its pack, two or three of them, and howls.
 * Coyotes can't get over a fence, and they're too canny to walk into a trap.
 */
public class CoyoteEntity extends PackPredatorEntity {
    private static final List<String> COATS = List.of("grey", "tawny", "dark");

    public CoyoteEntity(EntityType<? extends CoyoteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Grizzled grey mostly, a third tawnier, and a few dark. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(100);
        return roll < 8 ? 2 : roll < 40 ? 1 : 0;
    }

    @Override
    protected SoundEvent getHowlSound() {
        return Predators.COYOTE_HOWL.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Predators.COYOTE_YIP.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : Predators.COYOTE_YIP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Predators.COYOTE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Predators.COYOTE_DEATH.get();
    }
}
