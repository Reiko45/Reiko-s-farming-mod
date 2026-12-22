package io.github.reiko45.reikosfarming.wildcat;

import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A serval: a tall, golden cat on the longest legs of any, black-spotted and striped down the neck, with a small head and huge upright ears
 * that hear a mouse in its hole. It springs high and comes down on its dinner with both feet, and nothing small and furry moves in
 * anywhere near one. See {@link WildCats}.
 */
public class ServalEntity extends SmallCatEntity {
    private static final List<String> COATS = List.of("golden", "freckled", "black");

    public ServalEntity(EntityType<? extends ServalEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 9.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Golden mostly; a few finely freckled, as in the forests; and one in twelve black. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(12);
        return roll == 0 ? 2 : roll < 4 ? 1 : 0;
    }

    @Override
    protected TagKey<EntityType<?>> smallGame() {
        return WildCats.SERVAL_PREY;
    }

    @Override
    protected double pounceNear() {
        return 1.6;
    }

    @Override
    protected double pounceFar() {
        return 6.0;
    }

    /** Its ears go round to whatever it's after. */
    @Override
    public float getListening(float partialTick) {
        return 0.5F * getCrouch(partialTick);
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return WildCats.CAT_HISS.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : isTrusting() ? WildCats.CAT_PURR.get() : WildCats.SERVAL_CHIRP.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildCats.CAT_YOWL.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildCats.CAT_YOWL.get();
    }
}
