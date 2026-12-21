package io.github.reiko45.reikosfarming.otter;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * A river otter: long, sleek and supple, with a broad flat head, small ears, white whiskers, a pale throat, webbed feet and a
 * long, thick tail tapering to a point. Quick as a fish in the water, bounding on land. See {@link Otters}.
 *
 * <ul>
 *   <li>By day it fishes and plays; at night it curls up on the bank, by its holt if it has one.</li>
 *   <li>It hunts the wild fish swimming near it, diving after them, and dives for crayfish and fish where there are none. A
 *       hungry otter eats its catch, floating on its back (or sat on the bank) with it in its paws; a fed one with a holt takes
 *       some of its catches home and leaves them in the larder.</li>
 *   <li>Fed and happy, it plays: belly slides down the bank into the water again and again, juggling a pebble, or a romp with
 *       another otter.</li>
 *   <li>With a wolf, a dog, an alligator or a bear close by, it makes for the water. It breeds on fish.</li>
 * </ul>
 */
public class OtterEntity extends Animal {
    /** How long after a meal it's hungry again, in ticks: otters eat a lot. */
    public static final int HUNGER_TIME = 2400;
    /** How long it takes over a fish, a dive, a juggle and a romp, in ticks. */
    public static final int EAT_TIME = 50;
    public static final int DIVE_TIME = 80;
    public static final int JUGGLE_TIME = 80;
    public static final int ROMP_TIME = 100;
    /** How far it hunts fish, and looks for a bank to slide down. */
    public static final int HUNT_RANGE = 12;
    public static final int SLIDE_SEARCH = 8;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(OtterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(OtterEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(OtterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(OtterEntity.class, EntityDataSerializers.ITEM_STACK);

    /** What it's up to: nothing in particular, a belly slide, juggling, eating, romping, or under on a dive. */
    public enum Action {
        NONE, SLIDING, JUGGLING, EATING, ROMPING, DIVING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** An otter's fur. */
    public enum Coat {
        /** The usual: rich dark brown, glossy when wet, with a pale silvery-cream throat and chest. */
        BROWN("brown"),
        /** Darker, nearly black-brown all over, the throat greyer. */
        DARK("dark"),
        /** Rare: pale, silvery fawn all over. */
        PALE("pale");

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

        /** A wild otter's coat: brown mostly, one in five dark, one in forty pale. */
        public static Coat wild(RandomSource random) {
            int roll = random.nextInt(40);
            return roll == 0 ? PALE : roll < 9 ? DARK : BROWN;
        }

        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            if (random.nextInt(40) == 0) {
                return PALE;
            }
            return random.nextBoolean() ? a : b;
        }
    }

    /** The holt it lives in, or null. */
    @Nullable
    private BlockPos home;
    private long lastMeal = Long.MIN_VALUE;
    /** Another otter that wants a romp with it, and for how long. Not saved. */
    @Nullable
    private OtterEntity rompPartner;
    private int rompInvite;
    /** What it has done: fish caught, eaten, brought home, slides, juggles and romps. Not saved. */
    private int caught;
    private int eaten;
    private int brought;
    private int slides;
    private int juggles;
    private int romps;
    /** Client side: ticks since its action changed. */
    private int actionTicks;
    private Action shownAction = Action.NONE;

    public OtterEntity(EntityType<? extends OtterEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(NeoForgeMod.SWIM_SPEED, 2.4);
    }

    /** Otters come out on the banks of rivers and lakes: on soil, sand or grass, in the light. */
    public static boolean checkOtterSpawnRules(EntityType<OtterEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos,
            RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.ANIMALS_SPAWNABLE_ON) || below.is(BlockTags.SAND) || below.is(BlockTags.DIRT))
                && Animal.isBrightEnoughToSpawn(level, pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this) {
            @Override
            public boolean canUse() {
                return getAction() != Action.DIVING && super.canUse();
            }
        });
        goalSelector.addGoal(1, new PanicGoal(this, 1.6));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 8.0F, 1.3, 1.6,
                entity -> entity.getType().is(Otters.THREATS)));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, stack -> stack.is(Otters.FOOD), false));
        goalSelector.addGoal(5, new CatchGoal());
        goalSelector.addGoal(6, new HuntGoal());
        // A game is played out before any dive for fun. Only a fed otter plays, so a hungry one still dives for its supper.
        goalSelector.addGoal(7, new PlayGoal());
        goalSelector.addGoal(8, new DiveGoal());
        goalSelector.addGoal(9, new RestGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new RandomStrollGoal(this, 1.0, 60) {
            @Override
            public boolean canUse() {
                return !isAsleep() && super.canUse();
            }
        });
        goalSelector.addGoal(12, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(13, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.BROWN.ordinal());
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** The fish in its mouth (or its paws), or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack fish) {
        entityData.set(DATA_CARRIED, fish.isEmpty() ? ItemStack.EMPTY : fish.copyWithCount(1));
    }

    public int caught() {
        return caught;
    }

    public int eaten() {
        return eaten;
    }

    public int brought() {
        return brought;
    }

    public int slides() {
        return slides;
    }

    public int juggles() {
        return juggles;
    }

    public int romps() {
        return romps;
    }

    // --- Home

    @Nullable
    public BlockPos getHome() {
        return home;
    }

    public void setHome(@Nullable BlockPos holt) {
        home = holt == null ? null : holt.immutable();
        if (home != null) {
            setPersistenceRequired();
            if (!isLeashed()) {
                restrictTo(home, Otters.HOLT_SEARCH);
            }
        } else if (!isLeashed()) {
            clearRestriction();
        }
    }

    /** Its holt, if it's loaded and it still lives there. */
    @Nullable
    public OtterHoltBlockEntity homeHolt() {
        if (home == null || !level().isLoaded(home) || !(level().getBlockEntity(home) instanceof OtterHoltBlockEntity holt)) {
            return null;
        }
        return holt.isHomeOf(this) ? holt : null;
    }

    /** Whether it's up and about: by day. */
    public boolean isOut() {
        return !level().isNight();
    }

    // --- Hunger and fish

    public boolean isHungry() {
        return lastMeal == Long.MIN_VALUE || level().getGameTime() - lastMeal >= HUNGER_TIME;
    }

    public void fed() {
        lastMeal = level().getGameTime();
    }

    /** It catches {@code fish}: the fish is gone and it has it in its mouth. */
    public void catchFish(Entity fish) {
        carry(Otters.catchOf(fish));
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE, fish.getX(), fish.getY() + 0.2, fish.getZ(), 8, 0.2, 0.1, 0.2, 0.05);
        }
        fish.discard();
        caught++;
        playSound(Otters.CHIRP.get(), 0.8F, getVoicePitch());
    }

    /** It eats what it's carrying. */
    public void eatCarried() {
        ItemStack fish = getCarried();
        if (fish.isEmpty()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, fish), getX(), getY() + 0.4, getZ(), 8, 0.15, 0.1, 0.15, 0.05);
        }
        playSound(Otters.MUNCH.get(), 0.8F, getVoicePitch());
        carry(ItemStack.EMPTY);
        heal(3.0F);
        fed();
        eaten++;
    }

    /** It leaves what it's carrying in its holt's larder. Returns whether there was room. */
    public boolean bringHome(OtterHoltBlockEntity holt) {
        ItemStack fish = getCarried();
        if (fish.isEmpty() || !holt.store(fish)) {
            return false;
        }
        carry(ItemStack.EMPTY);
        brought++;
        playSound(Otters.CHIRP.get(), 0.7F, getVoicePitch() * 1.1F);
        return true;
    }

    /** The nearest wild fish within {@value #HUNT_RANGE} blocks it may take, or null. */
    @Nullable
    public Entity findPrey() {
        List<Entity> fish = level().getEntities(this, getBoundingBox().inflate(HUNT_RANGE, 6, HUNT_RANGE), Otters::isPrey);
        Entity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Entity found : fish) {
            double distance = found.distanceToSqr(this);
            if (distance < bestDistance) {
                best = found;
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Whether there's water at least two blocks deep under it, to dive in. */
    public boolean isOverDeepWater() {
        BlockPos at = blockPosition();
        return level().getFluidState(at).is(FluidTags.WATER) && level().getFluidState(at.below()).is(FluidTags.WATER);
    }

    // --- Play

    /** A spot on the bank to slide down into the water from, and which way: land a block above the water's surface. Or null. */
    @Nullable
    public Slide findSlide() {
        Level level = level();
        BlockPos at = blockPosition();
        Slide best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-SLIDE_SEARCH, -2, -SLIDE_SEARCH), at.offset(SLIDE_SEARCH, 3, SLIDE_SEARCH))) {
            double distance = pos.distSqr(at);
            if (distance >= bestDistance || !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()
                    || !level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty()
                    || !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                    || hasRestriction() && !isWithinRestriction(pos)) {
                continue;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos over = pos.relative(side);
                if (level.getBlockState(over).getCollisionShape(level, over).isEmpty() && level.getFluidState(over).isEmpty()
                        && level.getFluidState(over.below()).is(FluidTags.WATER)) {
                    best = new Slide(pos.immutable(), side);
                    bestDistance = distance;
                    break;
                }
            }
        }
        return best;
    }

    /** Where an otter slides from, and the way down to the water. */
    public record Slide(BlockPos top, Direction toWater) {
    }

    /** {@code other} wants a romp: it'll join in if it's free. */
    public void inviteToRomp(OtterEntity other) {
        rompPartner = other;
        rompInvite = 40;
    }

    /** Whether it's free to play: up, fed, not carrying or busy. */
    public boolean isFreeToPlay() {
        return isOut() && !isAsleep() && !isHungry() && getCarried().isEmpty() && getAction() == Action.NONE && !isInLove();
    }

    // --- Asleep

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

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    @Override
    public int getMaxAirSupply() {
        return 4800;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            Action action = getAction();
            if (action != shownAction) {
                shownAction = action;
                actionTicks = 0;
            } else {
                actionTicks++;
            }
            return;
        }
        if (isAsleep() && (isOut() || isInWater() || isInLove())) {
            setAsleep(false);
        }
        if (rompInvite > 0 && --rompInvite == 0) {
            rompPartner = null;
        }
        if (tickCount % 20 == 0) {
            checkHome();
        }
    }

    public int getActionTicks() {
        return actionTicks;
    }

    private void checkHome() {
        if (home != null && level().isLoaded(home)) {
            OtterHoltBlockEntity holt = homeHolt();
            if (holt == null) {
                setHome(null);
            } else {
                holt.saw(this);
            }
        }
        if (home == null && !isBaby() && tickCount % 100 == 0 && level() instanceof ServerLevel level) {
            for (OtterHoltBlockEntity holt : Otters.holtsNear(level, blockPosition(), Otters.HOLT_SEARCH)) {
                if (holt.hasRoom() && holt.isWaterside() && holt.takeIn(this)) {
                    break;
                }
            }
        }
    }

    // --- Breeding and spawning

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Otters.FOOD);
    }

    /** A pup takes after its parents, and lives in their holt if there's room. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        OtterEntity pup = Otters.ENTITY.get().create(level);
        if (pup != null) {
            Coat other = otherParent instanceof OtterEntity otter ? otter.getCoat() : getCoat();
            pup.setCoat(Coat.inherit(getCoat(), other, random));
            OtterHoltBlockEntity holt = homeHolt();
            if (holt == null && otherParent instanceof OtterEntity otter) {
                holt = otter.homeHolt();
            }
            if (holt != null) {
                holt.takeIn(pup);
            }
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (isAsleep()) {
            return null;
        }
        Action action = getAction();
        return action == Action.ROMPING || action == Action.JUGGLING || action == Action.SLIDING ? Otters.CHUCKLE.get() : Otters.CHIRP.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Otters.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Otters.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
        if (home != null) {
            tag.put("Holt", NbtUtils.writeBlockPos(home));
        }
        if (lastMeal != Long.MIN_VALUE) {
            tag.putLong("LastMeal", lastMeal);
        }
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Coat.byName(tag.getString("Coat")));
        setHome(NbtUtils.readBlockPos(tag, "Holt").orElse(null));
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : Long.MIN_VALUE;
        if (tag.contains("Carried")) {
            carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")));
        }
    }

    // --- Goals

    /** With a fish: a hungry otter eats it; a fed one with a holt takes it home some of the time; otherwise it eats it anyway. */
    private final class CatchGoal extends Goal {
        private boolean bringing;
        private int ticks;
        private int eating;

        CatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isAsleep();
        }

        @Override
        public boolean canContinueToUse() {
            return !getCarried().isEmpty() && ticks < 700;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
            OtterHoltBlockEntity holt = homeHolt();
            bringing = !isHungry() && holt != null && holt.hasRoomFor(getCarried()) && random.nextDouble() < Otters.shareChance();
            if (bringing) {
                walkHome();
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (bringing) {
                OtterHoltBlockEntity holt = homeHolt();
                if (holt == null || home == null || ticks > 500) {
                    bringing = false;
                    return;
                }
                Vec3 door = Otters.doorOf(home, holt.facing());
                if (position().distanceToSqr(door) < 1.5) {
                    if (!bringHome(holt)) {
                        bringing = false;
                    }
                } else if (ticks % 20 == 1 || getNavigation().isDone()) {
                    walkHome();
                }
                return;
            }
            getNavigation().stop();
            setAction(Action.EATING);
            if (++eating % 12 == 0) {
                playSound(Otters.MUNCH.get(), 0.5F, getVoicePitch());
            }
            if (eating >= EAT_TIME) {
                eatCarried();
            }
        }

        private void walkHome() {
            OtterHoltBlockEntity holt = homeHolt();
            if (holt != null && home != null) {
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(Otters.doorOf(home, holt.facing())), 0), 1.2);
            }
        }
    }

    /** It chases a wild fish down through the water and catches it in its jaws: when hungry, or now and then to take home. */
    private final class HuntGoal extends Goal {
        @Nullable
        private Entity prey;
        private int ticks;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!getCarried().isEmpty() || isAsleep() || isBaby() || (tickCount + getId()) % 10 != 0) {
                return false;
            }
            OtterHoltBlockEntity holt = homeHolt();
            if (!isHungry() && (holt == null || random.nextInt(4) != 0)) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && Otters.isPrey(prey) && getCarried().isEmpty() && ticks < 300;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            prey = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey);
            if (distanceToSqr(prey) < 2.0) {
                catchFish(prey);
                prey = null;
                return;
            }
            if (isInWater()) {
                // After it, under the water.
                setAction(Action.DIVING);
                getNavigation().stop();
                getMoveControl().setWantedPosition(prey.getX(), prey.getY(), prey.getZ(), 1.6);
                Vec3 motion = getDeltaMovement();
                double climb = Mth.clamp((prey.getY() - getY()) * 0.08, -0.06, 0.06);
                setDeltaMovement(motion.x, motion.y * 0.5 + climb, motion.z);
            } else if (ticks % 10 == 1 || getNavigation().isDone()) {
                setAction(Action.NONE);
                getNavigation().moveTo(prey, 1.4);
            }
        }
    }

    /** In deep water, hungry (or now and then), with no fish to chase: it dives, and may come up with something. */
    private final class DiveGoal extends Goal {
        private int ticks;

        DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getCarried().isEmpty() && !isAsleep() && !isBaby() && (tickCount + getId()) % 40 == 0 && isOverDeepWater()
                    && (isHungry() || random.nextInt(6) == 0) && findPrey() == null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < DIVE_TIME && getCarried().isEmpty();
        }

        @Override
        public void start() {
            ticks = 0;
            setAction(Action.DIVING);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.4, getZ(), 6, 0.2, 0.05, 0.2, 0.1);
            }
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            if (ticks >= DIVE_TIME && level() instanceof ServerLevel level && random.nextDouble() < Otters.diveCatchChance()) {
                ItemStack caughtThing = Otters.diveCatch(level, position(), OtterEntity.this);
                if (!caughtThing.isEmpty()) {
                    carry(caughtThing);
                    caught++;
                }
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (isInWater() && ticks < DIVE_TIME - 20) {
                Vec3 motion = getDeltaMovement();
                setDeltaMovement(motion.x * 0.9, Math.max(motion.y - 0.02, -0.12), motion.z * 0.9);
            }
        }
    }

    /** At night it curls up on the bank (by its holt, if it has one) and sleeps. */
    private final class RestGoal extends Goal {
        @Nullable
        private BlockPos spot;
        /** Whether it got a path to its spot. One asked for before it has landed (just put down, say) comes back empty. */
        private boolean pathed;
        private int ticks;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isOut() && !isAsleep() && !isInLove() && getCarried().isEmpty() && (tickCount + getId()) % 20 == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !isOut() && !isAsleep() && !isInLove() && ticks < 600;
        }

        @Override
        public void start() {
            ticks = 0;
            pathed = false;
            OtterHoltBlockEntity holt = homeHolt();
            spot = holt != null && home != null ? BlockPos.containing(Otters.doorOf(home, holt.facing())) : null;
            if (spot == null && isInWater()) {
                Slide bank = findSlide();
                spot = bank == null ? null : bank.top();
            }
            if (spot != null) {
                walkToSpot();
            }
        }

        @Override
        public void tick() {
            ticks++;
            // Where its path ends is as near as it can get; with no path yet, it hasn't set off.
            boolean there = spot == null || pathed && getNavigation().isDone() || blockPosition().closerThan(spot, 1.5);
            if (onGround() && !isInWater() && there) {
                setAsleep(true);
            } else if (spot != null && (!pathed || ticks % 40 == 0)) {
                walkToSpot();
            }
        }

        private void walkToSpot() {
            pathed |= getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
        }
    }

    /** By day, fed and free, it plays: slides down the bank into the water, juggles a pebble, or romps with another otter. */
    private final class PlayGoal extends Goal {
        private enum Game { SLIDE, JUGGLE, ROMP }

        @Nullable
        private Game game;
        @Nullable
        private Slide slide;
        @Nullable
        private OtterEntity partner;
        private int ticks;
        private int runs;
        private boolean sliding;
        private int slideTicks;

        PlayGoal() {
            // Not JUMP, which is for staying afloat: an otter swimming over to its slide, or romping in the water, keeps at its
            // game while it floats.
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isFreeToPlay()) {
                return false;
            }
            if (rompPartner != null && rompPartner.isAlive() && rompPartner.distanceToSqr(OtterEntity.this) < 256.0) {
                partner = rompPartner;
                rompPartner = null;
                game = Game.ROMP;
                return true;
            }
            if ((tickCount + getId()) % 20 != 0 || random.nextInt(15) != 0) {
                return false;
            }
            return choose();
        }

        /** Picks a game: a romp if another otter's free nearby, else a slide if there's a bank, else juggling on land. */
        boolean choose() {
            List<OtterEntity> others = level().getEntitiesOfClass(OtterEntity.class, getBoundingBox().inflate(10.0),
                    other -> other != OtterEntity.this && other.isFreeToPlay());
            if (!others.isEmpty() && random.nextInt(5) < 2) {
                partner = others.get(random.nextInt(others.size()));
                partner.inviteToRomp(OtterEntity.this);
                game = Game.ROMP;
                return true;
            }
            slide = findSlide();
            if (slide != null && random.nextInt(3) != 0) {
                game = Game.SLIDE;
                runs = 2 + random.nextInt(3);
                return true;
            }
            if (onGround() && !isInWater()) {
                game = Game.JUGGLE;
                return true;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return game != null && isOut() && getCarried().isEmpty() && !isInLove() && ticks < 900;
        }

        @Override
        public void start() {
            ticks = 0;
            sliding = false;
            if (game == Game.JUGGLE) {
                getNavigation().stop();
                setAction(Action.JUGGLING);
            } else if (game == Game.ROMP) {
                setAction(Action.ROMPING);
            } else if (slide != null) {
                getNavigation().moveTo(getNavigation().createPath(slide.top(), 0), 1.2);
            }
        }

        @Override
        public void stop() {
            game = null;
            slide = null;
            partner = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (game == Game.JUGGLE) {
                if (ticks % 30 == 0) {
                    playSound(Otters.CHUCKLE.get(), 0.6F, getVoicePitch());
                }
                if (ticks >= JUGGLE_TIME) {
                    juggles++;
                    game = null;
                }
            } else if (game == Game.ROMP) {
                if (partner == null || !partner.isAlive() || ticks >= ROMP_TIME) {
                    romps++;
                    game = null;
                    return;
                }
                getLookControl().setLookAt(partner);
                if (ticks % 10 == 0) {
                    getNavigation().moveTo(partner, 1.4);
                }
                if (distanceToSqr(partner) < 2.5 && (onGround() || isInWater()) && random.nextInt(6) == 0) {
                    getJumpControl().jump();
                }
            } else if (game == Game.SLIDE) {
                slide();
            }
        }

        /** Up to the top of the bank, then belly-first down into the water; and again, a few times. */
        private void slide() {
            if (slide == null) {
                game = null;
                return;
            }
            if (sliding) {
                slideTicks++;
                Vec3 push = Vec3.atLowerCornerOf(slide.toWater().getNormal()).scale(0.32);
                Vec3 motion = getDeltaMovement();
                setDeltaMovement(push.x, motion.y, push.z);
                setYRot(slide.toWater().toYRot());
                yBodyRot = getYRot();
                if (isInWater() || slideTicks > 30) {
                    sliding = false;
                    setAction(Action.NONE);
                    if (isInWater() && level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.3, getZ(), 14, 0.3, 0.1, 0.3, 0.2);
                        playSound(Otters.SLIDE.get(), 0.9F, getVoicePitch());
                        slides++;
                    }
                    if (--runs <= 0) {
                        game = null;
                    } else {
                        getNavigation().moveTo(getNavigation().createPath(slide.top(), 0), 1.2);
                    }
                }
                return;
            }
            Vec3 top = Vec3.atBottomCenterOf(slide.top());
            double flat = Mth.square(getX() - top.x) + Mth.square(getZ() - top.z);
            // A path can end a little off the middle of the block: close enough once there's nowhere nearer to go.
            boolean there = flat < 0.4 || getNavigation().isDone() && flat < 1.0;
            if (there && onGround() && !isInWater()) {
                sliding = true;
                slideTicks = 0;
                getNavigation().stop();
                setAction(Action.SLIDING);
                playSound(Otters.CHUCKLE.get(), 0.7F, getVoicePitch());
            } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(getNavigation().createPath(slide.top(), 0), 1.2);
            }
            if (ticks > 600) {
                game = null;
            }
        }
    }
}
