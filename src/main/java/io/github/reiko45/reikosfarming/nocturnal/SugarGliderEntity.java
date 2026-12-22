package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A sugar glider: two big black eyes, a stripe down its back, and a skin from its wrists to its ankles to sail on.
 *
 * <ul>
 *   <li>By day it sleeps up a tree. At night it climbs one trunk after another and {@linkplain #launch glides} from each to the next.</li>
 *   <li>It's after nectar, and does by night what bees do by day: crops within {@code sugarGliderPollinationRadius} of one that's awake
 *       are pollinated ({@link Nocturnals#isPollinated}).</li>
 *   <li>It's won over with anything sweet. A tame one rides on your shoulder, and when you fall it lets go and glides down beside you.
 *       Out with you at night it barks at monsters, which gives them away ({@link GliderWatch}).</li>
 * </ul>
 */
public class SugarGliderEntity extends ClimbingAnimal {
    /** The last one is white all over, and one in {@value #RARE} is. */
    public static final List<String> COATS = List.of("grey", "cinnamon", "leucistic");
    public static final int RARE = 20;
    /** How far away the next trunk may be, across. */
    public static final int GLIDE_MIN = 4;
    public static final int GLIDE_MAX = 14;
    /** How fast it glides, and how gently it comes down with its skin spread, in blocks a tick. */
    public static final double GLIDE_SPEED = 0.36;
    public static final double SINK = 0.09;
    /** How high up a trunk it goes. */
    private static final int CLIMB_HEIGHT = 5;
    private static final double THREAT_RANGE = 6.0;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(SugarGliderEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_GLIDING = SynchedEntityData.defineId(SugarGliderEntity.class, EntityDataSerializers.BOOLEAN);

    /** Where it's gliding to, or null. */
    @Nullable
    private Vec3 glideTo;
    /** How long it has been in the air, in ticks. */
    private int airborne;
    private int alarm;
    /** How many glides it has made to where it meant to go. Not saved. */
    private int glides;
    /** Client side. */
    private final Ease glide = new Ease(0.25F);
    private final Ease sleep = new Ease(0.06F);

    public SugarGliderEntity(EntityType<? extends SugarGliderEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GlideGoal());
        goalSelector.addGoal(2, new FleeUpGoal());
        goalSelector.addGoal(3, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new FollowOwnerGoal(this, 1.3, 7.0F, 2.0F));
        goalSelector.addGoal(8, new ShoulderGoal());
        goalSelector.addGoal(9, new TreeGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(11, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_GLIDING, false);
    }

    // --- Its coat

    public String getCoat() {
        return COATS.get(Mth.clamp(entityData.get(DATA_COAT), 0, COATS.size() - 1));
    }

    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, COATS.indexOf(name)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        entityData.set(DATA_COAT, random.nextInt(RARE) == 0 ? 2 : random.nextInt(2));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Gliding

    /** Whether it's in the air with its skin spread. Works on the client too. */
    public boolean isGliding() {
        return entityData.get(DATA_GLIDING);
    }

    /** How many glides it has made to where it meant to go. Not saved. */
    public int glides() {
        return glides;
    }

    /** Another trunk it could glide to from where it is, with nothing in the way: a spot just short of it, or null. */
    @Nullable
    public Vec3 findLanding() {
        List<BlockPos> logs = new ArrayList<>();
        BlockPos at = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-GLIDE_MAX, -2, -GLIDE_MAX), at.offset(GLIDE_MAX, -2, GLIDE_MAX))) {
            int away = Mth.square(pos.getX() - at.getX()) + Mth.square(pos.getZ() - at.getZ());
            if (away >= GLIDE_MIN * GLIDE_MIN && away <= GLIDE_MAX * GLIDE_MAX && level().getBlockState(pos).is(BlockTags.LOGS)) {
                logs.add(pos.immutable());
            }
        }
        for (int tries = 0; tries < 6 && !logs.isEmpty(); tries++) {
            Vec3 log = Vec3.atCenterOf(logs.remove(random.nextInt(logs.size())));
            Vec3 back = position().subtract(log).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 landing = log.add(back.scale(0.95));
            Vec3 from = position().add(back.scale(-0.8)).add(0.0, 0.3, 0.0);
            if (level().clip(new ClipContext(from, landing, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this)).getType() == HitResult.Type.MISS) {
                return landing;
            }
        }
        return null;
    }

    /** It lets go and glides to {@code landing}. */
    public void launch(Vec3 landing) {
        glideTo = landing;
        setAsleep(false);
    }

    /** With its skin spread it comes down gently, and goes on the way it's facing. */
    private void sail() {
        Vec3 moving = getDeltaMovement();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot()).scale(0.16);
        setDeltaMovement(Mth.lerp(0.1, moving.x, ahead.x), Math.max(moving.y, -SINK), Mth.lerp(0.1, moving.z, ahead.z));
        fallDistance = 0.0F;
    }

    // --- Pollination

    /** Whether it's out and about, its nose in the flowers. */
    public boolean isPollinating() {
        return isAlive() && !isAsleep() && !level().isRaining();
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        return !isTame() && (isRunner(entity) || entity.getType().is(Jungles.THREATS) && !entity.isBaby());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            setOrderedToSit(false);
            alarm = 200;
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            glide.tick(isGliding());
            sleep.tick(isAsleep());
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        boolean flying = !onGround() && !isInWater() && !isClimbing() && !isNoGravity() && !isPassenger();
        airborne = flying ? airborne + 1 : 0;
        boolean gliding = flying && (glideTo != null || airborne > 4 && getDeltaMovement().y < 0.0);
        entityData.set(DATA_GLIDING, gliding);
        if (gliding && glideTo == null) {
            sail();
        }
        if (isTame()) {
            // At home it naps when it's told to stay, for as long as it's light.
            boolean nap = isOrderedToSit() && !level().isNight() && onGround() && !isInWater();
            if (nap != isAsleep()) {
                setAsleep(nap);
            }
        } else if (isAsleep() && level().isNight()) {
            setAsleep(false);
        }
    }

    /** How far its skin is spread, 0 to 1. Client side. */
    public float getGlide(float partialTick) {
        return glide.at(partialTick);
    }

    /** How far it's curled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Nocturnals.SUGAR_GLIDER_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (isFood(stack) && !isTame()) {
            if (!client) {
                stack.consume(1, player);
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.8F);
                setAsleep(false);
                if (random.nextInt(3) == 0 && !net.neoforged.neoforge.event.EventHooks.onAnimalTame(this, player)) {
                    befriend(player);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        if (isFood(stack) && getHealth() < getMaxHealth()) {
            if (!client) {
                stack.consume(1, player);
                heal(3.0F);
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.8F);
            }
            return InteractionResult.sidedSuccess(client);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (player instanceof ServerPlayer owner) {
                if (!player.isSecondaryUseActive() || !stack.isEmpty() || !climbOnto(owner)) {
                    setOrderedToSit(!isOrderedToSit());
                    jumping = false;
                    getNavigation().stop();
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** It's {@code player}'s sugar glider now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    /** Up it goes onto {@code owner}'s shoulder, if there's room on one. Returns whether it did. */
    public boolean climbOnto(ServerPlayer owner) {
        if (!canClimbOnto(owner)) {
            return false;
        }
        setOrderedToSit(false);
        setInSittingPose(false);
        setAsleep(false);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", getEncodeId());
        saveWithoutId(tag);
        if (!owner.setEntityOnShoulder(tag)) {
            return false;
        }
        discard();
        return true;
    }

    private boolean canClimbOnto(Player owner) {
        return !isBaby() && !isLeashed() && !isPassenger() && !isInLove() && isOwnedBy(owner) && !owner.isSpectator() && !owner.getAbilities().flying
                && !owner.isInWater() && !owner.isInPowderSnow && owner.onGround();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SugarGliderEntity young = Nocturnals.SUGAR_GLIDER.get().create(level);
        if (young != null) {
            young.setCoat(otherParent instanceof SugarGliderEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
            if (isTame()) {
                young.setOwnerUUID(getOwnerUUID());
                young.setTame(true, true);
            }
        }
        return young;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Nocturnals.GLIDER_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Nocturnals.GLIDER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Nocturnals.GLIDER_DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.03F, 1.8F);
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

    // --- Goals

    /** Off it goes, arms and legs out, and lands on the next trunk. */
    private final class GlideGoal extends Goal {
        private static final int GIVE_UP_TIME = 120;
        private int ticks;

        GlideGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return glideTo != null;
        }

        @Override
        public boolean canContinueToUse() {
            return glideTo != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setNoGravity(false);
            playSound(SoundEvents.PHANTOM_FLAP, 0.25F, 1.9F);
        }

        @Override
        public void tick() {
            if (glideTo == null) {
                return;
            }
            Vec3 off = glideTo.subtract(position());
            double across = Math.sqrt(off.x * off.x + off.z * off.z);
            ticks++;
            if (across < 0.7) {
                glides++;
                glideTo = null;
                setDeltaMovement(getDeltaMovement().scale(0.2));
                return;
            }
            if (ticks > GIVE_UP_TIME || isInWater() || ticks > 8 && (onGround() || horizontalCollision)) {
                glideTo = null;
                return;
            }
            // A push off the bark first, then a long flat slide that comes out at the right height.
            double down = ticks < 5 ? 0.12 : Mth.clamp(off.y / (across / GLIDE_SPEED), -0.4, -0.02);
            setDeltaMovement(off.x / across * GLIDE_SPEED, down, off.z / across * GLIDE_SPEED);
            fallDistance = 0.0F;
            float heading = (float) (Mth.atan2(off.z, off.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(heading);
            yBodyRot = heading;
            yHeadRot = heading;
        }

        @Override
        public void stop() {
            glideTo = null;
        }
    }

    /** Up a tree to sleep by day; at night up one tree, off to the next, and so on. */
    private final class TreeGoal extends ClimbGoal {
        /** How long it hangs about on a trunk at night before it's off, and how long it's on the ground between trees, in ticks. */
        private static final int LINGER = 50;
        private int linger;
        private long nextClimb;

        TreeGoal() {
            super(1.2);
        }

        @Override
        protected int height() {
            return CLIMB_HEIGHT;
        }

        @Override
        protected boolean wantsUp() {
            if (glideTo != null || isInLove() || isBaby()) {
                return false;
            }
            if (isTame()) {
                LivingEntity owner = getOwner();
                return level().isNight() && !isOrderedToSit() && level().getGameTime() >= nextClimb && (owner == null || distanceToSqr(owner) < 12.0 * 12.0);
            }
            return !level().isNight() || level().getGameTime() >= nextClimb;
        }

        @Override
        public void start() {
            linger = LINGER + random.nextInt(LINGER);
            super.start();
        }

        @Override
        protected void hold(int held) {
            if (!level().isNight()) {
                if (held == 40) {
                    setAsleep(true);
                }
                return;
            }
            setAsleep(false);
            if (held % 60 == linger % 60 && held >= linger) {
                Vec3 landing = findLanding();
                if (landing != null) {
                    launch(landing);
                    nextClimb = 0L;
                } else {
                    nextClimb = level().getGameTime() + 200 + random.nextInt(400);
                }
            }
        }

        @Override
        protected void down() {
            setAsleep(false);
        }
    }

    /** With something after it, up the nearest tree. */
    private final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected int height() {
            return CLIMB_HEIGHT;
        }

        @Override
        protected boolean wantsUp() {
            if (glideTo != null) {
                return false;
            }
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && isThreatened(THREAT_RANGE)) {
                quiet = 100;
            }
            return quiet > 0;
        }

        @Override
        public void start() {
            setAsleep(false);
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

    /** Once it has caught up with its owner, up it hops onto their shoulder. */
    private final class ShoulderGoal extends Goal {
        /** How long it's off a shoulder before it wants back on, in ticks. */
        private static final int REST = 100;

        @Override
        public boolean canUse() {
            return tickCount > REST && isTame() && !isOrderedToSit() && getOwner() instanceof ServerPlayer owner && distanceToSqr(owner) < 3.0 * 3.0
                    && !owner.isSleeping() && canClimbOnto(owner) && random.nextInt(reducedTickDelay(60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (getOwner() instanceof ServerPlayer owner) {
                climbOnto(owner);
            }
        }
    }
}
