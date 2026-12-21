package io.github.reiko45.reikosfarming.ox;

import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.plough.HorseImplementEntity;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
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
import net.minecraft.world.entity.ai.goal.FloatGoal;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An ox: a big, deep-bodied steer trained to work, with long pale horns sweeping out and up, a heavy dewlap under its throat, a
 * rope halter on its head, and a wooden yoke on its neck while it pulls. It eats wheat and hay; it doesn't breed.
 *
 * <ul>
 *   <li>Its coat comes from the calf it was trained from ({@link Coat#ofBreed}): red, black, pied, fawn, white, or the brown and
 *       white of a common cow.</li>
 *   <li>It learns to work by walking on a lead ({@link #train}): each second it walks along with a player leading it counts,
 *       two for a calf, until it has {@code oxTrainingTime}. Right-click it with an Ox Halter to see how far along it is.</li>
 *   <li>Trained and grown, it pulls (see {@link Oxen}): slow and steady, and stronger than a horse.</li>
 * </ul>
 */
public class OxEntity extends Animal {
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(OxEntity.class, EntityDataSerializers.INT);
    /** How far along its training is, 0 to 100, for the client. */
    private static final EntityDataAccessor<Integer> DATA_TRAINED = SynchedEntityData.defineId(OxEntity.class, EntityDataSerializers.INT);
    /** Whether it's pulling something (a wagon, a tool or a sweep), so its yoke shows. */
    private static final EntityDataAccessor<Boolean> DATA_WORKING = SynchedEntityData.defineId(OxEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far it must walk in a second, on a lead, for the second to count towards its training. */
    public static final double TRAINING_STRIDE = 0.5;
    /** How much deeper an ox's voice is than a cow's. */
    private static final float VOICE = 0.75F;

    /** Its coat, from the breed of the calf it was trained from. */
    public enum Coat {
        /** A common cow's brown and white. */
        BROWN("brown"),
        /** Deep red, like a Devon or a Hereford: the old ox colour. */
        RED("red"),
        BLACK("black"),
        /** Black and white, like a Holstein. */
        PIED("pied"),
        /** Soft fawn, like a Jersey. */
        FAWN("fawn"),
        /** Creamy white, like a Charolais. */
        WHITE("white");

        private final String name;

        Coat(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Coat byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : BROWN;
        }

        public static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return BROWN;
        }

        /** The coat an ox trained from a calf of {@code breed} has: its breed's colour, or brown and white. */
        public static Coat ofBreed(AnimalBreed breed) {
            return switch (breed) {
                case HOLSTEIN -> PIED;
                case JERSEY -> FAWN;
                case ANGUS, WAGYU -> BLACK;
                case HEREFORD, HIGHLAND, LIMOUSIN -> RED;
                case CHAROLAIS, BRAHMAN, NELORE -> WHITE;
                case GIR, ANKOLE_WATUSI -> RED;
                default -> BROWN;
            };
        }
    }

    /** Seconds it has walked on a lead, learning to work. */
    private int training;
    /** Where it was a second ago, to tell whether it walked. */
    @Nullable
    private Vec3 lastPos;

    public OxEntity(EntityType<? extends OxEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.15)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.FOLLOW_RANGE, 10.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.4));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, stack -> stack.is(Oxen.FOOD), false));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_TRAINED, 0);
        builder.define(DATA_WORKING, false);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Oxen.FOOD);
    }

    /** Oxen don't breed: each is a calf trained up. Feeding one only fills it up (or a calf grows on). */
    @Override
    public boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return null;
    }

    // --- Its coat

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // --- Training

    /** Seconds it has walked on a lead so far. */
    public int training() {
        return training;
    }

    /** Sets how many seconds it has walked on a lead, up to what it needs. */
    public void setTraining(int seconds) {
        training = Math.max(0, Math.min(seconds, Oxen.trainingTime()));
        entityData.set(DATA_TRAINED, trainingPercentFor(training));
    }

    /** Trains it fully. */
    public void finishTraining() {
        setTraining(Oxen.trainingTime());
    }

    /** Whether it's trained to work (it must be grown, too, to pull). Works on the client too. */
    public boolean isTrained() {
        return level().isClientSide() ? entityData.get(DATA_TRAINED) >= 100 : training >= Oxen.trainingTime();
    }

    /** How far along its training is, 0 to 100. */
    public int trainingPercent() {
        return level().isClientSide() ? entityData.get(DATA_TRAINED) : trainingPercentFor(training);
    }

    private static int trainingPercentFor(int seconds) {
        int time = Oxen.trainingTime();
        return seconds >= time ? 100 : Math.min(99, seconds * 100 / time);
    }

    /**
     * A second of its training: if a player is leading it on a lead and it walked at least {@value #TRAINING_STRIDE} blocks since
     * the last second, it learns a second's worth (a calf two). The player hears how it's coming on at each quarter, and when it's
     * trained. Returns whether it learned anything.
     */
    public boolean train() {
        Vec3 now = position();
        Vec3 before = lastPos;
        lastPos = now;
        if (isTrained() || before == null || !(getLeashHolder() instanceof Player leader)) {
            return false;
        }
        double dx = now.x - before.x;
        double dz = now.z - before.z;
        if (dx * dx + dz * dz < TRAINING_STRIDE * TRAINING_STRIDE) {
            return false;
        }
        int was = trainingPercent();
        setTraining(training + (isBaby() ? 2 : 1));
        int is = trainingPercent();
        if (isTrained()) {
            leader.displayClientMessage(Component.translatable("entity.reikosfarming.ox.trained", getName()), true);
            playSound(SoundEvents.COW_AMBIENT, 1.2F, getVoicePitch());
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + getBbHeight(), getZ(), 8, 0.4, 0.3, 0.4, 0.0);
            }
        } else if (is / 25 > was / 25) {
            leader.displayClientMessage(Component.translatable("entity.reikosfarming.ox.learning", getName(), is), true);
        }
        return true;
    }

    // --- Work

    /** Whether it's pulling something: a Farm Wagon, a horse-drawn tool or a Mill Sweep. Works on the client too. */
    public boolean isWorking() {
        return entityData.get(DATA_WORKING);
    }

    private void updateWorking() {
        boolean working = FarmWagonEntity.of(this) != null || HorseImplementEntity.pulledBy(this) != null || MillSweeps.isHitched(this);
        if (working != isWorking()) {
            entityData.set(DATA_WORKING, working);
        }
    }

    // --- Right-clicking

    /** An Ox Halter on an ox tells how far its training has come. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof OxHalterItem) {
            if (!level().isClientSide()) {
                player.displayClientMessage(status(), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** How it's doing as a working ox: trained, or how far along. */
    public Component status() {
        if (isTrained()) {
            return Component.translatable(isBaby() ? "entity.reikosfarming.ox.status.trained_calf" : "entity.reikosfarming.ox.status.trained",
                    getName());
        }
        return Component.translatable("entity.reikosfarming.ox.status.training", getName(), trainingPercent());
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if ((tickCount + getId()) % 20 == 0) {
            train();
        }
        if ((tickCount + getId()) % 10 == 0) {
            updateWorking();
        }
    }

    // --- Sounds: a cow's, deeper

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.COW_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COW_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COW_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.COW_STEP, 0.2F, 0.8F);
    }

    @Override
    protected float getSoundVolume() {
        return 1.1F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * VOICE;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    // --- Being spawned

    /**
     * One from a spawn egg or a command is ready to work: trained, in a coat picked at random (mostly red, the old ox colour). One
     * trained from a calf is made by {@link Oxen#halter} instead.
     */
    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        setCoat(randomCoat(random));
        finishTraining();
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    private static Coat randomCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 4 ? Coat.RED : roll < 6 ? Coat.BROWN : roll < 7 ? Coat.BLACK : roll < 8 ? Coat.PIED : roll < 9 ? Coat.FAWN : Coat.WHITE;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        tag.putInt("Training", training);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Coat")) {
            setCoat(Coat.byName(tag.getString("Coat")));
        }
        setTraining(tag.getInt("Training"));
    }

    /** It's drawn a little beyond its box: its long horns. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(0.5, 0.25, 0.5);
    }
}
