package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A largemouth bass. By day it lies in the shade, under lily pads and fallen logs, and that's the place to drop a line; at sunrise and
 * sunset it comes out to feed, and leaps clean out of the water.
 */
public class BassEntity extends GameFishEntity {
    /** Ticks between leaps, at the least, and how much luck one takes. */
    private static final int LEAP_REST = 300;
    private static final int LEAP_CHANCE = 160;

    private int untilLeap = LEAP_REST;

    public BassEntity(EntityType<? extends BassEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return GameFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 6.0);
    }

    @Override
    public Item asFish() {
        return GameFish.RAW_BASS.get();
    }

    /** Loners, or two or three together. */
    @Override
    public int getMaxSchoolSize() {
        return 3;
    }

    /** Whether something over {@code pos}, no higher than just over the water, keeps the sun off it. */
    public static boolean isShaded(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int up = 0; up < 5; up++) {
            if (level.getBlockState(at).is(GameFish.FISH_COVER)) {
                return true;
            }
            if (up > 0 && !level.getFluidState(at).is(FluidTags.WATER)) {
                return false;
            }
            at.move(0, 1, 0);
        }
        return false;
    }

    /** At its feeding times it's after anything, and in the shade it takes what comes by. */
    @Override
    protected double keenness() {
        return isFeedingTime(level()) ? 0.85 : isShaded(level(), blockPosition()) || level().isRaining() ? 0.7 : 0.3;
    }

    @Override
    protected double likes(BlockPos pos) {
        double shade = isFeedingTime(level()) || level().isNight() ? 0.5 : 2.0;
        return (isShaded(level(), pos) ? shade : 0.0) - 0.12 * (SeaAnimal.surfaceOver(level(), pos) - pos.getY());
    }

    @Override
    protected int stay(RandomSource random) {
        return isShaded(level(), blockPosition()) && !isFeedingTime(level()) ? 200 + random.nextInt(300) : 20 + random.nextInt(60);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        untilLeap = Math.max(0, untilLeap - 1);
        if (getMood() == Mood.LEAPING) {
            // Nose up, over, and down again.
            Vec3 way = getDeltaMovement();
            setXRot((float) (-Mth.atan2(way.y, Math.max(0.12, way.horizontalDistance())) * Mth.RAD_TO_DEG) * 0.7F);
            if (onGround() || isInWater() && way.y <= 0.0) {
                setMood(Mood.CALM);
                setXRot(0.0F);
                splash();
            }
        } else if (untilLeap <= 0 && !isFry() && getLure() == null && isFeedingTime(level()) && random.nextInt(LEAP_CHANCE) == 0) {
            leap();
        }
    }

    /** Leaps out of the water, if there's room over it and water to come down in. Returns whether it did. */
    public boolean leap() {
        double top = SeaAnimal.surfaceOver(level(), blockPosition());
        if (!isInWater() || top - getY() > 1.8) {
            return false;
        }
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot());
        BlockPos surface = BlockPos.containing(getX(), top - 0.5, getZ());
        for (int far = 0; far <= 2; far++) {
            BlockPos under = BlockPos.containing(surface.getX() + 0.5 + ahead.x * far, surface.getY(), surface.getZ() + 0.5 + ahead.z * far);
            if (!level().getFluidState(under).is(FluidTags.WATER) || !level().getBlockState(under.above()).isAir() || !level().getBlockState(under.above(2)).isAir()) {
                return false;
            }
        }
        untilLeap = LEAP_REST;
        getNavigation().stop();
        setMood(Mood.LEAPING);
        setDeltaMovement(ahead.x * 0.13, 0.42 + 0.12 * (top - getY()), ahead.z * 0.13);
        hasImpulse = true;
        splash();
        return true;
    }

    private void splash() {
        if (level() instanceof ServerLevel server) {
            double top = SeaAnimal.surfaceOver(server, blockPosition().below());
            server.sendParticles(ParticleTypes.SPLASH, getX(), top + 0.1, getZ(), 14, 0.3, 0.05, 0.3, 0.1);
            server.playSound(null, getX(), top, getZ(), SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.35F, 0.8F + random.nextFloat() * 0.3F);
        }
    }

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(GameFish.BASS_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(GameFish.BASS_FRY_BUCKET.get());
    }
}
