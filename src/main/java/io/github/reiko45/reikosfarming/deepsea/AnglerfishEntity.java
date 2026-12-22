package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.IShearable;

/**
 * An anglerfish: a big mouth in the dark, full of glassy teeth, with a light hanging over it on a rod. She (it's always a she) hangs there
 * without moving, and little fish come to see what's shining (see {@link DeepSea}).
 *
 * <ul>
 *   <li>Small wild fish within {@value #LURE_RANGE} blocks swim to her light; the ones that get there are gone in one snap
 *       ({@link LureGoal}).</li>
 *   <li>The male's no longer than her fin. When one finds her he bites hold and never lets go: he's part of her from then on. Some have one
 *       already; feeding one that hasn't may bring one ({@code anglerfishMateChance}). Fed with her mate on, she has young.</li>
 *   <li>Shears take the light off her rod, still shining: a Glowing Lure. It grows back ({@code glowingLureTime}).</li>
 *   <li>A Bucket scoops her up. She doesn't mind the shallows, as long as it's water.</li>
 * </ul>
 */
public class AnglerfishEntity extends SeaAnimal implements Bucketable, IShearable {
    private static final EntityDataAccessor<Boolean> DATA_LURE = SynchedEntityData.defineId(AnglerfishEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_MATE = SynchedEntityData.defineId(AnglerfishEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(AnglerfishEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off her light draws fish, in blocks. */
    public static final double LURE_RANGE = 10.0;
    /** How long she waits for one, how long a snap takes, and how long until she can have young again, in ticks. */
    public static final int WAIT_TIME = 600;
    public static final int SNAP_TIME = 12;
    public static final int BROOD_REST = 6000;

    /** How near her light a fish is drawn straight to it, in blocks, and how hard, in blocks a tick each tick. */
    private static final double LAST_BIT = 2.5;
    private static final double DRAW = 0.012;

    /** What she's doing: nothing in particular, dangling her light, or snapping. */
    public enum Action {
        NONE, LURING, SNAPPING
    }

    private int actionTime;
    /** The game time her light has grown back by. */
    private long lureBack = NEVER;
    /** Not saved. */
    private int snaps;

    public AnglerfishEntity(EntityType<? extends AnglerfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.05)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new LureGoal());
        goalSelector.addGoal(2, new CruiseGoal(100) {
            @Nullable
            @Override
            protected Vec3 pick() {
                return pickSpot(getYRot(), 80.0F, 3.0, 8.0);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_LURE, true);
        builder.define(DATA_MATE, false);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What she is and what she's doing

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void act(Action action, int ticks) {
        setActionId(action.ordinal());
        actionTime = ticks;
    }

    /** Whether her light's on her rod. */
    public boolean hasLure() {
        return entityData.get(DATA_LURE);
    }

    public void setLure(boolean lure) {
        entityData.set(DATA_LURE, lure);
    }

    /** Whether there's a male holding on to her. */
    public boolean hasMate() {
        return entityData.get(DATA_MATE);
    }

    public void setMate(boolean mate) {
        entityData.set(DATA_MATE, mate);
    }

    public int snaps() {
        return snaps;
    }

    @Override
    protected float turnRate() {
        return 6.0F;
    }

    @Override
    protected int hungerTime() {
        return 2400;
    }

    @Override
    protected int shallowest() {
        return 18;
    }

    @Override
    protected int deepest() {
        return 60;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey) && prey.getBbWidth() < 0.9F;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            setActionId(0);
        }
        if (!hasLure() && lureBack != NEVER && level().getGameTime() >= lureBack) {
            setLure(true);
            lureBack = NEVER;
        }
    }

    /** Where her light hangs: in front of her mouth, a bit over it. */
    public Vec3 lureAt() {
        Vec3 nose = Vec3.directionFromRotation(0.0F, getYRot());
        return position().add(nose.x * getBbWidth() * 0.95, getBbHeight() * 0.95, nose.z * getBbWidth() * 0.95);
    }

    /** One snap, and {@code prey} is gone. */
    public void snap(Entity prey) {
        act(Action.SNAPPING, SNAP_TIME);
        playSound(DeepSea.ANGLERFISH_SNAP.get(), 0.8F, getVoicePitch());
        spray(ParticleTypes.BUBBLE, prey.position(), 10, 0.2, 0.2, 0.08);
        prey.discard();
        snaps++;
        fed();
        heal(3.0F);
    }

    // --- Shears

    @Override
    public boolean isShearable(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        return isAlive() && hasLure() && !isBaby();
    }

    @Override
    public List<ItemStack> onSheared(@Nullable Player player, ItemStack item, Level level, BlockPos pos) {
        setLure(false);
        lureBack = level.getGameTime() + DeepSea.lureTime();
        playSound(SoundEvents.BEEHIVE_SHEAR, 0.8F, 1.2F);
        return List.of(new ItemStack(DeepSea.GLOWING_LURE.get()));
    }

    // --- Fish from the hand, a mate, and young

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var scooped = Bucketable.bucketMobPickup(player, hand, this);
        if (scooped.isPresent()) {
            return scooped.get();
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        if (level() instanceof ServerLevel level) {
            usePlayerItem(player, hand, stack);
            if (isBaby()) {
                ageUp(getSpeedUpSecondsWhenFeeding(-getAge()), true);
            } else {
                feed(level);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** She has been fed: it may bring her a mate, and if she has one, there'll be young. */
    public void feed(ServerLevel level) {
        setTrusting(true);
        fed();
        heal(4.0F);
        act(Action.SNAPPING, SNAP_TIME);
        playSound(DeepSea.ANGLERFISH_SNAP.get(), 0.6F, 1.2F);
        if (!hasMate()) {
            if (random.nextDouble() < DeepSea.mateChance()) {
                setMate(true);
                spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.2, 0.0), 5, 0.4, 0.2, 0.02);
            }
        } else if (getAge() == 0) {
            setAge(BROOD_REST);
            int young = 1 + random.nextInt(3);
            for (int i = 0; i < young; i++) {
                AnglerfishEntity little = DeepSea.ANGLERFISH.get().create(level);
                if (little != null) {
                    little.setBaby(true);
                    little.setTrusting(true);
                    little.moveTo(getX() + (random.nextDouble() - 0.5) * 0.6, getY() + 0.2, getZ() + (random.nextDouble() - 0.5) * 0.6, random.nextFloat() * 360.0F, 0.0F);
                    level.addFreshEntity(little);
                }
            }
            spray(ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.2, 0.0), 5, 0.4, 0.2, 0.02);
        }
    }

    /** Hers come of the mate she carries, not of another of her kind. */
    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return DeepSea.ANGLERFISH.get().create(level);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setMate(random.nextInt(4) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData == null ? new AgeableMob.AgeableMobGroupData(false) : groupData);
    }

    // --- Buckets

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    private void saveKind(CompoundTag tag) {
        tag.putBoolean("Lure", hasLure());
        tag.putBoolean("Mate", hasMate());
        if (lureBack != NEVER) {
            tag.putLong("LureBack", lureBack);
        }
    }

    private void loadKind(CompoundTag tag) {
        if (tag.contains("Lure")) {
            setLure(tag.getBoolean("Lure"));
            setMate(tag.getBoolean("Mate"));
            lureBack = tag.contains("LureBack") ? tag.getLong("LureBack") : NEVER;
        }
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            saveKind(tag);
            tag.putInt("Age", getAge());
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        loadKind(tag);
        setAge(tag.getInt("Age"));
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(DeepSea.ANGLERFISH_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket();
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && !fromBucket();
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        saveKind(tag);
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        loadKind(tag);
        setFromBucket(tag.getBoolean("FromBucket"));
    }

    // --- Goals

    /** Hungry, she hangs still and dangles her light, and whatever comes to look at it gets eaten. */
    private final class LureGoal extends Goal {
        private int ticks;
        @Nullable
        private Entity coming;

        LureGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isInWater() && !isBaby() && hasLure() && isHungry() && getAction() == Action.NONE && (tickCount + getId()) % 20 < 2 && !fish().isEmpty();
        }

        private List<Mob> fish() {
            return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(LURE_RANGE), fish -> isPrey(fish) && isClearTo(fish.position()));
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && hasLure() && isHungry() && ticks < WAIT_TIME;
        }

        @Override
        public void start() {
            ticks = 0;
            coming = null;
            act(Action.LURING, 0);
        }

        @Override
        public void stop() {
            if (getAction() == Action.LURING) {
                setActionId(0);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 light = lureAt();
            if (ticks++ % 10 == 0) {
                coming = null;
                for (Mob one : fish()) {
                    one.getNavigation().moveTo(light.x, light.y - 0.2, light.z, 0.9);
                    if (coming == null || one.distanceToSqr(light) < coming.distanceToSqr(light)) {
                        coming = one;
                    }
                }
            }
            if (coming == null || !isPrey(coming)) {
                return;
            }
            Vec3 to = coming.position().subtract(position());
            setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 3.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            Vec3 off = light.subtract(coming.position());
            if (off.lengthSqr() < Mth.square(LAST_BIT)) {
                // A path is good to a block or so, and a fish at the end of one just hangs there out of her reach.
                coming.setDeltaMovement(coming.getDeltaMovement().add(off.normalize().scale(DRAW)));
            }
            if (coming.distanceToSqr(light) < Mth.square(1.3) || getBoundingBox().inflate(0.6).intersects(coming.getBoundingBox())) {
                Entity prey = coming;
                coming = null;
                snap(prey);
            }
        }
    }
}
