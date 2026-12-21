package io.github.reiko45.reikosfarming.duck;

import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.swan.AlgaeGrazeGoal;
import io.github.reiko45.reikosfarming.swan.CallDucks;
import io.github.reiko45.reikosfarming.swan.Swans;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

/**
 * A duck. It lives wild by rivers and in swamps, plains and forests, comes in three plumages (a green-headed mallard,
 * a speckled brown and a farmyard white), breeds on seeds and raises fluffy yellow ducklings that follow it about.
 *
 * <ul>
 *   <li>It loves water: it waddles off for a swim now and then, and floats and paddles about on ponds.</li>
 *   <li>Like a hen it lays an egg every five to ten minutes, but only if it's had a swim that day. A Duck House within
 *       {@code duckHouseRadius} blocks catches the egg; otherwise it lands on the ground.</li>
 *   <li>It eats the bugs off crops near it (see {@link DuckForageGoal}), never the crop itself.</li>
 *   <li>Like other farm animals it gets hungry, has moods and can fall sick (see {@link AnimalCare}): a happy duck lays
 *       extra eggs, and a sick one none. Ponds count as pasture for ducks, and a swim cheers them up.</li>
 *   <li>A call duck (the tiny, loud bantam breed) sounds the alarm at foxes, calls wild ducks down to the pond and grazes Pond
 *       Algae off the water (see {@link CallDucks}).</li>
 * </ul>
 */
public class DuckEntity extends Animal {
    /** How long a swim lasts a duck: it lays eggs for a day after one. */
    public static final long SWIM_MEMORY = 24000L;
    /** Ticks its head takes to dip down and come back up as it pecks. */
    public static final int PECK_TICKS = 10;
    /** Ticks a call duck holds its head up, calling. */
    public static final int CALL_TICKS = 20;
    private static final byte PECK_EVENT = 121;
    private static final byte CALL_EVENT = 122;
    private static final EntityDimensions BABY_DIMENSIONS = EntityDimensions.scalable(0.25F, 0.4F).withEyeHeight(0.32F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(DuckEntity.class, EntityDataSerializers.INT);

    /** Its plumage. */
    public enum Variant {
        MALLARD("mallard"),
        BROWN("brown"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : MALLARD;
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
    /** When it last swam, in game time. A new duck counts as fresh from a swim. */
    private long lastSwim = Long.MIN_VALUE;
    private int peckTicks;
    private int callTicks;

    public DuckEntity(EntityType<? extends DuckEntity> type, Level level) {
        super(type, level);
        // Water is where a duck likes to be, not something to walk round.
        setPathfindingMalus(PathType.WATER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
    }

    private static int nextEggTime(RandomSource random) {
        return random.nextInt(6000) + 6000;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, stack -> stack.is(Ducks.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new DuckForageGoal(this));
        // A call duck dabbles the algae off the pond, half as fast as a swan grazes it.
        goalSelector.addGoal(5, new AlgaeGrazeGoal(this, Swans::grazeRadius, () -> Swans.grazeTime() * 2,
                mob -> CallDucks.isCallDuck((DuckEntity) mob)));
        goalSelector.addGoal(6, new DuckSwimGoal(this));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 1.0));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.MALLARD.ordinal());
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? BABY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** It rides high in the water: it paddles up as soon as a fifth of it is under. */
    @Override
    public double getFluidJumpThreshold() {
        return 0.2;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // Flapping when it's in the air, and a gentle glide down like a hen's.
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        flapSpeed = Mth.clamp(flapSpeed + (onGround() || isInWater() ? -1.0F : 4.0F) * 0.3F, 0.0F, 1.0F);
        if (!onGround() && !isInWater() && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (!onGround() && !isInWater() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0));
        }
        flap += flapping * 2.0F;
        if (peckTicks > 0) {
            peckTicks--;
        }
        if (callTicks > 0) {
            callTicks--;
        }

        if (!level().isClientSide()) {
            long now = level().getGameTime();
            if (lastSwim == Long.MIN_VALUE || isInWater()) {
                lastSwim = now;
            }
            if (isAlive() && !isBaby() && --eggTime <= 0) {
                layEgg();
                // A Khaki Campbell lays half again as often.
                eggTime = Breeds.layingTime(this, nextEggTime(random));
            }
            if (isAlive() && !isBaby() && CallDucks.isCallDuck(this)) {
                CallDucks.tick(this); // keeping watch, and calling wild ducks in
            }
        }
    }

    /**
     * Lays its egg (or two, if it's happy): into a Duck House nearby if there's one with room, else on the ground. A duck
     * that hasn't had a swim today (unless it's a Muscovy), or is sick, lays nothing. Returns how many it laid.
     */
    public int layEgg() {
        if (!hadASwimToday() && !Breeds.needsNoSwim(this)) {
            return 0; // (a Muscovy lays without a swim)
        }
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0) {
            return 0;
        }
        playSound(SoundEvents.CHICKEN_EGG, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 0.9F);
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(Ducks.DUCK_EGG.get());
            FarmLedger.recordGoods(this, null, egg);
            if (!Ducks.layInHouse(this, egg)) {
                spawnAtLocation(egg);
            }
        }
        gameEvent(GameEvent.ENTITY_PLACE);
        return eggs;
    }

    /** Whether it has been in water within the last day. */
    public boolean hadASwimToday() {
        return lastSwim != Long.MIN_VALUE && level().getGameTime() - lastSwim <= SWIM_MEMORY;
    }

    /** Game ticks since its last swim. */
    public long ticksSinceSwim() {
        return lastSwim == Long.MIN_VALUE ? 0L : Math.max(0L, level().getGameTime() - lastSwim);
    }

    /** Sets when it last swam, in game time (for tests and commands). */
    public void setLastSwim(long gameTime) {
        lastSwim = gameTime;
    }

    // ---- pecking at bugs

    /** Dips its head to peck, for everyone watching. */
    public void peck() {
        level().broadcastEntityEvent(this, PECK_EVENT);
        peckTicks = PECK_TICKS;
    }

    /** Throws its head up and calls, for everyone watching (a call duck's alarm). */
    public void callOut() {
        level().broadcastEntityEvent(this, CALL_EVENT);
        callTicks = CALL_TICKS;
    }

    /** How far up its head is thrown in a call, from 0 to 1 and back, for drawing. */
    public float callAmount(float partialTick) {
        if (callTicks <= 0) {
            return 0.0F;
        }
        float t = (callTicks - partialTick) / CALL_TICKS;
        return Mth.sin(Mth.clamp(t, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == PECK_EVENT) {
            peckTicks = PECK_TICKS;
        } else if (id == CALL_EVENT) {
            callTicks = CALL_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far down its head is in a peck, from 0 (up) to 1 (down at the ground). */
    public float peckAmount(float partialTick) {
        if (peckTicks <= 0) {
            return 0.0F;
        }
        float progress = (PECK_TICKS - peckTicks + partialTick) / PECK_TICKS;
        return Mth.sin(Math.min(1.0F, progress) * Mth.PI);
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Ducks.FOOD);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        DuckEntity duckling = Ducks.ENTITY.get().create(level);
        if (duckling != null) {
            Variant variant = partner instanceof DuckEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            duckling.setVariant(variant);
        }
        return duckling;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        // Swamp ducks are mostly speckled brown; elsewhere mallards, with the odd farmyard white.
        boolean swamp = level.getBiome(blockPosition()).is(Tags.Biomes.IS_SWAMP);
        float roll = random.nextFloat();
        setVariant(swamp ? (roll < 0.6F ? Variant.BROWN : Variant.MALLARD)
                : roll < 0.5F ? Variant.MALLARD : roll < 0.8F ? Variant.BROWN : Variant.WHITE);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return Ducks.DUCK_AMBIENT.get();
    }

    /** A call duck calls twice as often: it's famous for it. */
    @Override
    public int getAmbientSoundInterval() {
        return CallDucks.isCallDuck(this) ? 80 : 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Ducks.DUCK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Ducks.DUCK_DEATH.get();
    }

    /** Ducklings peep; a call duck's voice is high and loud for so small a duck. */
    @Override
    public float getVoicePitch() {
        if (isBaby()) {
            return (random.nextFloat() - random.nextFloat()) * 0.2F + 1.6F;
        }
        return CallDucks.isCallDuck(this) ? (random.nextFloat() - random.nextFloat()) * 0.15F + 1.4F : super.getVoicePitch();
    }

    @Override
    protected float getSoundVolume() {
        return CallDucks.isCallDuck(this) ? 1.5F : super.getSoundVolume();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.15F, 0.9F);
    }

    @Override
    protected boolean isFlapping() {
        return flyDist > nextFlap;
    }

    @Override
    protected void onFlap() {
        nextFlap = flyDist + flapSpeed / 2.0F;
    }

    /** Like hens, ducks flutter down and take no fall damage. */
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
        if (lastSwim != Long.MIN_VALUE) {
            tag.putLong("LastSwim", lastSwim);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (Variant variant : Variant.values()) {
            if (variant.getSerializedName().equals(tag.getString("Variant"))) {
                setVariant(variant);
            }
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        lastSwim = tag.contains("LastSwim") ? tag.getLong("LastSwim") : Long.MIN_VALUE;
    }
}
