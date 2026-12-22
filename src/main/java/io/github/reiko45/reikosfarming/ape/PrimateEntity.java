package io.github.reiko45.reikosfarming.ape;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.jungle.FruitPicking;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What the great apes and the lemurs share. See {@link Apes}.
 *
 * <ul>
 *   <li>They live in troops: they keep together, take fright together, and sit down to {@linkplain GroomGoal groom} each other. A small
 *       baby rides on its mother's back.</li>
 *   <li>They're wild, and nobody's pets. But fed by hand one may come to {@linkplain #isTrusting() trust} people, and then its whole
 *       troop does.</li>
 *   <li>By day they sit about and eat, and have what's lying about that they like ({@link SnackGoal}).</li>
 * </ul>
 */
public abstract class PrimateEntity extends ClimbingAnimal {
    /** How far apart a troop spreads, how close one that's strayed comes back to, and how far off the rest can be, in blocks. */
    public static final double TROOP_SPREAD = 10.0;
    private static final double TROOP_CLOSE = 5.0;
    public static final double TROOP_SEARCH = 24.0;
    /** How near something scary may come before they're off. */
    public static final double THREAT_RANGE = 9.0;
    /** How long they stay scared, in ticks. */
    public static final int ALARM_TIME = 200;
    /** How big a troop grows by itself. */
    public static final int TROOP_FULL = 8;
    /** How long it takes over a bite, in ticks. */
    public static final int EAT_TIME = 80;
    /** A baby this young (its age is less) rides its mother's back. */
    private static final int RIDING_AGE = -6000;
    /** What the client shows as one is won over, or isn't quite: a tamed animal's hearts and smoke. */
    private static final byte WON_OVER = 7;
    private static final byte STILL_WARY = 6;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(PrimateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(PrimateEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(PrimateEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_ACTION = SynchedEntityData.defineId(PrimateEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(PrimateEntity.class, EntityDataSerializers.ITEM_STACK);

    /** What it's at, for how it holds itself. */
    public enum Action {
        NONE,
        /** Sat down, being groomed or just resting. */
        SIT,
        /** Sat down, eating what's in its hand. */
        EAT,
        /** Sat picking through somebody's coat. */
        GROOM,
        /** Sat fishing for termites with a stick. */
        FISH,
        /** Sat with a big leaf held over its head, out of the rain. */
        SHELTER,
        /** Stood up, beating its chest. */
        BEAT,
        /** Sat up in the sun, arms out. */
        SUN,
        /** Wafting its tail at a rival. */
        WAFT,
        /** Sat with its head thrown back, singing. */
        SING,
        /** Sat up to its chest in hot water, eyes shut. */
        SOAK,
        /** Bent over the water, rinsing what's in its hands. */
        WASH,
        /** Stood up, throwing a snowball. */
        THROW;

        private static final Action[] VALUES = values();

        static Action byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }

        /** Whether it's sat down on its rump. */
        public boolean isSitting() {
            return this == SIT || this == EAT || this == GROOM || this == FISH || this == SHELTER || this == SING || this == SOAK;
        }
    }

    /** What a troop that came together shares: its coat. */
    private static final class TroopData extends AgeableMob.AgeableMobGroupData {
        private final String coat;

        TroopData(String coat) {
            super(0.35F);
            this.coat = coat;
        }
    }

    /** Ticks it's still scared for, and what of. */
    private int alarm;
    @Nullable
    private Vec3 alarmFrom;
    /** Ticks it's still got to sit still for, being groomed. */
    private int sitTicks;
    /** The last day it might have had a baby. */
    private long birthDay = Long.MIN_VALUE;
    /** How many times it has groomed somebody. Not saved. */
    private int groomed;

    // Client side: how far it is into each pose, into sitting down, into sleep and up a trunk.
    private final Map<Action, Ease> poses = new EnumMap<>(Action.class);
    private final Ease sitting = new Ease(0.09F);
    private final Ease sleeping = new Ease(0.06F);
    private final Ease climbing = new Ease(0.2F);

    protected PrimateEntity(EntityType<? extends PrimateEntity> type, Level level) {
        super(type, level);
        for (Action action : Action.VALUES) {
            poses.put(action, new Ease(0.12F));
        }
    }

    // --- What each kind says about itself

    /** Its kind's coats by name, the usual one first. */
    public abstract List<String> coats();

    /** What it eats, and is won over and bred with. */
    public abstract TagKey<Item> food();

    /** What it sits eating when there's nothing of that about, only for show. */
    protected abstract ItemStack snack();

    protected abstract SoundEvent getCall();

    protected abstract SoundEvent getAlarmCall();

    /** Whether it goes up a tree when it's scared. */
    protected boolean climbs() {
        return true;
    }

    /** Whether it lives in a troop, and grooms the others. */
    protected boolean isSociable() {
        return true;
    }

    /** Its own goals, at priorities 3, 4 and 7, and how it sleeps, at 10. */
    protected abstract void addOwnGoals();

    @Override
    protected final void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FleeUpGoal());
        goalSelector.addGoal(2, new FleeGoal());
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new LureGoal());
        goalSelector.addGoal(8, new SitStillGoal());
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.15));
        goalSelector.addGoal(11, new KeepTogetherGoal());
        goalSelector.addGoal(12, new SnackGoal());
        goalSelector.addGoal(13, new GroomGoal());
        goalSelector.addGoal(14, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(15, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(16, new RandomLookAroundGoal(this));
        addOwnGoals();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_MALE, false);
        builder.define(DATA_TRUSTING, false);
        builder.define(DATA_ACTION, 0);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    // --- Looks

    public String getCoat() {
        List<String> coats = coats();
        int coat = entityData.get(DATA_COAT);
        return coats.get(coat >= 0 && coat < coats.size() ? coat : 0);
    }

    /** Gives it the coat called {@code name}, or its kind's usual one if there's none called that. */
    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, coats().indexOf(name)));
    }

    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** What it's at just now. Works on the client too. */
    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, action.ordinal());
    }

    /** What's in its hand, only to be seen there. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.copy());
    }

    // --- Trust

    /** Whether it has been won over with food. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
        if (trusting) {
            setPersistenceRequired();
            setTarget(null);
        }
    }

    /** It has been won over, and its whole troop with it. */
    public void winOver() {
        setTrusting(true);
        level().broadcastEntityEvent(this, WON_OVER);
        for (PrimateEntity other : troop()) {
            if (!other.isTrusting()) {
                other.setTrusting(true);
                level().broadcastEntityEvent(other, WON_OVER);
            }
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    /** Whether {@code player} is holding something it eats. */
    public boolean holdsFood(Player player) {
        return isFood(player.getMainHandItem()) || isFood(player.getOffhandItem());
    }

    @Override
    public boolean canFallInLove() {
        return isTrusting() && super.canFallInLove();
    }

    @Override
    public boolean canBeLeashed() {
        return isTrusting();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isTrusting() && isFood(stack)) {
            if (!level().isClientSide()) {
                fed(stack);
                usePlayerItem(player, hand, stack);
                if (random.nextDouble() < Apes.trustChance()) {
                    winOver();
                } else {
                    level().broadcastEntityEvent(this, STILL_WARY);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isTrusting() && isFood(stack) && getHealth() < getMaxHealth()) {
            if (!level().isClientSide()) {
                fed(stack);
                usePlayerItem(player, hand, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** It eats {@code stack}, or a piece of it. */
    protected void fed(ItemStack stack) {
        heal(FruitPicking.heals(stack));
        playSound(SoundEvents.GENERIC_EAT, 0.6F, getVoicePitch());
        gameEvent(GameEvent.EAT);
    }

    // --- The troop

    /** The others of its troop: its kind within {@value #TROOP_SEARCH} blocks. */
    public List<PrimateEntity> troop() {
        return level().getEntitiesOfClass(PrimateEntity.class, getBoundingBox().inflate(TROOP_SEARCH, 16.0, TROOP_SEARCH),
                other -> other != this && other.isAlive() && other.getType() == getType());
    }

    /** Whom they follow: the oldest of them. A baby follows its mother instead. */
    public PrimateEntity leader() {
        PrimateEntity leader = this;
        for (PrimateEntity other : troop()) {
            if (leads(other, leader)) {
                leader = other;
            }
        }
        return leader;
    }

    /** Whether {@code one} goes before {@code other}. */
    protected boolean leads(PrimateEntity one, PrimateEntity other) {
        if (one.isBaby() != other.isBaby()) {
            return !one.isBaby();
        }
        return one.getId() < other.getId();
    }

    // --- Fear

    @Override
    public boolean isScary(LivingEntity entity) {
        if (entity instanceof Player) {
            return !isTrusting() && isRunner(entity) && distanceToSqr(entity) < 16.0;
        }
        return entity.getType().is(Jungles.THREATS) && !entity.isBaby();
    }

    public boolean isAlarmed() {
        return alarm > 0;
    }

    /** Something's the matter at {@code from}: it cries out, and the whole troop makes off. Returns how many did besides it. */
    public int alarmTroop(Vec3 from) {
        playSound(getAlarmCall(), 1.4F, getVoicePitch());
        takeFright(from);
        List<PrimateEntity> troop = isSociable() ? troop() : List.of();
        troop.forEach(other -> other.takeFright(from));
        return troop.size();
    }

    /** It wakes, drops what it was at, and is scared for a while. */
    public void takeFright(Vec3 from) {
        setAsleep(false);
        sitTicks = 0;
        alarm = ALARM_TIME;
        alarmFrom = from;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            Vec3 from = source.getEntity() != null ? source.getEntity().position() : position();
            alarmTroop(from);
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();
        if (!(level() instanceof ServerLevel level)) {
            Action action = getAction();
            poses.forEach((pose, ease) -> ease.tick(pose == action));
            sitting.tick(action.isSitting() && !isAsleep());
            sleeping.tick(isAsleep());
            climbing.tick(isClimbing() && !onGround());
            return;
        }
        if (alarm > 0) {
            alarm--;
        } else if ((tickCount + getId()) % 10 == 0 && isAnxious() && isThreatened(THREAT_RANGE)) {
            scary().ifPresent(this::spot);
        }
        if (isBaby()) {
            rideMother();
        } else if (getVehicle() instanceof PrimateEntity) {
            stopRiding();
        }
        long day = Bears.dayOf(level);
        if (day != birthDay) {
            if (birthDay != Long.MIN_VALUE) {
                newDay(level);
            }
            birthDay = day;
        }
    }

    /** Whether it's on the lookout for something scary. */
    protected boolean isAnxious() {
        return !isPassenger();
    }

    private Optional<LivingEntity> scary() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(THREAT_RANGE),
                entity -> entity != this && entity.isAlive() && isScary(entity)).stream().findFirst();
    }

    /** It has spotted {@code threat}. */
    protected void spot(LivingEntity threat) {
        alarmTroop(threat.position());
    }

    /** A small baby holds on to its mother's back. */
    private void rideMother() {
        if (getVehicle() instanceof PrimateEntity mother) {
            if (getAge() > RIDING_AGE || mother.isInWater()) {
                stopRiding(); // big enough to go on its own feet
            } else {
                setAsleep(mother.isAsleep());
            }
            return;
        }
        if (isPassenger() || isLeashed() || getAge() > RIDING_AGE || (tickCount + getId()) % 20 != 0) {
            return;
        }
        level().getEntitiesOfClass(PrimateEntity.class, getBoundingBox().inflate(1.5),
                        other -> !other.isBaby() && !other.isMale() && other.isAlive() && !other.isVehicle() && other.getType() == getType()
                                && !other.isInWater())
                .stream().findFirst().ifPresent(this::startRiding);
    }

    /** A new day: a grown wild female in a troop that isn't full, with a male about, may have a baby. Returns it, or null. */
    @Nullable
    public PrimateEntity newDay(ServerLevel level) {
        if (isTrusting() || isBaby() || isMale() || random.nextDouble() >= Savanna.birthChance()) {
            return null;
        }
        List<PrimateEntity> troop = troop();
        if (troop.size() + 1 >= TROOP_FULL || troop.stream().noneMatch(other -> other.isMale() && !other.isBaby())
                || troop.stream().filter(PrimateEntity::isBaby).count() >= 2) {
            return null;
        }
        if (!(getBreedOffspring(level, this) instanceof PrimateEntity baby)) {
            return null;
        }
        baby.setAge(AgeableMob.BABY_START_AGE);
        baby.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
        return level.addFreshEntity(baby) ? baby : null;
    }

    // --- How it's drawn

    /** How far it is into {@code action}, 0 to 1. Client side. */
    public float getPose(Action action, float partialTick) {
        return poses.get(action).at(partialTick);
    }

    public float getSitting(float partialTick) {
        return sitting.at(partialTick);
    }

    public float getSleeping(float partialTick) {
        return sleeping.at(partialTick);
    }

    public float getClimbing(float partialTick) {
        return climbing.at(partialTick);
    }

    /** Long arms and tails reach outside the box it's hit by, and are still to be drawn when that's out of view. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.8, 0.8, 0.8);
    }

    // --- The rest

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof PrimateEntity baby)) {
            return null;
        }
        baby.setCoat(otherParent instanceof PrimateEntity other && random.nextBoolean() ? other.getCoat() : getCoat());
        baby.setMale(random.nextBoolean());
        baby.setTrusting(isTrusting());
        return baby;
    }

    /** Whether the {@code index}th of a troop is a male. */
    protected boolean isMaleInTroop(int index) {
        return index == 1 || random.nextInt(3) == 0;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        TroopData troop = groupData instanceof TroopData data ? data : new TroopData(coats().get(random.nextInt(coats().size())));
        setCoat(troop.coat);
        setMale(isMaleInTroop(troop.getGroupSize()));
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, troop);
        setHealth(getMaxHealth());
        return result;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : getCall();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 280;
    }

    @Override
    public float getVoicePitch() {
        float pitch = 1.0F + (random.nextFloat() - random.nextFloat()) * 0.1F;
        return isBaby() ? pitch + 0.5F : pitch;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat());
        tag.putBoolean("Male", isMale());
        tag.putBoolean("Trusting", isTrusting());
        if (birthDay != Long.MIN_VALUE) {
            tag.putLong("BirthDay", birthDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(tag.getString("Coat"));
        setMale(tag.getBoolean("Male"));
        entityData.set(DATA_TRUSTING, tag.getBoolean("Trusting"));
        birthDay = tag.contains("BirthDay") ? tag.getLong("BirthDay") : Long.MIN_VALUE;
    }

    // --- Sitting about

    /** It sits still for {@code ticks}: somebody's seeing to its coat. */
    public void sitStill(int ticks) {
        sitTicks = Math.max(sitTicks, ticks);
    }

    /** How many times it has groomed somebody. Not saved. */
    public int groomed() {
        return groomed;
    }

    /** Whether it has the peace to sit about: awake, not scared, and with nobody to see to. */
    public boolean isAtEase() {
        return !isAsleep() && !isAlarmed() && getTarget() == null && !isInLove() && !isPassenger() && !isInWater() && onGround();
    }

    /** It chews: crumbs of what's in its hand, and the sound of it. */
    protected void chew(int ticks) {
        if (ticks % 12 != 0 || getCarried().isEmpty() || !(level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 mouth = getEyePosition().add(getViewVector(1.0F).scale(getBbWidth() * 0.5)).add(0.0, -0.15, 0.0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCarried()), mouth.x, mouth.y, mouth.z, 4, 0.06, 0.05, 0.06, 0.03);
        playSound(SoundEvents.GENERIC_EAT, 0.35F, 0.9F + random.nextFloat() * 0.3F);
    }

    /** Another animal it could groom just now, or null: one of its troop that's at ease. */
    @Nullable
    protected LivingEntity someoneToGroom() {
        if (!isSociable()) {
            return null;
        }
        return level().getEntitiesOfClass(PrimateEntity.class, getBoundingBox().inflate(8.0, 3.0, 8.0),
                        other -> other != this && other.getType() == getType() && other.isAtEase() && other.getAction() == Action.NONE && !other.isBaby())
                .stream().findFirst().orElse(null);
    }

    /** It has groomed {@code other} from head to foot. */
    protected void groom(LivingEntity other) {
        groomed++;
        other.heal(1.0F);
        heal(1.0F);
    }

    // --- Goals

    /** Something scary about, or a blow: up the nearest tree, till it's quiet again. */
    private final class FleeUpGoal extends ClimbGoal {
        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            return climbs() && isAlarmed();
        }

        @Override
        public void start() {
            setAction(Action.NONE);
            super.start();
        }
    }

    /** With no tree to go up, it runs. */
    private final class FleeGoal extends PanicGoal {
        FleeGoal() {
            super(PrimateEntity.this, 1.5);
        }

        @Override
        protected boolean shouldPanic() {
            return isAlarmed() && getTarget() == null || isOnFire();
        }

        @Override
        protected boolean findRandomPosition() {
            Vec3 away = alarmFrom == null ? null : DefaultRandomPos.getPosAway(PrimateEntity.this, 12, 5, alarmFrom);
            if (away == null) {
                return super.findRandomPosition();
            }
            posX = away.x;
            posY = away.y;
            posZ = away.z;
            return true;
        }

        @Override
        public void start() {
            setAction(Action.NONE);
            super.start();
        }
    }

    /** Food held out draws one that trusts people, or by somebody crouching, any of them. */
    private final class LureGoal extends TemptGoal {
        LureGoal() {
            super(PrimateEntity.this, 1.05, PrimateEntity.this::isFood, false);
        }

        @Override
        public boolean canUse() {
            return !isAsleep() && super.canUse() && player != null && (isTrusting() || player.isCrouching());
        }
    }

    /** It sits still while its coat's seen to. */
    private final class SitStillGoal extends Goal {
        SitStillGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return sitTicks > 0 && isAtEase();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.SIT);
        }

        @Override
        public void tick() {
            sitTicks--;
        }

        @Override
        public void stop() {
            sitTicks = 0;
            setAction(Action.NONE);
        }
    }

    /** One that has strayed too far goes back to the others. */
    private final class KeepTogetherGoal extends Goal {
        @Nullable
        private PrimateEntity leader;
        private int nextLook;
        private int repath;

        KeepTogetherGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isSociable() || isLeashed() || isAsleep()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            leader = leader();
            return leader != PrimateEntity.this && distanceToSqr(leader) > TROOP_SPREAD * TROOP_SPREAD;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && distanceToSqr(leader) > TROOP_CLOSE * TROOP_CLOSE && !getNavigation().isStuck();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (leader != null && --repath <= 0) {
                repath = adjustedTickDelay(20);
                getNavigation().moveTo(leader, 1.0);
            }
        }

        @Override
        public void stop() {
            leader = null;
            getNavigation().stop();
        }
    }

    /** By day it goes for something it likes that's lying about, and sits down to eat it; now and then it finds itself something. */
    private final class SnackGoal extends Goal {
        private static final int SEARCH = 9;
        private static final int GIVE_UP_TIME = 200;

        @Nullable
        private ItemEntity dropped;
        private int ticks;
        private int eaten;
        private boolean real;

        SnackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (level().isNight() || !isAtEase()) {
                return false;
            }
            if ((tickCount + getId()) % 40 < 2) {
                dropped = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SEARCH, 3.0, SEARCH),
                                item -> item.isAlive() && item.onGround() && !item.hasPickUpDelay() && isFood(item.getItem()))
                        .stream().min(Comparator.comparingDouble(PrimateEntity.this::distanceToSqr)).orElse(null);
            }
            return dropped != null || getAction() == Action.NONE && random.nextInt(reducedTickDelay(500)) == 0; // not in the middle of grooming
        }

        @Override
        public boolean canContinueToUse() {
            return isAtEase() && (dropped != null ? ticks < GIVE_UP_TIME : eaten < EAT_TIME);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eaten = 0;
            real = false;
            if (dropped != null) {
                getNavigation().moveTo(dropped, 1.1);
            } else {
                carry(snack());
                sitDown();
            }
        }

        private void sitDown() {
            getNavigation().stop();
            setAction(Action.EAT);
        }

        @Override
        public void tick() {
            if (dropped != null) {
                ticks++;
                if (!dropped.isAlive()) {
                    dropped = null;
                    eaten = EAT_TIME; // somebody else had it
                    return;
                }
                getLookControl().setLookAt(dropped);
                double reach = 1.3 + getBbWidth() * 0.5;
                if (distanceToSqr(dropped) <= reach * reach) {
                    carry(dropped.getItem().split(1));
                    if (dropped.getItem().isEmpty()) {
                        dropped.discard();
                    }
                    dropped = null;
                    real = true;
                    sitDown();
                } else if (getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(dropped.getX(), dropped.getY(), dropped.getZ(), 1.0);
                }
                return;
            }
            if (eaten >= EAT_TIME) {
                return;
            }
            chew(++eaten);
            if (eaten >= EAT_TIME && real) {
                fed(getCarried());
            }
        }

        @Override
        public void stop() {
            if (real && eaten < EAT_TIME) {
                spawnAtLocation(getCarried()); // disturbed over a real one: it drops it
            }
            dropped = null;
            carry(ItemStack.EMPTY);
            setAction(Action.NONE);
        }
    }

    /** It sits down by one of its own, and goes through its coat. */
    private final class GroomGoal extends Goal {
        private static final int GROOM_TIME = 140;

        @Nullable
        private LivingEntity other;
        private int nextLook;
        private int ticks;
        private int groomedFor;

        GroomGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || level().isNight() || isBaby() || !isAtEase()) {
                return false;
            }
            nextLook = reducedTickDelay(groomInterval() + random.nextInt(60));
            other = someoneToGroom();
            return other != null;
        }

        @Override
        public boolean canContinueToUse() {
            return other != null && other.isAlive() && isAtEase() && ticks < 300 && groomedFor < GROOM_TIME
                    && !(other instanceof PrimateEntity primate && !primate.isAtEase());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            groomedFor = 0;
        }

        @Override
        public void tick() {
            if (other == null || groomedFor >= GROOM_TIME) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(other, 30.0F, 30.0F);
            double reach = 0.7 + (getBbWidth() + other.getBbWidth()) * 0.5;
            if (groomedFor == 0 && distanceToSqr(other) > reach * reach) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(other, 1.0);
                } else if (getNavigation().isDone()) {
                    getMoveControl().setWantedPosition(other.getX(), other.getY(), other.getZ(), 0.9);
                }
                return;
            }
            if (groomedFor++ == 0) {
                getNavigation().stop();
                setAction(Action.GROOM);
                if (other instanceof PrimateEntity primate) {
                    primate.sitStill(GROOM_TIME);
                } else if (other instanceof Mob mob) {
                    mob.getNavigation().stop();
                }
            }
            yBodyRot = Mth.rotLerp(0.3F, yBodyRot, yHeadRot);
            if (groomedFor == GROOM_TIME) {
                groom(other);
            }
        }

        @Override
        public void stop() {
            other = null;
            setAction(Action.NONE);
        }
    }

    /** How long, at the least, between looking for somebody to groom, in ticks. */
    protected int groomInterval() {
        return 500;
    }

    /** At night it sleeps up in a tree: for the kinds that do, among {@link #addOwnGoals its own goals}. */
    protected final class RoostGoal extends ClimbGoal {
        public RoostGoal() {
            super(1.1);
        }

        @Override
        protected boolean wantsUp() {
            return level().isNight() && !isInLove();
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

    /** Or curled up where it is, if there's no tree. */
    protected final class SleepHereGoal extends Goal {
        public SleepHereGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && isAtEase() && getNavigation().isDone() && random.nextInt(reducedTickDelay(60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && isAsleep() && !isAlarmed();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }
}
