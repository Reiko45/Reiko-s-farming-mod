package io.github.reiko45.reikosfarming.petcat;

import io.github.reiko45.reikosfarming.critter.Lounger;
import io.github.reiko45.reikosfarming.mixin.CatAccessor;
import io.github.reiko45.reikosfarming.petdog.PetDogEntity;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * One of the pet breeds of cat (see {@link PetCats}). It's a cat through and through: it tames with fish, sits, naps on beds and chests,
 * keeps creepers and mice away, lives in a Cat Basket if you like, and breeds with any other cat. On top of that each breed has its own
 * coats, and something of its own that it does.
 */
public abstract class PetCatEntity extends Cat implements Lounger {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(PetCatEntity.class, EntityDataSerializers.INT);

    private final Ease sitting = new Ease(0.16F);
    private final Ease crouching = new Ease(0.2F);
    private final Ease springing = new Ease(0.34F);

    protected PetCatEntity(EntityType<? extends PetCatEntity> type, Level level) {
        super(type, level);
    }

    /** What every breed of them has, with {@code health}, {@code speed} and {@code bite} of its own. */
    protected static AttributeSupplier.Builder createCatAttributes(double health, double speed, double bite) {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, health)
                .add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, bite);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(10, new BreedGoal(this, 0.8, Cat.class)); // any cat will do, not just one of its own breed
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    // --- Its coat

    /** The names of the coats it comes in. */
    public abstract List<String> coats();

    public String getCoat() {
        return coats().get(Math.floorMod(entityData.get(DATA_COAT), coats().size()));
    }

    /** Puts it in {@code coat}, if its breed comes in that one. */
    public void setCoat(String coat) {
        entityData.set(DATA_COAT, Math.max(0, coats().indexOf(coat)));
    }

    /** The name of the texture it's drawn with, from its breed's folder: its coat's, unless it looks different for a while. */
    public String skin() {
        return getCoat();
    }

    // --- Its owner

    /** Its owner, if they're about (in this world, alive and not looking on as a spectator) and within {@code range} blocks. */
    @Nullable
    protected LivingEntity ownerWithin(double range) {
        LivingEntity owner = getOwner();
        return owner != null && owner.isAlive() && !owner.isSpectator() && owner.level() == level() && distanceToSqr(owner) <= range * range ? owner : null;
    }

    // --- How it holds itself

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            sitting.tick(isInSittingPose());
            crouching.tick(getPose() == Pose.CROUCHING);
            springing.tick(!onGround() && !isInWater() && !isPassenger() && Math.abs(getDeltaMovement().y) > 0.12);
        }
    }

    @Override
    public float getSleep(float partialTick) {
        return Mth.clamp(getLieDownAmount(partialTick), 0.0F, 1.0F);
    }

    @Override
    public float getSitting(float partialTick) {
        return Math.max(sitting.at(partialTick), getRelaxStateOneAmount(partialTick));
    }

    @Override
    public float getCrouch(float partialTick) {
        return crouching.at(partialTick);
    }

    @Override
    public float getSpring(float partialTick) {
        return springing.at(partialTick);
    }

    @Override
    public boolean isStalking() {
        return getPose() == Pose.CROUCHING;
    }

    // --- Kittens

    /** Any other tame cat, whatever its breed. */
    @Override
    public boolean canMate(Animal other) {
        return other != this && isTame() && other instanceof Cat cat && cat.isTame() && isInLove() && cat.isInLove();
    }

    /** A kitten takes after one of its parents, breed and coat both. */
    @Nullable
    @Override
    public Cat getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        Cat other = otherParent instanceof Cat cat ? cat : this;
        Cat like = random.nextBoolean() ? other : this;
        Cat kitten = like.getType().create(level) instanceof Cat cat ? cat : null;
        if (kitten instanceof PetCatEntity pedigree && like instanceof PetCatEntity parent) {
            pedigree.setCoat(parent.getCoat());
        } else if (kitten != null) {
            kitten.setVariant(like.getVariant());
        }
        if (kitten != null && isTame()) {
            giveHome(kitten, this, random.nextBoolean() ? getCollarColor() : other.getCollarColor());
        }
        return kitten;
    }

    /** Makes {@code kitten} belong to whoever {@code parent} belongs to, in a collar of {@code collar}. */
    static void giveHome(Cat kitten, Cat parent, DyeColor collar) {
        kitten.setOwnerUUID(parent.getOwnerUUID());
        kitten.setTame(true, true);
        ((CatAccessor) kitten).reikosfarming$setCollarColor(collar);
    }

    /** One the wandering trader sells is a kitten. */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        entityData.set(DATA_COAT, level.getRandom().nextInt(coats().size()));
        if (spawnType == MobSpawnType.BUCKET) {
            setAge(PetDogEntity.PUPPY_AGE);
        }
        return data;
    }

    // --- Its voice

    /** Its everyday meow. */
    protected SoundEvent getMeowSound() {
        return Voices.CAT.ambient().get();
    }

    @Override
    protected SoundEvent getAmbientSound() {
        if (isTame() && isInLove()) {
            return Voices.CAT_PURR.get();
        }
        return isTame() && random.nextInt(4) == 0 ? Voices.CAT_TRILL.get() : getMeowSound();
    }

    @Override
    public void hiss() {
        makeSound(Voices.CAT_HISS.get());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Voices.CAT.hurt().get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Voices.CAT.death().get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
    }
}
