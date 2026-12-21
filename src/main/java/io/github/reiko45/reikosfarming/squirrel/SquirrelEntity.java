package io.github.reiko45.reikosfarming.squirrel;

import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A squirrel: a little, quick tree rodent with a long, bushy tail it holds curled up over its back, tufted ears (long tufts, on
 * a red squirrel), bright black eyes and nimble hands. See {@link Squirrels}.
 *
 * <ul>
 *   <li>It scampers about in hops, its tail flowing, and runs straight up a tree trunk when something scary comes near (a dog,
 *       cat, fox, owl, or a player walking at it who isn't crouching or holding out a nut). It clings up there, flicking its
 *       tail and scolding, till the danger's gone. It never hurts itself falling.</li>
 *   <li>It picks up acorns and nuts lying about, and takes them from a stocked Squirrel Feeder, one at a time. Hungry, it sits
 *       up and nibbles one; fed, it carries it off and buries it ({@link NutCaches}), and comes back for more. Later, hungry with
 *       none about, it digs one of its caches up again.</li>
 *   <li>It breeds on nuts and acorns. One that can't breed just now takes a nut from a crouching player's hand, to bury.</li>
 * </ul>
 */
public class SquirrelEntity extends Animal {
    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 6000;
    /** How long it nibbles a nut, and how long it digs to bury or dig one up, in ticks. */
    public static final int EAT_TIME = 40;
    public static final int DIG_TIME = 30;
    /** How far it looks for one of its own caches to dig up when it's hungry. */
    public static final int RECOVER_SEARCH = 16;
    /** How close a scary thing must come before it bolts. */
    public static final float FLEE_RANGE = 7.0F;
    /** How far it looks for a trunk to run up. */
    public static final int TRUNK_SEARCH = 8;
    /** How high up a trunk it climbs, at the least, to be safe. */
    public static final int SAFE_HEIGHT = 3;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(SquirrelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(SquirrelEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(SquirrelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SquirrelEntity.class, EntityDataSerializers.BYTE);

    /** What it's doing with its hands: nothing, digging, nibbling, or clinging to a trunk scolding. */
    public enum Action {
        NONE, DIGGING, NIBBLING, SCOLDING;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    /** A squirrel's fur. */
    public enum Coat {
        /** The usual grey squirrel: silver-grey with a brownish wash, a white belly and a silver-edged tail. */
        GREY("grey"),
        /** A red squirrel of the pines: rusty red with a cream belly and long ear tufts. */
        RED("red"),
        /** A fox squirrel: bigger, grizzled grey-brown above, orange-rufous below and on its tail. */
        FOX("fox"),
        /** A black squirrel: a grey squirrel all in glossy black. */
        BLACK("black");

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

        static Coat byName(String name) {
            for (Coat coat : values()) {
                if (coat.name.equals(name)) {
                    return coat;
                }
            }
            return GREY;
        }

        /** A wild squirrel's coat: red in the pines and spruce; elsewhere grey mostly, fox one in four, black one in twenty. */
        public static Coat wild(boolean pines, RandomSource random) {
            if (pines) {
                return RED;
            }
            int roll = random.nextInt(20);
            return roll == 0 ? BLACK : roll < 6 ? FOX : GREY;
        }

        /** A kit takes after one parent or the other; now and then a grey pair has a black kit. */
        public static Coat inherit(Coat a, Coat b, RandomSource random) {
            if (a == GREY && b == GREY && random.nextInt(20) == 0) {
                return BLACK;
            }
            return random.nextBoolean() ? a : b;
        }
    }

    /** When it last ate, as a game time. */
    private long lastMeal = Long.MIN_VALUE;
    /** Where the nut it carries came from, and the feeder it took it from, if one. */
    @Nullable
    private BlockPos foundAt;
    @Nullable
    private BlockPos fromFeeder;
    /** How many nuts it has buried, eaten and dug up. Not saved. */
    private int buried;
    private int eaten;
    private int dugUp;
    /** Client side: ticks since its action changed, and its tail's flick. */
    private int actionTicks;
    private Action shownAction = Action.NONE;

    public SquirrelEntity(EntityType<? extends SquirrelEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new FleeUpTreeGoal());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, FLEE_RANGE, 1.4, 1.7, this::isScary));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, Squirrels::isNut, false));
        goalSelector.addGoal(6, new NutGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, Coat.GREY.ordinal());
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
        builder.define(DATA_CLIMBING, false);
        builder.define(DATA_ACTION, (byte) 0);
    }

    public Coat getCoat() {
        return Coat.byId(entityData.get(DATA_COAT));
    }

    public void setCoat(Coat coat) {
        entityData.set(DATA_COAT, coat.ordinal());
    }

    // --- The nut in its mouth

    /** The nut it's carrying in its mouth, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    /** Gives it {@code nut} to carry (one), found at {@code at}, from the feeder {@code feeder} if one. */
    public void carry(ItemStack nut, @Nullable BlockPos at, @Nullable BlockPos feeder) {
        entityData.set(DATA_CARRIED, nut.copyWithCount(1));
        foundAt = at == null ? blockPosition() : at.immutable();
        fromFeeder = feeder == null ? null : feeder.immutable();
    }

    private void dropCarriedNut() {
        entityData.set(DATA_CARRIED, ItemStack.EMPTY);
        foundAt = null;
        fromFeeder = null;
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    // --- Hunger

    /** Whether it's hungry: it's been {@value #HUNGER_TIME} ticks since it last ate (or it hasn't yet). */
    public boolean isHungry() {
        return lastMeal == Long.MIN_VALUE || level().getGameTime() - lastMeal >= HUNGER_TIME;
    }

    /** It has eaten: it won't be hungry for a while. */
    public void fed() {
        lastMeal = level().getGameTime();
    }

    public int buried() {
        return buried;
    }

    public int eaten() {
        return eaten;
    }

    public int dugUp() {
        return dugUp;
    }

    /** It eats the nut it's carrying, then and there. */
    public void eatCarried() {
        ItemStack nut = getCarried();
        if (nut.isEmpty()) {
            return;
        }
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, nut), getX(), getY() + 0.3, getZ(), 6, 0.1, 0.05, 0.1, 0.05);
        }
        playSound(Squirrels.NIBBLE.get(), 0.8F, getVoicePitch());
        dropCarriedNut();
        heal(2.0F);
        fed();
        eaten++;
    }

    /** It buries the nut it's carrying under {@code ground}. Returns whether it did (none's buried there already). */
    public boolean buryCarried(ServerLevel level, BlockPos ground) {
        ItemStack nut = getCarried();
        if (nut.isEmpty() || !NutCaches.get(level).bury(ground, nut, getUUID(), level.getGameTime(), fromFeeder)) {
            return false;
        }
        BlockState state = level.getBlockState(ground);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), ground.getX() + 0.5, ground.getY() + 1.05,
                ground.getZ() + 0.5, 8, 0.15, 0.05, 0.15, 0.1);
        playSound(Squirrels.DIG.get(), 0.8F, getVoicePitch());
        dropCarriedNut();
        buried++;
        return true;
    }

    /** It digs up the nut under {@code ground}, and holds it. Returns whether there was one. */
    public boolean digUp(ServerLevel level, BlockPos ground) {
        ItemStack nut = NutCaches.get(level).dig(ground);
        if (nut.isEmpty()) {
            return false;
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(ground)), ground.getX() + 0.5,
                ground.getY() + 1.05, ground.getZ() + 0.5, 8, 0.15, 0.05, 0.15, 0.1);
        playSound(Squirrels.DIG.get(), 0.8F, getVoicePitch());
        carry(nut, ground, null);
        dugUp++;
        return true;
    }

    /**
     * Somewhere within {@code squirrelCacheRadius} of where it found its nut to bury it: soft ground ({@link Squirrels#CACHE_GROUND})
     * open to the sky, with nothing but grass on it and no other nut buried right beside it, not under the feeder. Or null.
     */
    @Nullable
    public BlockPos findCacheSpot() {
        Level level = level();
        if (!(level instanceof ServerLevel server)) {
            return null;
        }
        BlockPos around = foundAt != null ? foundAt : blockPosition();
        int radius = Squirrels.cacheRadius();
        NutCaches caches = NutCaches.get(server);
        for (int tries = 0; tries < 24; tries++) {
            int x = around.getX() + random.nextInt(radius * 2 + 1) - radius;
            int z = around.getZ() + random.nextInt(radius * 2 + 1) - radius;
            if (fromFeeder != null && Math.abs(x - fromFeeder.getX()) <= 1 && Math.abs(z - fromFeeder.getZ()) <= 1) {
                continue;
            }
            BlockPos ground = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
            BlockPos above = ground.above();
            if (Math.abs(ground.getY() - around.getY()) > 4 || !level.getBlockState(ground).is(Squirrels.CACHE_GROUND)
                    || !level.getBlockState(above).canBeReplaced() || !level.getFluidState(above).isEmpty()
                    || caches.hasCacheNear(ground, 1) || hasRestriction() && !isWithinRestriction(ground)) {
                continue;
            }
            return ground;
        }
        return null;
    }

    // --- Fear and trees

    /** Whether {@code entity} sends it running: a dog, cat, fox, owl or the like, or a player striding up without a nut. */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        if (entity instanceof Player player) {
            if (player.isSpectator() || player.isCrouching()) {
                return false;
            }
            if (player.isSprinting()) {
                return true;
            }
            return !Squirrels.isNut(player.getMainHandItem()) && !Squirrels.isNut(player.getOffhandItem())
                    && player.distanceToSqr(this) < 16.0;
        }
        return entity.getType().is(Squirrels.THREATS);
    }

    /** Whether something scary is within {@value #FLEE_RANGE} blocks. */
    public boolean isThreatened() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLEE_RANGE), this::isScary).isEmpty();
    }

    /** Whether it's up against a tree trunk (a log beside it). */
    public boolean isNextToTrunk() {
        BlockPos at = blockPosition();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level().getBlockState(at.relative(side)).is(BlockTags.LOGS)) {
                return true;
            }
        }
        return false;
    }

    /** Whether it's climbing a trunk. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean onClimbable() {
        return isClimbing() || super.onClimbable();
    }

    /** The foot of the nearest tree within {@value #TRUNK_SEARCH} blocks: a log standing on soil. Or null. */
    @Nullable
    public BlockPos findTrunk() {
        BlockPos at = blockPosition();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-TRUNK_SEARCH, -2, -TRUNK_SEARCH), at.offset(TRUNK_SEARCH, 2, TRUNK_SEARCH))) {
            double distance = pos.distSqr(at);
            if (distance < bestDistance && level().getBlockState(pos).is(BlockTags.LOGS)
                    && level().getBlockState(pos.below()).is(BlockTags.DIRT) && level().getBlockState(pos.above()).is(BlockTags.LOGS)) {
                best = pos.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    /** Light and quick: falls never hurt it. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    // --- Each tick

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            // Running up a trunk, or clinging to it up there.
            entityData.set(DATA_CLIMBING, (horizontalCollision || isNoGravity()) && isNextToTrunk());
        }
    }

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
        }
    }

    /** Client side: how many ticks it has been doing what it's doing with its hands. */
    public int getActionTicks() {
        return actionTicks;
    }

    // --- Players

    /** Fed a nut it can't breed on just now, a crouching player's nut is taken off to bury. */
    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() || !Squirrels.isNut(stack) || !getCarried().isEmpty() || !player.isSecondaryUseActive()) {
            return result;
        }
        if (!level().isClientSide()) {
            carry(stack, blockPosition(), null);
            stack.consume(1, player);
            playSound(Squirrels.CHATTER.get(), 0.8F, getVoicePitch());
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return Squirrels.isNut(stack);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SquirrelEntity kit = Squirrels.ENTITY.get().create(level);
        if (kit != null) {
            Coat other = otherParent instanceof SquirrelEntity squirrel ? squirrel.getCoat() : getCoat();
            kit.setCoat(Coat.inherit(getCoat(), other, random));
        }
        return kit;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(Coat.wild(level.getBiome(blockPosition()).is(Squirrels.RED_SQUIRREL_BIOMES), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            dropCarriedNut();
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.SCOLDING ? Squirrels.ALARM.get() : Squirrels.CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Squirrels.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Squirrels.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.05F, 1.6F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", getCoat().getSerializedName());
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
        lastMeal = tag.contains("LastMeal") ? tag.getLong("LastMeal") : Long.MIN_VALUE;
        if (tag.contains("Carried")) {
            carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")), null, null);
        }
        setNoGravity(false);
    }

    // --- Goals

    /**
     * With something scary close and a tree nearby, it dashes to the trunk and runs straight up it, then clings there out of
     * reach, scolding, till the danger's gone.
     */
    private final class FleeUpTreeGoal extends Goal {
        @Nullable
        private BlockPos trunk;
        private int ticks;
        private int clinging;

        FleeUpTreeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!onGround() || isInWater() || isBaby() && random.nextInt(2) == 0 || (tickCount + getId()) % 5 != 0 || !isThreatened()) {
                return false;
            }
            trunk = findTrunk();
            return trunk != null;
        }

        @Override
        public boolean canContinueToUse() {
            return trunk != null && ticks < 600 && (clinging == 0 || isThreatened() || clinging < 60);
        }

        @Override
        public void start() {
            ticks = 0;
            clinging = 0;
            playSound(Squirrels.ALARM.get(), 0.8F, getVoicePitch());
            run();
        }

        @Override
        public void stop() {
            setNoGravity(false);
            setAction(Action.NONE);
            getNavigation().stop();
            trunk = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (trunk == null) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(trunk);
            getLookControl().setLookAt(middle.x, getEyeY() + 1.0, middle.z);
            if (clinging > 0 || getY() >= trunk.getY() + SAFE_HEIGHT && isNextToTrunk()) {
                // Safe up the trunk: it holds on there, scolding.
                if (clinging == 0) {
                    setAction(Action.SCOLDING);
                    playSound(Squirrels.ALARM.get(), 1.0F, getVoicePitch());
                }
                clinging++;
                setNoGravity(true);
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            double flat = Mth.square(getX() - middle.x) + Mth.square(getZ() - middle.z);
            if (flat < 2.25 || ticks > 100) {
                // At the trunk: into it, and up.
                getMoveControl().setWantedPosition(middle.x, getY() + 1.0, middle.z, 1.6);
                if (ticks > 200) {
                    trunk = null; // no way up after all
                }
            } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                run();
            }
        }

        private void run() {
            if (trunk != null) {
                getNavigation().moveTo(trunk.getX() + 0.5, trunk.getY(), trunk.getZ() + 0.5, 1.7);
            }
        }
    }

    /**
     * Its nut business: fetch a nut lying about (or from a feeder), then eat it if hungry or carry it off and bury it; or, hungry
     * with none about, dig one of its caches up and eat that.
     */
    private final class NutGoal extends Goal {
        private enum Phase { FETCH_ITEM, FETCH_FEEDER, DECIDE, GO_BURY, DIG, EAT, GO_CACHE, DIG_UP, DONE }

        private Phase phase = Phase.DONE;
        @Nullable
        private ItemEntity item;
        @Nullable
        private BlockPos target;
        private int ticks;
        private int phaseTicks;
        private int cooldown;

        NutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 20;
            if (isBaby() || isInLove() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            if (!getCarried().isEmpty()) {
                phase = Phase.DECIDE;
                return true;
            }
            List<ItemEntity> nuts = level.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(Squirrels.NUT_SEARCH, 4,
                    Squirrels.NUT_SEARCH), found -> found.isAlive() && Squirrels.isNut(found.getItem()) && found.onGround());
            if (!nuts.isEmpty()) {
                item = nuts.stream().min((a, b) -> Double.compare(a.distanceToSqr(SquirrelEntity.this), b.distanceToSqr(SquirrelEntity.this)))
                        .orElse(null);
                phase = Phase.FETCH_ITEM;
                return true;
            }
            var feeder = Squirrels.stockedFeederNear(level, blockPosition(), Squirrels.FEEDER_SEARCH);
            if (feeder.isPresent()) {
                target = feeder.get().getBlockPos();
                phase = Phase.FETCH_FEEDER;
                return true;
            }
            if (isHungry()) {
                target = NutCaches.get(level).nearestOf(getUUID(), blockPosition(), RECOVER_SEARCH);
                if (target != null) {
                    phase = Phase.GO_CACHE;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return phase != Phase.DONE && ticks < 900 && !isInLove();
        }

        @Override
        public void start() {
            ticks = 0;
            enter(phase);
        }

        @Override
        public void stop() {
            phase = Phase.DONE;
            item = null;
            target = null;
            setAction(Action.NONE);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void enter(Phase next) {
            phase = next;
            phaseTicks = 0;
            setAction(next == Phase.DIG || next == Phase.DIG_UP ? Action.DIGGING : next == Phase.EAT ? Action.NIBBLING : Action.NONE);
            if (next == Phase.DIG || next == Phase.DIG_UP || next == Phase.EAT) {
                getNavigation().stop();
            }
        }

        @Override
        public void tick() {
            if (!(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            phaseTicks++;
            switch (phase) {
                case FETCH_ITEM -> {
                    if (item == null || !item.isAlive() || phaseTicks > 300) {
                        enter(Phase.DONE);
                        return;
                    }
                    getLookControl().setLookAt(item);
                    // A path ends a little off where it was going: within reach once there's nowhere nearer to go.
                    double reach = distanceToSqr(item);
                    if (reach < 1.44 || getNavigation().isDone() && reach < 2.25) {
                        ItemStack nut = item.getItem().split(1);
                        if (item.getItem().isEmpty()) {
                            item.discard();
                        }
                        carry(nut, item.blockPosition(), null);
                        enter(Phase.DECIDE);
                    } else if (phaseTicks % 10 == 1 || getNavigation().isDone()) {
                        // Right to the nut's block: a path to "next to it" can stop more than a squirrel's reach away.
                        getNavigation().moveTo(getNavigation().createPath(item.blockPosition(), 0), 1.2);
                    }
                }
                case FETCH_FEEDER -> {
                    if (target == null || !(level.getBlockEntity(target) instanceof SquirrelFeederBlockEntity feeder) || !feeder.hasNuts()
                            || phaseTicks > 300) {
                        enter(Phase.DONE);
                        return;
                    }
                    Vec3 middle = Vec3.atCenterOf(target);
                    getLookControl().setLookAt(middle);
                    if (position().distanceToSqr(middle) < 4.0) {
                        ItemStack nut = feeder.takeNut();
                        if (nut.isEmpty()) {
                            enter(Phase.DONE);
                            return;
                        }
                        carry(nut, target, target);
                        playSound(Squirrels.CHATTER.get(), 0.6F, getVoicePitch());
                        enter(Phase.DECIDE);
                    } else if (phaseTicks % 10 == 1 || getNavigation().isDone()) {
                        getNavigation().moveTo(getNavigation().createPath(target, 1), 1.2);
                    }
                }
                case DECIDE -> {
                    if (getCarried().isEmpty()) {
                        enter(Phase.DONE);
                    } else if (isHungry() || NutCaches.get(level).countOf(getUUID()) >= NutCaches.MAX_PER_SQUIRREL) {
                        enter(Phase.EAT);
                    } else {
                        target = findCacheSpot();
                        enter(target == null ? Phase.EAT : Phase.GO_BURY);
                    }
                }
                case GO_BURY, GO_CACHE -> {
                    if (target == null || phaseTicks > 400) {
                        enter(phase == Phase.GO_BURY ? Phase.EAT : Phase.DONE);
                        return;
                    }
                    Vec3 spot = Vec3.atBottomCenterOf(target.above());
                    double flat = Mth.square(getX() - spot.x) + Mth.square(getZ() - spot.z);
                    // Paths can end a little off the middle of the block: close enough once there's nowhere nearer to go.
                    boolean there = flat < 0.5 || getNavigation().isDone() && flat < 1.5;
                    if (there && Math.abs(getY() - spot.y) < 1.5) {
                        enter(phase == Phase.GO_BURY ? Phase.DIG : Phase.DIG_UP);
                    } else if (phaseTicks % 20 == 1 || getNavigation().isDone()) {
                        getNavigation().moveTo(getNavigation().createPath(target.above(), 0), 1.1);
                    }
                }
                case DIG, DIG_UP -> {
                    if (target != null) {
                        getLookControl().setLookAt(target.getX() + 0.5, target.getY() + 1.0, target.getZ() + 0.5);
                    }
                    if (phaseTicks % 8 == 0 && target != null) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(target)),
                                target.getX() + 0.5, target.getY() + 1.05, target.getZ() + 0.5, 3, 0.1, 0.02, 0.1, 0.05);
                    }
                    if (phaseTicks >= DIG_TIME) {
                        if (phase == Phase.DIG) {
                            if (target == null || !buryCarried(level, target)) {
                                enter(Phase.EAT);
                            } else {
                                enter(Phase.DONE);
                            }
                        } else {
                            enter(target != null && digUp(level, target) ? Phase.EAT : Phase.DONE);
                        }
                    }
                }
                case EAT -> {
                    if (phaseTicks % 10 == 0) {
                        playSound(Squirrels.NIBBLE.get(), 0.5F, getVoicePitch());
                    }
                    if (phaseTicks >= EAT_TIME) {
                        eatCarried();
                        enter(Phase.DONE);
                    }
                }
                default -> {
                }
            }
        }
    }
}
