package io.github.reiko45.reikosfarming.capybara;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A capybara: the biggest cavy there is, barrel-bodied and blunt-nosed, unhurried, and at home in the water. See
 * {@link Capybaras}.
 *
 * <ul>
 *   <li>It swims well and doesn't mind walking into water; once a day or so it goes looking for some to soak in
 *       ({@link CapybaraSoakGoal}), and sits in it a while. Hurt, it makes for the water.</li>
 *   <li>It often sits down to rest ({@link CapybaraRestGoal}). Pet it (an empty hand) and it flops onto its side to be
 *       scratched, purring.</li>
 *   <li>Grown and out of the water, it has room on its back for {@value #MAX_RIDERS} small animals ({@link RideCapybaraGoal}).
 *       They hop off when their ride is over, or when it goes into the water.</li>
 * </ul>
 */
public class CapybaraEntity extends Animal {
    /** How many small animals fit on its back. */
    public static final int MAX_RIDERS = 2;
    /** How long a rest lasts at the least, in ticks, and how much longer it may. */
    public static final int REST_TIME = 600;
    /** How long a flop on its side for a scratch lasts, in ticks. */
    public static final int FLOP_TIME = 200;
    /** How long after a soak before it goes looking for water again, in ticks. */
    public static final int SOAK_INTERVAL = 6000;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(CapybaraEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_REST = SynchedEntityData.defineId(CapybaraEntity.class, EntityDataSerializers.BYTE);

    /** A capybara's coat. */
    public enum Coat {
        /** The usual warm brown. */
        BROWN("brown"),
        /** A redder, ginger brown. */
        RUSSET("russet"),
        /** A dark, smoky brown. */
        DARK("dark");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            Coat[] coats = values();
            return id >= 0 && id < coats.length ? coats[id] : BROWN;
        }

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return BROWN;
        }

        /** A wild capybara's coat: mostly brown, then russet, now and then dark. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(100);
            return roll < 60 ? BROWN : roll < 88 ? RUSSET : DARK;
        }
    }

    /** How it's resting: not at all, sitting, or flopped onto its side for a scratch. */
    public enum Rest {
        NONE,
        SIT,
        FLOP;

        static Rest byId(int id) {
            Rest[] rests = values();
            return id >= 0 && id < rests.length ? rests[id] : NONE;
        }
    }

    /** Ticks of rest it has left; set by petting, or by the rest goal. Not saved. */
    private int restTicks;
    /** Whether its rest goal is running, and how many more ticks a rest waits for it to start before it's called off. */
    private boolean restGoalRunning;
    private int restWaiting;
    /** Ticks left of a flop for a scratch, before it sits up for the rest of its rest. */
    private int flopTicks;
    private long lastSoak = Long.MIN_VALUE;
    private long lastPetted = Long.MIN_VALUE;
    /** When each small animal riding on its back will hop off. Not saved: one that rode through a reload gets a fresh ride. */
    private final Map<UUID, Long> rideUntil = new HashMap<>();

    public CapybaraEntity(EntityType<? extends CapybaraEntity> type, Level level) {
        super(type, level);
        // At home in the water: it walks (and swims) through it as happily as over grass.
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.5) {
            /** Hurt, a capybara makes for the water if there's any near, and anywhere away if not. */
            @Override
            public boolean canUse() {
                if (!shouldPanic()) {
                    return false;
                }
                BlockPos water = lookForWater(mob.level(), mob, 8);
                if (water != null) {
                    posX = water.getX();
                    posY = water.getY();
                    posZ = water.getZ();
                    return true;
                }
                return findRandomPosition();
            }
        });
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> stack.is(Capybaras.FOOD), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new CapybaraSoakGoal(this));
        goalSelector.addGoal(6, new CapybaraRestGoal(this));
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.9));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_REST, (byte) Rest.NONE.ordinal());
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // ---- resting

    public Rest getRest() {
        return Rest.byId(entityData.get(DATA_REST));
    }

    public boolean isResting() {
        return getRest() != Rest.NONE;
    }

    /** Ticks of rest it has left. */
    public int restTicks() {
        return restTicks;
    }

    /**
     * It sits down (or flops over) for {@code ticks} ticks, or as long as it was already going to. Its rest goal keeps it still;
     * if that can't start soon (it's busy following someone's food, say), the rest is called off.
     */
    public void startRest(Rest rest, int ticks) {
        restTicks = Math.max(restTicks, ticks);
        restWaiting = 10;
        entityData.set(DATA_REST, (byte) rest.ordinal());
        getNavigation().stop();
    }

    /** It gets up. */
    public void stopRest() {
        restTicks = 0;
        flopTicks = 0;
        entityData.set(DATA_REST, (byte) Rest.NONE.ordinal());
    }

    /** Its rest goal tells it when it starts and stops. */
    void setRestGoalRunning(boolean running) {
        restGoalRunning = running;
    }

    /** One tick of rest gone. Returns whether there's rest left. */
    boolean tickRest() {
        if (restTicks > 0) {
            restTicks--;
        }
        if (flopTicks > 0 && --flopTicks == 0 && getRest() == Rest.FLOP) {
            entityData.set(DATA_REST, (byte) Rest.SIT.ordinal()); // the scratch over, it sits up a while
        }
        return restTicks > 0;
    }

    // ---- soaking

    /** Whether it's in water deep enough to soak in. */
    public boolean isSoaking() {
        return isInWater() && getFluidHeight(FluidTags.WATER) > 0.2;
    }

    /** Whether it had a soak in the last day. */
    public boolean soakedToday() {
        return lastSoak != Long.MIN_VALUE && level().getGameTime() - lastSoak < AnimalCare.DAY;
    }

    /** Whether it had a soak lately enough not to go looking for water again yet. */
    public boolean soakedLately() {
        return lastSoak != Long.MIN_VALUE && level().getGameTime() - lastSoak < SOAK_INTERVAL;
    }

    /** For game tests: when it last soaked. */
    public void setLastSoak(long time) {
        lastSoak = time;
    }

    // ---- petting

    /** Whether someone has scratched it in the last day. */
    public boolean pettedToday() {
        return lastPetted != Long.MIN_VALUE && level().getGameTime() - lastPetted < AnimalCare.DAY;
    }

    /** Scratched: it flops onto its side and purrs, happier for the day. */
    public void pet(Player player) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        lastPetted = level.getGameTime();
        startRest(Rest.FLOP, FLOP_TIME + REST_TIME / 2);
        flopTicks = FLOP_TIME;
        playSound(Capybaras.PURR.get(), 1.0F, 0.9F + random.nextFloat() * 0.15F);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() * 0.8, getZ(), 3, 0.3, 0.15, 0.3, 0.0);
        getLookControl().setLookAt(player, 30.0F, 30.0F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player.getItemInHand(hand).isEmpty() && !player.isSecondaryUseActive()) {
            pet(player);
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    // ---- riders

    /** Whether {@code rider} may climb up: it's one of the small animals, there's room, and this capybara is grown, dry and calm. */
    public boolean hasRoomFor(Entity rider) {
        return Capybaras.riders() && rider.getType().is(Capybaras.RIDERS) && !isBaby() && !isInWater() && isAlive()
                && getPassengers().size() < MAX_RIDERS && !hasPassenger(rider) && hurtTime == 0 && invulnerableTime == 0;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return hasRoomFor(passenger);
    }

    /** It goes where it likes: a chicken on its back doesn't steer it. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** One rider sits on its shoulders, the other further back; both sit lower when it lies down. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float partialTick) {
        int index = Math.max(0, getPassengers().indexOf(passenger));
        float height = switch (getRest()) {
            case SIT -> 0.72F;
            case FLOP -> 0.55F;
            case NONE -> 0.88F;
        };
        float back = index == 0 ? 0.08F : -0.32F;
        return new Vec3(0.0, dimensions.height() * height, back * dimensions.width() / 0.95F).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    /** A small animal settles on its back for a ride of about {@code capybaraRideTime} ticks. */
    public void welcome(Entity rider) {
        int time = Capybaras.rideTime();
        rideUntil.put(rider.getUUID(), level().getGameTime() + time / 2 + random.nextInt(Math.max(1, time)));
    }

    /** When {@code rider}'s ride is over, or {@link Long#MAX_VALUE} if it isn't riding here. */
    public long rideEnds(Entity rider) {
        return rideUntil.getOrDefault(rider.getUUID(), Long.MAX_VALUE);
    }

    /** Riders whose ride is over hop off, and all of them when it goes into the water or gets hurt (in the last second). */
    private void tickRiders() {
        List<Entity> riders = getPassengers();
        if (riders.isEmpty()) {
            rideUntil.clear();
            return;
        }
        long now = level().getGameTime();
        boolean shake = isInWater() || hurtTime > 0 || invulnerableTime > 0 || isBaby() || !Capybaras.riders();
        for (Entity rider : riders) {
            if (!rideUntil.containsKey(rider.getUUID())) {
                welcome(rider);
            }
            if (shake || now >= rideUntil.get(rider.getUUID())) {
                rider.stopRiding();
                rideUntil.remove(rider.getUUID());
            }
        }
    }

    // ---- ticking

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (isSoaking()) {
            lastSoak = level().getGameTime();
        }
        if (isResting() && !restGoalRunning && --restWaiting <= 0) {
            stopRest();
        }
        if ((tickCount + getId()) % 10 == 0) {
            tickRiders();
        }
    }

    /** Swimming comes easily to it: the water slows it less than most. */
    @Override
    protected float getWaterSlowDown() {
        return 0.9F;
    }

    // ---- breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Capybaras.FOOD);
    }

    /** A pup takes after one of its parents (now and then neither). */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CapybaraEntity pup = Capybaras.ENTITY.get().create(level);
        if (pup != null) {
            Coat other = otherParent instanceof CapybaraEntity capybara ? capybara.getCoat() : getCoat();
            pup.setCoat(random.nextInt(10) == 0 ? Coat.wild(random) : random.nextBoolean() ? getCoat() : other);
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** For its spawn rules: whether it's light enough here for an animal to spawn. */
    static boolean isBrightEnough(BlockAndTintGetter level, BlockPos pos) {
        return isBrightEnoughToSpawn(level, pos);
    }

    // ---- the rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return Capybaras.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Capybaras.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Capybaras.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (lastSoak != Long.MIN_VALUE) {
            tag.putLong("LastSoak", lastSoak);
        }
        if (lastPetted != Long.MIN_VALUE) {
            tag.putLong("LastPetted", lastPetted);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        lastSoak = tag.contains("LastSoak") ? tag.getLong("LastSoak") : Long.MIN_VALUE;
        lastPetted = tag.contains("LastPetted") ? tag.getLong("LastPetted") : Long.MIN_VALUE;
    }
}
