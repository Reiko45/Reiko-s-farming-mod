package io.github.reiko45.reikosfarming.wildcat;

import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/**
 * A sand cat: a small, sandy cat with a broad flat head, big ears set low at the sides of it, a rusty streak across each cheek and black bands
 * round its legs. It never touches livestock: it's after snakes, scorpions and mice, and venom does nothing to it. See {@link WildCats}.
 */
public class SandCatEntity extends SmallCatEntity {
    private static final List<String> COATS = List.of("sand", "pale");

    public SandCatEntity(EntityType<? extends SandCatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(3) == 0 ? 1 : 0;
    }

    @Override
    protected TagKey<EntityType<?>> smallGame() {
        return WildCats.SAND_CAT_PREY;
    }

    @Override
    protected boolean isPoacher() {
        return false;
    }

    /** What's a snakebite to a sand cat? */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected double pounceNear() {
        return 1.5;
    }

    @Override
    protected double pounceFar() {
        return 4.5;
    }

    /** It barks, like a little dog. */
    @Override
    protected SoundEvent getAlarmSound() {
        return WildCats.SAND_CAT_BARK.get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : isTrusting() ? WildCats.CAT_PURR.get() : WildCats.SAND_CAT_BARK.get();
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
