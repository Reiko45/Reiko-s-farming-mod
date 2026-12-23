package io.github.reiko45.reikosfarming.mini;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.dairy.GoatMilking;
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
import net.minecraft.util.StringUtil;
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
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A mini goat: a little goat in a caramel, grey, pied or black coat. Unlike a full-size goat it never butts anyone and never
 * screams. It's milked like any goat (a bucket for Goat Milk, the Milking Machine), and a glass bottle milks it for a Goat Milk
 * Bottle too.
 */
public class MiniGoatEntity extends Goat implements MiniAnimal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(MiniGoatEntity.class, EntityDataSerializers.INT);
    /** How long a mini goat's ram is kept off, renewed every tick so it never comes round. */
    private static final int NO_RAM = 200;

    private final Friendship friendship = new Friendship();

    public MiniGoatEntity(EntityType<? extends MiniGoatEntity> type, Level level) {
        super(type, level);
        // Its scale is the attribute's base value, which nothing applies to its size till something changes: size it now.
        refreshDimensions();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Goat.createAttributes().add(Attributes.MAX_HEALTH, 7.0).add(Attributes.SCALE, MiniAnimals.SCALE)
                .add(Attributes.ATTACK_DAMAGE, 0.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    @Override
    public MiniKind miniKind() {
        return MiniKind.GOAT;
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

    /** A mini goat never screams. */
    @Override
    public boolean isScreamingGoat() {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Voices.MINI_GOAT.ambient().get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.MINI_GOAT.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.MINI_GOAT.death().get();
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * MiniAnimals.VOICE;
    }

    /**
     * After its brain has had its say: keeps its ram from ever coming round, and, when it's following whoever petted it, sets off
     * after them.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        getBrain().setMemory(MemoryModuleType.RAM_COOLDOWN_TICKS, NO_RAM);
        Player friend = MiniAnimals.friendToFollow(this);
        if (friend != null && (tickCount + getId()) % 10 == 0
                && friend.distanceToSqr(this) > MiniAnimals.FOLLOW_START * MiniAnimals.FOLLOW_START) {
            getBrain().setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(friend, 1.15F, (int) MiniAnimals.FOLLOW_CLOSE));
            getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(friend, true));
        }
    }

    /**
     * A glass bottle milks it for a Goat Milk Bottle, when it has milk (it's had then, like a bucketful); an empty hand pets it.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.GLASS_BOTTLE) && !isBaby()) {
            if (!level().isClientSide()) {
                if (AnimalCare.refusesMilk(this)) {
                    player.displayClientMessage(Component.translatable("care.reikosfarming.no_milk", getDisplayName()), true);
                    return InteractionResult.CONSUME;
                }
                if (!GoatMilking.hasMilk(this)) {
                    String wait = StringUtil.formatTickDuration((int) Math.min(Integer.MAX_VALUE, GoatMilking.ticksUntilMilk(this)),
                            level().tickRateManager().tickrate());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.goat.no_milk", wait), true);
                    return InteractionResult.CONSUME;
                }
                playSound(SoundEvents.GOAT_MILK, 1.0F, 1.2F);
                ItemStack milk = AnimalCare.milkFrom(this, new ItemStack(MilkingParlor.GOAT_MILK_BOTTLE.get()));
                FarmLedger.recordGoods(this, player, milk);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, milk));
                GoatMilking.milk(this);
                gameEvent(GameEvent.ENTITY_INTERACT, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        InteractionResult petted = MiniAnimals.pet(this, player, hand);
        return petted.consumesAction() ? petted : super.mobInteract(player, hand);
    }

    @Nullable
    @Override
    public MiniGoatEntity getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        MiniGoatEntity kid = MiniAnimals.MINI_GOAT.get().create(level);
        if (kid != null) {
            kid.setCoat(MiniAnimals.childCoat(random, this, otherParent));
        }
        return kid;
    }

    /** Minis only breed with minis of their own kind. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof MiniGoatEntity && super.canMate(other);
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
