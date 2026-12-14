package io.github.reiko45.reikosfarming.fishfarm;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** A rainbow trout: a slim, speckled fish with a pink stripe, from cool rivers and taiga lakes. */
public class TroutEntity extends FarmFishEntity {
    public TroutEntity(EntityType<? extends TroutEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return CarpEntity.createAttributes(3.0);
    }

    /** Trout gather in bigger shoals than carp. */
    @Override
    public int getMaxSchoolSize() {
        return 6;
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(FishFarming.TROUT_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(FishFarming.TROUT_FRY_BUCKET.get());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SALMON_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SALMON_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SALMON_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.SALMON_FLOP;
    }
}
