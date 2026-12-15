package io.github.reiko45.reikosfarming.basketry;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A thrown Rotten Egg. It hatches nothing: it bursts, and whatever it hits feels queasy for a few seconds. */
public class RottenEggEntity extends ThrowableItemProjectile {
    /** How long a hit leaves something queasy, in ticks. */
    public static final int NAUSEA_TICKS = 100;

    public RottenEggEntity(EntityType<? extends RottenEggEntity> type, Level level) {
        super(type, level);
    }

    public RottenEggEntity(Level level, LivingEntity thrower) {
        super(Basketry.ROTTEN_EGG_ENTITY.get(), thrower, level);
    }

    public RottenEggEntity(Level level, double x, double y, double z) {
        super(Basketry.ROTTEN_EGG_ENTITY.get(), x, y, z, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Basketry.ROTTEN_EGG.get();
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            for (int i = 0; i < 8; i++) {
                level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                        (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08, (random.nextFloat() - 0.5) * 0.08);
            }
            for (int i = 0; i < 6; i++) {
                level().addParticle(ParticleTypes.SNEEZE, getX(), getY(), getZ(), (random.nextFloat() - 0.5) * 0.1, 0.05,
                        (random.nextFloat() - 0.5) * 0.1);
            }
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        result.getEntity().hurt(damageSources().thrown(this, getOwner()), 0.0F);
        if (result.getEntity() instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, NAUSEA_TICKS), this);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide()) {
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.NEUTRAL, 0.6F, 0.8F);
            level().broadcastEntityEvent(this, (byte) 3);
            discard();
        }
    }
}
