package io.github.reiko45.reikosfarming.cave;

import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A blind cave fish (see {@link CaveAnimals}): pink and silver, with skin where its eyes would be. A fish to farm in a cellar: its fry only
 * grow, and grown ones only breed at a Fish Feeder, in the dark ({@code caveFishMaxLight}). In their caves they live on what falls from the
 * bats, so the fry take Bat Guano as well as Fish Food.
 */
public class BlindCaveFishEntity extends FarmFishEntity {
    public BlindCaveFishEntity(EntityType<? extends BlindCaveFishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 3.0);
    }

    @Override
    public boolean needsDarkWater() {
        return true;
    }

    @Override
    public boolean isFryFood(ItemStack stack) {
        return super.isFryFood(stack) || stack.is(BatHouses.BAT_GUANO.get());
    }

    @Override
    public int getMaxSchoolSize() {
        return 6;
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(CaveAnimals.CAVE_FISH_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(CaveAnimals.CAVE_FISH_FRY_BUCKET.get());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.TROPICAL_FISH_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TROPICAL_FISH_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TROPICAL_FISH_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.TROPICAL_FISH_FLOP;
    }
}
