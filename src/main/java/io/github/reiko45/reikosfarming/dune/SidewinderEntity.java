package io.github.reiko45.reikosfarming.dune;

import io.github.reiko45.reikosfarming.desert.RattlesnakeEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A sidewinder: a small, stout desert rattlesnake with a little horn over each eye, that goes over loose sand sideways, lifting itself along in
 * loops. See {@link Dunes}.
 *
 * <ul>
 *   <li>It leaves its trail behind it, a ladder of J-shaped marks, for whoever knows how to read them.</li>
 *   <li>By day it shuffles down into the sand till there's nothing to see but its horns and a bit of its back. Come too near and up it comes,
 *       rattling; the rest is as with any rattlesnake, venom, glass bottle and all.</li>
 * </ul>
 */
public class SidewinderEntity extends RattlesnakeEntity {
    private static final List<String> COATS = List.of("sand", "red", "pale");
    /** How far it goes between one mark in the sand and the next, in blocks. */
    private static final double STRIDE = 0.45;
    private static final EntityDataAccessor<Boolean> DATA_BURIED = SynchedEntityData.defineId(SidewinderEntity.class, EntityDataSerializers.BOOLEAN);

    /** Client side: how far down it is, and how far it has gone since its last mark. */
    private final Ease buried = new Ease(0.03F);
    private double gone;

    public SidewinderEntity(EntityType<? extends SidewinderEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 7.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new BuryGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BURIED, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Red among the red rocks, sandy elsewhere, and now and then as pale as a dune at noon. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(6) == 0 ? 2 : level.getBiome(blockPosition()).is(BiomeTags.IS_BADLANDS) ? 1 : 0;
    }

    // --- Under the sand

    /** Whether it has dug itself in. Works on the client too. */
    public boolean isBuried() {
        return entityData.get(DATA_BURIED);
    }

    public void setBuried(boolean down) {
        if (down == isBuried()) {
            return;
        }
        entityData.set(DATA_BURIED, down);
        if (level() instanceof ServerLevel level) {
            BlockState sand = level.getBlockState(getOnPos());
            if (!sand.isAir()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sand), getX(), getY() + 0.1, getZ(), down ? 10 : 24, 0.25, 0.05, 0.25, down ? 0.02 : 0.12);
                playSound(sand.getSoundType(level, getOnPos(), this).getBreakSound(), 0.4F, 1.4F);
            }
        }
    }

    /** Whether it could dig itself in here: there's loose sand under it. */
    public boolean canBury() {
        return Dunes.sidewindersBury() && onGround() && !isInWater() && !isPassenger() && !isLeashed() && !isInLove() && !isFleeing() && !isRattling()
                && level().getBlockState(getOnPos()).is(BlockTags.SAND);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide()) {
            setBuried(false);
        }
        return super.hurt(source, amount);
    }

    /** How far down in the sand it is, 0 to 1. Client side. */
    public float getBuried(float partialTick) {
        return buried.at(partialTick);
    }

    // --- Its trail

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            buried.tick(isBuried());
            leaveTrail();
        }
    }

    /** Client side: a mark in the sand every so often, right across the way it's going. */
    private void leaveTrail() {
        Vec3 way = new Vec3(getX() - xo, 0.0, getZ() - zo);
        if (isBuried() || !onGround() || isBaby() || way.lengthSqr() < 1.0E-5) {
            return;
        }
        gone += way.length();
        if (gone < STRIDE) {
            return;
        }
        gone = 0.0;
        BlockPos on = getOnPos();
        if (level().getBlockState(on).is(BlockTags.SAND)) {
            level().addParticle(Dunes.SNAKE_TRACK.get(), getX(), getY() + 0.012, getZ(), way.x, 0.0, way.z);
        }
    }

    /** By day, with nobody about, it shuffles down into the sand and stays there till dark, or till someone comes too near. */
    private final class BuryGoal extends Goal {
        BuryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isDay() && random.nextInt(reducedTickDelay(100)) == 0 && canBury();
        }

        @Override
        public boolean canContinueToUse() {
            return level().isDay() && canBury();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setBuried(true);
        }

        @Override
        public void stop() {
            setBuried(false);
        }
    }
}
