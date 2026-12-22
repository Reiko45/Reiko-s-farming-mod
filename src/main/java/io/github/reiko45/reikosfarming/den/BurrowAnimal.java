package io.github.reiko45.reikosfarming.den;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A small animal that lives with its family in a burrow ({@link BurrowBlock}) and goes about by day with one of them standing
 * sentry: a marmot, a meerkat.
 *
 * <ul>
 *   <li>One always keeps watch, bolt upright on the burrow. The first to see danger coming gives the alarm, and everyone within
 *       {@link #alarmReach} blocks dives down the nearest hole.</li>
 *   <li>With no burrow, a grown one moves into one near it with room, or digs its own.</li>
 *   <li>Fed by hand, its family trusts people for a day; else it keeps well away from anyone who isn't treading softly.</li>
 * </ul>
 */
public abstract class BurrowAnimal extends Animal implements DenDweller {
    /** How long a fright lasts if it can't get down a hole, in ticks. */
    public static final int FRIGHT_TIME = 160;
    /** How long it stays down after a fright, at the least. */
    public static final int HIDE_TIME = 120;
    /** The least time between alarms, and how long it stands giving one. */
    public static final int ALARM_AGAIN = 80;
    public static final int ALARM_TIME = 30;
    /** How far off a sentry sees danger, and how far everyone else does. */
    public static final double SENTRY_SIGHT = 15.0;
    public static final double SIGHT = 7.0;
    /** How far apart burrows of one colony may be. */
    public static final int COLONY_REACH = 24;
    /** How long its family trusts whoever fed it, in ticks. */
    public static final long TRUST_TIME = 24000L;
    /** The longest it stands sentry, in ticks. */
    private static final int WATCH_TIME = 900;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BurrowAnimal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(BurrowAnimal.class, EntityDataSerializers.BYTE);

    /** What it's up to. */
    public enum Action {
        NONE, SENTRY, ALARM, SUNNING, DIGGING, PLAYING, THREATENING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    @Nullable
    private BlockPos den;
    private int frightened;
    private int alarming;
    private int alarmedAgo = ALARM_AGAIN;
    private boolean onWatch;
    /** How many alarms it has given. Not saved. */
    private int alarms;
    /** Client side: how far up on its hind legs it is, 0 to 1, and how long it has been doing what it's doing. */
    private float upright;
    private float uprightO;
    private Action shown = Action.NONE;
    private int actionTicks;

    protected BurrowAnimal(EntityType<? extends BurrowAnimal> type, Level level) {
        super(type, level);
    }

    // --- What each kind says for itself

    public abstract List<String> coatNames();

    protected abstract int wildCoat(RandomSource random);

    public abstract TagKey<Item> food();

    /** What it dives down its burrow from, besides monsters. */
    public abstract TagKey<EntityType<?>> threats();

    /** The burrows it lives in, what they're dug in, and whether it digs them. */
    public abstract ResourceKey<PoiType> burrowPoi();

    protected abstract BlockState newBurrow();

    protected abstract TagKey<Block> diggable();

    protected abstract boolean digs();

    protected abstract SoundEvent alarmSound();

    protected abstract SoundEvent digSound();

    /** Whether it wants to be indoors now: at night, or whatever else keeps it in. */
    public abstract boolean wantsIn();

    /** How long it means to sun itself now, in ticks, or 0 if it doesn't care to. */
    protected abstract int sunTime();

    /** Whether it's up on its hind legs for {@code action}. */
    public boolean isUpright(Action action) {
        return action == Action.SENTRY || action == Action.ALARM || action == Action.PLAYING;
    }

    /** How far off its alarm is heeded. */
    public double alarmReach() {
        return 24.0;
    }

    /** Its alarm has gone up at {@code danger}: what else comes of it, besides the family diving for cover. */
    protected void raiseAlarm(ServerLevel level, LivingEntity danger) {
    }

    /** Whether it isn't afraid of {@code entity}, monster or not. */
    public boolean isUnafraidOf(LivingEntity entity) {
        return false;
    }

    /** Adds its own goals, at priority 7: after going in for the night, before standing sentry. */
    protected void addOwnGoals(GoalSelector goals) {
    }

    @Override
    protected final void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnterDenGoal<>(this, this::isFrightened, this::nearestHole, () -> 1.9,
                () -> level().getGameTime() + HIDE_TIME + random.nextInt(HIDE_TIME)));
        goalSelector.addGoal(2, new PanicGoal(this, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, (float) SIGHT, 1.4, 1.8, this::isScary));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, this::wantsIn, this::den, () -> 1.2, () -> 0L));
        addOwnGoals(goalSelector);
        goalSelector.addGoal(8, new SentryGoal());
        goalSelector.addGoal(9, new BurrowGoal());
        goalSelector.addGoal(10, new SunGoal());
        goalSelector.addGoal(11, new PlayGoal());
        goalSelector.addGoal(12, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(13, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(14, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(15, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_ACTION, (byte) 0);
    }

    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    public String coatName() {
        return coatNames().get(getCoat());
    }

    /** The number of the coat called {@code name}, the usual one if there's none. */
    public int coatNamed(String name) {
        return Math.max(0, coatNames().indexOf(name));
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** It leaves off {@code action}, if that's what it was doing. */
    protected void endAction(Action action) {
        if (getAction() == action) {
            setAction(Action.NONE);
        }
    }

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
        if (den != null) {
            restrictTo(den, 16);
        } else {
            clearRestriction();
        }
    }

    /** The burrows of the colony round it, nearest first. */
    protected List<BurrowBlockEntity> colony(ServerLevel level) {
        return Dens.near(level, burrowPoi(), blockPosition(), COLONY_REACH).stream()
                .filter(BurrowBlockEntity.class::isInstance).map(BurrowBlockEntity.class::cast).toList();
    }

    @Nullable
    private DenBlockEntity nearestHole() {
        return level() instanceof ServerLevel level ? colony(level).stream().filter(hole -> hole.canAdmit(this)).findFirst().orElse(null) : null;
    }

    /** It has come up out of its burrow. */
    protected void cameUp() {
        frightened = 0;
    }

    // --- Danger

    /** Whether {@code entity} is a danger: what hunts it, a monster, or a person not treading softly it doesn't trust. */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || isUnafraidOf(entity)) {
            return false;
        }
        if (entity instanceof Player player) {
            return Dens.isFrightening(player, this, food(), den() instanceof BurrowBlockEntity home && home.isTrusting() ? 0.0 : 5.0);
        }
        return entity instanceof Enemy || entity.getType().is(threats());
    }

    @Nullable
    public LivingEntity seeDanger() {
        double sight = onWatch ? SENTRY_SIGHT : SIGHT;
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(sight, 6.0, sight), this::isScary).stream()
                .filter(entity -> distanceToSqr(entity) <= sight * sight && hasLineOfSight(entity))
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    public boolean isFrightened() {
        return frightened > 0;
    }

    public void frighten() {
        frightened = FRIGHT_TIME;
    }

    public boolean isOnWatch() {
        return onWatch;
    }

    public int alarms() {
        return alarms;
    }

    /** It gives the alarm at {@code danger}, and every one of its kind that hears it runs for the nearest hole. */
    public void alarm(ServerLevel level, LivingEntity danger) {
        alarming = ALARM_TIME;
        alarmedAgo = 0;
        alarms++;
        setAction(Action.ALARM);
        playSound(alarmSound(), 1.8F, getVoicePitch());
        for (BurrowAnimal other : level.getEntitiesOfClass(BurrowAnimal.class, getBoundingBox().inflate(alarmReach()),
                other -> other.getType() == getType() && other.isAlive())) {
            other.frighten();
        }
        raiseAlarm(level, danger);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Action action = getAction();
            uprightO = upright;
            upright = Mth.approach(upright, isUpright(action) ? 1.0F : 0.0F, 0.17F);
            actionTicks = action == shown ? actionTicks + 1 : 0;
            shown = action;
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        frightened = Math.max(0, frightened - 1);
        alarmedAgo++;
        if (alarming > 0 && --alarming == 0) {
            setAction(onWatch ? Action.SENTRY : Action.NONE);
        }
        if (alarmedAgo >= ALARM_AGAIN && (tickCount + getId()) % 10 == 0 && !isBaby() && level() instanceof ServerLevel level) {
            LivingEntity danger = seeDanger();
            if (danger != null) {
                alarm(level, danger);
            }
        }
    }

    /** Client side: how far up on its hind legs it is, 0 to 1. */
    public float getUpright(float partialTick) {
        return Mth.lerp(partialTick, uprightO, upright);
    }

    /** Client side: how many ticks it has been doing what it's doing. */
    public int getActionTicks() {
        return actionTicks;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    // --- Players, breeding and spawning

    /** Fed by hand, it's glad of it, and its family trusts people for a day. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = isFood(stack);
        InteractionResult result = super.mobInteract(player, hand);
        if (food && level() instanceof ServerLevel level) {
            if (!result.consumesAction()) {
                usePlayerItem(player, hand, stack);
                heal(1.0F);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY(1.0), getZ(), 3, 0.2, 0.2, 0.2, 0.0);
            }
            colony(level).forEach(burrow -> burrow.trustUntil(level.getGameTime() + TRUST_TIME));
        }
        return food ? InteractionResult.sidedSuccess(level().isClientSide()) : result;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof BurrowAnimal pup)) {
            return null;
        }
        pup.setCoat(otherParent instanceof BurrowAnimal other && random.nextBoolean() ? other.getCoat() : getCoat());
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(wildCoat(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(coatNamed(tag.getString("Coat")));
        setDenPos(NbtUtils.readBlockPos(tag, "Den").orElse(null));
    }

    /** Turns it to look along {@code yaw}, body and all. */
    protected void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    // --- Goals

    /** With no one on watch, it climbs onto its burrow and stands bolt upright, looking about. */
    private final class SentryGoal extends Goal {
        @Nullable
        private DenBlockEntity post;
        private int ticks;
        private int watch;
        private int cooldown;

        SentryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0) {
                return false;
            }
            cooldown = 20 + random.nextInt(20);
            if (isBaby() || isInLove() || wantsIn() || isFrightened()) {
                return false;
            }
            post = den();
            return post != null && level().getEntitiesOfClass(BurrowAnimal.class, getBoundingBox().inflate(SENTRY_SIGHT),
                    other -> other != BurrowAnimal.this && other.getType() == getType() && other.isAlive() && other.onWatch).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return post != null && !post.isRemoved() && !wantsIn() && !isFrightened() && !isInLove() && watch > 0 && ticks < 300;
        }

        @Override
        public void start() {
            ticks = 0;
            watch = WATCH_TIME / 2 + random.nextInt(WATCH_TIME / 2);
            onWatch = true; // from now, so no one else sets off to be it too
            walk();
        }

        @Override
        public void stop() {
            onWatch = false;
            post = null;
            cooldown = 200 + random.nextInt(400);
            endAction(Action.SENTRY);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (post != null) {
                getNavigation().moveTo(getNavigation().createPath(post.getBlockPos(), 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (post == null) {
                return;
            }
            Vec3 top = post.doorway();
            double away = Mth.square(getX() - top.x) + Mth.square(getZ() - top.z);
            if (away > 0.5 && !(getNavigation().isDone() && away < 1.6)) {
                ticks++;
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            ticks = 0;
            getNavigation().stop();
            watch--;
            if (getAction() == Action.NONE) {
                setAction(Action.SENTRY);
            }
            if (watch % 50 == 0) {
                float angle = random.nextFloat() * Mth.TWO_PI;
                getLookControl().setLookAt(getX() + Mth.cos(angle) * 8.0, getEyeY(), getZ() + Mth.sin(angle) * 8.0);
            }
        }
    }

    /** Homeless, it moves into a burrow with room or digs one; crowded out, it digs the colony another. */
    private final class BurrowGoal extends DigDenGoal<BurrowAnimal> {
        /** The most burrows they dig in one colony. */
        private static final int MOST = 5;

        BurrowGoal() {
            super(BurrowAnimal.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            if (wantsIn() || !digs() || isFrightened() || colony(level).size() >= MOST) {
                return false;
            }
            DenBlockEntity home = den();
            return home == null || !home.hasRoomFor(getType()) && random.nextInt(8) == 0;
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return colony(level).stream().filter(burrow -> burrow.hasRoomFor(getType())).findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            BlockPos centre = den != null ? den : blockPosition();
            for (int tries = 0; tries < 16; tries++) {
                int x = centre.getX() + random.nextInt(15) - 7;
                int z = centre.getZ() + random.nextInt(15) - 7;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            return Dens.canDigAt(level, pos, diggable()) && Dens.near(level, burrowPoi(), pos, 3).isEmpty();
        }

        @Override
        protected BlockState newDen() {
            return newBurrow();
        }

        @Override
        protected SoundEvent digSound() {
            return BurrowAnimal.this.digSound();
        }

        @Override
        protected void setDigging(boolean digging) {
            if (digging) {
                setAction(Action.DIGGING);
            } else {
                endAction(Action.DIGGING);
            }
        }
    }

    /** On a fine day it finds a sunny spot by its burrow and warms itself, facing the sun. */
    private final class SunGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int length;
        private int ticks;
        private int sunned;
        private int cooldown = 40;

        SunGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--cooldown > 0) {
                return false;
            }
            cooldown = 20 + random.nextInt(20);
            length = isInLove() || isFrightened() || wantsIn() ? 0 : sunTime();
            if (length <= 0) {
                return false;
            }
            BlockPos centre = den != null ? den : blockPosition();
            for (int tries = 0; tries < 10; tries++) {
                int x = centre.getX() + random.nextInt(7) - 3;
                int z = centre.getZ() + random.nextInt(7) - 3;
                BlockPos at = new BlockPos(x, level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(at.getY() - getBlockY()) <= 3 && io.github.reiko45.reikosfarming.pondturtle.PondTurtles.sunOn(level(), at)
                        && level().getFluidState(at).isEmpty() && level().getFluidState(at.below()).isEmpty()) {
                    spot = at;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 200 && sunned < length && !isFrightened() && !isInLove() && !wantsIn();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            sunned = 0;
        }

        @Override
        public void stop() {
            endAction(Action.SUNNING);
            spot = null;
            cooldown = sunned > 0 ? 300 + random.nextInt(600) : 20 + random.nextInt(20); // called away on its way there, it tries again soon
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (spot == null) {
                return;
            }
            if (sunned == 0 && distanceToSqr(Vec3.atBottomCenterOf(spot)) > 0.5 && !(getNavigation().isDone() && ticks > 5)) {
                if (ticks++ % 10 == 0) {
                    getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
                }
                return;
            }
            if (sunned++ == 0) {
                getNavigation().stop();
                setAction(Action.SUNNING);
            }
            face(level().getTimeOfDay(1.0F) > 0.5F ? -90.0F : 90.0F); // east in the morning, west after noon
        }
    }

    /** Now and then two of them stand up and spar, or rub noses. */
    private final class PlayGoal extends Goal {
        @Nullable
        private BurrowAnimal friend;
        private int ticks;
        private int played;

        PlayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(500)) != 0 || isFrightened() || wantsIn()) {
                return false;
            }
            List<BurrowAnimal> near = level().getEntitiesOfClass(BurrowAnimal.class, getBoundingBox().inflate(6.0, 2.0, 6.0),
                    other -> other != BurrowAnimal.this && other.getType() == getType() && other.getAction() == Action.NONE && !other.onWatch);
            friend = near.isEmpty() ? null : near.get(random.nextInt(near.size()));
            return friend != null;
        }

        @Override
        public boolean canContinueToUse() {
            return friend != null && friend.isAlive() && ticks < 200 && played < 60 && !isFrightened() && !friend.isFrightened();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            played = 0;
        }

        @Override
        public void stop() {
            if (friend != null) {
                friend.endAction(Action.PLAYING);
            }
            endAction(Action.PLAYING);
            friend = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (friend == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(friend);
            if (played == 0 && distanceToSqr(friend) > 0.8) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(friend, 1.2);
                }
                return;
            }
            if (played++ == 0) {
                getNavigation().stop();
                setAction(Action.PLAYING);
                friend.setAction(Action.PLAYING);
            }
            friend.getNavigation().stop();
            friend.getLookControl().setLookAt(BurrowAnimal.this);
        }
    }
}
