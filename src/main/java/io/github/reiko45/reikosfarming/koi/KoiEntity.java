package io.github.reiko45.reikosfarming.koi;

import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A koi: an ornamental carp kept for its colours, bred for rare varieties and sold at market.
 *
 * <ul>
 *   <li>Each koi is of one {@link KoiVariety variety}. A spawn egg or a trader's Bucket of Koi Fry gives common ones at random;
 *       a pair at a Fish Feeder hatches fry whose variety comes from theirs (see {@link KoiBreeding}), and now and then a pair
 *       of carp hatches a Chagoi.</li>
 *   <li>Koi are tame: they don't dart off from players, they come to anyone holding Fish Food, and a grown one takes it from
 *       the hand. Their fry grow on Fish Food like any fry.</li>
 *   <li>Koi are kept, not eaten: fishing a pond never catches them, and they drop nothing but a little bone meal. A water
 *       bucket scoops one up, keeping its variety: a Bucket of Koi names it, and sells at a Market Stall.</li>
 *   <li>Right-click a koi with an empty hand to see its variety.</li>
 * </ul>
 */
public class KoiEntity extends FarmFishEntity {
    private static final EntityDataAccessor<Integer> DATA_VARIETY = SynchedEntityData.defineId(KoiEntity.class, EntityDataSerializers.INT);
    /** The bucket data (and save data) key its variety is kept under. */
    public static final String VARIETY_TAG = "Variety";

    public KoiEntity(EntityType<? extends KoiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return FarmFishEntity.createAttributes().add(Attributes.MAX_HEALTH, 4.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIETY, KoiVariety.KOHAKU.ordinal());
    }

    public KoiVariety getVariety() {
        KoiVariety[] varieties = KoiVariety.values();
        int index = entityData.get(DATA_VARIETY);
        return index >= 0 && index < varieties.length ? varieties[index] : KoiVariety.KOHAKU;
    }

    public void setVariety(KoiVariety variety) {
        entityData.set(DATA_VARIETY, variety.ordinal());
    }

    /** A new koi is of a common variety, at random, until its parents or its bucket say otherwise. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setVariety(KoiVariety.randomCommon(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** Koi don't flee from players as wild fish do: they come to Fish Food instead. */
    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new PanicGoal(this, 1.25));
        goalSelector.addGoal(2, new TemptGoal(this, 1.25, stack -> stack.is(FishFarming.FRY_FOOD), false));
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, 1.0, 40));
        goalSelector.addGoal(5, new FollowFlockLeaderGoal(this));
    }

    @Override
    public int getMaxSchoolSize() {
        return 6;
    }

    /** A pair of koi pass a variety on to their fry: see {@link KoiBreeding}. */
    @Override
    public void passOn(FarmFishEntity fry, FarmFishEntity mate, RandomSource random) {
        if (fry instanceof KoiEntity koi && mate instanceof KoiEntity other) {
            koi.setVariety(KoiBreeding.child(getVariety(), other.getVariety(), random));
        }
    }

    // --- Right-clicking

    /** A grown koi takes Fish Food from the hand, and an empty hand shows its variety. */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFry() && stack.is(FishFarming.FRY_FOOD)) {
            if (level() instanceof ServerLevel server) {
                ItemStack crumbs = stack.copyWithCount(1);
                stack.consume(1, player);
                server.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, crumbs), getX(), getY() + 0.3, getZ(), 5, 0.2, 0.1, 0.2, 0.02);
                server.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.4, getZ(), 1, 0.1, 0.1, 0.1, 0.0);
                server.playSound(null, blockPosition(), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 0.5F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide()) {
                player.displayClientMessage(describe(), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** Its variety and how rare it is, such as "Tancho koi (Rare)", or "Tancho koi fry (Rare)". */
    public Component describe() {
        return Component.translatable(isFry() ? "entity.reikosfarming.koi.describe_fry" : "entity.reikosfarming.koi.describe",
                getVariety().displayName(), getVariety().rarity().displayName());
    }

    // --- Buckets

    @Override
    protected ItemStack grownBucket() {
        return new ItemStack(KoiPonds.KOI_BUCKET.get());
    }

    @Override
    protected ItemStack fryBucket() {
        return new ItemStack(KoiPonds.KOI_FRY_BUCKET.get());
    }

    /** A bucket keeps its variety. */
    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putString(VARIETY_TAG, getVariety().getSerializedName()));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        KoiVariety variety = KoiVariety.byName(tag.getString(VARIETY_TAG));
        if (variety != null) {
            setVariety(variety);
        }
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString(VARIETY_TAG, getVariety().getSerializedName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        KoiVariety variety = KoiVariety.byName(tag.getString(VARIETY_TAG));
        if (variety != null) {
            setVariety(variety);
        }
    }

    // --- Sounds

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COD_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }
}
