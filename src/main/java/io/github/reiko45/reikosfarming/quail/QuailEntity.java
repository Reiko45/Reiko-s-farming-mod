package io.github.reiko45.reikosfarming.quail;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.voice.Voices;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A quail: a little round game bird that scurries more than it flies. It lives wild in coveys on plains, meadows and
 * savannas, comes in four colours (wild brown, golden, tuxedo black-and-white and the odd white), and breeds on seeds.
 *
 * <ul>
 *   <li>A wild quail is shy: it runs from anyone who comes near without seeds in hand. Feed it and it's tame for good; quail
 *       that hatch, are bred or come from a spawn egg are tame already.</li>
 *   <li>A tame quail can be picked up with an empty hand, as a {@link LiveQuailItem Live Quail}, to put in a Quail Cage.</li>
 *   <li>It lays a tiny Quail Egg every {@code quailEggTime} to twice that (two and a half to five minutes): into a Nesting
 *       Box nearby, like a hen, or else on the ground.</li>
 *   <li>Like other farm animals it gets hungry, has moods and can fall sick (see {@link AnimalCare}).</li>
 *   <li>A quail of a breed ({@link Breeds}) wears its breed's plumage whatever colour it was born: a Tibetan lays more often, and a
 *       tiny King quail is never shy, wild or not.</li>
 * </ul>
 */
public class QuailEntity extends Animal {
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.25F, 0.25F).withEyeHeight(0.2F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(QuailEntity.class, EntityDataSerializers.INT);
    /** How far off a shy quail notices someone coming. */
    public static final float SHY_DISTANCE = 6.0F;

    /** Its plumage. */
    public enum Variant {
        BROWN("brown"),
        GOLDEN("golden"),
        TUXEDO("tuxedo"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BROWN;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return BROWN;
        }
    }

    public float flap;
    public float flapSpeed;
    public float oFlapSpeed;
    public float oFlap;
    public float flapping = 1.0F;
    private float nextFlap = 1.0F;
    /** Ticks until it lays its next egg. */
    public int eggTime = nextEggTime(random);
    /** Whether it's used to people: fed, bred, hatched or from a spawn egg. Wild ones run off. */
    private boolean tame;

    public QuailEntity(EntityType<? extends QuailEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28);
    }

    /** The wait before a quail's next egg: {@code quailEggTime} to twice that. */
    public static int nextEggTime(RandomSource random) {
        int time = Config.QUAIL_EGG_TIME.get();
        return time + random.nextInt(time + 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.1, 1.5, this::scares));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(Quails.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    /** Whether a wild quail runs from {@code entity}: a player who isn't holding seeds (or flying round in creative). */
    private boolean scares(net.minecraft.world.entity.LivingEntity entity) {
        return !isTame() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !(entity instanceof Player player && holdsFood(player));
    }

    private static boolean holdsFood(Player player) {
        return player.getMainHandItem().is(Quails.FOOD) || player.getOffhandItem().is(Quails.FOOD);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.BROWN.ordinal());
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it's tame (or a King quail, never shy even wild): it doesn't run off, and can be picked up. */
    public boolean isTame() {
        return tame || Breeds.neverShy(this);
    }

    public void setTame(boolean tame) {
        this.tame = tame;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // A flurry of wings when it's in the air, and a glide down like a hen's.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() ? -1.0F : 4.0F) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (!onGround() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * 2.0F;

        if (!level().isClientSide() && isAlive() && !isBaby() && --eggTime <= 0) {
            layEgg();
            eggTime = Breeds.layingTime(this, nextEggTime(random));
        }
    }

    /**
     * Lays its egg (or two, if it's happy): into a Nesting Box nearby if there's one with room, else on the ground. A sick quail
     * lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.CHICKEN_EGG, 0.6F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.4F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(Quails.QUAIL_EGG.get());
            FarmLedger.recordGoods(this, null, egg);
            if (!ChickenCoop.layInNest(this, egg)) {
                spawnAtLocation(egg);
            }
        }
        gameEvent(GameEvent.ENTITY_PLACE);
        return eggs;
    }

    // ---- taming and picking up

    /**
     * Seeds tame a wild quail (and feed or breed it as usual). An empty hand picks a tame one up as a Live Quail; a wild one
     * just runs.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && !isTame()) {
            if (!level().isClientSide()) {
                setTame(true);
                level().broadcastEntityEvent(this, (byte) 7);
            }
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && isAlive()) {
            if (!isTame()) {
                if (!level().isClientSide()) {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.quail.too_shy"), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide()) {
                player.setItemInHand(hand, LiveQuailItem.pickUp(this));
                level().playSound(null, blockPosition(), Quails.QUAIL_HURT.get(), SoundSource.NEUTRAL, 0.3F, 1.0F);
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** Hearts when it's tamed (event 7), as for wolves and cats. */
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7) {
            for (int i = 0; i < 5; i++) {
                level().addParticle(ParticleTypes.HEART, getRandomX(0.6), getRandomY() + 0.3, getRandomZ(0.6),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Quails.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        QuailEntity chick = Quails.ENTITY.get().create(level);
        if (chick != null) {
            Variant variant = partner instanceof QuailEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a white chick hatches from coloured parents.
            chick.setVariant(random.nextInt(20) == 0 ? Variant.WHITE : variant);
            chick.setTame(true);
        }
        return chick;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.75F ? Variant.BROWN : roll < 0.87F ? Variant.GOLDEN : roll < 0.95F ? Variant.TUXEDO : Variant.WHITE);
        // Quail out in the wild are shy; any other way a quail comes about (hatched, bred, a spawn egg, a command), it's tame.
        setTame(spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Quails.QUAIL_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? Voices.CHICK_PEEP.get() : Quails.QUAIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? Voices.CHICK_PEEP.get() : Quails.QUAIL_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.25F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.1F, 1.6F);
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** Like hens, quail flutter down and take no fall damage. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putInt("EggLayTime", eggTime);
        tag.putBoolean("Tame", tame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        tame = tag.getBoolean("Tame");
    }
}
