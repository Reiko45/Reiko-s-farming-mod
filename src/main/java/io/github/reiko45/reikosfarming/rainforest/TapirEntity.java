package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/**
 * A tapir: something between a pig and an elephant to look at, with a short trunk of a nose, and a calf striped like a watermelon.
 *
 * <ul>
 *   <li>It's shy, and at home in water: frightened, it makes for the nearest and goes under, with just the tip of its nose out to
 *       breathe through ({@link #isSnorkeling()}). Nothing but a jaguar follows it there.</li>
 *   <li>It's the gardener of the forest. It eats the fruit lying about, and a while later ({@code tapirSeedTime}) leaves
 *       {@linkplain Composting#MANURE manure}, with a sapling of the tree the fruit came from growing out of it.</li>
 *   <li>It dozes through the middle of the day.</li>
 * </ul>
 */
public class TapirEntity extends HerdAnimal {
    public static final List<String> COATS = List.of("malayan", "lowland");
    /** How far off it goes for fruit on the ground, and how far it runs for water, in blocks. */
    public static final double FRUIT_SEARCH = 10.0;
    public static final int WATER_SEARCH = 14;
    /** How long it stays under after a fright, in ticks. */
    public static final int HIDE_TIME = 200;
    /** When it dozes, as times of day. */
    private static final long NAP_STARTS = 5000L;
    private static final long NAP_ENDS = 9000L;

    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(TapirEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SNORKELING = SynchedEntityData.defineId(TapirEntity.class, EntityDataSerializers.BOOLEAN);

    /** The fruit it had last, whose seed it still has in it, and how long till that comes out, in ticks. */
    private ItemStack swallowed = ItemStack.EMPTY;
    private int seedIn;
    /** How many trees it has planted. Not saved. */
    private int planted;
    /** Client side: how far it's lain down, and how far under it is. */
    private final Ease lying = new Ease(0.06F);
    private final Ease snorkel = new Ease(0.1F);

    public TapirEntity(EntityType<? extends TapirEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 26.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new HideInWaterGoal()); // before plain running away, at 1
        goalSelector.addGoal(7, new FruitGoal());
        goalSelector.addGoal(9, new NapGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_SNORKELING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Rainforest.TAPIR_FOOD;
    }

    @Override
    protected float shyDistance() {
        return 6.0F;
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

    // --- Water

    /** Whether it's under water with just its nose out. Works on the client too. */
    public boolean isSnorkeling() {
        return entityData.get(DATA_SNORKELING);
    }

    public void setSnorkeling(boolean snorkeling) {
        entityData.set(DATA_SNORKELING, snorkeling);
    }

    /** The nearest water it can get to that's deep enough to hide in, or null. */
    @Nullable
    public BlockPos findWater() {
        int tries = 0;
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), WATER_SEARCH, 3, WATER_SEARCH)) {
            if (level().getFluidState(pos).is(FluidTags.WATER) && level().getFluidState(pos.below()).is(FluidTags.WATER)
                    && level().getBlockState(pos.above()).isAir()) {
                Path way = WayThere.plan(this, pos.immutable(), 1);
                if (way != null && way.canReach()) {
                    return pos.immutable();
                }
                if (++tries >= 3) {
                    return null;
                }
            }
        }
        return null;
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.92F;
    }

    // --- Sleep

    @Override
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    public void setAsleep(boolean asleep) {
        entityData.set(DATA_ASLEEP, asleep);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isAsleep();
    }

    /** Whether it's time for its nap, and nothing's the matter. */
    public boolean wantsNap() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return time >= NAP_STARTS && time < NAP_ENDS && !isFleeing() && !isInWater() && !isLeashed() && !isInLove() && onGround();
    }

    /** Asleep, it doesn't see a hunter coming. */
    @Nullable
    @Override
    public SafariAnimal seesHunter() {
        return isAsleep() ? null : super.seesHunter();
    }

    @Override
    public void startle(Vec3 from, int ticks) {
        super.startle(from, ticks);
        setAsleep(false);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAsleep(false);
        }
        return hurt;
    }

    // --- Fruit and seeds

    /** It eats {@code fruit}, seeds and all. */
    public void swallow(ItemStack fruit) {
        if (Squirrels.sproutOf(fruit) != null || swallowed.isEmpty()) {
            swallowed = fruit.copyWithCount(1);
        }
        if (seedIn <= 0) {
            seedIn = Math.max(1, Rainforest.tapirSeedTime());
        }
        heal(2.0F);
        playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.8F);
    }

    /** Whether it has something in it that's still to come out. */
    public boolean isFull() {
        return seedIn > 0;
    }

    public ItemStack getSwallowed() {
        return swallowed;
    }

    /** How many trees it has planted. Not saved. */
    public int planted() {
        return planted;
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        if (isFood(stack)) {
            swallow(stack);
        }
        super.usePlayerItem(player, hand, stack);
    }

    /**
     * What it ate comes out again: manure, and if the fruit had a seed a tree grows from, that tree's sapling, on the first soft open
     * ground near its feet. Returns where that is, or null.
     */
    @Nullable
    public BlockPos leaveSeed(ServerLevel level) {
        spawnAtLocation(Composting.MANURE.get());
        playSound(SoundEvents.ROOTED_DIRT_PLACE, 0.6F, 0.8F);
        Block sapling = Squirrels.sproutOf(swallowed);
        swallowed = ItemStack.EMPTY;
        if (sapling == null) {
            return null;
        }
        RandomSource random = getRandom();
        BlockPos at = blockPosition();
        BlockState sprout = sapling.defaultBlockState();
        for (int i = 0; i < 12; i++) {
            BlockPos spot = i == 0 ? at : at.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            if (level.getBlockState(spot).isAir() && level.getBlockState(spot.below()).is(Squirrels.CACHE_GROUND) && sprout.canSurvive(level, spot)) {
                level.setBlock(spot, sprout, Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.5, spot.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.0);
                planted++;
                return spot;
            }
        }
        return null;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            lying.tick(isAsleep());
            snorkel.tick(isSnorkeling());
            return;
        }
        if (isSnorkeling() && !isInWater()) {
            setSnorkeling(false);
        }
        if (seedIn > 0 && --seedIn == 0) {
            if (isAsleep() || isInWater() || !onGround()) {
                seedIn = 100; // not here
            } else {
                leaveSeed(level);
            }
        }
    }

    /** How far it has lain down, 0 to 1. Client side. */
    public float getLying(float partialTick) {
        return lying.at(partialTick);
    }

    /** How far under it is, 0 to 1. Client side. */
    public float getSnorkel(float partialTick) {
        return snorkel.at(partialTick);
    }

    // --- The rest

    @Override
    protected int cowsPerBull() {
        return 2;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Rainforest.TAPIR_WHISTLE.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Rainforest.TAPIR_WHISTLE.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isSnorkeling() ? null : Rainforest.TAPIR_SNORT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Rainforest.TAPIR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Rainforest.TAPIR_DEATH.get();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Asleep", isAsleep());
        if (seedIn > 0) {
            tag.putInt("SeedIn", seedIn);
            if (!swallowed.isEmpty()) {
                tag.put("Swallowed", swallowed.save(registryAccess()));
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setAsleep(tag.getBoolean("Asleep"));
        seedIn = tag.getInt("SeedIn");
        swallowed = tag.contains("Swallowed") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Swallowed")) : ItemStack.EMPTY;
    }

    // --- Goals

    /** Frightened, it makes for the water and goes under till all's quiet. */
    private final class HideInWaterGoal extends Goal {
        @Nullable
        private BlockPos water;
        private int ticks;
        private int hidden;
        private int nextLook;

        HideInWaterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isFleeing() || isLeashed() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            water = findWater();
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return water != null && (hidden > 0 ? hidden < HIDE_TIME : ticks < 300);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            hidden = 0;
        }

        @Override
        public void tick() {
            if (water == null) {
                return;
            }
            ticks++;
            boolean under = isInWater() && level().getFluidState(blockPosition().below()).is(FluidTags.WATER) || hidden > 0;
            if (under && (hidden > 0 || distanceToSqr(Vec3.atCenterOf(water)) < 9.0)) {
                if (hidden++ == 0) {
                    getNavigation().stop();
                    setSnorkeling(true);
                }
                if (isFleeing()) {
                    hidden = 1;
                }
                return;
            }
            if (getNavigation().isDone()) {
                getNavigation().moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, runSpeed());
                if (getNavigation().isDone()) {
                    closeIn(Vec3.atBottomCenterOf(water));
                }
            }
        }

        @Override
        public void stop() {
            water = null;
            setSnorkeling(false);
        }
    }

    /** It goes to have the fruit it can smell lying about. */
    private final class FruitGoal extends Goal {
        private static final int GIVE_UP_TIME = 300;

        @Nullable
        private ItemEntity fruit;
        private int ticks;
        private int nextLook;

        FruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isGood(ItemEntity item) {
            return item.isAlive() && item.onGround() && isFood(item.getItem());
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isFull() || isAsleep() || isFleeing() || isLeashed()) {
                return false;
            }
            nextLook = reducedTickDelay(30);
            fruit = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(FRUIT_SEARCH, 3.0, FRUIT_SEARCH), this::isGood)
                    .stream().min(Comparator.comparingDouble(TapirEntity.this::distanceToSqr)).orElse(null);
            return fruit != null;
        }

        @Override
        public boolean canContinueToUse() {
            return fruit != null && isGood(fruit) && ticks < GIVE_UP_TIME && !isFull() && !isFleeing();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().moveTo(fruit, 1.0);
        }

        @Override
        public void tick() {
            if (fruit == null || !fruit.isAlive()) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(fruit);
            double reach = getBbWidth() * 0.5 + 0.7;
            if (distanceToSqr(fruit) <= reach * reach) {
                getNavigation().stop();
                ItemStack stack = fruit.getItem();
                swallow(stack);
                stack.shrink(1);
                if (stack.isEmpty()) {
                    fruit.discard();
                } else {
                    fruit.setItem(stack.copy());
                }
                fruit = null;
            } else if (getNavigation().isDone() && !closeIn(fruit.position()) && ticks % 20 == 0) {
                getNavigation().moveTo(fruit, 1.0);
            }
        }

        @Override
        public void stop() {
            fruit = null;
            getNavigation().stop();
        }
    }

    /** It lies down for the middle of the day. */
    private final class NapGoal extends Goal {
        NapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return wantsNap() && getNavigation().isDone() && random.nextInt(reducedTickDelay(100)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isAsleep() && wantsNap();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setHeadDown(false);
            setAsleep(true);
        }

        @Override
        public void stop() {
            setAsleep(false);
        }
    }
}
