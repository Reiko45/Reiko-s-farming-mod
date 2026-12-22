package io.github.reiko45.reikosfarming.southwilds;

import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

/**
 * A giant otter, the river wolf of the Amazon: as long as a person is tall, with a flat paddle of a tail, and a cream patch on its throat
 * that's as good as a name ({@link #COATS}): no two in a family have the same. See {@link SouthWilds}.
 *
 * <ul>
 *   <li>It's always with its family, and never quiet. It rises straight up out of the water to have a look at you, and snorts
 *       ({@link PeriscopeGoal}).</li>
 *   <li>{@value #MOB} or more grown ones together are afraid of nothing. Whatever's dangerous in the water ({@link SouthWilds#GIANT_OTTERS_MOB}:
 *       caimans, crocodiles, piranhas, electric eels, the drowned) they go for all at once, screaming, till it's off
 *       ({@code giantOttersMob}).</li>
 *   <li>A family that trusts you swims with you ({@link EscortGoal}), sees to it that nothing bites, and shares its fish
 *       ({@code giantOtterGiftChance}).</li>
 * </ul>
 */
public class GiantOtterEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("bib", "splashes", "chain", "scarf");
    public static final float SHY_DISTANCE = 5.0F;
    /** How far off it goes after a fish, how long it's over it, and how long it is before it's hungry again, in ticks. */
    public static final double FISH_SEARCH = 10.0;
    public static final int EAT_TIME = 70;
    public static final int HUNGRY_AGAIN = 2400;
    /** How long it looks round for with its head and chest out of the water, in ticks. */
    public static final int LOOK_TIME = 60;
    /** How many grown ones it takes to go for something, and from how far off, in blocks. */
    public static final int MOB = 3;
    public static final double MOB_RANGE = 12.0;
    public static final float BITE = 3.0F;
    /** How long the screaming goes on, in ticks. */
    private static final int MOB_TIME = 240;
    /** How long they leave something alone that they've bitten, for it to get out of the water, in ticks. */
    private static final int LEAVE_TIME = 300;
    /** How far off it sees somebody it trusts swimming, and how near it keeps to them. */
    public static final double ESCORT_RANGE = 24.0;
    private static final double ESCORT_CLOSE = 3.5;

    /** What it's doing. */
    public enum Action {
        NONE, DIVING, EATING, LOOKING, SCREAMING
    }

    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(GiantOtterEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<ItemStack> DATA_CATCH = SynchedEntityData.defineId(GiantOtterEntity.class, EntityDataSerializers.ITEM_STACK);

    private long nextMeal;
    /** What the family is seeing off. */
    @Nullable
    private LivingEntity intruder;
    /** Fish it has caught, fish it has shared, and times it has seen something off. Not saved. */
    private int fish;
    private int shared;
    private int seenOff;
    /** Client side: how far up out of the water it is, and how far into its meal. */
    private float up;
    private float oldUp;
    private float eating;
    private float oldEating;

    public GiantOtterEntity(EntityType<? extends GiantOtterEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 22.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, BITE)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0)
                .add(NeoForgeMod.SWIM_SPEED, 2.2)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(2, new MobGoal());
        goalSelector.addGoal(5, new EatGoal());
        goalSelector.addGoal(6, new FishGoal());
        goalSelector.addGoal(7, new EscortGoal());
        goalSelector.addGoal(8, new PeriscopeGoal());
        goalSelector.addGoal(9, new SwimGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_CATCH, ItemStack.EMPTY);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return SouthWilds.GIANT_OTTER_FOOD;
    }

    @Override
    protected float shyDistance() {
        return isInWater() ? 0.0F : SHY_DISTANCE;
    }

    @Override
    protected boolean fearsCats() {
        return !isInWater();
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected int herdFull() {
        return 7;
    }

    @Override
    public boolean isThirsty() {
        return false;
    }

    @Override
    protected boolean canGraze() {
        return false;
    }

    @Override
    public int getMaxAirSupply() {
        return 4800;
    }

    /** Under the water it doesn't bob up. */
    @Override
    public double getFluidJumpThreshold() {
        return getAction() == Action.DIVING ? 100.0 : 0.38;
    }

    // --- What it's doing

    /** Works on the client too. */
    public Action getAction() {
        int action = entityData.get(DATA_ACTION);
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** The fish it has in its mouth, or nothing. Works on the client too. */
    public ItemStack getCatch() {
        return entityData.get(DATA_CATCH);
    }

    public void setCatch(ItemStack stack) {
        entityData.set(DATA_CATCH, stack);
    }

    public int fish() {
        return fish;
    }

    public int shared() {
        return shared;
    }

    public int seenOff() {
        return seenOff;
    }

    public void setNextMeal(long time) {
        nextMeal = time;
    }

    /** What the family is seeing off, or null. */
    @Nullable
    public LivingEntity intruder() {
        return intruder;
    }

    /** How far up out of the water it is, 0 to 1. Client side. */
    public float getUp(float partialTick) {
        return Mth.lerp(partialTick, oldUp, up);
    }

    /** How far into its meal it is, 0 to 1. Client side. */
    public float getEating(float partialTick) {
        return Mth.lerp(partialTick, oldEating, eating);
    }

    // --- Fish

    /** The nearest wild fish within reach, or null. */
    @Nullable
    public Entity findFish() {
        return level().getEntities(this, getBoundingBox().inflate(FISH_SEARCH, 5.0, FISH_SEARCH), Otters::isPrey).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It has {@code prey} in its jaws. */
    public void catchFish(Entity prey) {
        setCatch(Otters.catchOf(prey));
        prey.discard();
        fish++;
        nextMeal = level().getGameTime() + HUNGRY_AGAIN;
        playSound(SoundEvents.FOX_BITE, 0.7F, 0.9F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.6, getZ(), 10, 0.3, 0.1, 0.3, 0.1);
        }
    }

    /** Whoever it trusts that's near enough to have a fish brought to them, or null. */
    @Nullable
    private Player friend(double range) {
        return isTrusting() ? level().getNearestPlayer(getX(), getY(), getZ(), range, one -> !one.isSpectator() && one.isAlive()) : null;
    }

    // --- The family

    /** The grown ones round it, itself included. */
    public List<GiantOtterEntity> grownOnes() {
        return level().getEntitiesOfClass(GiantOtterEntity.class, getBoundingBox().inflate(MOB_RANGE + 4.0, 8.0, MOB_RANGE + 4.0),
                other -> other.isAlive() && !other.isBaby() && !other.isLeashed());
    }

    /** The nearest thing in the water that has no business there, or null. */
    @Nullable
    public LivingEntity findIntruder() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(MOB_RANGE, 6.0, MOB_RANGE),
                        one -> one.isAlive() && one.getType().is(SouthWilds.GIANT_OTTERS_MOB) && one.isInWater() && !one.isBaby() && !isLeaving(one))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Whether it's on its way out already, after the last time. */
    private static boolean isLeaving(LivingEntity one) {
        if (one instanceof SafariAnimal animal) {
            return animal.isFleeing() || animal.isSeenOff();
        }
        long scared = Herding.lastScared(one);
        return scared != Long.MIN_VALUE && one.level().getGameTime() - scared < LEAVE_TIME;
    }

    /** The whole family goes for {@code one}. */
    public void rally(LivingEntity one) {
        playSound(SouthWilds.GIANT_OTTER_SCREAM.get(), 1.5F, getVoicePitch());
        grownOnes().forEach(other -> other.intruder = one);
    }

    /** It has had enough of them, and goes. */
    private void seeOff(LivingEntity one) {
        if (one instanceof SafariAnimal animal) {
            animal.startle(position(), 300);
        } else if (one instanceof PathfinderMob mob) {
            mob.setTarget(null);
            Herding.scare(mob, position());
        }
        for (GiantOtterEntity other : grownOnes()) {
            if (other.intruder == one) {
                other.intruder = null;
                other.seenOff++;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && source.getEntity() instanceof LivingEntity attacker && attacker.getType().is(SouthWilds.GIANT_OTTERS_MOB)
                && SouthWilds.giantOttersMob() && grownOnes().size() >= MOB) {
            stopFleeing();
            rally(attacker);
        }
        return hurt;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldUp = up;
            oldEating = eating;
            up = Mth.clamp(up + (getAction() == Action.LOOKING ? 0.12F : -0.12F), 0.0F, 1.0F);
            eating = Mth.clamp(eating + (getAction() == Action.EATING ? 0.12F : -0.12F), 0.0F, 1.0F);
            return;
        }
        if (intruder != null && (!intruder.isAlive() || !intruder.isInWater() || distanceToSqr(intruder) > 28.0 * 28.0)) {
            intruder = null;
        }
        if (isInWater() && getAction() != Action.DIVING) {
            // Its back just shows as it swims.
            double height = getFluidHeight(FluidTags.WATER);
            if (height > 0.34 && height < 0.5) {
                setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
            }
        }
    }

    /** It pushes itself through the water at {@code to}. */
    private void swimAt(Vec3 to, double push) {
        Vec3 way = to.subtract(position());
        if (way.lengthSqr() < 1.0E-4) {
            return;
        }
        Vec3 dir = way.normalize();
        Vec3 motion = getDeltaMovement().scale(0.9).add(dir.scale(push));
        setDeltaMovement(motion.x, Mth.clamp(motion.y, -0.25, 0.25), motion.z);
        setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F, 14.0F));
        yBodyRot = getYRot();
    }

    // --- The rest

    /** Everyone in a family has a throat of their own, till there are more of them than kinds of throat. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnType, groupData);
        int before = result instanceof AgeableMobGroupData family ? Math.max(0, family.getGroupSize() - 1) : 0;
        setCoat(COATS.get((COATS.indexOf(getCoat()) + before) % COATS.size()));
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        AgeableMob young = super.getBreedOffspring(level, partner);
        if (young instanceof GiantOtterEntity pup) {
            pup.setCoat(COATS.get(random.nextInt(COATS.size())));
        }
        return young;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SouthWilds.GIANT_OTTER_HUM.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 200;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return SouthWilds.GIANT_OTTER_SNORT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return SouthWilds.GIANT_OTTER_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SouthWilds.GIANT_OTTER_SCREAM.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SouthWilds.GIANT_OTTER_SCREAM.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.12F, 0.8F);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (!getCatch().isEmpty()) {
            spawnAtLocation(getCatch());
            setCatch(ItemStack.EMPTY);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextMeal", nextMeal);
        if (!getCatch().isEmpty()) {
            tag.put("Catch", getCatch().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextMeal = tag.getLong("NextMeal");
        setCatch(ItemStack.parseOptional(registryAccess(), tag.getCompound("Catch")));
    }

    // --- Goals

    /** The family goes for something dangerous in the water, screaming, and bites it till it's off. */
    private final class MobGoal extends Goal {
        private int nextLook;
        private int ticks;
        private int nextBite;

        MobGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isLeashed() || !SouthWilds.giantOttersMob()) {
                return false;
            }
            if (intruder == null && --nextLook <= 0) {
                nextLook = reducedTickDelay(20);
                LivingEntity seen = findIntruder();
                if (seen != null && grownOnes().size() >= MOB) {
                    rally(seen);
                }
            }
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && ticks < MOB_TIME;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            nextBite = 0;
            getNavigation().stop();
            setAction(Action.SCREAMING);
        }

        @Override
        public void tick() {
            LivingEntity one = intruder;
            if (one == null) {
                return;
            }
            ticks++;
            nextBite--;
            getLookControl().setLookAt(one, 40.0F, 30.0F);
            if (ticks % 25 == getId() % 10) {
                playSound(SouthWilds.GIANT_OTTER_SCREAM.get(), 1.1F, getVoicePitch());
            }
            double reach = 1.1 + (getBbWidth() + one.getBbWidth()) * 0.5;
            if (distanceToSqr(one) > reach * reach) {
                if (isInWater()) {
                    setAction(one.getY() < getY() - 0.8 ? Action.DIVING : Action.SCREAMING);
                    swimAt(one.position().add(0.0, one.getBbHeight() * 0.3, 0.0), 0.055);
                } else if (ticks % 10 == 1) {
                    getNavigation().moveTo(one, 1.4);
                }
                return;
            }
            if (nextBite <= 0) {
                nextBite = 22;
                blow();
                one.hurt(damageSources().mobAttack(GiantOtterEntity.this), BITE);
                playSound(SoundEvents.FOX_BITE, 1.0F, 0.8F);
                if (!one.isAlive() || ticks > 40) {
                    seeOff(one);
                }
            }
        }

        @Override
        public void stop() {
            intruder = null;
            setAction(Action.NONE);
        }
    }

    /** It dives after a fish. */
    private final class FishGoal extends Goal {
        @Nullable
        private Entity prey;
        private int nextLook;
        private int ticks;

        FishGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isInWater() || isBaby() || isFleeing() || intruder != null || !getCatch().isEmpty() || level().getGameTime() < nextMeal) {
                return false;
            }
            nextLook = reducedTickDelay(30);
            prey = findFish();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && Otters.isPrey(prey) && intruder == null && ticks < 240;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.DIVING);
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 40.0F, 40.0F);
            swimAt(prey.position(), 0.055);
            if (getBoundingBox().inflate(0.5, 0.4, 0.5).intersects(prey.getBoundingBox())) {
                catchFish(prey);
                prey = null;
            }
        }

        @Override
        public void stop() {
            prey = null;
            setAction(Action.NONE);
        }
    }

    /** It comes up with its fish, and eats it on its back with both hands; or it brings it to somebody it trusts. */
    private final class EatGoal extends Goal {
        private int ticks;
        private boolean gives;

        EatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            return !getCatch().isEmpty() && intruder == null;
        }

        @Override
        public boolean canContinueToUse() {
            return !getCatch().isEmpty() && intruder == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            gives = friend(20.0) != null && random.nextDouble() < SouthWilds.giantOtterGiftChance();
        }

        @Override
        public void tick() {
            if (getCatch().isEmpty()) {
                return;
            }
            ticks++;
            if (gives) {
                give();
                return;
            }
            getNavigation().stop();
            setAction(Action.EATING);
            if (ticks % 12 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCatch()), getX(), getY() + 0.6, getZ(), 4, 0.1, 0.05, 0.1, 0.03);
                playSound(SoundEvents.FOX_EAT, 0.6F, 0.8F + random.nextFloat() * 0.2F);
            }
            if (ticks >= EAT_TIME) {
                setCatch(ItemStack.EMPTY);
                heal(5.0F);
            }
        }

        private void give() {
            Player friend = friend(28.0);
            if (friend == null || ticks > 300) {
                gives = false;
                ticks = 0;
                return;
            }
            getLookControl().setLookAt(friend);
            if (distanceToSqr(friend) > 3.0 * 3.0) {
                if (isInWater() && friend.isInWater()) {
                    swimAt(friend.position(), 0.05);
                } else if (ticks % 10 == 1) {
                    getNavigation().moveTo(friend, 1.3);
                }
                return;
            }
            var dropped = spawnAtLocation(getCatch());
            if (dropped != null) {
                dropped.setDeltaMovement(friend.position().subtract(position()).scale(0.1).add(0.0, 0.15, 0.0));
                dropped.setNoPickUpDelay();
            }
            setCatch(ItemStack.EMPTY);
            shared++;
            playSound(SouthWilds.GIANT_OTTER_HUM.get(), 1.0F, getVoicePitch() * 1.1F);
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
        }
    }

    /** It keeps somebody it trusts company in the water. */
    private final class EscortGoal extends Goal {
        @Nullable
        private Player friend;
        private int nextLook;
        private int ticks;

        EscortGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        private boolean isSwimming(@Nullable Player player) {
            return player != null && player.isAlive() && !player.isSpectator()
                    && (player.isInWater() || player.getVehicle() != null && player.getVehicle().isInWater());
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isTrusting() || isBaby() || isLeashed() || isFleeing() || intruder != null) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            friend = friend(ESCORT_RANGE);
            return isSwimming(friend);
        }

        @Override
        public boolean canContinueToUse() {
            return isSwimming(friend) && intruder == null && !isFleeing() && ticks < 1200 && distanceToSqr(friend) < 32.0 * 32.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (friend == null) {
                return;
            }
            ticks++;
            if (!isInWater()) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(friend, 1.4);
                }
                return;
            }
            getNavigation().stop();
            // Each keeps its own place round them, and goes slowly round.
            double angle = getId() * 1.9 + ticks * 0.02;
            Vec3 place = friend.position().add(Math.cos(angle) * ESCORT_CLOSE, 0.0, Math.sin(angle) * ESCORT_CLOSE);
            Vec3 level = new Vec3(place.x, getY(), place.z);
            if (level.distanceToSqr(position()) > 1.0) {
                swimAt(level, distanceToSqr(friend) > 100.0 ? 0.05 : 0.03);
            }
            getLookControl().setLookAt(friend);
        }

        @Override
        public void stop() {
            friend = null;
        }
    }

    /** It rises up out of the water to have a good look at somebody, and snorts. */
    private final class PeriscopeGoal extends Goal {
        @Nullable
        private Player looksAt;
        private int nextLook;
        private int ticks;

        PeriscopeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isInWater() || isBaby() || isFleeing() || intruder != null) {
                return false;
            }
            nextLook = reducedTickDelay(160 + random.nextInt(240));
            looksAt = level().getNearestPlayer(getX(), getY(), getZ(), 14.0, one -> !one.isSpectator());
            return looksAt != null || random.nextInt(4) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < LOOK_TIME && isInWater() && !isFleeing() && intruder == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            setAction(Action.LOOKING);
        }

        @Override
        public void tick() {
            ticks++;
            setDeltaMovement(getDeltaMovement().multiply(0.7, 1.0, 0.7));
            if (looksAt != null) {
                getLookControl().setLookAt(looksAt, 30.0F, 30.0F);
                yBodyRot = Mth.rotLerp(0.2F, yBodyRot, yHeadRot);
            }
            if (ticks == 12 || ticks == 34) {
                playSound(SouthWilds.GIANT_OTTER_SNORT.get(), 1.0F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            looksAt = null;
            setAction(Action.NONE);
        }
    }

    /** It goes down to the water and swims about in it, here and there. */
    private final class SwimGoal extends Goal {
        @Nullable
        private BlockPos to;
        private int nextLook;
        private int ticks;
        private int left;

        SwimGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isFleeing() || isLeashed()) {
                return false;
            }
            nextLook = reducedTickDelay(isInWater() ? 20 : 200);
            to = WateringHoles.waterToLieIn(GiantOtterEntity.this);
            return to != null;
        }

        @Override
        public boolean canContinueToUse() {
            return to != null && left > 0 && !isFleeing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            left = 5 + random.nextInt(8);
            ticks = 0;
            if (wateringHole() == null) {
                setWateringHole(to);
            }
        }

        @Override
        public void tick() {
            if (to == null) {
                return;
            }
            Vec3 at = Vec3.atCenterOf(to);
            if (++ticks > 160 || position().subtract(at).horizontalDistanceSqr() < 1.4) {
                left--;
                ticks = 0;
                to = left > 0 ? WateringHoles.waterToLieIn(GiantOtterEntity.this) : null;
                return;
            }
            if (isInWater()) {
                getNavigation().stop();
                swimAt(new Vec3(at.x, getY(), at.z), 0.02);
            } else if (ticks % 20 == 1) {
                getNavigation().moveTo(at.x, at.y, at.z, 1.1);
            }
        }

        @Override
        public void stop() {
            to = null;
            getNavigation().stop();
        }
    }
}
