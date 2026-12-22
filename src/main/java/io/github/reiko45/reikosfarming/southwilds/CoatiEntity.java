package io.github.reiko45.reikosfarming.southwilds;

import io.github.reiko45.reikosfarming.asianforest.AsianForests;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.rainforest.PestGoal;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A coati, the raccoon's long-nosed cousin: it goes about in a band with its ringed tail straight up in the air, and pokes its nose into
 * everything. See {@link SouthWilds}.
 *
 * <ul>
 *   <li>It noses about in the earth, and digs ({@link NoseGoal}). A tame one finds you something now and then ({@code coatiDigTime}).</li>
 *   <li>It eats insects: a tame one goes over the crops within {@code coatiPestRadius} blocks and has the pests off them.</li>
 *   <li>Give it mint and it rubs that into its fur, tail and all. For {@value #MINTY_TIME} ticks no tick comes near it, or any animal
 *       within {@value #MINTY_RANGE} blocks of it.</li>
 *   <li>It sleeps up a tree, and that's where it goes when it's scared.</li>
 * </ul>
 */
public class CoatiEntity extends ClimbingAnimal {
    public static final List<String> COATS = List.of("russet", "brown", "white_nosed");
    /** How close a stranger may come, and anything it's afraid of, in blocks. */
    public static final double STRANGER_RANGE = 5.0;
    public static final double THREAT_RANGE = 9.0;
    /** How far a band spreads, and how near one that has strayed comes back, in blocks. */
    private static final double BAND_SPREAD = 8.0;
    private static final double BAND_CLOSE = 3.5;
    private static final double BAND_SEARCH = 24.0;
    /** How long it's at a hole, and how long it smells of mint, in ticks; and how far off that helps, in blocks. */
    public static final int DIG_TIME = 80;
    public static final int MINTY_TIME = 24000;
    public static final double MINTY_RANGE = 8.0;

    /** What it's doing. */
    public enum Action {
        NONE, DIGGING, RUBBING
    }

    private static final EntityDataAccessor<Byte> DATA_COAT = SynchedEntityData.defineId(CoatiEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(CoatiEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_MINTY = SynchedEntityData.defineId(CoatiEntity.class, EntityDataSerializers.BOOLEAN);

    /** The band it's spawned with shares a coat. */
    private static final class BandData extends AgeableMob.AgeableMobGroupData {
        private final String coat;

        BandData(String coat) {
            super(0.3F);
            this.coat = coat;
        }
    }

    private int alarm;
    private long nextFind;
    private long mintyUntil;
    private int rubTicks;
    /** Holes it has dug, things it has found in them, and crops it has seen to. Not saved. */
    private int holes;
    private int finds;
    private int cropsCleaned;
    /** Client side: how far down its nose is in the earth, how far sat down it is, and how far into rubbing its tail. */
    private float dig;
    private float oldDig;
    private float sat;
    private float oldSat;
    private float rub;
    private float oldRub;

    public CoatiEntity(EntityType<? extends CoatiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeUpGoal());
        goalSelector.addGoal(2, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(3, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(4, new RubGoal());
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new PestGoal(this, SouthWilds::coatiPestRadius, () -> isTame() && !isBaby() && isFree() && !level().isNight(),
                () -> setAction(Action.DIGGING), this::cleanedCrop));
        goalSelector.addGoal(8, new FollowOwnerGoal(this, 1.2, 12.0F, 4.0F));
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(10, new KeepWithBandGoal());
        goalSelector.addGoal(11, new SleepUpGoal());
        goalSelector.addGoal(12, new NoseGoal());
        goalSelector.addGoal(13, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(14, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(15, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, (byte) 0);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_MINTY, false);
    }

    // --- What it looks like and what it's doing

    public String coat() {
        int coat = entityData.get(DATA_COAT);
        return COATS.get(coat >= 0 && coat < COATS.size() ? coat : 0);
    }

    public void setCoat(String coat) {
        entityData.set(DATA_COAT, (byte) Math.max(0, COATS.indexOf(coat)));
    }

    /** Works on the client too. */
    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    public int holes() {
        return holes;
    }

    public int finds() {
        return finds;
    }

    public int cropsCleaned() {
        return cropsCleaned;
    }

    /** It won't find anything before game time {@code time}. */
    public void setNextFind(long time) {
        nextFind = time;
    }

    /** Client side: how far down its nose is in the earth, 0 to 1. */
    public float getDig(float partialTick) {
        return Mth.lerp(partialTick, oldDig, dig);
    }

    public float getSat(float partialTick) {
        return Mth.lerp(partialTick, oldSat, sat);
    }

    public float getRub(float partialTick) {
        return Mth.lerp(partialTick, oldRub, rub);
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player player) {
            return !isTame() && !player.isSpectator() && !player.isCreative() && !player.isCrouching() && !player.isHolding(this::isFood)
                    && distanceToSqr(player) < STRANGER_RANGE * STRANGER_RANGE;
        }
        return entity.getType().is(SouthWilds.COATI_THREATS) && !entity.isBaby()
                || entity instanceof Enemy && entity instanceof Mob mob && mob.getTarget() == this;
    }

    /** One of them hurt, and the whole band's up the trees. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            takeFright();
            band().forEach(CoatiEntity::takeFright);
        }
        return hurt;
    }

    private void takeFright() {
        setAsleep(false);
        setOrderedToSit(false);
        alarm = 260;
        rubTicks = 0;
    }

    /** The others of its band: the coatis within {@value #BAND_SEARCH} blocks. */
    public List<CoatiEntity> band() {
        return level().getEntitiesOfClass(CoatiEntity.class, getBoundingBox().inflate(BAND_SEARCH, 12.0, BAND_SEARCH), other -> other != this && other.isAlive());
    }

    private boolean isFree() {
        return !isAsleep() && !isInLove() && !isOrderedToSit() && !isLeashed() && !isPassenger() && alarm <= 0 && rubTicks <= 0;
    }

    // --- Mint

    /** Whether it smells of mint, so that no tick comes near. Works on the client too. */
    public boolean isMinty() {
        return entityData.get(DATA_MINTY);
    }

    /** It has rubbed mint into its fur. */
    public void rubIn(long until) {
        mintyUntil = until;
        entityData.set(DATA_MINTY, until > level().getGameTime());
    }

    // --- What it finds

    private void cleanedCrop() {
        cropsCleaned++;
        setAction(Action.NONE);
        heal(1.0F);
    }

    /** It has dug a hole and had what was in it. A tame one may turn up something for its owner too. */
    public void finishHole(ServerLevel level) {
        holes++;
        heal(1.0F);
        if (isTame() && SouthWilds.coatiDigTime() > 0 && level.getGameTime() >= nextFind) {
            nextFind = level.getGameTime() + SouthWilds.coatiDigTime();
            for (ItemStack found : AsianForests.forage(level, this, SouthWilds.COATI_DIG_LOOT)) {
                spawnAtLocation(found);
                finds++;
            }
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldDig = dig;
            oldSat = sat;
            oldRub = rub;
            dig = Mth.clamp(dig + (getAction() == Action.DIGGING ? 0.14F : -0.14F), 0.0F, 1.0F);
            rub = Mth.clamp(rub + (getAction() == Action.RUBBING ? 0.12F : -0.12F), 0.0F, 1.0F);
            sat = Mth.clamp(sat + (isInSittingPose() || getAction() == Action.RUBBING ? 0.12F : -0.12F), 0.0F, 1.0F);
            if (isMinty() && random.nextInt(30) == 0) {
                level().addParticle(ParticleTypes.HAPPY_VILLAGER, getRandomX(0.6), getRandomY(), getRandomZ(0.6), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (isMinty() && level().getGameTime() >= mintyUntil) {
            entityData.set(DATA_MINTY, false);
        }
        if (isAsleep() && (!level().isNight() || isInWater() || isInLove())) {
            setAsleep(false);
        }
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SouthWilds.COATI_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (stack.is(SouthWilds.COATI_RUBS) && !isBaby() && !isMinty() && rubTicks <= 0) {
            if (!client) {
                stack.consume(1, player);
                setAsleep(false);
                rubTicks = 100;
                playSound(SouthWilds.COATI_CHIRP.get(), 0.9F, getVoicePitch());
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isFood(stack) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!client) {
                setAsleep(false);
                playSound(SoundEvents.FOX_EAT, 0.9F, 1.0F);
                stack.consume(1, player);
                if (isTame()) {
                    heal(3.0F);
                } else if (random.nextInt(3) == 0 && !EventHooks.onAnimalTame(this, player)) {
                    befriend(player);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                setAsleep(false);
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** It's {@code player}'s coati now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        alarm = 0;
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CoatiEntity kit = SouthWilds.COATI.get().create(level);
        if (kit != null) {
            kit.setCoat(otherParent instanceof CoatiEntity other && random.nextBoolean() ? other.coat() : coat());
            if (isTame()) {
                kit.setOwnerUUID(getOwnerUUID());
                kit.setTame(true, true);
            }
        }
        return kit;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        BandData band = groupData instanceof BandData data ? data : new BandData(COATS.get(level.getRandom().nextInt(COATS.size())));
        setCoat(band.coat);
        return super.finalizeSpawn(level, difficulty, spawnType, band);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SouthWilds.COATI_CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SouthWilds.COATI_BARK.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SouthWilds.COATI_BARK.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.06F, 1.5F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coat());
        tag.putLong("NextFind", nextFind);
        if (isMinty()) {
            tag.putLong("MintyUntil", mintyUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        nextFind = tag.getLong("NextFind");
        rubIn(tag.getLong("MintyUntil"));
    }

    // --- Goals

    /** Somebody it doesn't know, or something with teeth, or a blow: up the nearest tree, till it's quiet again. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.6);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 100;
            }
            return quiet > 0;
        }

        @Override
        public void start() {
            setAsleep(false);
            setAction(Action.NONE);
            playSound(SouthWilds.COATI_BARK.get(), 1.0F, getVoicePitch());
            super.start();
        }

        @Override
        public void tick() {
            quiet--;
            super.tick();
        }

        @Override
        protected void down() {
            quiet = 0;
        }
    }

    /** At night it sleeps up in a tree, unless it has been told to stay. */
    private final class SleepUpGoal extends ClimbGoal {
        SleepUpGoal() {
            super(1.1);
        }

        @Override
        protected int lookInterval() {
            return 60;
        }

        @Override
        protected boolean wantsUp() {
            return level().isNight() && !isInLove() && !isTame();
        }

        @Override
        protected void hold(int held) {
            if (held == 40) {
                setAsleep(true);
            }
        }

        @Override
        protected void down() {
            setAsleep(false);
        }
    }

    /** It sits down and works the mint into its fur. */
    private final class RubGoal extends Goal {
        RubGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return rubTicks > 0 && alarm <= 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.RUBBING);
        }

        @Override
        public void tick() {
            if (rubTicks <= 0) {
                return;
            }
            rubTicks--;
            if (rubTicks % 12 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 2, 0.25, 0.2, 0.25, 0.0);
                playSound(SoundEvents.MOSS_CARPET_STEP, 0.5F, 1.3F);
            }
            if (rubTicks == 0) {
                rubIn(level().getGameTime() + MINTY_TIME);
            }
        }

        @Override
        public void stop() {
            rubTicks = 0;
            setAction(Action.NONE);
        }
    }

    /** One that has strayed from the band goes back to it: after whoever's in front. */
    private final class KeepWithBandGoal extends Goal {
        @Nullable
        private CoatiEntity ahead;
        private int nextLook;
        private int repath;

        KeepWithBandGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isFree() || isTame()) {
                return false;
            }
            nextLook = reducedTickDelay(40 + random.nextInt(40));
            ahead = band().stream().filter(other -> !other.isBaby() && !other.isTame() && other.getId() < getId())
                    .max((one, other) -> Integer.compare(one.getId(), other.getId())).orElse(null);
            return ahead != null && distanceToSqr(ahead) > BAND_SPREAD * BAND_SPREAD;
        }

        @Override
        public boolean canContinueToUse() {
            return ahead != null && ahead.isAlive() && isFree() && distanceToSqr(ahead) > BAND_CLOSE * BAND_CLOSE && !getNavigation().isStuck();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (ahead != null && --repath <= 0) {
                repath = adjustedTickDelay(20);
                getNavigation().moveTo(ahead, 1.05);
            }
        }

        @Override
        public void stop() {
            ahead = null;
            getNavigation().stop();
        }
    }

    /** Nose down, it works its way along, stops and digs. */
    private final class NoseGoal extends Goal {
        private int ticks;
        private boolean done;

        NoseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isOnSoftGround() {
            return onGround() && level().getBlockState(blockPosition().below()).is(BlockTags.DIRT);
        }

        @Override
        public boolean canUse() {
            return isFree() && !isBaby() && !level().isNight() && random.nextInt(reducedTickDelay(200)) == 0 && isOnSoftGround();
        }

        @Override
        public boolean canContinueToUse() {
            return !done && isFree() && isOnSoftGround();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setAction(Action.DIGGING);
        }

        @Override
        public void tick() {
            if (done || !(level() instanceof ServerLevel level)) {
                return;
            }
            if (++ticks % 10 == 0) {
                BlockState ground = level.getBlockState(blockPosition().below());
                Vec3 nose = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.5));
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), nose.x, getY() + 0.1, nose.z, 5, 0.1, 0.05, 0.1, 0.05);
                playSound(ground.getSoundType(level, blockPosition().below(), CoatiEntity.this).getHitSound(), 0.4F, 1.2F);
            }
            if (ticks >= DIG_TIME) {
                done = true;
                finishHole(level);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
        }
    }
}
