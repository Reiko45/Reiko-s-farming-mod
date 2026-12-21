package io.github.reiko45.reikosfarming.pony;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Markings;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A pony: a small, sturdy horse with a thick mane and tail, in any of the horse colours and markings. See {@link Ponies}.
 *
 * <ul>
 *   <li>It's always of a pony breed, and its breed decides its build (see the renderer) and the coats it comes in: a Shetland
 *       in any colour, often patched white; a Welsh in grey, chestnut, bay or cream, often with a blaze and socks; a Connemara
 *       grey, white, dun or dark; an Exmoor always bay or dark bay, with its pale mealy muzzle.</li>
 *   <li>It's a little slower and a little weaker than a horse ({@link #randomizeAttributes}), eats what horses eat, and breeds
 *       only with other ponies; a foal takes its colour from either parent.</li>
 *   <li>A Welsh, Connemara or Exmoor is ridden and tamed like a horse. A grown Shetland is too small to carry a rider: it's won
 *       over by feeding it by hand (each treat makes it likelier), and goes in a Pony Cart's shafts instead. Ponies can't wear
 *       horse armor, and a Shetland takes no saddle.</li>
 *   <li>In a {@link PonyCartEntity Pony Cart}'s shafts it rides along as the cart's passenger, its legs keeping pace.</li>
 * </ul>
 */
public class PonyEntity extends AbstractHorse {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(PonyEntity.class, EntityDataSerializers.INT);
    /** How a pony's speed and jump compare with a horse's, from the same roll. */
    public static final double SPEED_SHARE = 0.85;
    public static final double JUMP_SHARE = 0.85;
    /** The fewest half hearts a pony has; it may have up to {@value #EXTRA_HEALTH} more. Horses have 15 to 30. */
    public static final int BASE_HEALTH = 12;
    public static final int EXTRA_HEALTH = 9;
    /** How much higher a pony's whinny is than a horse's, and a Shetland's. */
    private static final float VOICE = 1.15F;
    private static final float SHETLAND_VOICE = 1.3F;

    public PonyEntity(EntityType<? extends PonyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createBaseHorseAttributes();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    /** A pony's health, speed and jump, rolled as a horse's are but smaller. */
    @Override
    protected void randomizeAttributes(RandomSource random) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(BASE_HEALTH + random.nextInt(EXTRA_HEALTH / 2 + 1) + random.nextInt(EXTRA_HEALTH - EXTRA_HEALTH / 2 + 1));
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(generateSpeed(random::nextDouble) * SPEED_SHARE);
        getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(generateJumpStrength(random::nextDouble) * JUMP_SHARE);
    }

    // ---- its coat

    /** Its colour: one of the horse colours. */
    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_COAT) & 0xFF);
    }

    /** Its white (or black) markings: socks and a blaze, patches, or spots. */
    public Markings getMarkings() {
        return Markings.byId((entityData.get(DATA_COAT) & 0xFF00) >> 8);
    }

    public void setCoat(Variant variant, Markings markings) {
        entityData.set(DATA_COAT, variant.getId() & 0xFF | markings.getId() << 8 & 0xFF00);
    }

    /** The colours ponies of {@code breed} come in. */
    public static Variant[] coatsOf(AnimalBreed breed) {
        return switch (breed) {
            case EXMOOR -> new Variant[] {Variant.BROWN, Variant.DARK_BROWN};
            case CONNEMARA -> new Variant[] {Variant.GRAY, Variant.GRAY, Variant.WHITE, Variant.CREAMY, Variant.DARK_BROWN};
            case WELSH -> new Variant[] {Variant.GRAY, Variant.WHITE, Variant.CHESTNUT, Variant.BROWN, Variant.CREAMY};
            default -> Variant.values();
        };
    }

    /** The markings ponies of {@code breed} come in, the likelier ones more than once. */
    public static Markings[] markingsOf(AnimalBreed breed) {
        return switch (breed) {
            case EXMOOR -> new Markings[] {Markings.NONE};
            case CONNEMARA -> new Markings[] {Markings.NONE, Markings.NONE, Markings.WHITE};
            case WELSH -> new Markings[] {Markings.NONE, Markings.WHITE, Markings.WHITE};
            case SHETLAND -> new Markings[] {Markings.NONE, Markings.NONE, Markings.WHITE, Markings.WHITE_FIELD, Markings.WHITE_FIELD};
            default -> Markings.values();
        };
    }

    /** Gives it a coat its breed comes in, at random. */
    public void rollCoat(RandomSource random) {
        AnimalBreed breed = Breeds.breed(this);
        setCoat(Util.getRandom(coatsOf(breed), random), Util.getRandom(markingsOf(breed), random));
    }

    // ---- its breed

    public AnimalBreed breed() {
        return Breeds.breed(this);
    }

    /** Whether it's a grown Shetland, too small to carry a rider. */
    public boolean isTooSmallToRide() {
        return !isBaby() && breed() == AnimalBreed.SHETLAND;
    }

    // ---- riding and taming

    /** A Shetland won't take a saddle: there's nobody small enough to ride it. */
    @Override
    public boolean isSaddleable() {
        return super.isSaddleable() && breed() != AnimalBreed.SHETLAND;
    }

    /** Horse armor is far too big for a pony. */
    @Override
    public boolean canUseSlot(EquipmentSlot slot) {
        return slot != EquipmentSlot.BODY && super.canUseSlot(slot);
    }

    @Override
    public boolean isBodyArmorItem(ItemStack stack) {
        return false;
    }

    /** A grown Shetland is too small to carry anyone: it says so, and stays put. */
    @Override
    protected void doPlayerRide(Player player) {
        if (isTooSmallToRide()) {
            if (!level().isClientSide()) {
                player.displayClientMessage(Component.translatable("pony.reikosfarming.too_small", getName()), true);
            }
            return;
        }
        super.doPlayerRide(player);
    }

    /**
     * Fed by hand like a horse; a wild horse rears at anything else. A wild Shetland that takes food from your hand may come to
     * trust you for good, the likelier the more it's been fed (its temper). A Pony Cart puts a new cart behind it; a lead takes a
     * hitched one out of the shafts.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof PonyCartItem) {
            if (!level().isClientSide()) {
                PonyCartItem.hitchNew(this, player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        PonyCartEntity cart = cart();
        if (cart != null) {
            if (stack.is(Items.LEAD)) {
                if (!level().isClientSide()) {
                    cart.unhitchOnto(this, player, stack);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            return cart.interact(player, hand);
        }
        boolean opening = !isBaby() && isTamed() && player.isSecondaryUseActive();
        if (!isVehicle() && !opening && !stack.isEmpty()) {
            if (isFood(stack)) {
                boolean wild = !isTamed();
                InteractionResult fed = fedFood(player, stack);
                if (wild && fed.consumesAction() && !level().isClientSide() && breed() == AnimalBreed.SHETLAND) {
                    winOverByHand(player);
                }
                return fed;
            }
            if (!isTamed()) {
                makeMad();
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    /**
     * A wild Shetland just fed by {@code player} comes to trust them, as a horse does when it's ridden: a chance of its temper out
     * of its {@code getMaxTemper()}. Returns whether it did.
     */
    public boolean winOverByHand(Player player) {
        if (isTamed() || getMaxTemper() <= 0 || random.nextInt(getMaxTemper()) >= getTemper() || EventHooks.onAnimalTame(this, player)) {
            return false;
        }
        return tameWithName(player);
    }

    // ---- breeding

    @Override
    public boolean canMate(Animal other) {
        return other != this && other instanceof PonyEntity pony && canParent() && pony.canParent();
    }

    /** A foal takes its colour (and its markings) from one parent or the other, now and then neither. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        PonyEntity foal = Ponies.PONY.get().create(level);
        if (foal == null || !(partner instanceof PonyEntity other)) {
            return foal;
        }
        int colour = random.nextInt(9);
        Variant variant = colour < 4 ? getVariant() : colour < 8 ? other.getVariant() : Util.getRandom(Variant.values(), random);
        int marks = random.nextInt(5);
        Markings markings = marks < 2 ? getMarkings() : marks < 4 ? other.getMarkings() : Util.getRandom(Markings.values(), random);
        foal.setCoat(variant, markings);
        setOffspringAttributes(partner, foal);
        return foal;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        // Its breed is set by now (Breeds listens for the spawn first): a coat to go with it.
        rollCoat(level.getRandom());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    // ---- in a cart's shafts

    /** The Pony Cart it's hitched to, or null. */
    @Nullable
    public PonyCartEntity cart() {
        return getVehicle() instanceof PonyCartEntity cart ? cart : null;
    }

    public boolean isHitched() {
        return cart() != null;
    }

    /** In the shafts it doesn't walk itself: the cart carries it along, and its legs keep pace (see {@link #rideTick}). */
    @Override
    protected void updateWalkAnimation(float distance) {
        if (!isHitched()) {
            super.updateWalkAnimation(distance);
        }
    }

    /** It doesn't put its head down to graze while it's in the shafts. */
    @Override
    public boolean canEatGrass() {
        return !isHitched() && super.canEatGrass();
    }

    @Override
    public void rideTick() {
        super.rideTick();
        if (isHitched()) {
            if (isEating() && !level().isClientSide()) {
                setEating(false); // hitched with its head down: up it comes
            }
            float stride = (float) Mth.length(getX() - xo, 0.0, getZ() - zo);
            walkAnimation.update(Math.min(stride * 4.0F, 1.5F), 0.4F);
        }
    }

    /** Whether it can go in a Pony Cart's shafts: grown, tame, not hitched already. */
    public static boolean canPull(@Nullable AbstractHorse entity) {
        return entity instanceof PonyEntity pony && pony.isAlive() && !pony.isBaby() && pony.isTamed() && !pony.isHitched();
    }

    // ---- sounds: a horse's, higher

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.HORSE_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.HORSE_DEATH;
    }

    @Nullable
    @Override
    protected SoundEvent getEatingSound() {
        return SoundEvents.HORSE_EAT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.HORSE_HURT;
    }

    @Override
    protected SoundEvent getAngrySound() {
        return SoundEvents.HORSE_ANGRY;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (breed() == AnimalBreed.SHETLAND ? SHETLAND_VOICE : VOICE);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Variant", entityData.get(DATA_COAT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_COAT, tag.getInt("Variant"));
    }
}
