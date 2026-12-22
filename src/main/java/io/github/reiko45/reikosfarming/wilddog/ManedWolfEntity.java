package io.github.reiko45.reikosfarming.wilddog;

import io.github.reiko45.reikosfarming.bear.Bears;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.jungle.FruitPicking;
import io.github.reiko45.reikosfarming.jungle.FruitTableBlockEntity;
import io.github.reiko45.reikosfarming.jungle.Jungles;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.spirits.JuniperBushBlock;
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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A maned wolf: neither a wolf nor a fox, but it looks like a fox on stilts. It goes about at night on its own, in the tall dry grass.
 *
 * <ul>
 *   <li>It hunts mice and rabbits, not your hens ({@link WildDogs#MANED_WOLF_PREY}): it creeps up, springs high in the air, and comes down
 *       on them with all four feet.</li>
 *   <li>The other half of its dinner is fruit ({@code manedWolvesEatFruit}). It helps itself to ripe Wolf Apples off the bush, and comes to
 *       a Fruit Table within {@value #TABLE_SEARCH} blocks; {@value #FRUIT_A_NIGHT} pieces is enough for one night. Where it has had Wolf
 *       Apples, it may leave a seedling behind it ({@code wolfAppleSowChance}).</li>
 *   <li>One that comes to a table is a regular for {@value #REGULAR_DAYS} days, and while it's about, no mouse moves in nearby
 *       ({@link WildDogs#manedWolfWatches}).</li>
 *   <li>Come too near, and it stands side on, puts up its mane to look twice the size, and barks like a roar. Nearer still, and it's
 *       off.</li>
 * </ul>
 */
public class ManedWolfEntity extends PredatorEntity {
    public static final List<String> COATS = List.of("red", "golden", "dark");
    public static final int TABLE_SEARCH = 24;
    public static final int BUSH_SEARCH = 12;
    public static final int FRUIT_A_NIGHT = 3;
    public static final int EATING_TIME = 40;
    public static final int REGULAR_DAYS = 3;
    /** From how far off it springs, at the most and at the least, in blocks. */
    public static final double SPRING_RANGE = 4.5;
    private static final double TOO_NEAR = 1.4;
    /** How many mice make a meal: it takes that many small kills to use up one of its night's. */
    public static final int MICE_A_MEAL = 3;
    /** How near somebody has to come for its mane to go up, how long it stays up, and how long before it bothers again, in ticks. */
    public static final double BRISTLE_RANGE = 10.0;
    public static final int BRISTLE_TIME = 60;
    private static final int BRISTLE_REST = 400;
    /** How many bushes there may be close by before it sows no more. */
    public static final int BUSHES_FULL = 6;
    public static final int ROAR_TIME = 16;
    private static final int ROAR_INTERVAL = 3000;
    private static final byte ROAR_EVENT = 124;
    private static final EntityDataAccessor<Boolean> DATA_HACKLES = SynchedEntityData.defineId(ManedWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_HEAD_DOWN = SynchedEntityData.defineId(ManedWolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_POUNCING = SynchedEntityData.defineId(ManedWolfEntity.class, EntityDataSerializers.BOOLEAN);

    /** How much fruit it has had tonight, and which night that is. */
    private int fruit;
    private long fruitNight = Long.MIN_VALUE;
    /** The last day it ate at a table. */
    private long tableDay = Long.MIN_VALUE;
    /** When it leaves a seedling behind it, as a game time, or 0. */
    private long sowAt;
    /** Small kills since it last counted one. */
    private int mice;
    /** Ticks it has been in the air, springing, or 0; and at what. */
    private int leaping;
    @Nullable
    private LivingEntity leapingAt;
    /** How often it has roared, and sown. Not saved. */
    private int roars;
    private int sown;
    /** Client side: how far up its mane is and down its head, and ticks left of a roar. */
    private final Ease hackles = new Ease(0.15F);
    private final Ease headDown = new Ease(0.08F);
    private int roarTicks;

    public ManedWolfEntity(EntityType<? extends ManedWolfEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(3, new BristleGoal());
        super.addOwnGoals(goals);
        goals.addGoal(4, new EatFruitGoal());
        // It likes its own company.
        goals.addGoal(5, new AvoidEntityGoal<>(this, ManedWolfEntity.class, 10.0F, 0.9, 1.0,
                other -> other instanceof ManedWolfEntity wolf && !wolf.isBaby() && !isBaby() && isOut() && !isAsleep()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HACKLES, false);
        builder.define(DATA_HEAD_DOWN, false);
        builder.define(DATA_POUNCING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 6 ? 0 : roll < 8 ? 1 : 2;
    }

    // --- Mice

    @Override
    public boolean isPrey(LivingEntity entity) {
        return Predators.isFairGame(entity) && entity.getType().is(WildDogs.MANED_WOLF_PREY);
    }

    /** One mouse is no dinner. */
    @Override
    protected void countKill() {
        if (++mice >= MICE_A_MEAL) {
            mice = 0;
            super.countKill();
        }
    }

    /** Up it goes, and down on top of {@code prey}. */
    @Override
    protected boolean pounce(LivingEntity prey) {
        double distance = distanceToSqr(prey);
        if (leaping > 0 || !onGround() || distance > SPRING_RANGE * SPRING_RANGE || distance < TOO_NEAR * TOO_NEAR || !hasLineOfSight(prey)) {
            return false;
        }
        Vec3 line = prey.position().add(prey.getDeltaMovement().scale(8.0)).subtract(position()).multiply(1.0, 0.0, 1.0);
        Vec3 leap = line.normalize().scale(Math.min(0.55, 0.1 + line.length() * 0.09));
        getNavigation().stop();
        setDeltaMovement(leap.x, 0.52, leap.z);
        hasImpulse = true;
        leaping = 1;
        leapingAt = prey;
        entityData.set(DATA_POUNCING, true);
        playSound(SoundEvents.FOX_SCREECH, 0.3F, 0.7F);
        return true;
    }

    /** It doesn't run at a mouse: it steals up till it can spring. */
    @Override
    protected double rushDistance() {
        return TOO_NEAR;
    }

    @Override
    protected boolean isBusy() {
        return leaping > 0;
    }

    /** Whether it's springing at something. Works on the client too. */
    public boolean isPouncing() {
        return entityData.get(DATA_POUNCING);
    }

    private void land() {
        LivingEntity prey = leapingAt;
        leaping = 0;
        leapingAt = null;
        entityData.set(DATA_POUNCING, false);
        double reach = getBbWidth() * 0.5 + 1.0;
        if (prey != null && isPrey(prey) && distanceToSqr(prey) <= reach * reach) {
            bite(prey);
        }
    }

    // --- Fruit

    /** How much fruit it has had tonight. */
    public int fruitTonight() {
        return fruitNight == RaccoonEntity.nightOf(level()) ? fruit : 0;
    }

    private boolean wantsFruit() {
        return WildDogs.manedWolvesEatFruit() && isOut() && !isAsleep() && !isFleeing() && !isPassenger() && !isLeashed() && !isSeenOff()
                && fruitTonight() < FRUIT_A_NIGHT;
    }

    /** It has eaten {@code piece}, off a table or off the bush. */
    public void eatFruit(ItemStack piece, boolean atTable) {
        long night = RaccoonEntity.nightOf(level());
        fruit = fruitNight == night ? fruit + 1 : 1;
        fruitNight = night;
        heal(FruitPicking.heals(piece));
        if (atTable) {
            tableDay = Bears.dayOf(level());
        }
        if (piece.is(WildDogs.WOLF_APPLE.get()) && sowAt == 0 && random.nextDouble() < WildDogs.wolfAppleSowChance()) {
            sowAt = level().getGameTime() + 300 + random.nextInt(900);
        }
    }

    /** Whether it has been to somebody's table in the last {@value #REGULAR_DAYS} days. */
    public boolean isRegular() {
        return tableDay != Long.MIN_VALUE && Bears.dayOf(level()) - tableDay <= REGULAR_DAYS;
    }

    /** It leaves a Wolf Apple seedling where it is, if one can grow there and there aren't enough of them about. Returns whether it did. */
    public boolean sow(ServerLevel level) {
        BlockPos pos = blockPosition();
        BlockState there = level.getBlockState(pos);
        BlockState seedling = WildDogs.WOLF_APPLE_BUSH.get().defaultBlockState();
        if (!there.canBeReplaced() || !level.getFluidState(pos).isEmpty() || !seedling.canSurvive(level, pos)
                || level.getBlockState(pos.below()).getBlock() instanceof FarmBlock || !EventHooks.canEntityGrief(level, this)) {
            return false;
        }
        int about = 0;
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-8, -3, -8), pos.offset(8, 3, 8))) {
            if (level.getBlockState(near).is(WildDogs.WOLF_APPLE_BUSH.get()) && ++about >= BUSHES_FULL) {
                return false;
            }
        }
        level.setBlockAndUpdate(pos, seedling);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(this, seedling));
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PLACE, SoundSource.NEUTRAL, 0.7F, 0.9F);
        sown++;
        return true;
    }

    public int sown() {
        return sown;
    }

    // --- Its mane

    /** Whether its mane is up. Works on the client too. */
    public boolean isBristling() {
        return entityData.get(DATA_HACKLES);
    }

    /** It gives one great gruff bark (drawn on the client). */
    public void roar() {
        roars++;
        level().broadcastEntityEvent(this, ROAR_EVENT);
        playSound(WildDogs.MANED_WOLF_ROAR.get(), 2.5F, getVoicePitch());
    }

    public int roars() {
        return roars;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == ROAR_EVENT) {
            roarTicks = ROAR_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far up its mane is, 0 to 1. Client side. */
    public float getHackles(float partialTick) {
        return hackles.at(partialTick);
    }

    /** How far down its head is, 0 to 1. Client side. */
    public float getHeadDown(float partialTick) {
        return headDown.at(partialTick);
    }

    /** How wide it's roaring, 0 to 1. Client side. */
    public float getRoar(float partialTick) {
        return roarTicks <= 0 ? 0.0F : Mth.sin(Mth.clamp((roarTicks - partialTick) / ROAR_TIME, 0.0F, 1.0F) * Mth.PI);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            hackles.tick(isBristling());
            headDown.tick(entityData.get(DATA_HEAD_DOWN));
            if (roarTicks > 0) {
                roarTicks--;
            }
            return;
        }
        if (leaping > 0) {
            leaping++;
            if (leaping > 4 && (onGround() || isInWater()) || leaping > 60) {
                land();
            }
        }
        if (sowAt > 0 && level.getGameTime() >= sowAt && onGround() && !isAsleep()) {
            sowAt = 0;
            sow(level);
        }
        if (isOut() && !isAsleep() && !isStalking() && !isBaby() && random.nextInt(ROAR_INTERVAL) == 0) {
            roar();
        }
    }

    // --- The rest

    @Override
    protected SoundEvent getAlarmSound() {
        return WildDogs.MANED_WOLF_ROAR.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : WildDogs.MANED_WOLF_GROWL.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return WildDogs.MANED_WOLF_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return WildDogs.MANED_WOLF_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.08F, 0.9F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (fruitNight != Long.MIN_VALUE) {
            tag.putLong("FruitNight", fruitNight);
            tag.putInt("Fruit", fruit);
        }
        if (tableDay != Long.MIN_VALUE) {
            tag.putLong("TableDay", tableDay);
        }
        tag.putLong("SowAt", sowAt);
        tag.putInt("Mice", mice);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fruitNight = tag.contains("FruitNight") ? tag.getLong("FruitNight") : Long.MIN_VALUE;
        fruit = tag.getInt("Fruit");
        tableDay = tag.contains("TableDay") ? tag.getLong("TableDay") : Long.MIN_VALUE;
        sowAt = tag.getLong("SowAt");
        mice = tag.getInt("Mice");
    }

    // --- Goals

    /** Somebody's getting close: it stops, side on, its mane up, and roars. */
    private final class BristleGoal extends Goal {
        @Nullable
        private Player who;
        private int ticks;
        private long restUntil;

        BristleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isAsleep() || isFleeing() || isBaby() || isBusy() || level().getGameTime() < restUntil) {
                return false;
            }
            who = level().getNearestPlayer(ManedWolfEntity.this, BRISTLE_RANGE);
            return who != null && !who.isSpectator() && !who.isCrouching() && hasLineOfSight(who);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < reducedTickDelay(BRISTLE_TIME) && !isFleeing() && who != null && who.isAlive();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            entityData.set(DATA_HACKLES, true);
            roar();
        }

        @Override
        public void tick() {
            ticks++;
            if (who != null) {
                getLookControl().setLookAt(who);
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_HACKLES, false);
            restUntil = level().getGameTime() + BRISTLE_REST;
            who = null;
        }
    }

    /** Fruit, off somebody's table or off a Wolf Apple bush. */
    private final class EatFruitGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private boolean table;
        private int nextLook;
        private int ticks;
        private int eating;

        EatFruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !wantsFruit() || !onGround() || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(40));
            spot = find(level);
            return spot != null;
        }

        @Nullable
        private BlockPos find(ServerLevel level) {
            for (FruitTableBlockEntity near : Jungles.tablesNear(level, blockPosition(), TABLE_SEARCH)) {
                if (near.has(stack -> stack.is(WildDogs.MANED_WOLF_FRUIT)) && canReach(near.getBlockPos())) {
                    table = true;
                    return near.getBlockPos();
                }
            }
            BlockPos bush = BlockPos.findClosestMatch(blockPosition(), BUSH_SEARCH, 3,
                    pos -> level.getBlockState(pos).is(WildDogs.WOLF_APPLE_BUSH.get()) && JuniperBushBlock.isRipe(level.getBlockState(pos))).orElse(null);
            if (bush != null && canReach(bush)) {
                table = false;
                return bush.immutable();
            }
            return null;
        }

        private boolean canReach(BlockPos pos) {
            Path way = WayThere.planBeside(ManedWolfEntity.this, pos, 1);
            return way != null && way.canReach();
        }

        /** Whether what it came for is still there. */
        private boolean isLaid() {
            if (spot == null) {
                return false;
            }
            return table ? level().getBlockEntity(spot) instanceof FruitTableBlockEntity found && found.has(stack -> stack.is(WildDogs.MANED_WOLF_FRUIT))
                    : level().getBlockState(spot).is(WildDogs.WOLF_APPLE_BUSH.get()) && JuniperBushBlock.isRipe(level().getBlockState(spot));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 600 && wantsFruit() && isLaid();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void tick() {
            if (spot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atCenterOf(spot);
            getLookControl().setLookAt(middle);
            double dx = middle.x - getX();
            double dz = middle.z - getZ();
            if (dx * dx + dz * dz > 1.9 * 1.9 || Math.abs(getY() - spot.getY()) > 1.6) {
                eating = 0;
                if (ticks % 20 == 1 || getNavigation().isDone()) {
                    Path way = WayThere.planBeside(ManedWolfEntity.this, spot, 1);
                    if (way != null) {
                        getNavigation().moveTo(way, 1.0);
                    }
                }
                return;
            }
            getNavigation().stop();
            // A table's no lower than its chin.
            entityData.set(DATA_HEAD_DOWN, !table);
            if (++eating < EATING_TIME) {
                return;
            }
            eating = 0;
            if (table && level.getBlockEntity(spot) instanceof FruitTableBlockEntity found) {
                ItemStack piece = found.take(stack -> stack.is(WildDogs.MANED_WOLF_FRUIT));
                if (!piece.isEmpty()) {
                    munch(level, piece, middle, true);
                }
            } else if (!table) {
                JuniperBushBlock.pick(level, spot, level.getBlockState(spot), null, picked -> munch(level, picked, middle, false));
            }
        }

        private void munch(ServerLevel level, ItemStack piece, Vec3 at, boolean atTable) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, piece), at.x, at.y + 0.3, at.z, 8, 0.15, 0.1, 0.15, 0.04);
            playSound(SoundEvents.FOX_EAT, 0.8F, 0.8F);
            eatFruit(piece, atTable);
        }

        @Override
        public void stop() {
            entityData.set(DATA_HEAD_DOWN, false);
            getNavigation().stop();
            spot = null;
        }
    }
}
