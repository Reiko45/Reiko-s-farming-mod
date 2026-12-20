package io.github.reiko45.reikosfarming.guineapig;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A guinea pig: a small, round, tailless cavy that chats to its herd, wheeks for its food and, when it's happy, popcorns. See
 * {@link GuineaPigs}.
 *
 * <ul>
 *   <li>Hold its food near it (within {@value #WHEEK_RANGE} blocks) and it wheeks, a loud rising whistle, and comes for it; the
 *       guinea pigs round it join in. It won't wheek again for a while.</li>
 *   <li>A pup, or a happy grown one, now and then popcorns: a little leap straight up with a twist and a kick.</li>
 *   <li>It nibbles the grass, ferns and dandelions it stands in down to nothing ({@link NibbleGrassGoal}), which fills it up a
 *       little, and keeps the grass round its hutch short.</li>
 *   <li>It keeps clear of foxes, wolves, wild cats and ocelots.</li>
 *   <li>One within {@code guineaPigHutchRadius} of a Guinea Pig Hutch lives there and stays close to it. Pet one (an empty hand)
 *       and it purrs.</li>
 * </ul>
 */
public class GuineaPigEntity extends Animal {
    /** How close a player holding its food has to be for it to wheek. */
    public static final double WHEEK_RANGE = 8.0;
    /** How long after a wheek before it wheeks again, at the least, in ticks (and as much again at random). */
    public static final int WHEEK_COOLDOWN = 300;
    /** How long a popcorn's twist lasts, in ticks. */
    public static final int POPCORN_TIME = 12;
    /** How long a nibble of grass takes, in ticks. */
    public static final int NIBBLE_TIME = 20;
    /** How long it counts as housed after its hutch last saw it, in ticks: two looks and a little. */
    static final long HOUSED_FOR = 2L * GuineaPigHutchBlockEntity.SCAN_INTERVAL + 20L;
    /** How old a newborn pup is (twice as old as a vanilla baby: guinea pigs grow up in half the time). */
    public static final int PUP_AGE = -12000;
    private static final byte POPCORN_EVENT = 122;
    private static final byte NIBBLE_EVENT = 10;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(GuineaPigEntity.class, EntityDataSerializers.INT);

    /** A guinea pig's coat. */
    public enum Coat {
        /** The wild colouring: brown, every hair ticked with black and gold. */
        AGOUTI("agouti"),
        /** Patches of ginger and black on white. */
        TORTOISESHELL("tortoiseshell"),
        /** Black at both ends with a white band round the middle and a white blaze. */
        DUTCH("dutch"),
        /** White, with dark points on its nose, ears and feet, and red eyes. */
        HIMALAYAN("himalayan"),
        /** All over a soft cream. */
        CREAM("cream"),
        /** A grey roan Abyssinian, its rough coat in little swirling rosettes. */
        ROAN("roan");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : AGOUTI;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return AGOUTI;
        }

        /** A wild guinea pig's coat: agouti most often, the Himalayan's rarest. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(100);
            return roll < 30 ? AGOUTI : roll < 50 ? TORTOISESHELL : roll < 65 ? DUTCH : roll < 80 ? CREAM : roll < 92 ? ROAN : HIMALAYAN;
        }
    }

    /** The hutch it lives at, or null when it's wild. */
    @Nullable
    private BlockPos hutch;
    /** When its hutch last saw it living there while bedded and clean. Not saved: the hutch sees it again soon enough. */
    private long housedAt = Long.MIN_VALUE;
    private long lastPetted = Long.MIN_VALUE;
    private int wheekCooldown;
    /** Ticks until it joins in another guinea pig's wheeking, or 0. */
    private int chorusIn;
    private int wheeks;
    private int popcorns;
    /** Client side: ticks left of a popcorn's twist, and of a nibble. */
    private int popcornTicks;
    private int nibbleTicks;

    public GuineaPigEntity(EntityType<? extends GuineaPigEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.15, stack -> stack.is(GuineaPigs.FOOD), false));
        goalSelector.addGoal(4, new AvoidEntityGoal<>(this, LivingEntity.class, 8.0F, 1.2, 1.5, GuineaPigEntity::isPredator));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new NibbleGrassGoal(this));
        goalSelector.addGoal(7, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /** What a guinea pig runs from: foxes, ocelots, and wolves and cats that aren't anyone's pet. */
    static boolean isPredator(LivingEntity entity) {
        if (entity instanceof Fox || entity instanceof Ocelot) {
            return true;
        }
        if (entity.getType() == EntityType.WOLF || entity.getType() == EntityType.CAT) {
            return !(entity instanceof TamableAnimal tamable) || !tamable.isTame();
        }
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.AGOUTI.ordinal());
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // ---- its hutch

    /** The hutch it lives at, or null if it's wild (or its hutch is gone, or it strayed too far from it). */
    @Nullable
    public BlockPos getHutch() {
        if (hutch == null) {
            return null;
        }
        Level level = level();
        if (!level.isLoaded(hutch)) {
            return hutch; // can't tell from here: it still lives there
        }
        int reach = GuineaPigs.hutchRadius() + GuineaPigHutchBlockEntity.STRAY_SLACK;
        if (!(level.getBlockEntity(hutch) instanceof GuineaPigHutchBlockEntity)
                || hutch.distToCenterSqr(position()) > (double) reach * reach) {
            if (!level.isClientSide()) {
                leaveHutch();
            }
            return null;
        }
        return hutch;
    }

    /** Makes it live at the hutch at {@code pos}: it stays within {@code guineaPigHutchRadius} blocks of it. */
    public void moveIntoHutch(BlockPos pos) {
        hutch = pos.immutable();
        stayNearHutch();
    }

    /** Keeps it within reach of its hutch, unless someone has it on a lead. */
    public void stayNearHutch() {
        if (hutch != null && !isLeashed()) {
            restrictTo(hutch, GuineaPigs.hutchRadius());
        }
    }

    /** Makes it wild again. */
    public void leaveHutch() {
        hutch = null;
        housedAt = Long.MIN_VALUE;
        if (hasRestriction() && !isLeashed()) {
            clearRestriction();
        }
    }

    /** Its bedded, clean hutch sees it living there. */
    void house() {
        housedAt = level().getGameTime();
    }

    /** Whether it lives at a hutch that's bedded and clean: the hutch saw it there lately, and is still bedded and clean. */
    public boolean isHoused() {
        if (housedAt == Long.MIN_VALUE || hutch == null || level().getGameTime() - housedAt > HOUSED_FOR) {
            return false;
        }
        BlockPos home = getHutch();
        return home != null && (!level().isLoaded(home)
                || level().getBlockEntity(home) instanceof GuineaPigHutchBlockEntity found && found.isHousing());
    }

    /** Whether the hutch it lives at needs mucking out. */
    public boolean hasDirtyHutch() {
        BlockPos home = getHutch();
        return home != null && level().isLoaded(home) && level().getBlockEntity(home) instanceof GuineaPigHutchBlockEntity found
                && found.isDirty();
    }

    // ---- wheeking, popcorning, nibbling, petting

    /** Whether {@code player} is close by holding its food (in either hand), so it wheeks for it. */
    public boolean wantsFoodFrom(Player player) {
        return player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) <= WHEEK_RANGE * WHEEK_RANGE
                && player.isHolding(stack -> stack.is(GuineaPigs.FOOD));
    }

    /** Whether it's still quiet after its last wheek. */
    public boolean isWheekCoolingDown() {
        return wheekCooldown > 0;
    }

    /**
     * It wheeks at {@code player} for the food they hold, if it isn't still quiet after its last wheek, and the guinea pigs round
     * it join in a moment later. Returns whether it wheeked.
     */
    public boolean wheekAt(Player player) {
        if (isWheekCoolingDown() || !wantsFoodFrom(player)) {
            return false;
        }
        wheek();
        for (GuineaPigEntity other : level().getEntitiesOfClass(GuineaPigEntity.class, getBoundingBox().inflate(WHEEK_RANGE),
                other -> other != this && other.isAlive() && !other.isWheekCoolingDown() && other.chorusIn == 0)) {
            other.chorusIn = 4 + random.nextInt(14);
        }
        return true;
    }

    private void wheek() {
        playSound(GuineaPigs.WHEEK.get(), 1.0F, (isBaby() ? 1.35F : 1.0F) + random.nextFloat() * 0.2F);
        wheekCooldown = WHEEK_COOLDOWN + random.nextInt(WHEEK_COOLDOWN);
        chorusIn = 0;
        wheeks++;
    }

    /** How many times it has wheeked. Not saved. */
    public int wheeks() {
        return wheeks;
    }

    /** Ticks until it joins in someone else's wheeking, or 0. */
    public int chorusIn() {
        return chorusIn;
    }

    /** Whether it's in the mood to popcorn: always a pup, and a grown one only when it's happy (see {@link AnimalCare}). */
    public boolean feelsLikePopcorning() {
        if (isBaby()) {
            return true;
        }
        AnimalCare.Produce produce = AnimalCare.produce(this);
        return produce == AnimalCare.Produce.GOOD || produce == AnimalCare.Produce.BEST;
    }

    /** A popcorn: a little leap straight up, a twist and a kick (the twist is drawn on the client). */
    public void popcorn() {
        setDeltaMovement(getDeltaMovement().add((random.nextDouble() - 0.5) * 0.05, 0.32, (random.nextDouble() - 0.5) * 0.05));
        hasImpulse = true;
        level().broadcastEntityEvent(this, POPCORN_EVENT);
        popcorns++;
    }

    /** How many times it has popcorned. Not saved. */
    public int popcorns() {
        return popcorns;
    }

    /** How far through a popcorn's twist it is, 0 to 1, or 0 when it isn't popcorning. Client side. */
    public float getPopcorn(float partialTick) {
        return popcornTicks <= 0 ? 0.0F : 1.0F - (popcornTicks - partialTick) / POPCORN_TIME;
    }

    /** How far down its head is for a nibble of grass, 0 to 1. Client side. */
    public float getNibble(float partialTick) {
        if (nibbleTicks <= 0) {
            return 0.0F;
        }
        float t = nibbleTicks - partialTick;
        return Mth.clamp(Math.min(t, NIBBLE_TIME - t) / 4.0F, 0.0F, 1.0F);
    }

    /** Shows the nibble on the client. */
    void showNibble() {
        level().broadcastEntityEvent(this, NIBBLE_EVENT);
    }

    /** Whether someone has petted it in the last day. */
    public boolean pettedToday() {
        return lastPetted != Long.MIN_VALUE && level().getGameTime() - lastPetted < AnimalCare.DAY;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == POPCORN_EVENT) {
            popcornTicks = POPCORN_TIME;
        } else if (id == NIBBLE_EVENT) {
            nibbleTicks = NIBBLE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (popcornTicks > 0) {
                popcornTicks--;
            }
            if (nibbleTicks > 0) {
                nibbleTicks--;
            }
            return;
        }
        if (wheekCooldown > 0) {
            wheekCooldown--;
        }
        if (chorusIn > 0 && --chorusIn == 0 && !isWheekCoolingDown()) {
            wheek();
        }
        if ((tickCount + getId()) % 20 == 0 && !isWheekCoolingDown()) {
            for (Player player : level().players()) {
                if (wheekAt(player)) {
                    break;
                }
            }
        }
        if (onGround() && !isInWater() && !isPassenger() && random.nextInt(isBaby() ? 400 : 1500) == 0 && feelsLikePopcorning()) {
            popcorn();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && !player.isSecondaryUseActive()) {
            // Petted: it purrs, a low rumble, and it's happier for the day.
            if (level() instanceof ServerLevel level) {
                lastPetted = level.getGameTime();
                playSound(GuineaPigs.PURR.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 2, 0.2, 0.1, 0.2, 0.0);
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // ---- breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(GuineaPigs.FOOD);
    }

    /** A pup takes after one of its parents (now and then neither), and lives at their hutch. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        GuineaPigEntity pup = GuineaPigs.ENTITY.get().create(level);
        if (pup != null) {
            Coat other = otherParent instanceof GuineaPigEntity pig ? pig.getCoat() : getCoat();
            pup.setCoat(random.nextInt(8) == 0 ? Coat.wild(random) : random.nextBoolean() ? getCoat() : other);
            BlockPos home = getHutch();
            if (home == null && otherParent instanceof GuineaPigEntity pig) {
                home = pig.getHutch();
            }
            if (home != null) {
                pup.hutch = home;
            }
        }
        return pup;
    }

    /** A pup grows up in half the time. */
    @Override
    public void setBaby(boolean baby) {
        setAge(baby ? PUP_AGE : 0);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // ---- the rest

    /** Light on its feet: it doesn't trample farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return GuineaPigs.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return GuineaPigs.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GuineaPigs.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (hutch != null) {
            tag.put("Hutch", NbtUtils.writeBlockPos(hutch));
        }
        if (lastPetted != Long.MIN_VALUE) {
            tag.putLong("LastPetted", lastPetted);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        hutch = NbtUtils.readBlockPos(tag, "Hutch").orElse(null);
        lastPetted = tag.contains("LastPetted") ? tag.getLong("LastPetted") : Long.MIN_VALUE;
        if (hutch != null) {
            stayNearHutch();
        }
    }
}
