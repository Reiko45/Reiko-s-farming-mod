package io.github.reiko45.reikosfarming.coralreef;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A fish of the coral reef: a {@link ClownfishEntity clownfish}, a {@link LionfishEntity lionfish} or a {@link ParrotfishEntity
 * parrotfish}. It steers better than a cod does ({@link #dart}), hangs where it is when it's doing nothing, takes food from the hand
 * and remembers it, and goes in a bucket like any fish.
 */
public abstract class ReefFish extends AbstractFish {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(ReefFish.class, EntityDataSerializers.BYTE);

    private boolean trusting;
    /** The game time of its last meal from the hand. */
    private long lastMeal = Long.MIN_VALUE;

    protected ReefFish(EntityType<? extends ReefFish> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
    }

    // --- What it is

    /** Which kind it is, by its number. */
    protected int kindId() {
        return entityData.get(DATA_KIND);
    }

    protected void setKindId(int kind) {
        entityData.set(DATA_KIND, (byte) kind);
    }

    /** The name its kind is saved by, and back again. */
    protected abstract String kindName();

    protected abstract void setKindName(String name);

    /** Whether someone has fed it from the hand. */
    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** Whether it has been fed within the last {@code ticks}. */
    protected boolean wasFedWithin(int ticks) {
        return lastMeal != Long.MIN_VALUE && level().getGameTime() - lastMeal < ticks;
    }

    protected void fed() {
        lastMeal = level().getGameTime();
    }

    protected void forgetMeal() {
        lastMeal = Long.MIN_VALUE;
    }

    // --- From the hand

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(CoralReef.REEF_FISH_FOOD) || wasFedWithin(100)) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            stack.consume(1, player);
            eat();
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            playSound(SoundEvents.GENERIC_EAT, 0.3F, 1.8F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** It has had something from somebody's hand. */
    protected void eat() {
        trusting = true;
        setPersistenceRequired();
        heal(2.0F);
        fed();
    }

    // --- Swimming

    /** Heads straight for {@code to}, at {@code speed} blocks a tick when it's going well. Ask again every tick. */
    protected void dart(Vec3 to, double speed) {
        getNavigation().stop();
        Vec3 way = to.subtract(position());
        double far = way.length();
        if (far < 0.02) {
            return;
        }
        setDeltaMovement(getDeltaMovement().lerp(way.scale(Math.min(speed, far * 0.3) / far), 0.25));
        if (way.horizontalDistance() > 0.08) {
            face(way, 25.0F);
        }
    }

    /** Turns it to look along {@code way}, no more than {@code most} degrees at a time. */
    protected void face(Vec3 way, float most) {
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, most));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Whether there's nothing between it and {@code at}. */
    protected boolean isClearTo(Vec3 at) {
        return level().clip(new ClipContext(position().add(0.0, getBbHeight() / 2.0, 0.0), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
                == HitResult.Type.MISS;
    }

    // --- Buckets and saving

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, this::saveSelf);
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Kind")) {
            loadSelf(tag);
        }
    }

    /** What's saved of it, in the world and in a bucket alike. */
    protected void saveSelf(CompoundTag tag) {
        tag.putString("Kind", kindName());
        tag.putBoolean("Trusting", trusting);
    }

    protected void loadSelf(CompoundTag tag) {
        setKindName(tag.getString("Kind"));
        trusting = tag.getBoolean("Trusting");
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveSelf(tag);
        if (lastMeal != Long.MIN_VALUE) {
            tag.putLong("LastMeal", lastMeal);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadSelf(tag);
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : Long.MIN_VALUE;
    }

    // --- Sounds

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

    // --- Goals

    /** It pokes about, from one spot to the next, not far apart. */
    protected class PokeAboutGoal extends Goal {
        private final int rest;
        private final double speed;
        @Nullable
        private Vec3 spot;
        private int ticks;

        /** {@code rest}: on average, how many ticks it hangs still between one spot and the next. */
        protected PokeAboutGoal(int rest, double speed) {
            this.rest = rest;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        /** Somewhere it might go next. It's only gone to if there's water there, and nothing in the way. */
        protected Vec3 pick() {
            return position().add((random.nextDouble() - 0.5) * 9.0, (random.nextDouble() - 0.5) * 3.0, (random.nextDouble() - 0.5) * 9.0);
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || rest > 0 && random.nextInt(reducedTickDelay(rest)) != 0) {
                return false;
            }
            for (int tries = 0; tries < 10; tries++) {
                Vec3 at = pick();
                BlockPos pos = BlockPos.containing(at);
                if (CoralReef.isOpenWater(level(), pos) && CoralReef.isOpenWater(level(), pos.above()) && isClearTo(at)) {
                    spot = at;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 200 && isInWater() && !horizontalCollision && position().distanceToSqr(spot) > 0.15;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (spot != null) {
                dart(spot, speed);
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** Hurt, it's off, away from whoever did it. */
    protected class DartOffGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;

        protected DartOffGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isInWater() && getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 60;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 60 && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 15 == 0 || horizontalCollision) {
                Vec3 from = getLastHurtByMob() == null ? position() : getLastHurtByMob().position();
                Vec3 away = position().subtract(from).multiply(1.0, 0.0, 1.0).normalize();
                spot = position().add(away.scale(5.0)).add((random.nextDouble() - 0.5) * 5.0, (random.nextDouble() - 0.4) * 2.0, (random.nextDouble() - 0.5) * 5.0);
            }
            if (spot != null) {
                dart(spot, 0.32);
            }
        }
    }
}
