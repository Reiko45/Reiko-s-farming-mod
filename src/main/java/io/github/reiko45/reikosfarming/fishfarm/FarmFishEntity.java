package io.github.reiko45.reikosfarming.fishfarm;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.cave.CaveAnimals;
import io.github.reiko45.reikosfarming.warmfish.WarmWater;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * A fish farmed in ponds: carp and trout. Wild ones are grown, but a pond's own come as fry, small fish that grow up on
 * Fish Food. A Fish Feeder whose pond they're in feeds them a meal every time it feeds the pond (see
 * {@link io.github.reiko45.reikosfarming.pond.FishFeederBlockEntity#feedFry}), and they can be fed by hand; after
 * {@code fryMeals} meals they're grown. Fry don't breed, can't be caught on a rod and drop nothing.
 *
 * <p>A bucket scoops one up like any fish: a Bucket of Carp for a grown one, a Bucket of Carp Fry for a fry (see
 * {@link FryBucketItem}).
 *
 * <p>Kinds differ in a few ways, which they override: warm-water fish (catfish and tilapia) only grow and breed in a warm pond
 * ({@link #needsWarmWater}, see {@link WarmWater}), blind cave fish only in the dark ({@link #needsDarkWater}), some need fewer meals ({@link #fryMeals}) or eat more than Fish Food
 * ({@link #isFryFood}), some hatch more than one fry at a time ({@link #clutch}), and a pair can hatch another kind or pass
 * something on to its fry ({@link #fryType}, {@link #passOn}): koi pass on their colours.
 */
public abstract class FarmFishEntity extends AbstractSchoolingFish {
    private static final EntityDataAccessor<Boolean> DATA_FRY = SynchedEntityData.defineId(FarmFishEntity.class, EntityDataSerializers.BOOLEAN);
    /** Meals of Fish Food eaten so far as a fry. */
    private int meals;

    protected FarmFishEntity(EntityType<? extends FarmFishEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_FRY, false);
    }

    /** The bucket a grown fish of this kind goes into. */
    protected abstract ItemStack grownBucket();

    /** The bucket a fry of this kind goes into. */
    protected abstract ItemStack fryBucket();

    // --- Growing up

    /** Whether it's still a fry. */
    public boolean isFry() {
        return entityData.get(DATA_FRY);
    }

    public void setFry(boolean fry) {
        entityData.set(DATA_FRY, fry);
        if (!fry) {
            meals = 0;
        }
    }

    /** Meals a fry has eaten so far. */
    public int meals() {
        return meals;
    }

    /** Fry are half the size of a grown fish. */
    @Override
    public boolean isBaby() {
        return isFry();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_FRY.equals(key)) {
            refreshDimensions();
        }
    }

    // --- What sets kinds apart

    /** Whether this kind only grows and breeds in warm water: catfish and tilapia do (see {@link WarmWater}). */
    public boolean needsWarmWater() {
        return false;
    }

    /** Whether this kind only grows and breeds in the dark: blind cave fish do. */
    public boolean needsDarkWater() {
        return false;
    }

    /** Whether the water it's in is too bright for it: never, unless it {@link #needsDarkWater needs the dark}. */
    public boolean isTooBright() {
        return needsDarkWater() && Math.max(level().getBrightness(LightLayer.SKY, blockPosition()), level().getBrightness(LightLayer.BLOCK, blockPosition()))
                > CaveAnimals.caveFishMaxLight();
    }

    /**
     * Whether the water it's in is warm enough for it to grow and breed, and dark enough: always, unless it
     * {@link #needsWarmWater needs warm water} or {@link #needsDarkWater the dark}.
     */
    public boolean canGrowHere() {
        return !isTooBright() && (!needsWarmWater() || !(level() instanceof ServerLevel server) || WarmWater.isWarmAround(server, blockPosition()));
    }

    /** How many meals a fry of this kind eats before it's grown: {@code fryMeals}, unless it grows faster. */
    public int fryMeals() {
        return Config.FRY_MEALS.get();
    }

    /** Whether it would eat Fish Food now: fry do, and of some kinds grown ones too (a sturgeon makes roe of it). */
    public boolean wantsFishFood() {
        return isFry();
    }

    /** Whether a fry of this kind eats {@code stack} from the hand: Fish Food, and for some kinds more. */
    public boolean isFryFood(ItemStack stack) {
        return stack.is(FishFarming.FRY_FOOD);
    }

    /** How many fry a pair of this kind hatches at a time at a Fish Feeder, room allowing. */
    public int clutch() {
        return 1;
    }

    /** The kind of fish this one and {@code mate} hatch: their own, unless now and then something else. */
    public EntityType<?> fryType(FarmFishEntity mate, RandomSource random) {
        return getType();
    }

    /** Passes on what a {@code fry} this one hatched with {@code mate} takes from its parents, such as a koi's colours. */
    public void passOn(FarmFishEntity fry, FarmFishEntity mate, RandomSource random) {
    }

    /**
     * Feeds a fry {@code count} meals of Fish Food. Returns whether that grew it up; a grown fish doesn't eat them.
     */
    public boolean feed(int count) {
        if (!isFry() || count <= 0) {
            return false;
        }
        meals += count;
        if (meals < fryMeals()) {
            return false;
        }
        setFry(false);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.2, getZ(), 6, 0.3, 0.2, 0.3, 0.0);
        }
        return true;
    }

    /**
     * A fry eats Fish Food from the hand: one meal, the way it eats at a feeder. A warm-water fry in cold water won't eat,
     * nor a cave fish's in the light.
     */
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (wantsFishFood() && isFryFood(stack)) {
            if (!level().isClientSide()) {
                if (!canGrowHere()) {
                    player.displayClientMessage(Component.translatable(
                            isTooBright() ? "entity.reikosfarming.fry.too_bright" : "entity.reikosfarming.fry.too_cold", getType().getDescription()), true);
                    return InteractionResult.CONSUME;
                }
                ItemStack crumbs = stack.copyWithCount(1);
                stack.consume(1, player);
                feed(1);
                ((ServerLevel) level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, crumbs), getX(), getY() + 0.3, getZ(),
                        5, 0.2, 0.1, 0.2, 0.02);
                level().playSound(null, blockPosition(), SoundEvents.FISH_SWIM, SoundSource.NEUTRAL, 0.5F, 1.4F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // --- Buckets

    @Override
    public ItemStack getBucketItemStack() {
        return isFry() ? fryBucket() : grownBucket();
    }

    /** A bucket keeps a fry's meals so far, and holds just the one fry it scooped. */
    @Override
    public void saveToBucketTag(ItemStack stack) {
        Bucketable.saveDefaultDataToBucketTag(this, stack);
        if (isFry()) {
            CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putInt("Meals", meals));
            stack.set(FishFarming.FRY_COUNT.get(), 1);
        }
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        meals = tag.getInt("Meals");
    }

    // --- Drops and saving

    /** A fry is too small to give anything. */
    @Override
    protected ResourceKey<LootTable> getDefaultLootTable() {
        return isFry() ? BuiltInLootTables.EMPTY : super.getDefaultLootTable();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Fry", isFry());
        tag.putInt("Meals", meals);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFry(tag.getBoolean("Fry"));
        meals = tag.getInt("Meals");
    }
}
