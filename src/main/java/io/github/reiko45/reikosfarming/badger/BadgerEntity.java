package io.github.reiko45.reikosfarming.badger;

import io.github.reiko45.reikosfarming.disease.CropDiseases;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A badger: low, broad and heavy-set on short, strong legs with long digging claws, grey-coated with a white face striped black
 * from nose to ear, and a stubby tail. See {@link Badgers}.
 *
 * <ul>
 *   <li>It sleeps by day in its sett (where it isn't in the world at all), or, with no sett and none to dig, curled up where it
 *       is. At dusk it comes out to forage.</li>
 *   <li>At night it eats the slugs and beetles off the crops round its sett ({@link BadgerForageGoal}), up to
 *       {@code badgerAppetite} crops a night, and here and there digs a snuffle hole in the grass after worms. At dawn it goes
 *       home; a homeless one moves into a sett with room nearby, or digs one where it stands.</li>
 *   <li>A grown badger bites whoever hurts it, and calms down {@value #CALM_TIME} ticks after the last blow; a cub runs. Reach
 *       for one with an empty hand and it growls at you.</li>
 *   <li>It breeds on earthworms and sweet berries; its cubs live in the sett with the clan.</li>
 * </ul>
 */
public class BadgerEntity extends Animal {
    /** How long after the last blow a biting badger calms down, in ticks. */
    public static final int CALM_TIME = 200;
    /** How long it noses at a crop (or a patch of grass) before it's found what it's after, in ticks. */
    public static final int SNUFFLE_TIME = 30;
    /** How many snuffle holes it digs in a night, at most. */
    public static final int SCRAPES_A_NIGHT = 3;
    /** The chance it stops to dig a snuffle hole when it pauses on its night's wander. */
    private static final float SCRAPE_CHANCE = 0.35F;
    /** How long it tries to get home at dawn before it finds its way in all the same, in ticks. */
    private static final int HOMING_TIME = 400;
    /** How close to its sett it must be to find its way in all the same, in blocks. */
    private static final int HOMING_REACH = 24;
    private static final byte SNUFFLE_EVENT = 123;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BadgerEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(BadgerEntity.class, EntityDataSerializers.BOOLEAN);

    /** A badger's coat. */
    public enum Coat {
        /** The usual: a grizzled grey back, black legs and belly, a white face with a black stripe through each eye. */
        GREY("grey"),
        /** Rare and sandy-red all over where others are grey and black (an erythristic badger), its stripes a russet brown. */
        GINGER("ginger"),
        /** Rarer still: dark nearly all over, the face stripes only a little paler. */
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
            return id >= 0 && id < coats.length ? coats[id] : GREY;
        }

        public static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return GREY;
        }

        /** A wild badger's coat: grey mostly, one in forty ginger, one in sixty dark. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(120);
            return roll < 3 ? GINGER : roll < 5 ? DARK : GREY;
        }

        /** A cub's coat: like one parent or the other, and now and then grey for all that (the rare coats run thin). */
        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            if (a != b && random.nextInt(4) == 0) {
                return GREY;
            }
            return random.nextBoolean() ? a : b;
        }
    }

    /** The sett it lives in, or null. */
    @Nullable
    private BlockPos home;
    /** How many crops' bugs it has eaten tonight, how many snuffle holes it's dug, and which night that was. */
    private int mealsTonight;
    private int scrapesTonight;
    private long mealNight = Long.MIN_VALUE;
    /** The last night it was out, so its clan's heap grows only from a night's digging. */
    private long lastNightOut = Long.MIN_VALUE;
    /** When it calms down after a fight, as a game time. */
    private long calmAt;
    /** How many crops' bugs it has eaten, and snuffle holes it has dug. Not saved. */
    private int meals;
    private int scrapes;
    /** Client side: ticks left of a snuffle. */
    private int snuffleTicks;

    public BadgerEntity(EntityType<? extends BadgerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ARMOR, 2.0)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BiteBackGoal());
        goalSelector.addGoal(1, new CubPanicGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.0, stack -> stack.is(Badgers.FOOD), false));
        goalSelector.addGoal(4, new GoHomeGoal());
        goalSelector.addGoal(5, new BadgerForageGoal(this));
        goalSelector.addGoal(6, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(7, new BedDownGoal());
        goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(9, new NightStrollGoal());
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new StandUpForItselfGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.GREY.ordinal());
        builder.define(DATA_ASLEEP, false);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // --- Where it lives

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** Makes it live in the sett at {@code sett} (or nowhere), and keep within foraging reach of it. */
    public void setHome(@Nullable BlockPos sett) {
        home = sett == null ? null : sett.immutable();
        if (home != null) {
            setPersistenceRequired();
            if (!isLeashed()) {
                restrictTo(home, Badgers.radius());
            }
        } else if (!isLeashed()) {
            clearRestriction();
        }
    }

    /** Its sett, if it's loaded and it's still one of the clan there. */
    @Nullable
    public BadgerSettBlockEntity homeSett() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof BadgerSettBlockEntity sett)) {
            return null;
        }
        return sett.isMember(this) ? sett : null;
    }

    /** Whether it's out and about now: at night. */
    public boolean isOut() {
        return Badgers.isNight(level());
    }

    /** Whether it was out foraging this past night. */
    public boolean wasOutTonight() {
        return lastNightOut == Badgers.nightOf(level());
    }

    // --- Asleep

    /** Whether it's asleep, curled up. Works on the client too. */
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        if (asleep != isAsleep()) {
            entityData.set(DATA_ASLEEP, asleep);
            if (asleep) {
                getNavigation().stop();
            }
        }
    }

    /** Asleep, it doesn't move, or think. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    // --- Biting back

    /** Whether it's a grown badger, which bites whoever hurts it. */
    public boolean bitesBack() {
        return !isBaby();
    }

    @Override
    public void setTarget(@Nullable LivingEntity target) {
        if (target != null && getTarget() != target) {
            calmAt = level().getGameTime() + CALM_TIME;
            if (!level().isClientSide()) {
                playSound(Badgers.GROWL.get(), 1.0F, getVoicePitch());
            }
        }
        super.setTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
            if (getTarget() != null) {
                calmAt = level().getGameTime() + CALM_TIME;
            }
        }
        return hurt;
    }

    // --- Foraging

    /** How many more crops' bugs it can eat tonight. */
    public int mealsLeft() {
        newNight();
        return Math.max(0, Badgers.appetite() - mealsTonight);
    }

    /** How many more snuffle holes it may dig tonight. */
    public int scrapesLeft() {
        newNight();
        return Math.max(0, SCRAPES_A_NIGHT - scrapesTonight);
    }

    private void newNight() {
        long night = Badgers.nightOf(level());
        if (night != mealNight) {
            mealNight = night;
            mealsTonight = 0;
            scrapesTonight = 0;
        }
    }

    public int meals() {
        return meals;
    }

    public int scrapes() {
        return scrapes;
    }

    /** It snuffles about with its nose down (drawn on the client), grunting. */
    public void snuffle() {
        level().broadcastEntityEvent(this, SNUFFLE_EVENT);
        playSound(Badgers.SNUFFLE.get(), 0.7F, getVoicePitch());
    }

    /** It eats the slugs and beetles off {@code crop}: they're gone, the crop's left be, and its sett counts the meal. */
    public void eatBugsOff(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.25, crop.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        playSound(Badgers.SNUFFLE.get(), 0.8F, getVoicePitch() * 1.1F);
        newNight();
        mealsTonight++;
        meals++;
        BadgerSettBlockEntity sett = homeSett();
        if (sett != null) {
            sett.recordMeal();
        }
    }

    /**
     * It digs a snuffle hole after worms in the grass it's standing on: the grass is scraped back to dirt (it grows back over).
     * Returns whether it dug one: only in grass, with snuffle holes allowed ({@code badgerScrapes}) and mobs allowed to change
     * blocks, and not more than {@value #SCRAPES_A_NIGHT} a night.
     */
    public boolean scrape(ServerLevel level) {
        if (isBaby() || !onGround() || scrapesLeft() <= 0 || !Badgers.scrapes() || !EventHooks.canEntityGrief(level, this)) {
            return false;
        }
        BlockPos ground = getBlockPosBelowThatAffectsMyMovement();
        BlockState state = level.getBlockState(ground);
        if (!state.is(Badgers.SCRAPEABLE)) {
            return false;
        }
        snuffle();
        level.setBlockAndUpdate(ground, Blocks.DIRT.defaultBlockState());
        level.gameEvent(GameEvent.BLOCK_CHANGE, ground, GameEvent.Context.of(this, state));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), getX(), getY() + 0.1, getZ(), 8, 0.2, 0.05, 0.2, 0.0);
        playSound(Badgers.DIG.get(), 0.7F, getVoicePitch());
        newNight();
        scrapesTonight++;
        scrapes++;
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            if (snuffleTicks > 0) {
                snuffleTicks--;
            }
            return;
        }
        if (isOut()) {
            lastNightOut = Badgers.nightOf(level());
        }
        if (isAsleep() && (isOut() || isInWater() || isInLove() || getTarget() != null)) {
            setAsleep(false);
        }
        if (getTarget() != null && (level().getGameTime() >= calmAt || !bitesBack())) {
            setTarget(null);
        }
        if (tickCount % 20 == 0) {
            checkHome();
        }
    }

    /** Forgets a sett that's gone (or one it's no longer of); one with none moves into a sett with room nearby. */
    private void checkHome() {
        if (home != null && level().isLoaded(home) && homeSett() == null) {
            setHome(null);
        }
        if (home == null && tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            Badgers.settWithRoomNear(level, blockPosition(), Badgers.SETT_SEARCH).ifPresent(sett -> sett.join(this));
        }
    }

    /**
     * Digs itself a sett where it stands, its hole facing the way it faces, if it may ({@code badgerDigsSetts}, and mobs may
     * change blocks) and the ground is soft enough. Returns the sett, or null.
     */
    @Nullable
    public BadgerSettBlockEntity digSett(ServerLevel level) {
        if (isBaby() || home != null || !Badgers.digsSetts() || !EventHooks.canEntityGrief(level, this) || !onGround()) {
            return null;
        }
        BlockPos at = blockPosition();
        Direction facing = getDirection();
        if (!Badgers.canDigSettAt(level, at, facing)) {
            return null;
        }
        BlockState ground = level.getBlockState(at.below());
        level.setBlockAndUpdate(at, Badgers.SETT.get().defaultBlockState().setValue(BadgerSettBlock.FACING, facing));
        level.gameEvent(GameEvent.BLOCK_PLACE, at, GameEvent.Context.of(this, ground));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), getX(), getY() + 0.2, getZ(), 16, 0.3, 0.1, 0.3, 0.0);
        playSound(Badgers.DIG.get(), 1.0F, getVoicePitch());
        if (!(level.getBlockEntity(at) instanceof BadgerSettBlockEntity sett)) {
            return null;
        }
        sett.join(this);
        // Out of the hole it's just dug, to go in by its mouth.
        Vec3 door = Badgers.doorOf(at, facing);
        moveTo(door.x, getY(), door.z, getYRot(), getXRot());
        return sett;
    }

    // --- How it's drawn

    /** How far down its nose is for a snuffle, 0 to 1. Client side. */
    public float getSnuffle(float partialTick) {
        if (snuffleTicks <= 0) {
            return 0.0F;
        }
        float t = snuffleTicks - partialTick;
        return Mth.clamp(Math.min(t, SNUFFLE_TIME - t) / 5.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SNUFFLE_EVENT) {
            snuffleTicks = SNUFFLE_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Players

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty()) {
            if (!level().isClientSide()) {
                if (isAsleep()) {
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.badger.asleep"), true);
                } else {
                    getLookControl().setLookAt(player);
                    playSound(Badgers.GROWL.get(), 1.0F, getVoicePitch());
                    player.displayClientMessage(Component.translatable("entity.reikosfarming.badger.growls"), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack) && isAsleep()) {
            setAsleep(false); // it wakes for a treat
        }
        return super.mobInteract(player, hand);
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Badgers.FOOD);
    }

    /** A cub takes after its parents, and lives in a parent's sett, room allowing. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        BadgerEntity cub = Badgers.ENTITY.get().create(level);
        if (cub != null) {
            Coat other = otherParent instanceof BadgerEntity badger ? badger.getCoat() : getCoat();
            cub.setCoat(Coat.inherit(getCoat(), other, random));
            BadgerSettBlockEntity sett = homeSett();
            if ((sett == null || !sett.hasRoom()) && otherParent instanceof BadgerEntity badger) {
                sett = badger.homeSett();
            }
            if (sett != null && sett.hasRoom()) {
                sett.join(cub);
            }
        }
        return cub;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : getTarget() != null ? Badgers.GROWL.get() : Badgers.SNUFFLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 240;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Badgers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Badgers.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.1F, 1.1F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (home != null) {
            tag.put("Sett", NbtUtils.writeBlockPos(home));
        }
        if (mealNight != Long.MIN_VALUE) {
            tag.putLong("MealNight", mealNight);
            tag.putInt("MealsTonight", mealsTonight);
            tag.putInt("ScrapesTonight", scrapesTonight);
        }
        if (lastNightOut != Long.MIN_VALUE) {
            tag.putLong("LastNightOut", lastNightOut);
        }
        tag.putBoolean("Asleep", isAsleep());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setHome(NbtUtils.readBlockPos(tag, "Sett").orElse(null));
        mealNight = tag.contains("MealNight") ? tag.getLong("MealNight") : Long.MIN_VALUE;
        mealsTonight = tag.getInt("MealsTonight");
        scrapesTonight = tag.getInt("ScrapesTonight");
        lastNightOut = tag.contains("LastNightOut") ? tag.getLong("LastNightOut") : Long.MIN_VALUE;
        setAsleep(tag.getBoolean("Asleep"));
    }

    // --- Goals

    /** A grown badger turns on whoever hurt it, jaws first. */
    private final class BiteBackGoal extends MeleeAttackGoal {
        BiteBackGoal() {
            super(BadgerEntity.this, 1.3, true);
        }

        @Override
        public boolean canUse() {
            return bitesBack() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return bitesBack() && super.canContinueToUse();
        }
    }

    /** A cub runs when it's hurt. */
    private final class CubPanicGoal extends PanicGoal {
        CubPanicGoal() {
            super(BadgerEntity.this, 1.5);
        }

        @Override
        protected boolean shouldPanic() {
            return super.shouldPanic() && (!bitesBack() || isOnFire() || isFreezing());
        }
    }

    /** Hurt, a grown badger turns on whoever hurt it. */
    private final class StandUpForItselfGoal extends HurtByTargetGoal {
        StandUpForItselfGoal() {
            super(BadgerEntity.this);
        }

        @Override
        public boolean canUse() {
            return bitesBack() && super.canUse();
        }
    }

    /** At dawn it trundles home to its sett and goes in to sleep. */
    private final class GoHomeGoal extends Goal {
        private int tries;

        GoHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isOut() || home == null || isInLove() || getTarget() != null) {
                return false;
            }
            BadgerSettBlockEntity sett = homeSett();
            return sett != null && sett.canAdmit(BadgerEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            tries = 0;
            walk();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            BadgerSettBlockEntity sett = homeSett();
            if (sett == null || home == null) {
                return;
            }
            tries++;
            Vec3 door = Badgers.doorOf(home, sett.getBlockState().getValue(BadgerSettBlock.FACING));
            double distance = position().distanceToSqr(door);
            // At the hole, it goes in; if it can't find its way there for a while, it gets home all the same.
            if (distance < 1.2 || tries > HOMING_TIME && distance < HOMING_REACH * HOMING_REACH) {
                sett.admit(BadgerEntity.this);
                return;
            }
            if (tries % 20 == 0 || getNavigation().isDone()) {
                walk();
            }
            getLookControl().setLookAt(door);
        }

        private void walk() {
            BadgerSettBlockEntity sett = homeSett();
            if (sett != null && home != null) {
                Vec3 door = Badgers.doorOf(home, sett.getBlockState().getValue(BadgerSettBlock.FACING));
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(door), 0), 1.0);
            }
        }
    }

    /** By day, with no sett to go to, it digs one where it stands if it can; if not it curls up there to sleep. */
    private final class BedDownGoal extends Goal {
        private int ticks;

        BedDownGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isOut() || isAsleep() || isInLove() || !onGround() || isInWater() || getTarget() != null) {
                return false;
            }
            BadgerSettBlockEntity sett = homeSett();
            return sett == null || !sett.canAdmit(BadgerEntity.this);
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isAsleep() && !isInLove() && getTarget() == null && homeSett() == null;
        }

        @Override
        public void start() {
            ticks = 0;
            if (level() instanceof ServerLevel level && homeSett() == null) {
                digSett(level);
            }
        }

        @Override
        public void tick() {
            if (++ticks > 40 && homeSett() == null) {
                setAsleep(true);
            }
        }
    }

    /** At night it wanders about, nosing through the grass, and now and then digs a snuffle hole after worms. */
    private final class NightStrollGoal extends WaterAvoidingRandomStrollGoal {
        NightStrollGoal() {
            super(BadgerEntity.this, 1.0);
            setInterval(60);
        }

        @Override
        public boolean canUse() {
            return isOut() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && super.canContinueToUse();
        }

        @Override
        public void stop() {
            super.stop();
            if (isOut() && level() instanceof ServerLevel level && random.nextFloat() < SCRAPE_CHANCE) {
                if (!scrape(level)) {
                    snuffle();
                }
            }
        }
    }
}
