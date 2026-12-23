package io.github.reiko45.reikosfarming.warmfish;

import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A channel catfish: a slate-grey, whiskered fish of warm, muddy water that keeps to the bottom and eats whatever sinks.
 *
 * <ul>
 *   <li>A warm-water fish: its fry only grow, and grown ones only breed, in a warm pond (see {@link WarmWater}).</li>
 *   <li>A scavenger: it eats catfish bait ({@link WarmWaterFish#CATFISH_BAIT}: Earthworms, rotten flesh, spider eyes) thrown
 *       into the water within {@value #BAIT_REACH} blocks of it ({@link #eatBait}), and a fry grows a meal on it as on Fish
 *       Food. Fry take it from the hand too.</li>
 *   <li>It keeps to itself, with one or two others at most, and a grown one gives one or two fillets.</li>
 * </ul>
 */
public class CatfishEntity extends FarmFishEntity {
    /** How far a catfish reaches for bait in the water, in blocks. */
    public static final double BAIT_REACH = 3.0;
    /** Ticks between looks for bait. */
    private static final int BAIT_CHECK_TICKS = 40;

    private int baitCooldown = BAIT_CHECK_TICKS;

    public CatfishEntity(EntityType<? extends CatfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 6.0);
    }

    @Override
    public boolean needsWarmWater() {
        return true;
    }

    /** Fry eat bait as well as Fish Food. */
    @Override
    public boolean isFryFood(ItemStack stack) {
        return super.isFryFood(stack) || stack.is(WarmWaterFish.CATFISH_BAIT);
    }

    /** Catfish keep to themselves: two together at most. */
    @Override
    public int getMaxSchoolSize() {
        return 2;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive() && isInWater() && --baitCooldown <= 0) {
            baitCooldown = BAIT_CHECK_TICKS + random.nextInt(20);
            eatBait();
        }
    }

    /**
     * Eats one piece of bait floating or sinking in the water within {@link #BAIT_REACH} blocks, the nearest; a fry grows a meal
     * on it, if the water's warm enough. Returns whether it ate anything.
     */
    public boolean eatBait() {
        if (!(level() instanceof ServerLevel server)) {
            return false;
        }
        List<ItemEntity> bait = server.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(BAIT_REACH),
                item -> item.isAlive() && item.getItem().is(WarmWaterFish.CATFISH_BAIT)
                        && server.getFluidState(item.blockPosition()).is(FluidTags.WATER));
        ItemEntity nearest = bait.stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (nearest == null) {
            return false;
        }
        ItemStack eaten = nearest.getItem().copyWithCount(1);
        nearest.getItem().shrink(1);
        if (nearest.getItem().isEmpty()) {
            nearest.discard();
        }
        server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), nearest.getX(), nearest.getY() + 0.1, nearest.getZ(),
                5, 0.15, 0.1, 0.15, 0.02);
        server.playSound(null, blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.4F, 0.8F);
        if (isFry() && canGrowHere()) {
            feed(1);
        }
        return true;
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(WarmWaterFish.CATFISH_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(WarmWaterFish.CATFISH_FRY_BUCKET.get());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WarmWaterFish.CATFISH_GRUNT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WarmWaterFish.CATFISH_GRUNT.get();
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }
}
