package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.seal.SealRaftBlock;
import io.github.reiko45.reikosfarming.seal.Seals;
import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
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
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A sea lion: unlike a seal it has ears you can see, and it walks on its flippers, chest up, quite as fast as you do (see
 * {@link KelpCoast}). Loud, sociable and always hungry.
 *
 * <ul>
 *   <li>It chases down wild fish, then hauls out on a Seal Raft or the beach to bask with its nose in the air ({@link HaulOutGoal}).</li>
 *   <li>It races boats, leaping alongside ({@link RaceGoal}).</li>
 *   <li>Feed it a fish and it trusts you. Give one that does a Beach Ball, and it balances it on its nose and tosses it back
 *       ({@link BalanceGoal}). Villagers who were watching may throw in an emerald, once a day each ({@code seaLionTipChance}).</li>
 *   <li>The bulls are half as big again as the cows, and much darker.</li>
 * </ul>
 */
public class SeaLionEntity extends ShoreAnimal {
    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(SeaLionEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_BULL = SynchedEntityData.defineId(SeaLionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SeaLionEntity.class, EntityDataSerializers.BYTE);

    public static final int HUNGER_TIME = 4800;
    /** How long it swims about before it thinks of hauling out, and how long it basks at least (and up to twice as long again), in ticks. */
    public static final int SWIM_TIME = 700;
    public static final int BASK_TIME = 1200;
    /** How long it keeps a ball on its nose, in ticks. */
    public static final int BALANCE_TIME = 140;
    /** How far off villagers can be to see it, in blocks. */
    public static final double AUDIENCE = 10.0;
    /** How far off it sees a boat to race, in blocks, and for how long it keeps up, in ticks. */
    public static final double RACE_RANGE = 20.0;
    public static final int RACE_TIME = 500;
    /** How far it looks for a raft, in blocks. */
    private static final int RAFT_SEARCH = 24;
    /** On a villager: the last day it threw a sea lion something. */
    private static final String TIPPED = "reikosfarming:sea_lion_tip";

    /** The kinds there are. */
    public enum Kind implements StringRepresentable {
        /** A California sea lion: sleek, dark brown and quick, from anywhere it isn't cold. */
        CALIFORNIA(1.0F),
        /** A Steller sea lion, from the cold: much bigger, the colour of a lion, with a mane on the bull. */
        STELLER(1.18F);

        private final float size;

        Kind(float size) {
            this.size = size;
        }

        /** How big it is, against a California one. */
        public float size() {
            return size;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Kind byId(int id) {
            return id == 1 ? STELLER : CALIFORNIA;
        }

        static Kind byName(String name) {
            return "steller".equals(name) ? STELLER : CALIFORNIA;
        }
    }

    /** What it's doing: nothing in particular, basking, balancing a ball, tossing it back, or leaping out of the water. */
    public enum Action {
        NONE, BASKING, BALANCING, TOSSING, LEAPING;

        static Action byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    private boolean trusting;
    private int baskTicks;
    /** Who gave it the ball, or null. */
    @Nullable
    private UUID ballFrom;
    private int leapTicks;
    private long nextRace = NEVER;
    /** What it has done: balanced balls, been thrown emeralds, leapt. Not saved. */
    private int shows;
    private int tips;
    private int leaps;

    /** Client side: ticks since what it's doing changed. */
    private int actionTicks;
    private Action shown = Action.NONE;

    public SeaLionEntity(EntityType<? extends SeaLionEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** On beaches and rocks, with water close by. */
    public static boolean checkSeaLionSpawnRules(EntityType<SeaLionEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return Shores.isShore(level, pos) && isBrightEnoughToSpawn(level, pos) && Shores.waterNear(level, pos, 12, 1) != null;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceGoal());
        goalSelector.addGoal(1, new GoToSeaGoal(1.4) {
            @Override
            protected boolean wanted() {
                return isThreatened();
            }
        });
        goalSelector.addGoal(2, new BalanceGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(5, new EatCatchGoal());
        goalSelector.addGoal(6, new RaceGoal());
        goalSelector.addGoal(7, new HuntGoal());
        goalSelector.addGoal(8, new BaskGoal());
        goalSelector.addGoal(9, new HaulOutGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new GoToSeaGoal(1.0) {
            @Override
            protected boolean wanted() {
                return !isBaby() && random.nextInt(20) == 0;
            }
        });
        goalSelector.addGoal(12, new SwimAboutGoal());
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
        builder.define(DATA_BULL, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        return Kind.byId(entityData.get(DATA_KIND));
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    public boolean isBull() {
        return entityData.get(DATA_BULL);
    }

    public void setBull(boolean bull) {
        entityData.set(DATA_BULL, bull);
    }

    /** The name of its skin's texture. */
    public String coat() {
        return "sea_lion/" + (isBaby() ? "pup" : getKind().getSerializedName() + (isBull() ? "_bull" : "_cow"));
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return actionTicks + partialTick;
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    public int shows() {
        return shows;
    }

    public int tips() {
        return tips;
    }

    public int leaps() {
        return leaps;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    /** It turns its hind flippers forward and walks: far better than a seal. */
    @Override
    protected float landPace() {
        return 0.75F;
    }

    @Override
    protected SoundEvent munchSound() {
        return Seals.MUNCH.get();
    }

    @Override
    protected boolean mayEatCarried() {
        return getCarried().is(Shores.FISH);
    }

    @Override
    public int getMaxAirSupply() {
        return 2400;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (shown != getAction()) {
                shown = getAction();
                actionTicks = 0;
            } else {
                actionTicks++;
            }
            return;
        }
        if (leapTicks > 0 && --leapTicks == 0 && getAction() == Action.LEAPING) {
            setAction(Action.NONE);
        }
    }

    // --- A fish, or a ball

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Shores.FISH);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(KelpCoast.BEACH_BALL.get()) && !isBaby()) {
            if (!trusting || !getCarried().isEmpty()) {
                if (!level().isClientSide()) {
                    level().broadcastEntityEvent(this, (byte) 6); // smoke: not for you, not yet
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (!level().isClientSide()) {
                carry(stack);
                stack.consume(1, player);
                ballFrom = player.getUUID();
                baskTicks = 0;
                playSound(KelpCoast.BALL.get(), 0.8F, 1.0F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            playSound(munchSound(), 0.8F, getVoicePitch());
            fed();
            heal(4.0F);
            trusting = true;
            setPersistenceRequired();
            level().broadcastEntityEvent(this, (byte) 7);
        }
        return result;
    }

    /** The ball flies back to whoever gave it, and those who were watching show what they thought of it. */
    private void toss(ServerLevel level) {
        Player player = ballFrom == null ? null : level.getPlayerByUUID(ballFrom);
        if (player == null) { // a game test's player isn't on the list
            player = level.getNearestPlayer(this, 32.0);
        }
        Vec3 to = player != null ? player.position() : position().add(getLookAngle());
        BehaviorUtils.throwItem(this, getCarried(), to);
        carry(ItemStack.EMPTY);
        ballFrom = null;
        shows++;
        playSound(KelpCoast.BALL.get(), 0.9F, 1.2F);
        playSound(KelpCoast.SEA_LION_BARK.get(), 1.0F, getVoicePitch());
        passTheHat(level, to);
    }

    /** Each villager who saw it may throw an emerald to {@code to}: once a day, and not every day. Returns how many did. */
    public int passTheHat(ServerLevel level, Vec3 to) {
        int got = 0;
        long day = level.getDayTime() / 24000L;
        for (Villager villager : level.getEntitiesOfClass(Villager.class, getBoundingBox().inflate(AUDIENCE, 5.0, AUDIENCE),
                one -> one.isAlive() && !one.isSleeping() && one.hasLineOfSight(this))) {
            villager.getLookControl().setLookAt(this);
            level.broadcastEntityEvent(villager, (byte) 14); // pleased
            if (villager.isBaby() || villager.getPersistentData().contains(TIPPED) && villager.getPersistentData().getLong(TIPPED) == day) {
                continue;
            }
            villager.getPersistentData().putLong(TIPPED, day);
            if (random.nextDouble() < KelpCoast.seaLionTipChance()) {
                BehaviorUtils.throwItem(villager, new ItemStack(Items.EMERALD), to);
                got++;
            }
        }
        tips += got;
        return got;
    }

    // --- Pups, and who's who

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SeaLionEntity pup = KelpCoast.SEA_LION.get().create(level);
        if (pup != null) {
            pup.setKind(otherParent instanceof SeaLionEntity other && random.nextBoolean() ? other.getKind() : getKind());
            pup.setBull(random.nextBoolean());
            pup.setTrusting(true);
            pup.setPersistenceRequired();
        }
        return pup;
    }

    /** One bull to a beach, and his cows. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        boolean first = groupData == null;
        setKind(Yaks.climate(level, blockPosition()) == Yaks.Climate.COLD ? Kind.STELLER : Kind.CALIFORNIA);
        setBull(first && level.getRandom().nextInt(3) > 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isUnderWater() ? null : KelpCoast.SEA_LION_BARK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isBull() && !isBaby() ? 0.8F : 1.0F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Seals.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Seals.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("Bull", isBull());
        tag.putBoolean("Trusting", trusting);
        tag.putInt("Bask", baskTicks);
        if (ballFrom != null) {
            tag.putUUID("BallFrom", ballFrom);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        setBull(tag.getBoolean("Bull"));
        trusting = tag.getBoolean("Trusting");
        baskTicks = tag.getInt("Bask");
        ballFrom = tag.hasUUID("BallFrom") ? tag.getUUID("BallFrom") : null;
    }

    // --- Goals

    /** Makes it lie down to bask where it is, for {@code ticks}. */
    public void bask(int ticks) {
        baskTicks = ticks;
    }

    private boolean isShoreAnimalAt(Vec3 at) {
        return !level().getEntitiesOfClass(ShoreAnimal.class, new AABB(at, at).inflate(0.5), one -> one != this && !one.isBaby()).isEmpty();
    }

    /** Ashore, it props itself up on its front flippers with its nose in the air, and takes the sun. */
    private final class BaskGoal extends Goal {
        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return baskTicks > 0 && onGround() && !isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return baskTicks > 0 && !isInWater();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.BASKING);
        }

        @Override
        public void tick() {
            baskTicks--;
        }

        @Override
        public void stop() {
            if (getAction() == Action.BASKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Swum enough, it hauls out: onto a Seal Raft no one's on, or the nearest beach. */
    private final class HaulOutGoal extends GoAshoreGoal {
        HaulOutGoal() {
            super(1.2);
        }

        @Override
        protected boolean wanted() {
            return swimTicks() >= SWIM_TIME && !isThreatened() && (!isHungry() || isBaby() || findPrey() == null);
        }

        @Nullable
        @Override
        protected Vec3 findPlace() {
            if (level() instanceof ServerLevel level) {
                List<BlockPos> rafts = Shores.blocksNear(level, Seals.RAFT_POI.getKey(), blockPosition(), RAFT_SEARCH);
                for (BlockPos raft : rafts) {
                    if (Shores.isWater(level, raft.below()) && Seals.owner(level, raft) == null && !isShoreAnimalAt(SealRaftBlock.top(raft))) {
                        return SealRaftBlock.top(raft);
                    }
                }
            }
            BlockPos from = blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
            BlockPos beach = Shores.nearest(level(), from, SHORE_SEARCH, 4,
                    at -> Shores.isShore(level(), at) && Shores.isWatersEdge(level(), at) && isWithinRestriction(at));
            return beach == null ? null : Vec3.atBottomCenterOf(beach);
        }

        @Override
        protected void arrived(Vec3 at) {
            baskTicks = BASK_TIME + random.nextInt(BASK_TIME * 2);
        }
    }

    /** With a ball, it sits up, keeps it on the end of its nose, and tosses it back. */
    private final class BalanceGoal extends Goal {
        private int ticks;

        BalanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getCarried().is(KelpCoast.BEACH_BALL.get());
        }

        @Override
        public boolean isInterruptable() {
            return false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.BALANCING);
        }

        @Override
        public void tick() {
            ticks++;
            if (ticks % 34 == 0) {
                playSound(KelpCoast.BALL.get(), 0.4F, 1.4F);
            }
            if (ticks == BALANCE_TIME - 6) {
                setAction(Action.TOSSING);
            }
            if (ticks >= BALANCE_TIME && level() instanceof ServerLevel level) {
                toss(level);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.BALANCING || getAction() == Action.TOSSING) {
                setAction(Action.NONE);
            }
        }
    }

    /** A boat going by is something to race: it keeps up alongside, and leaps. */
    private final class RaceGoal extends Goal {
        @Nullable
        private Boat boat;
        private int ticks;
        private int side = 1;

        RaceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        /** Whether somebody's rowing it, and getting somewhere. */
        private boolean isRacing(Boat one) {
            return one.isAlive() && one.getFirstPassenger() instanceof Player && new Vec3(one.getX() - one.xo, 0.0, one.getZ() - one.zo).lengthSqr() > 0.01;
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || isThreatened() || (tickCount + getId()) % 10 > 1 || nextRace != NEVER && level().getGameTime() < nextRace) {
                return false;
            }
            boat = level().getEntitiesOfClass(Boat.class, getBoundingBox().inflate(RACE_RANGE, 6.0, RACE_RANGE), this::isRacing).stream().findFirst().orElse(null);
            return boat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return boat != null && boat.isAlive() && boat.isVehicle() && ticks < RACE_TIME && distanceToSqr(boat) < 32.0 * 32.0;
        }

        @Override
        public void start() {
            ticks = 0;
            side = random.nextBoolean() ? 1 : -1;
            getNavigation().stop();
        }

        @Override
        public void stop() {
            boat = null;
            nextRace = level().getGameTime() + 1200;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (boat == null) {
                return;
            }
            ticks++;
            Vec3 ahead = Vec3.directionFromRotation(0.0F, boat.getYRot());
            Vec3 beside = Vec3.directionFromRotation(0.0F, boat.getYRot() + 90.0F).scale(side * 2.6);
            Vec3 to = boat.position().add(ahead.scale(2.5)).add(beside);
            if (isInWater()) {
                getMoveControl().setWantedPosition(to.x, to.y - 0.7, to.z, 2.6);
                if (ticks % 45 == 30 && distanceToSqr(boat) < 10.0 * 10.0) {
                    leap();
                }
            }
        }
    }

    /** Up out of the water in an arc, the way it's going. */
    public void leap() {
        if (!isInWater() || !Shores.isSurface(level(), BlockPos.containing(getX(), getEyeY(), getZ())) && !Shores.isSurface(level(), blockPosition().above())) {
            return;
        }
        Vec3 ahead = Vec3.directionFromRotation(0.0F, getYRot());
        setDeltaMovement(ahead.x * 0.55, 0.62, ahead.z * 0.55);
        hasImpulse = true;
        leaps++;
        leapTicks = 18;
        setAction(Action.LEAPING);
        playSound(getSwimSplashSound(), 0.6F, 1.0F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + getBbHeight(), getZ(), 30, 0.4, 0.1, 0.4, 0.2);
        }
    }

    /** It doesn't get hurt coming down again. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(Mth.clamp(fallDistance - 3.0F, 0.0F, 100.0F), multiplier, source);
    }
}
