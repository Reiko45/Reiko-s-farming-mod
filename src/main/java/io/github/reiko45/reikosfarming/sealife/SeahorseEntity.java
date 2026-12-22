package io.github.reiko45.reikosfarming.sealife;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bucketable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A seahorse (see {@link SeaLife}): a hand's breadth of rings and spines, swimming upright on one little fin.
 *
 * <ul>
 *   <li>It holds on to weed, coral or a {@link SeahorseHotelBlock Seahorse Hotel} with its tail and sways there ({@link HoldGoal}).</li>
 *   <li>At dawn a pair dances, round and round one another ({@link DanceGoal}).</li>
 *   <li>Fed krill, or now and then after a dance at a hotel with room, a pair has a brood. It's the father who carries it, in the pouch
 *       on his belly, and lets the little ones out ({@code seahorseBroodTime}).</li>
 *   <li>A water bucket scoops one up.</li>
 * </ul>
 */
public class SeahorseEntity extends SeaAnimal implements Bucketable {
    /** How long a dance takes, in ticks. */
    public static final int DANCE_TIME = 200;
    /** How far it looks for something to hold on to, in blocks, and how long it holds on. */
    public static final int HOLD_SEARCH = 7;
    public static final int HOLD_TIME = 700;
    /** Little ones in a brood, at least and at most. */
    public static final int FEWEST = 2;
    public static final int MOST = 4;
    /** How near its hotel it keeps, in blocks. */
    public static final int RANGE = 12;

    private static final EntityDataAccessor<Byte> DATA_COLOUR = SynchedEntityData.defineId(SeahorseEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(SeahorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BROODING = SynchedEntityData.defineId(SeahorseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROM_BUCKET = SynchedEntityData.defineId(SeahorseEntity.class, EntityDataSerializers.BOOLEAN);

    /** The colours they come in. */
    public enum Colour {
        YELLOW("yellow"), ORANGE("orange"), PINK("pink"), VIOLET("violet"),
        /** Black and white rings: one in twenty. */
        ZEBRA("zebra");

        private final String name;

        Colour(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Colour byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : YELLOW;
        }

        public static Colour byName(String name) {
            for (Colour colour : values()) {
                if (colour.name.equals(name)) {
                    return colour;
                }
            }
            return YELLOW;
        }

        static Colour wild(RandomSource random) {
            return random.nextInt(20) == 0 ? ZEBRA : byId(random.nextInt(4));
        }
    }

    /** What it's doing: swimming, holding on to something, or dancing. */
    public enum Action {
        NONE, HOLDING, DANCING
    }

    /** The hotel it lives at, or null. */
    @Nullable
    private BlockPos home;
    private long broodUntil = NEVER;
    private Colour motherColour = Colour.YELLOW;
    private long lastDance = NEVER;
    @Nullable
    private SeahorseEntity partner;
    /** Not saved. */
    private int dances;

    public SeahorseEntity(EntityType<? extends SeahorseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.045)
                .add(Attributes.FOLLOW_RANGE, 12.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new FeedGoal(2));
        goalSelector.addGoal(3, new DanceGoal());
        goalSelector.addGoal(4, new HoldGoal());
        goalSelector.addGoal(5, new CruiseGoal(40) {
            @Nullable
            @Override
            protected Vec3 pick() {
                if (home != null && !home.closerToCenterThan(position(), RANGE)) {
                    return Vec3.atBottomCenterOf(home.above());
                }
                return pickSpot(getYRot(), 90.0F, 2.0, 6.0);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COLOUR, (byte) 0);
        builder.define(DATA_MALE, false);
        builder.define(DATA_BROODING, false);
        builder.define(DATA_FROM_BUCKET, false);
    }

    // --- What it is and what it's doing

    public Colour getColour() {
        return Colour.byId(entityData.get(DATA_COLOUR));
    }

    public void setColour(Colour colour) {
        entityData.set(DATA_COLOUR, (byte) colour.ordinal());
    }

    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Whether he has a brood in his pouch. */
    public boolean isBrooding() {
        return entityData.get(DATA_BROODING);
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos home) {
        this.home = home;
    }

    public int dances() {
        return dances;
    }

    @Override
    protected float turnRate() {
        return 9.0F;
    }

    @Override
    protected int hungerTime() {
        return 3000;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 24;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return kind == SeaBaitEntity.Kind.KRILL;
    }

    // --- Broods

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SeaLife.KRILL.get());
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isBrooding();
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof SeahorseEntity mate && mate.isMale() != isMale() && !mate.isBrooding();
    }

    /** She passes the eggs to him, and he carries them. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        if (mate instanceof SeahorseEntity other) {
            SeahorseEntity father = isMale() ? this : other;
            father.startBrood(father == this ? other : this);
        }
        finalizeSpawnChildFromBreeding(level, mate, null);
    }

    public void startBrood(SeahorseEntity mother) {
        entityData.set(DATA_BROODING, true);
        motherColour = mother.getColour();
        broodUntil = level().getGameTime() + SeaLife.seahorseBroodTime();
    }

    /** Out they come, one after another. Returns how many. */
    public int release(ServerLevel level) {
        int count = FEWEST + random.nextInt(MOST - FEWEST + 1);
        entityData.set(DATA_BROODING, false);
        broodUntil = NEVER;
        for (int i = 0; i < count; i++) {
            SeahorseEntity little = SeaLife.SEAHORSE.get().create(level);
            if (little == null) {
                return i;
            }
            little.setBaby(true);
            little.setMale(random.nextBoolean());
            little.setColour(random.nextInt(20) == 0 ? Colour.ZEBRA : random.nextBoolean() ? getColour() : motherColour);
            little.setTrusting(true);
            little.moveTo(getX() + (random.nextDouble() - 0.5) * 0.6, getY() + 0.2, getZ() + (random.nextDouble() - 0.5) * 0.6, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(little);
            if (home != null) {
                SeahorseHotelBlock.takeIn(level, home, little);
            }
        }
        level.sendParticles(ParticleTypes.BUBBLE, getX(), getY() + 0.3, getZ(), 20, 0.3, 0.3, 0.3, 0.05);
        playSound(SoundEvents.CHICKEN_EGG, 0.5F, 1.7F);
        return count;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return SeaLife.SEAHORSE.get().create(level);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (isBrooding() && level.getGameTime() >= broodUntil) {
            release(level);
        }
        if (tickCount % 100 == 0) {
            if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(SeaLife.HOTEL.get())) {
                home = null;
            }
            if (home == null && !isBaby()) {
                for (BlockPos hotel : Shores.blocksNear(level, SeaLife.HOTEL_POI.getKey(), blockPosition(), RANGE)) {
                    if (SeahorseHotelBlock.takeIn(level, hotel, this)) {
                        break;
                    }
                }
            }
        }
    }

    // --- Buckets

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return Bucketable.bucketMobPickup(player, hand, this).orElseGet(() -> super.mobInteract(player, hand));
    }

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
            tag.putString("Colour", getColour().getSerializedName());
            tag.putBoolean("Male", isMale());
            tag.putInt("Age", getAge());
            saveBrood(tag);
        });
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        Bucketable.loadDefaultDataFromBucketTag(this, tag);
        if (tag.contains("Colour")) {
            setColour(Colour.byName(tag.getString("Colour")));
            setMale(tag.getBoolean("Male"));
            setAge(tag.getInt("Age"));
            loadBrood(tag);
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(SeaLife.SEAHORSE_BUCKET.get());
    }

    @Override
    public SoundEvent getPickupSound() {
        return SoundEvents.BUCKET_FILL_FISH;
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || fromBucket() || home != null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return super.removeWhenFarAway(distanceToClosestPlayer) && !fromBucket() && home == null;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setColour(Colour.wild(level.getRandom()));
        // They turn up in pairs, one of each.
        setMale(groupData instanceof PairData pair ? pair.nextMale() : level.getRandom().nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData instanceof PairData ? groupData : new PairData(!isMale()));
    }

    /** What a group's next seahorse is. */
    static final class PairData extends AgeableMob.AgeableMobGroupData {
        private boolean male;

        PairData(boolean male) {
            super(false);
            this.male = male;
        }

        boolean nextMale() {
            male = !male;
            return !male;
        }
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TROPICAL_FISH_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TROPICAL_FISH_DEATH;
    }

    // --- Saving

    private void saveBrood(CompoundTag tag) {
        if (isBrooding()) {
            tag.putLong("BroodLeft", Math.max(0L, broodUntil - level().getGameTime()));
            tag.putString("MotherColour", motherColour.getSerializedName());
        }
    }

    private void loadBrood(CompoundTag tag) {
        boolean brooding = tag.contains("BroodLeft");
        entityData.set(DATA_BROODING, brooding);
        broodUntil = brooding ? level().getGameTime() + tag.getLong("BroodLeft") : NEVER;
        motherColour = Colour.byName(tag.getString("MotherColour"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Colour", getColour().getSerializedName());
        tag.putBoolean("Male", isMale());
        tag.putBoolean("FromBucket", fromBucket());
        saveBrood(tag);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
        if (lastDance != NEVER) {
            tag.putLong("LastDance", lastDance);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setColour(Colour.byName(tag.getString("Colour")));
        setMale(tag.getBoolean("Male"));
        setFromBucket(tag.getBoolean("FromBucket"));
        loadBrood(tag);
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        lastDance = tag.contains("LastDance") ? tag.getLong("LastDance") : NEVER;
    }

    // --- Goals

    /** Whether it could hold on to what's at {@code pos}: weed or coral ({@link SeaLife#HOLDS}), or a hotel, under water. */
    public boolean isHold(BlockPos pos) {
        return Shores.isWater(level(), pos) && level().getBlockState(pos).is(SeaLife.HOLDS);
    }

    /** It swims to some weed, or its hotel, wraps its tail round it and sways there. */
    private final class HoldGoal extends Goal {
        @Nullable
        private BlockPos hold;
        private Vec3 place = Vec3.ZERO;
        private int ticks;
        private int held;

        HoldGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || random.nextInt(reducedTickDelay(60)) != 0) {
                return false;
            }
            hold = home != null && isHold(home) && random.nextInt(3) != 0 ? home
                    : Shores.nearest(level(), blockPosition(), HOLD_SEARCH, 4, pos -> isHold(pos) && random.nextInt(3) == 0);
            return hold != null;
        }

        @Override
        public boolean canContinueToUse() {
            return hold != null && isHold(hold) && ticks < 400 && held < HOLD_TIME && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
            held = 0;
            if (hold != null) {
                double angle = random.nextInt(4) * Mth.HALF_PI + (random.nextDouble() - 0.5) * 0.5;
                double out = level().getBlockState(hold).is(SeaLife.HOTEL.get()) ? 0.62 : 0.3;
                place = Vec3.atBottomCenterOf(hold).add(Math.cos(angle) * out, 0.15 + random.nextDouble() * 0.4, Math.sin(angle) * out);
            }
        }

        @Override
        public void stop() {
            hold = null;
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (hold == null) {
                return;
            }
            if (position().distanceToSqr(place) > 0.06) {
                ticks++;
                swimTo(place, 1.0);
                if (held > 0 && position().distanceToSqr(place) > 0.6) {
                    setAction(Action.NONE);
                }
                return;
            }
            held++;
            setDeltaMovement(getDeltaMovement().scale(0.5));
            if (getAction() != Action.HOLDING) {
                setAction(Action.HOLDING);
            }
        }
    }

    /** At first light it finds its partner, and round they go. */
    private final class DanceGoal extends Goal {
        private int ticks;
        /** Ticks it's still rising, to get over something between it and its partner. */
        private int rising;
        private Vec3 middle = Vec3.ZERO;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isFree() {
            return !isBaby() && !isBrooding() && isInWater() && partner == null && !hasDancedToday();
        }

        @Override
        public boolean canUse() {
            if (partner != null) {
                return partner.isAlive();
            }
            if ((tickCount + getId()) % 20 > 1 || !SeaLife.isDawn(level()) || !isFree()) {
                return false;
            }
            SeahorseEntity other = nearest(SeahorseEntity.class, 10.0,
                    found -> found.isMale() != isMale() && !found.isBaby() && !found.isBrooding() && found.partner == null && found.isInWater() && !found.hasDancedToday());
            if (other == null) {
                return false;
            }
            partner = other;
            other.partner = SeahorseEntity.this;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return partner != null && partner.isAlive() && ticks < DANCE_TIME * 3 && isInWater();
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            partner = null;
            setAction(Action.NONE);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (partner == null) {
                return;
            }
            if (getAction() != Action.DANCING) {
                if (horizontalCollision) {
                    rising = 25; // their hotel's in the way, as often as not
                }
                swimTo(partner.position().add(0.0, rising-- > 0 ? 1.5 : 0.0, 0.0), 1.4);
                if (distanceToSqr(partner) < 1.4) {
                    setAction(Action.DANCING);
                    middle = position().lerp(partner.position(), 0.5);
                    ticks = 0;
                }
                ticks++;
                return;
            }
            ticks++;
            // Opposite one another, round and round, a little higher with each turn.
            double angle = ticks * 0.09 + (isMale() ? Math.PI : 0.0);
            Vec3 at = middle.add(Math.cos(angle) * 0.45, Mth.sin(ticks * 0.06F) * 0.25, Math.sin(angle) * 0.45);
            setDeltaMovement(at.subtract(position()).scale(0.3));
            Vec3 to = partner.position().subtract(position());
            float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 20.0F));
            yBodyRot = yHeadRot = getYRot();
            if (level() instanceof ServerLevel level && ticks % 30 == 0) {
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + 0.7, getZ(), 1, 0.1, 0.1, 0.1, 0.0);
            }
            if (ticks >= DANCE_TIME) {
                endDance();
            }
        }

        private void endDance() {
            lastDance = danceDay();
            dances++;
            // Settled at a hotel with room for little ones, a dance may lead to a brood.
            if (isMale() && partner != null && home != null && level() instanceof ServerLevel level
                    && SeahorseHotelBlock.residents(level, home).size() + FEWEST <= SeahorseHotelBlock.ROOM
                    && random.nextDouble() < SeaLife.seahorseBroodChance()) {
                startBrood(partner);
            }
            partner = null;
        }
    }

    private boolean hasDancedToday() {
        return lastDance != NEVER && lastDance == danceDay();
    }

    /** Which day it is, counting from before dawn. */
    private long danceDay() {
        return (level().getDayTime() + 6000L) / 24000L;
    }
}
