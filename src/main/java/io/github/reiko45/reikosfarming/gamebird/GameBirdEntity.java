package io.github.reiko45.reikosfarming.gamebird;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/**
 * A pheasant or a partridge: a game bird that lives on the ground, runs rather than flies, and bursts up into the air when
 * something comes too near.
 *
 * <ul>
 *   <li>Cocks and hens ({@link #isMale}); a pair of the opposite sexes breeds on seeds, corn or berries.</li>
 *   <li>It keeps watch (every quarter second): a person on foot within {@code gameBirdFlushRadius} blocks who isn't sneaking and
 *       has no seeds in hand, or a dog, wolf, fox, cat or ocelot (tag {@code flushes_game_birds}), flushes it ({@link #flush}):
 *       it whirrs up, flies off low and fast, away from what put it up, and glides down a good fifteen blocks off. A pen-reared
 *       bird lets you come twice as near. Hurt, it flushes too.</li>
 *   <li>It may live round a {@link ReleasePenBlockEntity Release Pen} ({@link #getPen}): reared there, or a wild bird that found
 *       one with seeds in it. Then it keeps within {@code releasePenRadius} of it, comes back to the feeder when it's hungry and
 *       a hen lays in its egg tray. A wild hen with no pen lays only in a Nesting Box nearby.</li>
 *   <li>It drops a feather now and then (see {@link #moult}), and it's looked after like any farm animal ({@link AnimalCare}).</li>
 * </ul>
 */
public abstract class GameBirdEntity extends Animal {
    /** Ticks a flush's climb lasts, wings whirring, before it sets them and glides. */
    public static final int BURST_TICKS = 12;
    /** The longest a flush lasts, in ticks, should it never come down. */
    public static final int MAX_FLIGHT_TICKS = 200;
    /** Ticks after it comes down before anything can put it up again. */
    public static final int SETTLE_TICKS = 160;
    /** How fast it flies off, in blocks a tick. */
    public static final double FLIGHT_SPEED = 0.42;
    /** How often it looks round for something coming too near, in ticks. */
    public static final int WATCH_INTERVAL = 5;
    /** How often it looks in on its pen (or for one), in ticks. */
    public static final int PEN_CHECK_INTERVAL = 100;
    private static final EntityDataAccessor<Boolean> DATA_MALE = SynchedEntityData.defineId(GameBirdEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(GameBirdEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLUSHING = SynchedEntityData.defineId(GameBirdEntity.class, EntityDataSerializers.BOOLEAN);

    /** The Release Pen it lives round, or null. */
    @Nullable
    private BlockPos pen;
    /** Whether it was raised in a pen, and so lets people nearer. */
    private boolean penReared;
    /** Ticks until it lays its next egg. */
    public int eggTime;
    /** Ticks until it drops its next feather. */
    public int featherTime;
    /** Ticks into a flush. */
    private int flushTicks;
    /** Ticks until it can be put up again, after it came down. */
    private int settleTicks;
    /** Which way it's flying off, flat, a block long. */
    private Vec3 heading = Vec3.ZERO;

    // Wing flapping, for the renderer.
    public float flap;
    public float flapSpeed;
    public float oFlap;
    public float oFlapSpeed;
    private float flapping = 1.0F;

    protected GameBirdEntity(EntityType<? extends GameBirdEntity> type, Level level) {
        super(type, level);
        eggTime = nextEggTime(random);
        featherTime = nextFeatherTime(random);
    }

    // ---- what kind of bird it is

    /** How many plumages there are. */
    protected abstract int variantCount();

    /** The name of plumage {@code id}, for saving. */
    public abstract String variantName(int id);

    /** A wild bird's plumage, as it spawns. */
    protected abstract int randomVariant(RandomSource random);

    /** The egg it lays. */
    public abstract Item eggItem();

    /** The call it makes now and then. */
    protected abstract SoundEvent callSound();

    /** How far off something flushes it, in blocks, before a pen-reared bird's half. */
    protected double flushReach() {
        return GameBirds.flushRadius();
    }

    /** What it drops when it moults: a feather, by default. */
    protected ItemStack moult() {
        return new ItemStack(net.minecraft.world.item.Items.FEATHER);
    }

    /** Called when it has just been flushed by {@code by}, to put up the rest of a covey. */
    protected void onFlushed(@Nullable Entity by) {
    }

    protected int nextEggTime(RandomSource random) {
        return random.nextInt(12000) + 12000;
    }

    protected int nextFeatherTime(RandomSource random) {
        return random.nextInt(9000) + 9000;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FlushGoal());
        goalSelector.addGoal(2, new PanicGoal(this, 1.5));
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.0, stack -> stack.is(GameBirds.FOOD), false));
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new VisitPenGoal());
        registerFlockGoals();
        goalSelector.addGoal(8, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Goals at priority 7, for keeping together: a covey's. */
    protected void registerFlockGoals() {
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MALE, true);
        builder.define(DATA_VARIANT, 0);
        builder.define(DATA_FLUSHING, false);
    }

    /** Whether it's a cock. Works on the client too. */
    public boolean isMale() {
        return entityData.get(DATA_MALE);
    }

    public void setMale(boolean male) {
        entityData.set(DATA_MALE, male);
    }

    /** Its plumage, as a number from 0. Works on the client too. */
    public int getVariantId() {
        return Mth.clamp(entityData.get(DATA_VARIANT), 0, variantCount() - 1);
    }

    public void setVariantId(int variant) {
        entityData.set(DATA_VARIANT, Mth.clamp(variant, 0, variantCount() - 1));
    }

    /** The number of the plumage named {@code name}, or 0. */
    public int variantId(String name) {
        for (int i = 0; i < variantCount(); i++) {
            if (variantName(i).equals(name)) {
                return i;
            }
        }
        return 0;
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable(getType().getDescriptionId() + (isBaby() ? ".chick" : isMale() ? ".cock" : ".hen"));
    }

    // ---- flushing

    /** Whether it's up in the air, flushed. Works on the client too. */
    public boolean isFlushing() {
        return entityData.get(DATA_FLUSHING);
    }

    /** Whether it was raised in a Release Pen. */
    public boolean isPenReared() {
        return penReared;
    }

    public void setPenReared(boolean penReared) {
        this.penReared = penReared;
    }

    /** How near something can come before it flushes, in blocks: half as near again for a pen-reared bird. */
    public double flushRadius() {
        return flushReach() * (penReared ? 0.5 : 1.0);
    }

    /** Whether {@code entity}, near it, would flush it. */
    public boolean wouldFlush(Entity entity) {
        if (entity == this || !entity.isAlive() || entity.isSpectator() || entity.isInvisible()) {
            return false;
        }
        if (entity instanceof Player player) {
            return !player.isCrouching() && !player.isPassenger() && !player.getAbilities().flying
                    && !player.getMainHandItem().is(GameBirds.FOOD) && !player.getOffhandItem().is(GameBirds.FOOD);
        }
        return entity.getType().is(GameBirds.FLUSHES);
    }

    /** What's come near enough to flush it just now, nearest first; or null. */
    @Nullable
    public Entity findFlusher() {
        double reach = flushRadius();
        if (reach <= 0.0) {
            return null;
        }
        List<Entity> near = level().getEntities(this, getBoundingBox().inflate(reach, 3.0, reach),
                entity -> entity instanceof LivingEntity && wouldFlush(entity) && entity.distanceToSqr(this) <= reach * reach);
        Entity nearest = null;
        double best = Double.MAX_VALUE;
        for (Entity entity : near) {
            double distance = entity.distanceToSqr(this);
            if (distance < best) {
                best = distance;
                nearest = entity;
            }
        }
        return nearest;
    }

    /**
     * Bursts up with a whirr of wings and flies off away from {@code by} (or any way, if null), low and fast, then glides down
     * a good way off. A chick can't fly: it runs. Returns whether it went up.
     */
    public boolean flush(@Nullable Entity by) {
        if (isBaby() || isFlushing() || level().isClientSide() || isPassenger() || isLeashed() || isInWater()) {
            return false;
        }
        Vec3 away = by == null ? Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F)
                : position().subtract(by.position()).multiply(1.0, 0.0, 1.0);
        if (away.lengthSqr() < 1.0E-4) {
            away = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
        }
        // Not quite straight away: each bird of a covey breaks a little its own way.
        heading = away.multiply(1.0, 0.0, 1.0).normalize().yRot((random.nextFloat() - 0.5F) * 0.7F);
        flushTicks = 0;
        entityData.set(DATA_FLUSHING, true);
        getNavigation().stop();
        setYRot((float) (Mth.atan2(heading.z, heading.x) * Mth.RAD_TO_DEG) - 90.0F);
        yBodyRot = getYRot();
        setDeltaMovement(heading.scale(FLIGHT_SPEED * 0.5).add(0.0, 0.5, 0.0));
        playSound(GameBirds.FLUSH.get(), 1.4F, getVoicePitch());
        if (isMale()) {
            playSound(callSound(), 1.2F, getVoicePitch());
        }
        gameEvent(GameEvent.FLAP);
        onFlushed(by);
        return true;
    }

    /** One tick of a flush: a climb on whirring wings, then a long glide down. */
    private void flyOn() {
        flushTicks++;
        Vec3 motion = getDeltaMovement();
        double up;
        if (flushTicks <= BURST_TICKS) {
            up = 0.36 - flushTicks * 0.02;
        } else {
            up = Math.max(motion.y - 0.015, -0.12);
        }
        double speed = horizontalCollision ? 0.0 : FLIGHT_SPEED;
        setDeltaMovement(heading.x * speed, up, heading.z * speed);
        if (horizontalCollision) {
            heading = heading.yRot(Mth.HALF_PI * (random.nextBoolean() ? 1.0F : -1.0F)); // round the tree
        }
        if (flushTicks > 4 && onGround() || flushTicks > MAX_FLIGHT_TICKS || isInWater()) {
            comeDown();
        }
    }

    /** Down again: it settles, and nothing puts it up again for a while. */
    private void comeDown() {
        entityData.set(DATA_FLUSHING, false);
        flushTicks = 0;
        settleTicks = SETTLE_TICKS;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        oFlap = flap;
        oFlapSpeed = flapSpeed;
        boolean inAir = !onGround();
        flapSpeed = Mth.clamp(flapSpeed + (inAir ? 4.0F : -1.0F) * 0.3F, 0.0F, 1.0F);
        if (inAir && flapping < 1.0F) {
            flapping = 1.0F;
        }
        flapping *= 0.9F;
        Vec3 motion = getDeltaMovement();
        if (inAir && !isFlushing() && motion.y < 0.0) {
            setDeltaMovement(motion.multiply(1.0, 0.6, 1.0)); // a flutter down, like a hen's
        }
        flap += flapping * (isFlushing() ? 4.0F : 2.0F);

        if (!level().isClientSide() && isAlive()) {
            if (settleTicks > 0) {
                settleTicks--;
            }
            if (!isBaby()) {
                if (!isMale() && --eggTime <= 0) {
                    layEgg();
                    eggTime = nextEggTime(random);
                }
                if (--featherTime <= 0) {
                    dropFeathers();
                    featherTime = nextFeatherTime(random);
                }
                if (!isFlushing() && settleTicks == 0 && (tickCount + getId()) % WATCH_INTERVAL == 0) {
                    Entity flusher = findFlusher();
                    if (flusher != null) {
                        flush(flusher);
                    }
                }
            }
            if ((tickCount + getId()) % PEN_CHECK_INTERVAL == 0) {
                checkPen();
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide()) {
            Entity by = source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
            flush(by);
        }
        return hurt;
    }

    // ---- the pen

    /** The Release Pen it lives round, or null. */
    @Nullable
    public BlockPos getPen() {
        return pen;
    }

    /** Makes it live round the Release Pen at {@code at} (or nowhere), keeping within {@code releasePenRadius} of it. */
    public void setPen(@Nullable BlockPos at) {
        pen = at == null ? null : at.immutable();
        keepNearPen();
    }

    private void keepNearPen() {
        if (isLeashed()) {
            return;
        }
        if (pen != null) {
            setPersistenceRequired();
            restrictTo(pen, GameBirds.penRadius());
        } else {
            clearRestriction();
        }
    }

    /** Its Release Pen, if it has one and it's loaded; else null. */
    @Nullable
    public ReleasePenBlockEntity penBlockEntity() {
        if (pen == null || !level().isLoaded(pen)) {
            return null;
        }
        return level().getBlockEntity(pen) instanceof ReleasePenBlockEntity found ? found : null;
    }

    /**
     * Looks in on its pen: one that's gone is no home any more. A grown bird with no pen moves in round the nearest one with seeds
     * in it within {@value GameBirds#PEN_SEARCH} blocks. Returns whether it has a pen now.
     */
    public boolean checkPen() {
        if (!(level() instanceof ServerLevel level)) {
            return pen != null;
        }
        if (pen != null && level.isLoaded(pen) && !(level.getBlockEntity(pen) instanceof ReleasePenBlockEntity)) {
            setPen(null);
        }
        if (pen == null && !isBaby() && !isLeashed() && !isPassenger()) {
            GameBirds.stockedPenNear(level, blockPosition(), GameBirds.PEN_SEARCH).ifPresent(found -> setPen(found.getBlockPos()));
        } else if (pen != null && !hasRestriction()) {
            keepNearPen(); // let off a lead
        }
        return pen != null;
    }

    // ---- eggs and feathers

    /**
     * A hen lays her egg (or two, if she's happy): in her pen's egg tray if it has room, else in a Nesting Box nearby, else (if
     * she lives round a pen) on the ground. A wild hen with nowhere to lay hides hers. A sick one lays nothing. Returns how many
     * she laid where they can be found.
     */
    public int layEgg() {
        int eggs = AnimalCare.eggsToLay(this);
        if (eggs <= 0 || isMale()) {
            return 0;
        }
        ReleasePenBlockEntity home = penBlockEntity();
        int laid = 0;
        for (int i = 0; i < eggs; i++) {
            ItemStack egg = new ItemStack(eggItem());
            boolean found = home != null && home.lay(egg) || ChickenCoop.layInNest(this, egg);
            if (!found && pen != null) {
                spawnAtLocation(egg);
                found = true;
            }
            if (found) {
                laid++;
                FarmLedger.recordGoods(this, null, new ItemStack(eggItem()));
            }
        }
        if (laid > 0) {
            playSound(SoundEvents.CHICKEN_EGG, 0.8F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.2F);
            gameEvent(GameEvent.ENTITY_PLACE);
        }
        return laid;
    }

    /** Drops a feather (two, sometimes, if it's happy; none if it's sick). Returns how many. */
    public int dropFeathers() {
        int feathers = switch (AnimalCare.produce(this)) {
            case NONE -> 0;
            case NORMAL -> 1;
            case GOOD -> random.nextBoolean() ? 2 : 1;
            case BEST -> 2;
        };
        for (int i = 0; i < feathers; i++) {
            ItemStack stack = moult();
            FarmLedger.recordGoods(this, null, stack);
            spawnAtLocation(stack);
        }
        return feathers;
    }

    // ---- breeding, spawning, sounds

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(GameBirds.FOOD);
    }

    /** Only a cock and a hen pair up. */
    @Override
    public boolean canMate(Animal other) {
        return other instanceof GameBirdEntity bird && bird.getType() == getType() && bird.isMale() != isMale() && super.canMate(other);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        Entity made = getType().create(level);
        if (!(made instanceof GameBirdEntity chick)) {
            return null;
        }
        int variant = partner instanceof GameBirdEntity other && random.nextBoolean() ? other.getVariantId() : getVariantId();
        chick.setVariantId(random.nextInt(24) == 0 ? random.nextInt(variantCount()) : variant);
        chick.setMale(random.nextBoolean());
        if (pen != null) {
            chick.setPen(pen);
        }
        return chick;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        if (spawnGroupData instanceof Group group) {
            setVariantId(group.variant);
        } else {
            setVariantId(randomVariant(random));
            spawnGroupData = new Group(getVariantId());
        }
        setMale(random.nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    /** Birds spawned together are of one plumage: a covey, or a cock and his hens. */
    private static final class Group extends AgeableMob.AgeableMobGroupData {
        private final int variant;

        Group(int variant) {
            super(0.1F);
            this.variant = variant;
        }
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? SoundEvents.CHICKEN_AMBIENT : callSound();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return GameBirds.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return GameBirds.DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        return isBaby() ? (random.nextFloat() - random.nextFloat()) * 0.2F + 1.6F : super.getVoicePitch();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.CHICKEN_STEP, 0.12F, 1.1F);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** A bird with a pen is never far from it, so it doesn't vanish. */
    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return pen == null && super.removeWhenFarAway(distanceToClosestPlayer);
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", isMale());
        tag.putString("Variant", variantName(getVariantId()));
        tag.putInt("EggLayTime", eggTime);
        tag.putInt("FeatherTime", featherTime);
        tag.putBoolean("PenReared", penReared);
        if (pen != null) {
            tag.put("Pen", NbtUtils.writeBlockPos(pen));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Male")) {
            setMale(tag.getBoolean("Male"));
        }
        if (tag.contains("Variant")) {
            setVariantId(variantId(tag.getString("Variant")));
        }
        if (tag.contains("EggLayTime")) {
            eggTime = tag.getInt("EggLayTime");
        }
        if (tag.contains("FeatherTime")) {
            featherTime = tag.getInt("FeatherTime");
        }
        penReared = tag.getBoolean("PenReared");
        pen = NbtUtils.readBlockPos(tag, "Pen").orElse(null);
        if (pen != null) {
            keepNearPen();
        }
    }

    // ---- goals

    /** While it's up, the flight is all it does. */
    private final class FlushGoal extends Goal {
        FlushGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isFlushing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            flyOn();
        }
    }

    /** Hungry, a bird that lives round a pen goes back to it and eats from the feeder. */
    private final class VisitPenGoal extends Goal {
        private int cooldown;
        private int ticks;

        VisitPenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 100 + random.nextInt(100);
            ReleasePenBlockEntity home = penBlockEntity();
            return home != null && home.seedCount() > 0 && AnimalCare.wantsFeeding(GameBirdEntity.this);
        }

        @Override
        public void start() {
            ticks = 0;
            if (pen != null) {
                getNavigation().moveTo(pen.getX() + 0.5, pen.getY(), pen.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return pen != null && ticks < 400 && !isFlushing() && AnimalCare.wantsFeeding(GameBirdEntity.this);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            ReleasePenBlockEntity home = penBlockEntity();
            if (home == null || pen == null) {
                return;
            }
            getLookControl().setLookAt(Vec3.atCenterOf(pen));
            if (distanceToSqr(Vec3.atBottomCenterOf(pen)) < 2.0 * 2.0) {
                if (ticks % 10 == 0 && home.feedBird()) {
                    AnimalCare.eat(GameBirdEntity.this, AnimalCare.SNACK);
                    playSound(SoundEvents.CHICKEN_STEP, 0.3F, 1.6F);
                    gameEvent(GameEvent.EAT);
                }
            } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                getNavigation().moveTo(pen.getX() + 0.5, pen.getY(), pen.getZ() + 0.5, 1.0);
            }
        }
    }
}
