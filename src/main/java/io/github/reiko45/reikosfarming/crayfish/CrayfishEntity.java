package io.github.reiko45.reikosfarming.crayfish;

import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A crayfish: a little freshwater lobster that walks the bottom of ponds, rivers and swamps.
 *
 * <p>It doesn't swim: it sinks, and walks along the bottom (and now and then up onto the bank, though it soon heads back to
 * the water). By day it shelters at a {@link CrayfishHideBlock Crayfish Hide} if there's one near; by night it's out foraging.
 * It breathes under water and never drowns. Crayfish come red (the red swamp crayfish of the swamps), brown with a pale spot
 * on each claw (the signal crayfish of cool rivers), and now and then bright blue.
 *
 * <p>They breed on {@link CrayfishPonds#FOOD crayfish food} (Fish Food, Earthworms, grain, rice and kelp), by hand or from a
 * Fish Feeder, but only where they have somewhere to hide: young crayfish need shelter, or the grown ones eat them. Each hide
 * shelters {@code crayfishPerHide} crayfish, young ones included (see {@link CrayfishPonds#hasShelterRoom}). A bucket of water
 * scoops one up.
 */
public class CrayfishEntity extends Animal implements Bucketable {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(CrayfishEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(CrayfishEntity.class, EntityDataSerializers.BOOLEAN);
    /** How much faster it sinks in water than a walking mob would, so it doesn't drift about in mid-water. */
    private static final double SINK = 0.012;

    /** The colours crayfish come in. */
    public enum Variant implements StringRepresentable {
        /** Dark brick red with darker claws: the crayfish of warm swamps. */
        RED_SWAMP,
        /** Olive brown with a pale spot where each claw hinges: the crayfish of cool rivers. */
        SIGNAL,
        /** A bright blue one, now and then. */
        BLUE;

        private static final Variant[] VALUES = values();

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Variant byId(int id) {
            return VALUES[Math.floorMod(id, VALUES.length)];
        }

        public static Variant byName(String name) {
            for (Variant variant : VALUES) {
                if (variant.getSerializedName().equals(name)) {
                    return variant;
                }
            }
            return RED_SWAMP;
        }
    }

    public CrayfishEntity(EntityType<? extends CrayfishEntity> type, Level level) {
        super(type, level);
        // It walks under water as it does on land, along the bottom, so water costs it nothing.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Animal.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.14)
                .add(Attributes.ARMOR, 2.0) // its shell
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0); // as quick under water as on land
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.RED_SWAMP.ordinal());
        builder.define(DATA_FROM_BUCKET, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.6)); // a flick of the tail, backwards and away
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, stack -> stack.is(CrayfishPonds.FOOD), false));
        goalSelector.addGoal(3, new CrayfishShelterGoal(this));
        goalSelector.addGoal(4, new CrayfishStrollGoal(this, 1.0));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    // --- Its colour

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Gives it the colour of one parent or the other, or now and then (one in {@code 1 / BLUE_CHANCE}) blue. */
    public void inheritVariant(CrayfishEntity mother, CrayfishEntity father, RandomSource random) {
        setVariant(random.nextDouble() < CrayfishPonds.BLUE_CHANCE ? Variant.BLUE : (random.nextBoolean() ? mother : father).getVariant());
    }

    /**
     * The colour a wild crayfish in {@code biome} comes in: red where it's warm (swamps and the like), brown where it's cool (taiga
     * rivers and lakes), either in between, and now and then blue.
     */
    public static Variant wildVariant(Holder<Biome> biome, RandomSource random) {
        if (random.nextDouble() < CrayfishPonds.BLUE_CHANCE) {
            return Variant.BLUE;
        }
        if (biome.value().getBaseTemperature() >= 0.8F) {
            return Variant.RED_SWAMP;
        }
        if (biome.value().getBaseTemperature() < 0.5F) {
            return Variant.SIGNAL;
        }
        return random.nextBoolean() ? Variant.RED_SWAMP : Variant.SIGNAL;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        // A crayfish hatched in a pond takes after its parents (set by whoever hatched it), so only the others are picked here.
        if (spawnType != MobSpawnType.BREEDING) {
            setVariant(wildVariant(level.getBiome(blockPosition()), level.getRandom()));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // --- Breeding

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(CrayfishPonds.FOOD);
    }

    /** Whether there's a place free under a Crayfish Hide nearby for its young, without which it won't breed. */
    public boolean hasShelterRoom() {
        return level() instanceof ServerLevel server && CrayfishPonds.hasShelterRoom(server, blockPosition());
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && hasShelterRoom();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CrayfishEntity young = CrayfishPonds.ENTITY.get().create(level);
        if (young != null) {
            young.inheritVariant(this, otherParent instanceof CrayfishEntity other ? other : this, level.getRandom());
            young.setPersistenceRequired();
        }
        return young;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var scooped = Bucketable.bucketMobPickup(player, hand, this);
        if (scooped.isPresent()) {
            return scooped.get();
        }
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && getAge() == 0 && !isInLove() && !level().isClientSide() && super.canFallInLove() && !hasShelterRoom()) {
            // It would eat, but there's nowhere for young ones to hide: say so, rather than doing nothing.
            player.displayClientMessage(Component.translatable("crayfish.reikosfarming.no_shelter"), true);
            return InteractionResult.CONSUME;
        }
        return super.mobInteract(player, hand);
    }

    // --- Living under water

    // It breathes under water: it's in minecraft:can_breathe_under_water.

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public void travel(Vec3 travelVector) {
        super.travel(travelVector);
        // Heavier than water: it settles to the bottom rather than drifting, unless it's climbing out over a bank.
        if (isInWater() && !onGround() && !jumping && getDeltaMovement().y < 0.1) {
            setDeltaMovement(getDeltaMovement().add(0.0, -SINK, 0.0));
        }
    }

    /** Wild crayfish stay on the bottom of fresh water. */
    public static boolean checkCrayfishSpawnRules(EntityType<CrayfishEntity> type, LevelAccessor level, MobSpawnType spawnType,
            BlockPos pos, RandomSource random) {
        int seaLevel = level.getSeaLevel();
        BlockPos below = pos.below();
        return pos.getY() >= seaLevel - 13 && pos.getY() <= seaLevel
                && level.getFluidState(pos).is(FluidTags.WATER)
                && level.getBlockState(below).isFaceSturdy(level, below, Direction.UP);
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

    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> {
            tag.putString("Variant", getVariant().getSerializedName());
            tag.putInt("Age", getAge());
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        if (tag.contains("Age")) {
            setAge(tag.getInt("Age"));
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CrayfishPonds.CRAYFISH_BUCKET.get());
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
        return !fromBucket() && !hasCustomName();
    }

    // --- Sounds: crayfish are quiet

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    @Override
    protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        // Too light to be heard walking.
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("FromBucket", fromBucket());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        setFromBucket(tag.getBoolean("FromBucket"));
    }
}
