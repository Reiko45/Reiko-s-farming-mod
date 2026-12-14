package io.github.reiko45.reikosfarming.fishfarm;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A common carp: a deep-bodied, bronze fish of slow rivers and swamps, and the easiest fish to farm in a pond. */
public class CarpEntity extends FarmFishEntity {
    public CarpEntity(EntityType<? extends CarpEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createAttributes(4.0);
    }

    static AttributeSupplier.Builder createAttributes(double health) {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, health);
    }

    /** Carp keep to small shoals. */
    @Override
    public int getMaxSchoolSize() {
        return 4;
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(FishFarming.CARP_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(FishFarming.CARP_FRY_BUCKET.get());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }
}
