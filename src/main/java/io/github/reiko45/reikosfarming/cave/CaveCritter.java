package io.github.reiko45.reikosfarming.cave;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

/**
 * A small amphibian out of a cave that a bucket of water scoops up: a salamander or an olm (see {@link CaveAnimals}). It comes in kinds,
 * and takes its food from the hand.
 */
public abstract class CaveCritter extends Animal implements Bucketable {
    protected static final long NEVER = Long.MIN_VALUE;
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(CaveCritter.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(CaveCritter.class, EntityDataSerializers.BOOLEAN);

    private long lastMeal = NEVER;
    /** Whether someone's looked after it: then it's there to stay. */
    private boolean kept;

    protected CaveCritter(EntityType<? extends CaveCritter> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_FROM_BUCKET, false);
    }

    /** The names of the kinds it comes in, the commonest first. */
    public abstract List<String> kinds();

    /** What it eats. */
    protected abstract TagKey<Item> foodTag();

    /** How long after a meal it's hungry again, in ticks. */
    protected abstract int hungerTime();

    /** {@code player} has just fed it. Server side. */
    protected void onFed(ServerLevel level, Player player) {
    }

    public String getKind() {
        List<String> kinds = kinds();
        int id = entityData.get(DATA_KIND);
        return kinds.get(id >= 0 && id < kinds.size() ? id : 0);
    }

    public void setKind(String kind) {
        entityData.set(DATA_KIND, (byte) Math.max(0, kinds().indexOf(kind)));
    }

    public boolean isHungry() {
        return lastMeal == NEVER || level().getGameTime() - lastMeal >= hungerTime();
    }

    public void fed() {
        lastMeal = level().getGameTime();
    }

    public boolean isKept() {
        return kept;
    }

    public void setKept(boolean kept) {
        this.kept = kept;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    // --- Feeding and young ones

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag());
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
        ItemStack eaten = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isBaby() || kept && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level) {
            fed();
            kept = true;
            heal(2.0F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, eaten), getX(), getY() + 0.2, getZ(), 5, 0.1, 0.05, 0.1, 0.03);
            playSound(SoundEvents.FROG_EAT, 0.6F, 1.3F);
            onFed(level, player);
        }
        return result;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof CaveCritter young)) {
            return null;
        }
        young.setKind(otherParent instanceof CaveCritter other && random.nextBoolean() ? other.getKind() : getKind());
        young.setKept(true);
        return young;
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
            tag.putString("Kind", getKind());
            tag.putInt("Age", getAge());
            tag.putBoolean("Kept", kept);
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Kind")) {
            setKind(tag.getString("Kind"));
            setAge(tag.getInt("Age"));
            kept = tag.getBoolean("Kept");
        }
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_AXOLOTL;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket() || kept;
    }

    /** Wild ones come and go like bats, so caves never fill up with them. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !fromBucket() && !kept && !hasCustomName();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind());
        tag.putBoolean("FromBucket", fromBucket());
        tag.putBoolean("Kept", kept);
        if (lastMeal != NEVER) {
            tag.putLong("LastMeal", lastMeal);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(tag.getString("Kind"));
        setFromBucket(tag.getBoolean("FromBucket"));
        kept = tag.getBoolean("Kept");
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : NEVER;
    }
}
