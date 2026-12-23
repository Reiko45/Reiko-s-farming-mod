package io.github.reiko45.reikosfarming.mini;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import io.github.reiko45.reikosfarming.voice.Voices;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A mini cow: a little, stocky cow on short legs, in a black, dun, belted or panda coat. It's milked like any cow (a bucket for
 * milk, the Milking Machine), and a glass bottle milks it for a Milk Bottle too.
 */
public class MiniCowEntity extends Cow implements MiniAnimal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(MiniCowEntity.class, EntityDataSerializers.INT);

    private final Friendship friendship = new Friendship();

    public MiniCowEntity(EntityType<? extends MiniCowEntity> type, Level level) {
        super(type, level);
        // Its scale is the attribute's base value, which nothing applies to its size till something changes: size it now.
        refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cow.createAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.SCALE, MiniAnimals.SCALE);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new FollowFriendGoal(this, 1.15));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    @Override
    public MiniKind miniKind() {
        return MiniKind.COW;
    }

    @Override
    public int getCoat() {
        return entityData.get(DATA_COAT);
    }

    @Override
    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    @Override
    public Friendship friendship() {
        return friendship;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voices.MINI_COW.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.MINI_COW.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.MINI_COW.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * MiniAnimals.VOICE;
    }

    /** A glass bottle milks it for a Milk Bottle (none from a sick cow, quality milk from a happy one); an empty hand pets it. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE) && !isBaby()) {
            if (!level().isClientSide()) {
                if (AnimalCare.refusesMilk(this)) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", getDisplayName()), true);
                    return InteractionResult.CONSUME;
                }
                playSound(SoundEvents.COW_MILK, 1.0F, 1.2F);
                ItemStack milk = AnimalCare.milkFrom(this, new ItemStack(MilkingParlor.MILK_BOTTLE.get()));
                FarmLedger.recordGoods(this, player, milk);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, milk));
                gameEvent(GameEvent.ENTITY_INTERACT, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        InteractionResult petted = MiniAnimals.pet(this, player, hand);
        return petted.consumesAction() ? petted : super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public MiniCowEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MiniCowEntity calf = MiniAnimals.MINI_COW.get().create(level);
        if (calf != null) {
            calf.setCoat(MiniAnimals.childCoat(random, this, otherParent));
        }
        return calf;
    }

    /** Minis only breed with minis of their own kind. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof MiniCowEntity && super.canMate(other);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setCoat(miniKind().randomCoat(random));
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", miniKind().coatName(getCoat()));
        friendship.save(tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Coat")) {
            setCoat(miniKind().coatId(tag.getString("Coat")));
        }
        friendship.load(tag);
    }
}
