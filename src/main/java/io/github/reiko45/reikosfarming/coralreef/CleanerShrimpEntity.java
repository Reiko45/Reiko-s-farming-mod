package io.github.reiko45.reikosfarming.coralreef;

import io.github.reiko45.reikosfarming.kelpcoast.SunfishEntity;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A cleaner shrimp: it sets up shop on a bit of reef, waves its long white feelers about, and the fish queue up to be cleaned
 * (see {@link CoralReef}).
 *
 * <ul>
 *   <li>A hurt fish or sea animal close by comes over and holds still, and the shrimp climbs about on it and heals it a little
 *       ({@link CleanGoal}). An itchy {@link SunfishEntity sunfish} is cleaned like that too.</li>
 *   <li>It will do you as well. Go down next to one, hold still, and it nibbles you better, and takes off one bad effect
 *       ({@code cleanerShrimpHeal}). Then it needs a rest ({@code cleanerShrimpRestTime}).</li>
 *   <li>Krill makes a pair have young. It goes in a Water Bucket.</li>
 * </ul>
 */
public class CleanerShrimpEntity extends Animal implements Bucketable {
    /** How long it takes to clean someone, and how long they have to have held still first, in ticks. */
    public static final int CLEAN_TIME = 60;
    public static final int STILL_TIME = 30;
    /** How far off a fish sees its feelers going, and how close anyone else has to be, in blocks. */
    public static final double CALL_RANGE = 10.0;
    public static final double REACH = 2.6;
    /** How much faster it sinks in water than a walking mob would, and how far over the bottom a wild one may turn up. */
    private static final double SINK = 0.02;
    private static final int BOTTOM_REACH = 7;

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(CleanerShrimpEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(CleanerShrimpEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(CleanerShrimpEntity.class, EntityDataSerializers.BOOLEAN);

    /** The kinds there are. */
    public enum Kind implements StringRepresentable {
        /** Amber, with a red back and a white stripe down it. */
        SKUNK,
        /** Red and white in bands, like a barber's pole, with big claws. */
        BANDED,
        /** Blood red, with white spots and white feet. */
        FIRE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return SKUNK;
        }

        static Kind wild(RandomSource random) {
            int pick = random.nextInt(10);
            return pick < 5 ? SKUNK : pick < 8 ? BANDED : FIRE;
        }
    }

    /** What it's doing: nothing in particular, waving somebody over, or cleaning them. */
    public enum Action {
        NONE, WAVING, CLEANING
    }

    private int rest;
    /** Whoever's standing by, and for how long they've held still. Not saved. */
    @Nullable
    private Player customer;
    @Nullable
    private Vec3 stillAt;
    private int still;
    private int cleanings;

    public CleanerShrimpEntity(EntityType<? extends CleanerShrimpEntity> type, Level level) {
        super(type, level);
        // It walks under water as it does on land, along the bottom, so water costs it nothing.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 3.0)
                .add(Attributes.MOVEMENT_SPEED, 0.13)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0); // as quick under water as on land
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new BreedGoal(this, 1.0));
        goalSelector.addGoal(1, new CleanGoal());
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new RandomStrollGoal(this, 0.9, 200) {
            @Nullable
            @Override
            protected Vec3 getPosition() {
                for (int i = 0; i < 10; i++) {
                    Vec3 pos = DefaultRandomPos.getPos(CleanerShrimpEntity.this, 5, 3);
                    if (pos != null && Shores.isWater(level(), BlockPos.containing(pos))) {
                        return pos;
                    }
                }
                BlockPos water = isInWater() ? null : Shores.waterNear(level(), blockPosition(), 8, 1);
                return water == null ? null : Vec3.atBottomCenterOf(water);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.values()[Math.floorMod(entityData.get(DATA_KIND), Kind.values().length)];
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    public Action getAction() {
        return Action.values()[Math.floorMod(entityData.get(DATA_ACTION), Action.values().length)];
    }

    private void setAction(Action action) {
        if (getAction() != action) {
            entityData.set(DATA_ACTION, (byte) action.ordinal());
        }
    }

    public int cleanings() {
        return cleanings;
    }

    public boolean isResting() {
        return rest > 0;
    }

    public void setRested() {
        rest = 0;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData == null ? new AgeableMob.AgeableMobGroupData(false) : groupData);
    }

    // --- Living under water: it's in minecraft:can_breathe_under_water

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
        if (isInWater() && !onGround() && !jumping && getDeltaMovement().y < 0.1) {
            setDeltaMovement(getDeltaMovement().add(0.0, -SINK, 0.0));
        }
    }

    /** On the bottom of the sea, or not far over it: it sinks the rest of the way. */
    public static boolean checkShrimpSpawnRules(EntityType<CleanerShrimpEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        if (pos.getY() > level.getSeaLevel() - 2 || pos.getY() < level.getSeaLevel() - 40) {
            return false;
        }
        BlockPos.MutableBlockPos at = pos.mutable();
        for (int down = 0; down <= BOTTOM_REACH; down++) {
            if (!Shores.isWater(level, at)) {
                return level.getBlockState(at).isFaceSturdy(level, at, Direction.UP);
            }
            at.move(Direction.DOWN);
        }
        return false;
    }

    // --- Cleaning

    /** Whether there's anything on {@code one} for it: they're hurt, or itch, or there's something the matter with them. */
    public static boolean isDirty(LivingEntity one) {
        return one.getHealth() < one.getMaxHealth() || one instanceof SunfishEntity sunfish && sunfish.isItchy() || one instanceof Player && badEffect(one).isPresent();
    }

    private static Optional<MobEffectInstance> badEffect(LivingEntity one) {
        return one.getActiveEffects().stream().filter(effect -> effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL).findFirst();
    }

    /** It has been all over {@code one}. */
    public void clean(LivingEntity one) {
        cleanings++;
        rest = CoralReef.shrimpRestTime();
        one.heal((float) CoralReef.shrimpHeal());
        if (one instanceof SunfishEntity sunfish && sunfish.isItchy()) {
            sunfish.clean();
        }
        if (one instanceof Player) {
            badEffect(one).ifPresent(effect -> one.removeEffect(effect.getEffect()));
        }
        playSound(CoralReef.SHRIMP_CLICK.get(), 0.7F, 1.0F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, one.getX(), one.getY() + one.getBbHeight() * 0.6, one.getZ(), 6, 0.3, 0.3, 0.3, 0.0);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (rest > 0) {
            rest--;
        }
        watchForCustomers();
    }

    /** Counts how long whoever's next to it has held still. */
    private void watchForCustomers() {
        if (rest > 0 || !isInWater()) {
            customer = null;
            return;
        }
        if (customer == null && (tickCount + getId()) % 10 == 0) {
            customer = level().getNearestPlayer(getX(), getY(), getZ(), REACH, one -> one instanceof Player player && isCustomer(player));
            still = 0;
            stillAt = null;
        }
        if (customer != null) {
            if (!isCustomer(customer) || distanceToSqr(customer) > REACH * REACH * 1.5) {
                customer = null;
            } else if (stillAt == null || customer.position().distanceToSqr(stillAt) > 0.04) {
                stillAt = customer.position();
                still = 0;
            } else {
                still++;
            }
        }
    }

    private static boolean isCustomer(Player player) {
        return player.isAlive() && !player.isSpectator() && player.isInWater() && isDirty(player);
    }

    // --- Food and young

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(CoralReef.CLEANER_SHRIMP_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return Bucketable.bucketMobPickup(player, hand, this).orElseGet(() -> super.mobInteract(player, hand));
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CleanerShrimpEntity little = CoralReef.CLEANER_SHRIMP.get().create(level);
        if (little != null) {
            little.setKind(random.nextBoolean() && otherParent instanceof CleanerShrimpEntity other ? other.getKind() : getKind());
        }
        return little;
    }

    // --- Buckets and saving

    @Override
    public boolean fromBucket() {
        return entityData.get(DATA_FROM_BUCKET);
    }

    @Override
    public void setFromBucket(boolean fromBucket) {
        entityData.set(DATA_FROM_BUCKET, fromBucket);
    }

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putString("Kind", getKind().getSerializedName());
            tag.putInt("Age", getAge());
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Kind")) {
            setKind(Kind.byName(tag.getString("Kind")));
            setAge(tag.getInt("Age"));
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CoralReef.CLEANER_SHRIMP_BUCKET.get());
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
    public boolean removeWhenFarAway(double distance) {
        return !fromBucket() && !hasCustomName();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("FromBucket", fromBucket());
        tag.putInt("Rest", rest);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setFromBucket(tag.getBoolean("FromBucket"));
        rest = tag.getInt("Rest");
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return CoralReef.SHRIMP_CLICK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_HURT_BABY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Nobody ever heard a shrimp walk.
    }

    // --- The goal

    /** It waves a customer over, and cleans them. */
    private final class CleanGoal extends Goal {
        @Nullable
        private LivingEntity who;
        private int ticks;
        private int cleaning;

        CleanGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isPatient(LivingEntity one) {
            return (one instanceof WaterAnimal || one instanceof SeaAnimal) && one.isAlive() && one.isInWater() && isDirty(one);
        }

        @Override
        public boolean canUse() {
            if (rest > 0 || isBaby() || !isInWater()) {
                return false;
            }
            if (customer != null && still >= STILL_TIME) {
                who = customer;
                return true;
            }
            if (random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            List<LivingEntity> patients = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(CALL_RANGE, 6.0, CALL_RANGE), this::isPatient);
            who = null;
            for (LivingEntity one : patients) {
                if (who == null || distanceToSqr(one) < distanceToSqr(who)) {
                    who = one;
                }
            }
            return who != null;
        }

        @Override
        public boolean canContinueToUse() {
            return who != null && who.isAlive() && isInWater() && rest <= 0 && ticks < 500 && isDirty(who) && (!(who instanceof Player) || who == customer);
        }

        @Override
        public void start() {
            ticks = 0;
            cleaning = 0;
            setAction(Action.WAVING);
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            getNavigation().stop();
            who = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /** How close it has to be to {@code who}'s middle to reach them. */
        private double near() {
            return who == null ? 0.0 : 0.95 + who.getBbWidth() / 2.0;
        }

        @Override
        public void tick() {
            if (who == null) {
                return;
            }
            ticks++;
            float yaw = (float) (Mth.atan2(who.getZ() - getZ(), who.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            double off = who.position().subtract(position()).horizontalDistance();
            double over = Math.abs(who.getY() - getY());
            if (off > near() || over > 1.6) {
                cleaning = 0;
                setAction(Action.WAVING);
                if (who instanceof Mob patient) {
                    // The fish does the coming.
                    Vec3 to = position().add(0.0, 0.25, 0.0).subtract(patient.position());
                    patient.getNavigation().stop();
                    patient.setDeltaMovement(patient.getDeltaMovement().lerp(to.normalize().scale(0.12), 0.2));
                    patient.setYRot(Mth.approachDegrees(patient.getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 8.0F));
                    patient.yBodyRot = patient.getYRot();
                } else {
                    if (ticks % 10 == 1) {
                        getNavigation().moveTo(who, 1.2);
                    }
                    if (getNavigation().isDone()) { // the last little bit, that's too short for a path
                        getMoveControl().setWantedPosition(who.getX(), who.getY(), who.getZ(), 1.0);
                    }
                }
                return;
            }
            getNavigation().stop();
            setAction(Action.CLEANING);
            if (who instanceof Mob patient) {
                patient.getNavigation().stop();
                patient.setDeltaMovement(patient.getDeltaMovement().multiply(0.4, 0.4, 0.4));
            }
            if (cleaning++ % 12 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.BUBBLE, who.getX(), who.getY() + who.getBbHeight() * 0.5, who.getZ(), 2, 0.2, 0.2, 0.2, 0.0);
                playSound(CoralReef.SHRIMP_CLICK.get(), 0.3F, 1.2F + random.nextFloat() * 0.3F);
            }
            if (cleaning >= CLEAN_TIME) {
                clean(who);
            }
        }
    }
}
