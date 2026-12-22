package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.jungle.ClimbingAnimal;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * What a dormouse and a pine marten have in common: they leap about in the trees, and when it's bedtime (which it is for them when it isn't
 * for you) they'd like a {@linkplain SleepBoxBlock wooden box} up a tree with a hole in it. With none about they sleep up a trunk, or curled
 * up where they are.
 */
public abstract class BoxSleeper extends ClimbingAnimal {
    /** How far off it knows of a box. */
    public static final int BOX_SEARCH = 24;
    private static final double THREAT_RANGE = 6.0;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(BoxSleeper.class, EntityDataSerializers.INT);

    /** Ticks left of being too scared to come down. */
    protected int alarm;
    private int leapIn;
    /** How many leaps it has made. Not saved. */
    private int leaps;
    /** Client side. */
    private final Ease leap = new Ease(0.3F);
    private final Ease sleep = new Ease(0.05F);

    protected BoxSleeper(EntityType<? extends BoxSleeper> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
    }

    // --- What each says about itself

    /** Its coats by name, the usual one first. */
    public abstract List<String> coats();

    /** What it's won over with. */
    protected abstract TagKey<Item> foodTag();

    /** The box it sleeps in. */
    public abstract SleepBoxBlock.Kind box();

    /** How hard it leaps off the ground. */
    protected abstract double spring();

    /** Whether it's time for it to be asleep, where it is. */
    public boolean isBedtime() {
        return box().isBedtime(level(), blockPosition());
    }

    // --- Its coat

    public String getCoat() {
        return coats().get(Mth.clamp(entityData.get(DATA_COAT), 0, coats().size() - 1));
    }

    public void setCoat(String name) {
        entityData.set(DATA_COAT, Math.max(0, coats().indexOf(name)));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        entityData.set(DATA_COAT, random.nextInt(coats().size()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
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

    public int leaps() {
        return leaps;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            leap.tick(!onGround() && !isClimbing() && !isInWater() && !isPassenger());
            sleep.tick(isAsleep());
            return;
        }
        if (alarm > 0) {
            alarm--;
        }
        if (leapIn > 0) {
            leapIn--;
        }
        leapAlong();
        if (isAsleep() && !isBedtime()) {
            setAsleep(false);
        } else if (isTame() && isOrderedToSit() && !isAsleep() && isBedtime() && onGround() && !isInWater()) {
            setAsleep(true);
        }
    }

    /** It doesn't walk where it can leap. */
    private void leapAlong() {
        if (leapIn > 0 || !onGround() || isInWater() || isClimbing() || isPassenger() || isLeashed() || getNavigation().isDone()) {
            return;
        }
        Path path = getNavigation().getPath();
        if (path == null || path.isDone()) {
            return;
        }
        Vec3 next = path.getNextEntityPos(this).subtract(position());
        double across = next.horizontalDistance();
        // Not up a step (walking does that), and not off a ledge.
        if (across < 0.4 || Math.abs(next.y) > 0.3) {
            return;
        }
        Vec3 way = new Vec3(next.x / across, 0.0, next.z / across);
        BlockPos ahead = BlockPos.containing(position().add(way.scale(1.4)).subtract(0.0, 0.5, 0.0));
        if (level().getBlockState(ahead).getCollisionShape(level(), ahead).isEmpty()) {
            return;
        }
        double speed = 0.11 + 0.1 * getMoveControl().getSpeedModifier();
        setDeltaMovement(way.x * speed, spring(), way.z * speed);
        hasImpulse = true;
        leapIn = 14 + random.nextInt(10);
        leaps++;
    }

    /** How far stretched out in a leap it is, 0 to 1. Client side. */
    public float getLeap(float partialTick) {
        return leap.at(partialTick);
    }

    /** How far it's curled up asleep, 0 to 1. Client side. */
    public float getSleep(float partialTick) {
        return sleep.at(partialTick);
    }

    // --- People

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag());
    }

    /** {@code player} has just given it {@code food}. Server side. */
    protected void onFed(Player player, ItemStack food) {
    }

    /** Out of how many meals from the hand one wins it over. */
    protected int tameOdds() {
        return 3;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide();
        if (isFood(stack) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!client) {
                onFed(player, stack.copyWithCount(1));
                stack.consume(1, player);
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.6F);
                setAsleep(false);
                if (isTame()) {
                    heal(3.0F);
                } else if (random.nextInt(tameOdds()) == 0 && !EventHooks.onAnimalTame(this, player)) {
                    befriend(player);
                } else {
                    level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(client);
        }
        ItemStack given = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (result.consumesAction() && isFood(given) && !client) {
            onFed(player, given);
        } else if (!result.consumesAction() && isTame() && isOwnedBy(player)) {
            if (!client) {
                setOrderedToSit(!isOrderedToSit());
                jumping = false;
                getNavigation().stop();
            }
            return InteractionResult.sidedSuccess(client);
        }
        return result;
    }

    /** It's {@code player}'s now. */
    public void befriend(Player player) {
        tame(player);
        setPersistenceRequired();
        getNavigation().stop();
        level().broadcastEntityEvent(this, (byte) 7);
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof BoxSleeper young)) {
            return null;
        }
        young.setCoat(otherParent instanceof BoxSleeper other && random.nextBoolean() ? other.getCoat() : getCoat());
        if (isTame()) {
            young.setOwnerUUID(getOwnerUUID());
            young.setTame(true, true);
        }
        return young;
    }

    // --- The rest

    @Override
    protected float getSoundVolume() {
        return 0.6F;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.04F, 1.6F);
    }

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

    /** Whether it could go to bed now, if it knew where. */
    protected boolean isReadyForBed() {
        return isBedtime() && alarm <= 0 && !isOrderedToSit() && !isLeashed() && !isInLove() && !isInWater() && !isPassenger();
    }

    /** The nearest box with nobody in it, or null. */
    @Nullable
    public BlockPos findBox() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        for (BlockPos pos : Shores.blocksNear(level, box().poi(), blockPosition(), BOX_SEARCH)) {
            if (level.getBlockEntity(pos) instanceof SleepBoxBlockEntity box && !box.isOccupied()) {
                return pos;
            }
        }
        return null;
    }

    /** Off to bed: to the foot of whatever its box is on, up it, and in at the hole. */
    protected final class BoxGoal extends Goal {
        @Nullable
        private BlockPos box;
        private int ticks;
        private int climbing;
        private int nextLook;

        BoxGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isReadyForBed() || isBaby() && isTame()) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(40));
            box = findBox();
            return box != null;
        }

        @Override
        public boolean canContinueToUse() {
            return box != null && ticks < 500 && climbing < 160 && isReadyForBed() && level().getBlockEntity(box) instanceof SleepBoxBlockEntity there && !there.isOccupied();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            climbing = 0;
            setAsleep(false);
            run();
        }

        private void run() {
            if (box != null) {
                Vec3 door = SleepBoxBlock.door(level(), box);
                getNavigation().moveTo(door.x, foot(door), door.z, 1.1);
            }
        }

        /** How high the ground is under the hole. */
        private double foot(Vec3 door) {
            BlockPos.MutableBlockPos at = BlockPos.containing(door).mutable();
            for (int i = 0; i < 12 && level().getBlockState(at.below()).getCollisionShape(level(), at.below()).isEmpty(); i++) {
                at.move(0, -1, 0);
            }
            return at.getY();
        }

        @Override
        public void tick() {
            if (box == null) {
                return;
            }
            ticks++;
            Vec3 door = SleepBoxBlock.door(level(), box);
            Vec3 to = door.subtract(position());
            if (to.lengthSqr() < 0.7 * 0.7 && level().getBlockEntity(box) instanceof SleepBoxBlockEntity there) {
                box = null;
                there.tuckIn(BoxSleeper.this, true);
                return;
            }
            if (climbing > 0 || to.horizontalDistanceSqr() < 1.7 * 1.7) {
                climbing++;
                getNavigation().stop();
                setNoGravity(true);
                fallDistance = 0.0F;
                double pace = Math.min(0.2, to.length());
                setDeltaMovement(to.normalize().scale(pace));
                float heading = (float) (Mth.atan2(box.getZ() + 0.5 - getZ(), box.getX() + 0.5 - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(heading);
                yBodyRot = heading;
            } else if (getNavigation().isDone() && ticks % 10 == 0) {
                run();
            }
        }

        @Override
        public void stop() {
            box = null;
            setNoGravity(false);
            getNavigation().stop();
        }
    }

    /** With no box, up a tree to sleep. */
    protected final class RoostGoal extends ClimbGoal {
        RoostGoal() {
            super(1.1);
        }

        @Override
        protected int height() {
            return SAFE_HEIGHT + 1;
        }

        @Override
        protected boolean wantsUp() {
            if (!isReadyForBed() || isBaby()) {
                return false;
            }
            LivingEntity owner = isTame() ? getOwner() : null;
            return owner == null || distanceToSqr(owner) < 12.0 * 12.0;
        }

        @Override
        protected int lookInterval() {
            return 60;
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

    /** With no tree either, in a ball where it is. */
    protected final class CurlUpGoal extends Goal {
        CurlUpGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isReadyForBed() && onGround() && (isAsleep() || random.nextInt(reducedTickDelay(120)) == 0);
        }

        @Override
        public boolean canContinueToUse() {
            return isReadyForBed() && isAsleep();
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

    /** With something after it, up the nearest tree. */
    protected final class FleeUpGoal extends ClimbGoal {
        private int quiet;

        FleeUpGoal() {
            super(1.5);
        }

        @Override
        protected boolean wantsUp() {
            if (alarm > 0 || (tickCount + getId()) % 6 == 0 && !isAsleep() && isThreatened(THREAT_RANGE)) {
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
}
