package io.github.reiko45.reikosfarming.sealife;

import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A swimmer that comes up for air: the small whales of the pack ice, manatees and river dolphins. Every minute or two it rises, hangs at
 * the top of the water for a few breaths, and goes down again ({@link BreatheGoal}).
 */
public abstract class AirBreather extends SeaAnimal {
    /** How long it stays down between breaths, in ticks, and how much longer it may. */
    public static final int DIVE_TIME = 1500;
    public static final int DIVE_SPREAD = 1500;
    /** How many breaths it takes, and how far apart. */
    public static final int BREATHS = 3;
    private static final int BREATH_TIME = 40;

    /** Ticks until it needs to breathe. */
    private int breath = 400;
    /** Ticks till it's done with what it's doing, or 0 if a goal sees to that. */
    private int actionTime;
    /** Not saved. */
    private int blows;

    protected AirBreather(EntityType<? extends AirBreather> type, Level level) {
        super(type, level);
    }

    /** What it's doing while it breathes, for its model. */
    protected abstract int breathingAction();

    /** What it says for itself. */
    protected abstract SoundEvent voice();

    /** How high its breath sounds: the smaller it is, the higher. */
    protected float blowPitch() {
        return isBaby() ? 1.9F : 1.6F;
    }

    /** Whether something over it keeps it from the air. */
    protected boolean isLidded() {
        return false;
    }

    /** It gets what {@link #isLidded keeps it from the air} out of the way, if it can. Returns whether it did any of that. */
    protected boolean openLid() {
        return false;
    }

    public int blows() {
        return blows;
    }

    /** It needs to breathe after {@code ticks}. */
    public void setBreath(int ticks) {
        breath = ticks;
    }

    /** It does {@code action} for {@code ticks}, and then nothing in particular. */
    protected void act(int action, int ticks) {
        setActionId(action);
        actionTime = ticks;
    }

    /** It breathes out: a short puff of spray. */
    public void blow() {
        blows++;
        setAirSupply(getMaxAirSupply());
        Vec3 nose = Vec3.directionFromRotation(0.0F, getYRot());
        Vec3 hole = position().add(nose.x * getBbWidth() * 0.7, getBbHeight(), nose.z * getBbWidth() * 0.7);
        double top = Math.max(hole.y, surfaceOver(level(), BlockPos.containing(hole.x, getY() + 0.2, hole.z)));
        for (int i = 0; i < 8; i++) {
            double high = i * (isBaby() ? 0.07 : 0.13);
            spray(ParticleTypes.CLOUD, new Vec3(hole.x, top + high, hole.z), 1, 0.02 + i * 0.01, 0.02, 0.01);
        }
        spray(ParticleTypes.SPLASH, new Vec3(hole.x, top, hole.z), 10, 0.15, 0.1, 0.1);
        playSound(SeaLife.BLOW.get(), 0.8F, blowPitch());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        breath--;
        if (actionTime > 0 && --actionTime == 0) {
            setActionId(0);
        }
    }

    // --- Food from the hand, and calves

    /** {@code player} has just fed it. */
    protected void handFed(Player player, ItemStack food) {
    }

    /** What it likes to eat, from the hand, does it good and wins it over. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        ItemStack food = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            heal(6.0F);
            setTrusting(true);
            playSound(voice(), getSoundVolume(), getVoicePitch());
            handFed(player, food);
        }
        return result;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        return super.finalizeSpawn(level, difficulty, spawnType, groupData == null ? new AgeableMob.AgeableMobGroupData(0.25F) : groupData);
    }

    /** It's a good deal longer than its hitbox. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(getBbWidth() * 2.0);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isInWater() ? voice() : null;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Breath", breath);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Breath")) {
            breath = tag.getInt("Breath");
        }
    }

    // --- Goals

    /** Short of breath, it swims up, makes itself a hole if there's something over it and it can, and hangs there while it breathes. */
    protected class BreatheGoal extends Goal {
        private int breaths;
        private int ticks;
        private int pause;

        public BreatheGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return breath <= 0 && isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return breath <= 0 && ticks < 600;
        }

        @Override
        public void start() {
            breaths = 0;
            ticks = 0;
            pause = 0;
        }

        @Override
        public void stop() {
            setActionId(0);
            if (breath <= 0) {
                breath = DIVE_TIME + random.nextInt(DIVE_SPREAD);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            double top = surfaceOver(level(), BlockPos.containing(getX(), getY() + 0.2, getZ()));
            boolean up = getY() + getBbHeight() > top - 0.25;
            swimTo(new Vec3(getX(), top - getBbHeight() * 0.9, getZ()), up ? 0.3 : 1.5);
            if (--pause > 0) {
                return;
            }
            if (isLidded()) {
                pause = 20;
                if (!openLid()) {
                    // Too thick, or it mayn't: on to somewhere else. It isn't going to drown for want of a hole.
                    setAirSupply(getMaxAirSupply());
                    breath = DIVE_TIME / 4;
                }
                return;
            }
            if (!up) {
                return;
            }
            setActionId(breathingAction());
            blow();
            pause = BREATH_TIME;
            if (++breaths >= BREATHS) {
                breath = DIVE_TIME + random.nextInt(DIVE_SPREAD);
            }
        }
    }

    /** It cruises along, not too far from others of its kind. */
    protected class PodGoal extends CruiseGoal {
        public PodGoal() {
            this(0);
        }

        public PodGoal(int rest) {
            super(rest);
        }

        @Nullable
        @Override
        protected Vec3 pick() {
            AirBreather other = random.nextInt(2) == 0 ? nearest(AirBreather.class, 32.0, one -> one.getType() == getType()) : null;
            if (other != null && distanceToSqr(other) > 64.0) {
                Vec3 to = other.position().subtract(position());
                return pickSpot((float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 15.0F, 6.0, 16.0);
            }
            return pickSpot(getYRot(), 40.0F, 8.0, 20.0);
        }
    }
}
