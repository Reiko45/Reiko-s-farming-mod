package io.github.reiko45.reikosfarming.deepsea;

import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A moray eel. By day it sits in a hole with its head out, opening and shutting its mouth: it looks fierce, but that's how it breathes. By
 * night it's out along the bottom after fish (see {@link DeepSea}).
 *
 * <ul>
 *   <li>It takes a fish from the hand, and remembers who from.</li>
 *   <li>It moves into a {@link MorayDenBlock Moray Den}, and bites the hand of anyone who feels about in there, unless it knows them.</li>
 *   <li>Lobsters like to live next door, because a moray keeps the octopuses off: Lobster Pots near a lived-in den fill sooner
 *       ({@code morayPotBonus}).</li>
 * </ul>
 */
public class MorayEntity extends SeaAnimal {
    /** How far from its den it goes at night, in blocks. */
    public static final int RANGE = 16;
    /** What its bite takes, and how long one takes, in ticks. */
    public static final float BITE = 3.0F;
    public static final int BITE_TIME = 12;

    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(MorayEntity.class, EntityDataSerializers.INT);

    /** What kind it is. */
    public enum Kind implements StringRepresentable {
        /** The big green one, green because of the slime on it. */
        GREEN,
        /** Dark brown, ringed in white all down its length. */
        ZEBRA,
        /** White, with black snowflakes that have yellow middles. */
        SNOWFLAKE,
        /** Yellow-white, with a leopard's spots. */
        LEOPARD,
        /** A thin blue ribbon with a yellow fin and nose. */
        RIBBON;

        public static final StringRepresentable.EnumCodec<Kind> CODEC = StringRepresentable.fromEnum(Kind::values);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** What it's doing: nothing in particular, looking out of its den, or biting. */
    public enum Action {
        NONE, DENNED, BITING, BITING_FROM_DEN
    }

    @Nullable
    private BlockPos home;
    private int actionTime;
    /** Not saved. */
    private int bites;

    public MorayEntity(EntityType<? extends MorayEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.09)
                .add(Attributes.ATTACK_DAMAGE, BITE)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new HuntGoal() {
            @Override
            public boolean canUse() {
                return !level().isDay() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new DenGoal());
        goalSelector.addGoal(4, new CruiseGoal(80) {
            /** Along the bottom, and not too far from home. */
            @Nullable
            @Override
            protected Vec3 pick() {
                Vec3 spot = pickSpot(getYRot(), 120.0F, 2.0, 8.0);
                if (spot == null || home != null && spot.distanceToSqr(Vec3.atCenterOf(home)) > RANGE * RANGE) {
                    return null;
                }
                BlockPos at = BlockPos.containing(spot);
                int deep = waterUnder(level(), at, 48);
                return deep == 0 ? spot : new Vec3(spot.x, at.getY() - deep + 1.05, spot.z);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.values()[Math.floorMod(entityData.get(DATA_KIND), Kind.values().length)];
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, kind.ordinal());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        setActionId(action.ordinal());
        actionTime = 0;
    }

    /** Whether it's in its den, looking out. */
    public boolean isDenned() {
        return getAction() == Action.DENNED || getAction() == Action.BITING_FROM_DEN;
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
    }

    public int bites() {
        return bites;
    }

    @Override
    protected float turnRate() {
        return 10.0F;
    }

    @Override
    protected int hungerTime() {
        return 4800;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 40;
    }

    @Override
    protected boolean isPrey(Entity prey) {
        return Shores.isWildFish(prey) && prey.getBbWidth() < 0.8F;
    }

    @Override
    protected void caught(Entity prey) {
        bitten();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (actionTime > 0 && --actionTime == 0) {
            setAction(getAction() == Action.BITING_FROM_DEN ? Action.DENNED : Action.NONE);
        }
        if (tickCount % 100 == 0) {
            if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(DeepSea.MORAY_DEN.get())) {
                leaveDen();
                setHome(null);
            }
            if (home == null && !isBaby()) {
                for (BlockPos den : Shores.blocksNear(level, DeepSea.MORAY_DEN_POI.getKey(), blockPosition(), RANGE)) {
                    if (MorayDenBlock.takeIn(level, den, this)) {
                        break;
                    }
                }
            }
        }
    }

    // --- Its bite

    private void bitten() {
        bites++;
        setAction(isDenned() ? Action.BITING_FROM_DEN : Action.BITING);
        actionTime = BITE_TIME;
        playSound(DeepSea.MORAY_SNAP.get(), 0.7F, getVoicePitch());
    }

    /** It bites {@code who}. */
    public void bite(LivingEntity who) {
        bitten();
        who.hurt(damageSources().mobAttack(this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE));
    }

    /** It bites back, once, at whoever's close enough. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && isInWater() && !level().isClientSide() && source.getEntity() instanceof LivingEntity by) {
            if (by instanceof Player) {
                setTrusting(false);
            }
            if (source.getDirectEntity() == by && distanceToSqr(by) < 9.0) {
                bite(by);
            }
        }
        return hurt;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            if (stack.isEmpty() && isTrusting() && !isBaby()) {
                // Those who dive with them every day do scratch them under the chin.
                if (!level().isClientSide()) {
                    spray(net.minecraft.core.particles.ParticleTypes.HEART, position().add(0.0, getBbHeight() + 0.2, 0.0), 2, 0.2, 0.1, 0.02);
                    playSound(DeepSea.MORAY_SNAP.get(), 0.3F, 0.7F);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            heal(4.0F);
            setTrusting(true);
            bitten();
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MorayEntity little = DeepSea.MORAY.get().create(level);
        if (little != null) {
            little.setTrusting(true);
            little.setKind(otherParent instanceof MorayEntity other && random.nextBoolean() ? other.getKind() : getKind());
        }
        return little;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        if (spawnType != MobSpawnType.BREEDING) {
            RandomSource random = level.getRandom();
            setKind(Kind.values()[random.nextInt(Kind.values().length)]);
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its den

    /** Swims to in front of its den, and in. Returns whether it's there. */
    private boolean goHome(int ticks) {
        if (home == null) {
            return false;
        }
        Direction out = MorayDenBlock.facing(level().getBlockState(home));
        Vec3 door = MorayDenBlock.inside(level(), home).add(out.getStepX() * 0.7, 0.0, out.getStepZ() * 0.7);
        if (isDenned() || position().distanceToSqr(door) < 0.5) {
            return true;
        }
        // Straight there if the way's clear, else up and over whatever's between.
        swimTo(isClearTo(door) ? door : door.add(0.0, 2.0 + ticks % 80 / 40, 0.0), 1.3);
        return false;
    }

    /** Out through the front. */
    private void leaveDen() {
        if (isDenned() && home != null) {
            setAction(Action.NONE);
            Direction out = MorayDenBlock.facing(level().getBlockState(home));
            Vec3 in = MorayDenBlock.inside(level(), home);
            setPos(in.x + out.getStepX() * 0.5, in.y, in.z + out.getStepZ() * 0.5);
        }
    }

    /** It sits in its den, or anywhere it's put; the rock round it is no matter to it. */
    @Override
    protected void swim(Vec3 input) {
        if (isDenned() && home != null) {
            Vec3 in = MorayDenBlock.inside(level(), home).subtract(position());
            noPhysics = true;
            move(MoverType.SELF, in.scale(0.2));
            noPhysics = false;
            setDeltaMovement(Vec3.ZERO);
            float yaw = MorayDenBlock.facing(level().getBlockState(home)).toYRot();
            setYRot(yaw);
            yBodyRot = yaw;
            yHeadRot = yaw;
            return;
        }
        super.swim(input);
    }

    @Override
    public boolean isInWall() {
        return !isDenned() && super.isInWall();
    }

    @Override
    public boolean isPushable() {
        return !isDenned() && super.isPushable();
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || home != null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && home == null;
    }

    /** It's a good deal longer than its hitbox. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.5);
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
        tag.putString("Kind", getKind().getSerializedName());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.CODEC.byName(tag.getString("Kind"), Kind.GREEN));
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
    }

    // --- Goals

    /** By day, or with nothing to do, it goes home and looks out of the door. */
    private final class DenGoal extends Goal {
        private int ticks;

        DenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isHomeTime() {
            return home != null && isInWater() && !isInLove() && (level().isDay() || !isHungry());
        }

        @Override
        public boolean canUse() {
            return isHomeTime() && (tickCount + getId()) % 10 < 2;
        }

        @Override
        public boolean canContinueToUse() {
            return isHomeTime() && (isDenned() || ticks < 600);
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
            if (!isDenned() && goHome(ticks++)) {
                setAction(Action.DENNED);
            }
        }

        @Override
        public void stop() {
            leaveDen();
        }
    }
}
