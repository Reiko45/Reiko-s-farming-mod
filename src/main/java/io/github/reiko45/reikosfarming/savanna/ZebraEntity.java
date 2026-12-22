package io.github.reiko45.reikosfarming.savanna;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A zebra: striped, quick and never on its own if it can help it.
 *
 * <ul>
 *   <li>When one takes fright they all run at once, and in a herd of {@value #DAZZLING_HERD} or more on the run the stripes swim
 *       before a cat's eyes: half its pounces miss.</li>
 *   <li>One that's caught kicks back, hard, {@value #KICK_CHANCE} of the time.</li>
 * </ul>
 */
public class ZebraEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("plains", "grevys", "mountain");
    public static final float SHY_DISTANCE = 10.0F;
    /** How many of them on the run it takes to dazzle a cat. */
    public static final int DAZZLING_HERD = 5;
    /** The chance one that's hurt kicks whoever did it, and how hard. */
    public static final float KICK_CHANCE = 0.4F;
    public static final float KICK_DAMAGE = 5.0F;
    private static final double KICK_REACH = 2.5;

    public ZebraEntity(EntityType<? extends ZebraEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Savanna.ZEBRA_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    /** One stallion to a harem of mares. */
    @Override
    protected int cowsPerBull() {
        return 5;
    }

    @Override
    protected double runSpeed() {
        return 1.75;
    }

    /** Whether it's one of a herd on the run, a blur of stripes that's hard to pounce on. */
    public boolean dazzles() {
        return isFleeing() && 1 + herd().stream().filter(HerdAnimal::isFleeing).count() >= DAZZLING_HERD;
    }

    /** Half the time a cat can't tell which of the blur to land on. */
    @Override
    public boolean slips(SafariAnimal hunter) {
        return dazzles() && random.nextFloat() < BigCatEntity.DAZZLED_CHANCE;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && !isBaby() && source.getDirectEntity() instanceof LivingEntity attacker
                && random.nextFloat() < KICK_CHANCE) {
            kick(attacker);
        }
        return hurt;
    }

    /** It lets fly with both hind feet at {@code attacker}, if they're close enough. Returns whether it hit. */
    public boolean kick(LivingEntity attacker) {
        if (distanceToSqr(attacker) > KICK_REACH * KICK_REACH) {
            return false;
        }
        blow();
        playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.0F, 0.9F);
        attacker.knockback(1.0, getX() - attacker.getX(), getZ() - attacker.getZ());
        return attacker.hurt(damageSources().mobAttack(this), KICK_DAMAGE);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Savanna.ZEBRA_AMBIENT.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Savanna.ZEBRA_ALARM.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Savanna.ZEBRA_ALARM.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Savanna.ZEBRA_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Savanna.ZEBRA_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HORSE_STEP, 0.15F, 1.0F);
    }
}
