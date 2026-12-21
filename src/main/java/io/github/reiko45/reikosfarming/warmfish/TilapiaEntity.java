package io.github.reiko45.reikosfarming.warmfish;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.swan.PondAlgae;
import io.github.reiko45.reikosfarming.swan.Swans;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * A Nile tilapia: a deep, grey-olive fish with faint bars and a red flush to its fins, the quickest fish of all to farm.
 *
 * <ul>
 *   <li>A warm-water fish: its fry only grow, and grown ones only breed, in a warm pond (see {@link WarmWater}).</li>
 *   <li>It grows fast: a fry is grown after {@code tilapiaFryMeals} meals (3), not 5, and a pair at a Fish Feeder hatches two
 *       fry at a time.</li>
 *   <li>It grazes Pond Algae: every so often ({@code tilapiaGrazeTime}) it eats a patch within {@value #GRAZE_RADIUS} blocks of it
 *       ({@link #grazeAlgae}), and a fry grows a meal on it, so a few tilapia keep a fed pond clear and feed themselves. Fry
 *       take Pond Algae from the hand too.</li>
 * </ul>
 */
public class TilapiaEntity extends FarmFishEntity {
    /** How far to each side a tilapia reaches for Pond Algae, in blocks. */
    public static final int GRAZE_RADIUS = 3;
    /** Fry a pair hatches at a time. */
    public static final int CLUTCH = 2;

    private int grazeCooldown = -1;

    public TilapiaEntity(EntityType<? extends TilapiaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 3.0);
    }

    @Override
    public boolean needsWarmWater() {
        return true;
    }

    @Override
    public int fryMeals() {
        return Config.TILAPIA_FRY_MEALS.get();
    }

    /** Fry eat Pond Algae as well as Fish Food. */
    @Override
    public boolean isFryFood(ItemStack stack) {
        return super.isFryFood(stack) || stack.is(Swans.POND_ALGAE_ITEM.get());
    }

    @Override
    public int clutch() {
        return CLUTCH;
    }

    /** Tilapia gather in big shoals. */
    @Override
    public int getMaxSchoolSize() {
        return 8;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive() || !isInWater()) {
            return;
        }
        int time = Config.TILAPIA_GRAZE_TIME.get();
        if (time <= 0) {
            return;
        }
        if (grazeCooldown < 0) {
            grazeCooldown = random.nextInt(time) + 1;
        }
        if (--grazeCooldown <= 0) {
            grazeCooldown = time / 2 + random.nextInt(time);
            grazeAlgae();
        }
    }

    /**
     * Eats the nearest patch of Pond Algae within {@link #GRAZE_RADIUS} blocks (and from a block below to three above, up at
     * the surface); a fry grows a meal on it, if the water's warm enough. Returns whether it ate one.
     */
    public boolean grazeAlgae() {
        if (!(level() instanceof ServerLevel server)) {
            return false;
        }
        BlockPos patch = nearestAlgae(server);
        if (patch == null) {
            return false;
        }
        server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, server.getBlockState(patch)),
                patch.getX() + 0.5, patch.getY() + 0.05, patch.getZ() + 0.5, 8, 0.25, 0.02, 0.25, 0.0);
        server.removeBlock(patch, false);
        server.playSound(null, patch, SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.3F, 1.5F);
        if (isFry() && canGrowHere()) {
            feed(1);
        }
        return true;
    }

    @Nullable
    private BlockPos nearestAlgae(ServerLevel level) {
        BlockPos from = blockPosition();
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(from.offset(-GRAZE_RADIUS, -1, -GRAZE_RADIUS), from.offset(GRAZE_RADIUS, 3, GRAZE_RADIUS))) {
            if (PondAlgae.isAlgae(level, pos) && pos.distSqr(from) < best) {
                best = pos.distSqr(from);
                nearest = pos.immutable();
            }
        }
        return nearest;
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(WarmWaterFish.TILAPIA_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(WarmWaterFish.TILAPIA_FRY_BUCKET.get());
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
