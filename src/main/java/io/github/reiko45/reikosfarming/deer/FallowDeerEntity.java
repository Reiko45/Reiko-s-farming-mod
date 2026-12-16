package io.github.reiko45.reikosfarming.deer;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.gamefence.FenceLeaper;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.Vec3;

/**
 * A fallow deer: slender and dappled, with a long black-striped tail and a white rump. Bucks carry broad, palm-shaped antlers;
 * does don't. See {@link Deer} for the deer farm as a whole.
 *
 * <ul>
 *   <li>A wild deer is skittish: it runs from anyone who comes near without an apple, a carrot or berries in hand, and leaps an
 *       ordinary fence to get away. Fed by hand, now and then ({@code deerTameChance}) one trusts you for good. Deer that are
 *       born to tame parents, or come from a spawn egg, are tame already. Only tame deer breed.</li>
 *   <li>A grown buck's antlers grow in velvet for the first part of his year, are hard for most of it, and come off at the end:
 *       two Shed Antlers drop, and soon the velvet starts again. While he's sick his velvet doesn't grow.</li>
 *   <li>Spooked or unhappy, a deer leaps an ordinary fence: it needs a Game Fence.</li>
 *   <li>Like other farm animals it gets hungry, has moods and can fall sick ({@link AnimalCare}).</li>
 * </ul>
 */
public class FallowDeerEntity extends Animal {
    private static final EntityDimensions FAWN_DIMENSIONS = EntityDimensions.scalable(0.45F, 0.85F).withEyeHeight(0.75F);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(FallowDeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_BUCK = SynchedEntityData.defineId(FallowDeerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ANTLERS = SynchedEntityData.defineId(FallowDeerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(FallowDeerEntity.class, EntityDataSerializers.BOOLEAN);
    /** How far off a wild deer notices someone coming. */
    public static final float SHY_DISTANCE = 10.0F;
    /** What share of a buck's year he spends bare-headed after shedding, in velvet, and in hard antler. */
    public static final double BARE_SHARE = 0.1;
    public static final double VELVET_SHARE = 0.3;
    public static final double HARD_SHARE = 0.6;
    /** How many Shed Antlers a buck drops at the end of his year. */
    public static final int ANTLERS_SHED = 2;

    /** Its coat. */
    public enum Variant {
        COMMON("common"),
        MENIL("menil"),
        BLACK("black"),
        WHITE("white");

        private final String name;

        Variant(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Variant byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : COMMON;
        }

        public static Variant byName(String name) {
            for (Variant variant : values()) {
                if (variant.name.equals(name)) {
                    return variant;
                }
            }
            return COMMON;
        }
    }

    /** What a buck has on his head. */
    public enum Antlers {
        /** Nothing: a doe, a fawn, or a buck who has just shed. */
        NONE,
        /** Growing, in soft velvet. */
        VELVET,
        /** Full grown and hard. */
        HARD;

        static Antlers byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    /** Whether it's used to people: tamed by hand, born tame, or from a spawn egg. Wild ones run off. */
    private boolean tame;
    /** Ticks until a grown buck's antlers move on to the next part of his year. */
    public long antlerTime;
    private final FenceLeaper leaper = new FenceLeaper(this);

    public FallowDeerEntity(EntityType<? extends FallowDeerEntity> type, Level level) {
        super(type, level);
        this.antlerTime = (long) (Deer.antlerYear() * BARE_SHARE);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FenceLeapGoal(this, this::fenceLeaper, this::scaredOf));
        goalSelector.addGoal(2, new PanicGoal(this, 1.9));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, SHY_DISTANCE, 1.3, 1.8, this::scares));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, stack -> stack.is(Deer.FOOD), false));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    /** Whether a wild deer runs from {@code entity}: someone who isn't holding food for it (or flying round in creative). */
    public boolean scares(LivingEntity entity) {
        return !tame && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(entity) && !(entity instanceof Player player && holdsFood(player));
    }

    private static boolean holdsFood(Player player) {
        return player.getMainHandItem().is(Deer.FOOD) || player.getOffhandItem().is(Deer.FOOD);
    }

    /** Where the nearest person scaring this wild deer is, or null if nobody is. */
    @Nullable
    private Vec3 scaredOf() {
        if (tame) {
            return null;
        }
        Player player = level().getNearestPlayer(this, SHY_DISTANCE);
        return player != null && scares(player) ? player.position() : null;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, Variant.COMMON.ordinal());
        builder.define(DATA_BUCK, false);
        builder.define(DATA_ANTLERS, Antlers.NONE.ordinal());
        builder.define(DATA_LEAPING, false);
    }

    /** Whether it's in the air over a fence right now (synced, for its pose). */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    public Variant getVariant() {
        return Variant.byId(entityData.get(DATA_VARIANT));
    }

    public void setVariant(Variant variant) {
        entityData.set(DATA_VARIANT, variant.ordinal());
    }

    /** Whether it's a buck, who grows antlers; a doe doesn't. */
    public boolean isBuck() {
        return entityData.get(DATA_BUCK);
    }

    public void setBuck(boolean buck) {
        entityData.set(DATA_BUCK, buck);
        if (!buck) {
            setAntlers(Antlers.NONE);
        }
    }

    /** What a buck has on his head right now. */
    public Antlers getAntlers() {
        return Antlers.byId(entityData.get(DATA_ANTLERS));
    }

    public void setAntlers(Antlers antlers) {
        entityData.set(DATA_ANTLERS, antlers.ordinal());
    }

    /** Whether it's tame: it doesn't run off, and can breed. */
    public boolean isTame() {
        return tame;
    }

    public void setTame(boolean tame) {
        this.tame = tame;
    }

    /** What it uses to bound over fences. */
    public FenceLeaper fenceLeaper() {
        return leaper;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? FAWN_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        leaper.tick();
        entityData.set(DATA_LEAPING, leaper.isLeaping());
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && isAlive() && isBuck() && !isBaby()) {
            // A sick buck's velvet stops growing.
            if (getAntlers() != Antlers.VELVET || !AnimalCare.isSick(this)) {
                antlerTime--;
            }
            if (antlerTime <= 0) {
                nextAntlers();
            }
        }
    }

    /**
     * Moves a grown buck on to the next part of his year: bare to velvet, velvet to hard, and hard antlers shed (two Shed
     * Antlers drop) to bare again. Returns how many antlers he shed.
     */
    public int nextAntlers() {
        long year = Deer.antlerYear();
        int shed = 0;
        switch (getAntlers()) {
            case NONE -> {
                setAntlers(Antlers.VELVET);
                antlerTime = (long) (year * VELVET_SHARE);
            }
            case VELVET -> {
                setAntlers(Antlers.HARD);
                antlerTime = (long) (year * HARD_SHARE);
            }
            case HARD -> {
                setAntlers(Antlers.NONE);
                antlerTime = (long) (year * BARE_SHARE);
                ItemStack antlers = new ItemStack(Deer.SHED_ANTLER.get(), ANTLERS_SHED);
                FarmLedger.recordGoods(this, null, antlers);
                spawnAtLocation(antlers, 1.2F);
                playSound(SoundEvents.SKELETON_STEP, 1.0F, 0.6F);
                shed = ANTLERS_SHED;
            }
        }
        return shed;
    }

    // ---- taming

    /**
     * Food wins a wild deer over, now and then ({@code deerTameChance}): hearts when it does, a puff of smoke when it takes the
     * food and keeps its distance. A tame deer is fed and bred as usual.
     */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!tame && isFood(stack)) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                boolean won = random.nextDouble() < Deer.tameChance();
                if (won) {
                    setTame(true);
                }
                level().broadcastEntityEvent(this, won ? (byte) 7 : (byte) 6);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** Hearts when it's won over (event 7), smoke when it isn't yet (event 6), as for wolves. */
    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7 || id == 6) {
            ParticleOptions particle = id == 7 ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 6; i++) {
                level().addParticle(particle, getRandomX(0.8), getRandomY() + 0.4, getRandomZ(0.8),
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Deer.FOOD);
    }

    /** Only tame deer settle down to breed. */
    @Override
    public boolean canFallInLove() {
        return tame && super.canFallInLove();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        FallowDeerEntity fawn = Deer.ENTITY.get().create(level);
        if (fawn != null) {
            Variant variant = partner instanceof FallowDeerEntity other && random.nextBoolean() ? other.getVariant() : getVariant();
            // Now and then a white fawn is born to coloured parents.
            fawn.setVariant(random.nextInt(20) == 0 ? Variant.WHITE : variant);
            fawn.setBuck(random.nextBoolean());
            fawn.setTame(true);
        }
        return fawn;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, net.minecraft.world.DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        float roll = random.nextFloat();
        setVariant(roll < 0.6F ? Variant.COMMON : roll < 0.8F ? Variant.MENIL : roll < 0.95F ? Variant.BLACK : Variant.WHITE);
        setBuck(random.nextBoolean());
        // Deer out in the wild are skittish; any other way a deer comes about (born, a spawn egg, a command), it's tame.
        setTame(spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION);
        if (isBuck()) {
            // A buck met in the wild is somewhere in his year.
            long year = Deer.antlerYear();
            double into = random.nextDouble();
            if (into < BARE_SHARE) {
                setAntlers(Antlers.NONE);
                antlerTime = (long) (year * (BARE_SHARE - into)) + 1;
            } else if (into < BARE_SHARE + VELVET_SHARE) {
                setAntlers(Antlers.VELVET);
                antlerTime = (long) (year * (BARE_SHARE + VELVET_SHARE - into)) + 1;
            } else {
                setAntlers(Antlers.HARD);
                antlerTime = (long) (year * (1.0 - into)) + 1;
            }
        }
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** A buck in hard antler groans now and then; otherwise, a soft bleat. */
    @Override
    protected SoundEvent getAmbientSound() {
        if (!isBaby() && isBuck() && getAntlers() == Antlers.HARD && random.nextInt(3) == 0) {
            return Deer.DEER_GROAN.get();
        }
        return Deer.DEER_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Deer.DEER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Deer.DEER_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.4F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.15F, 1.2F);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Variant", getVariant().getSerializedName());
        tag.putBoolean("Buck", isBuck());
        tag.putInt("Antlers", getAntlers().ordinal());
        tag.putLong("AntlerTime", antlerTime);
        tag.putBoolean("Tame", tame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Variant")) {
            setVariant(Variant.byName(tag.getString("Variant")));
        }
        setBuck(tag.getBoolean("Buck"));
        setAntlers(isBuck() ? Antlers.byId(tag.getInt("Antlers")) : Antlers.NONE);
        if (tag.contains("AntlerTime")) {
            antlerTime = tag.getLong("AntlerTime");
        }
        tame = tag.getBoolean("Tame");
    }
}
