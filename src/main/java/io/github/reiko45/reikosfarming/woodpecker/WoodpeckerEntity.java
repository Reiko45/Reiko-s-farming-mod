package io.github.reiko45.reikosfarming.woodpecker;

import io.github.reiko45.reikosfarming.clippings.Clippings;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.wildbird.FeederBird;
import io.github.reiko45.reikosfarming.wildbird.FeederBlockEntity;
import io.github.reiko45.reikosfarming.wildbird.WildBirds;
import io.github.reiko45.reikosfarming.woodpecker.Woodpeckers.Trunk;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A woodpecker: a downy, a red-headed or a pileated one (see {@link Kind}). It lives upright, clinging to the trunks of trees with
 * its tail propped under it. It's a wild bird, never tamed, that comes to a {@link SuetFeederBlock Suet Feeder} (see
 * {@link Woodpeckers}).
 *
 * <ul>
 *   <li>By day it goes from tree to tree within {@code woodpeckerRadius} blocks of its feeder ({@link TrunkGoal}): it hitches its
 *       way up a trunk tapping for the bugs under the bark, and now and then a few wood chips fall that are as good as Mulch. In
 *       the early morning most of all, it finds a trunk that rings and drums on it, for all the wood to hear.</li>
 *   <li>It comes to its feeder for a peck at the suet every couple of minutes ({@link MealGoal}).</li>
 *   <li>It flies down on any crop near its trees with pests on it and picks it clean ({@link PestGoal}).</li>
 *   <li>At night it sleeps clinging to a trunk ({@link RoostGoal}).</li>
 * </ul>
 */
public class WoodpeckerEntity extends FeederBird {
    private static final EntityDataAccessor<Boolean> DATA_CLINGING = SynchedEntityData.defineId(WoodpeckerEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Direction> DATA_SIDE = SynchedEntityData.defineId(WoodpeckerEntity.class, EntityDataSerializers.DIRECTION);
    private static final byte DRUM_EVENT = 123;

    /** How long between meals at the feeder, in ticks (and up to half as long again). */
    public static final int MEAL_INTERVAL = 2400;
    /** How long a meal at the feeder takes, in ticks of pecking. */
    public static final int MEAL_TIME = 60;
    /** How long a drum roll lasts, in ticks, and how long from the start of one to the next. */
    public static final int DRUM_TICKS = 22;
    public static final int DRUM_GAP = 70;
    /** How close it has to come to a crop to pick the bugs off it, in blocks. */
    public static final double PICK_REACH = 1.2;

    /** A kind of woodpecker. */
    public enum Kind implements StringRepresentable {
        /** Little, checkered black and white; the male has a red spot on the back of his head. */
        DOWNY("downy", 1.3F),
        /** A whole head of crimson over a white front and a black back. */
        RED_HEADED("red_headed", 1.0F),
        /** As big as a crow, black, with a flaming red crest; the male has a red moustache too. */
        PILEATED("pileated", 0.72F);

        private static final Kind[] VALUES = values();
        private final String name;
        private final float pitch;

        Kind(String name, float pitch) {
            this.name = name;
            this.pitch = pitch;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        /** How high it drums and calls: the bigger, the deeper. */
        public float pitch() {
            return pitch;
        }

        public static Kind byId(int id) {
            return VALUES[Mth.clamp(id, 0, VALUES.length - 1)];
        }

        public static Kind byName(String name) {
            for (Kind kind : VALUES) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return DOWNY;
        }
    }

    /** What it's clinging to, or null. */
    @Nullable
    private BlockPos clingingTo;
    private int drumTicks;

    public WoodpeckerEntity(EntityType<? extends WoodpeckerEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 5.0)
                .add(Attributes.FLYING_SPEED, 0.8)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ScatterGoal());
        goalSelector.addGoal(2, new RoostGoal());
        goalSelector.addGoal(3, new MealGoal());
        goalSelector.addGoal(4, new PestGoal());
        goalSelector.addGoal(5, new TrunkGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLINGING, false);
        builder.define(DATA_SIDE, Direction.NORTH);
    }

    // --- What it is

    public Kind kind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    @Override
    public String kindName() {
        return kind().getSerializedName();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Woodpeckers.kindFor(level, blockPosition(), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its feeder

    @Override
    protected int homeRadius() {
        return Woodpeckers.radius();
    }

    @Override
    protected List<? extends FeederBlockEntity> feedersNear(ServerLevel level, BlockPos pos, int radius) {
        return Woodpeckers.feedersNear(level, pos, radius);
    }

    @Override
    protected int mealInterval() {
        return MEAL_INTERVAL;
    }

    // --- Clinging to trunks

    /** Whether it's clinging to a trunk (or the feeder), upright. Works on the client too. */
    public boolean isClinging() {
        return entityData.get(DATA_CLINGING);
    }

    /** The side of the trunk it's on: the way from the trunk to it. */
    public Direction side() {
        return entityData.get(DATA_SIDE);
    }

    /** It takes hold at {@code at} on the {@code side} of the block at {@code block}, facing it. */
    public void cling(BlockPos block, Direction side, Vec3 at) {
        clingingTo = block.immutable();
        entityData.set(DATA_SIDE, side);
        entityData.set(DATA_CLINGING, true);
        settleAt(at);
        float facing = side.getOpposite().toYRot();
        setYRot(facing);
        setYBodyRot(facing);
        setYHeadRot(facing);
    }

    /** It takes hold of a trunk. */
    public void cling(Trunk trunk) {
        cling(trunk.log(), trunk.side(), trunk.hold(getBbWidth()));
    }

    /** It lets go. */
    public void letGo() {
        clingingTo = null;
        entityData.set(DATA_CLINGING, false);
    }

    /** What it's clinging to, or null. */
    @Nullable
    public BlockPos clingingTo() {
        return clingingTo;
    }

    @Override
    public boolean isFlying() {
        return !isClinging() && super.isFlying();
    }

    @Override
    protected double getDefaultGravity() {
        return isClinging() ? 0.0 : super.getDefaultGravity();
    }

    @Override
    protected void flyTo(Vec3 to, double speed) {
        letGo();
        super.flyTo(to, speed);
    }

    @Override
    protected void steer(Vec3 to, double speed, double turn) {
        letGo();
        super.steer(to, speed, turn);
    }

    /** Along a path it flies about as fast as it does in the open. */
    @Override
    protected float getFlyingSpeed() {
        return 0.035F;
    }

    // --- Drumming, tapping and eating bugs

    /** A drum roll on the trunk it's clinging to: a burst of blows too fast to count. */
    public void drum() {
        drumTicks = DRUM_TICKS;
        level().broadcastEntityEvent(this, DRUM_EVENT);
        playSound(Woodpeckers.DRUM.get(), 2.0F, kind().pitch() * (0.95F + random.nextFloat() * 0.1F));
    }

    public boolean isDrumming() {
        return drumTicks > 0;
    }

    /** One tap at the bark, for the bugs under it. */
    public void tap() {
        peck();
        playSound(Woodpeckers.TAP.get(), 0.7F, kind().pitch() * (0.9F + random.nextFloat() * 0.2F));
        if (level() instanceof ServerLevel level && clingingTo != null) {
            BlockState bark = level.getBlockState(clingingTo);
            Direction side = side();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, bark), getX() - side.getStepX() * 0.2, getY() + getBbHeight() * 0.8,
                    getZ() - side.getStepZ() * 0.2, 3, 0.05, 0.05, 0.05, 0.0);
        }
    }

    /**
     * Chiselling after bugs, it knocks some wood chips loose from the trunk it's on ({@code woodpeckerChipChance} of the time):
     * they fall to the foot of the tree, as good as a handful of Mulch. Returns what fell, or null.
     */
    @Nullable
    public ItemEntity dropChips() {
        if (!(level() instanceof ServerLevel level) || !isClinging() || random.nextDouble() >= Woodpeckers.chipChance()) {
            return null;
        }
        ItemEntity chips = new ItemEntity(level, getX(), getY(), getZ(), new ItemStack(Clippings.MULCH.get()));
        chips.setDeltaMovement(side().getStepX() * 0.05, 0.05, side().getStepZ() * 0.05);
        chips.setDefaultPickUpDelay();
        level.addFreshEntity(chips);
        return chips;
    }

    /** The nearest crop with pests on it within {@code woodpeckerRadius} blocks of its feeder, or null. */
    @Nullable
    public BlockPos spotPests() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        int radius = homeRadius();
        BlockPos middle = centre();
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (BlockPos crop : CropDiseases.afflictedIn(level, new AABB(middle).inflate(radius, 8.0, radius), Affliction.PESTS)) {
            double distance = crop.distToCenterSqr(position());
            if (distance < best && middle.distSqr(crop) <= (double) radius * radius) {
                best = distance;
                nearest = crop;
            }
        }
        return nearest;
    }

    /** It picks the bugs off the crop at {@code crop}, if there are any. */
    public boolean eatPests(BlockPos crop) {
        if (!(level() instanceof ServerLevel level) || CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
            return false;
        }
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.5, crop.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.0);
        peck();
        if (homeFeeder() instanceof SuetFeederBlockEntity feeder) {
            feeder.recordPests();
        }
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (drumTicks > 0) {
            drumTicks--;
        }
        if (level().isClientSide()) {
            return;
        }
        if (isResting() && isOut()) {
            setResting(false);
        }
        if (isClinging()) {
            if (clingingTo == null || level().getBlockState(clingingTo).getCollisionShape(level(), clingingTo).isEmpty()) {
                letGo(); // the tree's gone from under its feet
                setResting(false);
            } else {
                setDeltaMovement(Vec3.ZERO);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == DRUM_EVENT) {
            drumTicks = DRUM_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** How far its head is drawn back for a blow, from 0 to 1: over and over, very fast, as it drums. */
    public float drumAmount(float partialTick) {
        return drumTicks <= 0 ? 0.0F : 0.5F + 0.5F * Mth.sin((drumTicks - partialTick) * 2.9F);
    }

    @Override
    protected float wingBeat() {
        return 1.8F;
    }

    @Override
    public boolean isPushable() {
        return !isClinging() && super.isPushable();
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        letGo();
        return super.hurt(source, amount);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (!isOut() || isResting()) {
            return null;
        }
        return kind() == Kind.PILEATED ? Woodpeckers.PILEATED_CALL.get() : Woodpeckers.CALL.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Woodpeckers.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Woodpeckers.DEATH.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.8F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
    }

    // --- Goals

    /**
     * Flies to a trunk (or the feeder) and takes hold of it: by a path through the branches until it's close, then straight at it.
     */
    private abstract class ClingGoal extends Goal {
        /** Where it's going to take hold, or null once it has (or if there's nowhere). */
        @Nullable
        protected Trunk trunk;
        protected int ticks;

        ClingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        protected void head(@Nullable Trunk to) {
            trunk = to;
            ticks = 0;
            if (to != null) {
                flyTo(to.hold(getBbWidth()), 1.0);
            }
        }

        /** One tick of the flight. Returns whether it has hold now. */
        protected boolean flyToTrunk() {
            if (trunk == null) {
                return true;
            }
            ticks++;
            Vec3 hold = trunk.hold(getBbWidth());
            double distance = position().distanceToSqr(hold);
            if (distance < 0.35 * 0.35) {
                cling(trunk);
                trunk = null;
                return true;
            }
            if (distance < 2.0 * 2.0) {
                steer(hold, 0.25, 0.3);
            } else if (getNavigation().isDone()) {
                if (ticks % 20 == 0) {
                    flyTo(hold, 1.0);
                }
                if (getNavigation().isDone()) {
                    steer(hold, 0.3, 0.2);
                }
            }
            return false;
        }

        @Override
        public void stop() {
            trunk = null;
        }
    }

    /** At night it takes hold of a trunk near its feeder and sleeps there, until morning. */
    private final class RoostGoal extends ClingGoal {
        @Override
        public boolean canUse() {
            return !isOut() && !isScared();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            head(isClinging() || !(level() instanceof ServerLevel level) ? null
                    : Woodpeckers.pickTrunk(level, centre(), homeRadius(), random));
        }

        @Override
        public void tick() {
            if (trunk != null && ticks > 400) {
                trunk = null; // couldn't get there: it sleeps where it comes down
            }
            if (flyToTrunk() && !isResting() && !isFlying()) {
                getNavigation().stop();
                setResting(true);
            }
        }

        @Override
        public void stop() {
            super.stop();
            setResting(false);
        }
    }

    /** Hungry, it flies to its feeder, takes hold of the cage and pecks at the suet. */
    private final class MealGoal extends ClingGoal {
        private int pecking;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || !isHungry()) {
                return false;
            }
            FeederBlockEntity feeder = homeFeeder();
            return feeder != null && !feeder.isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void start() {
            pecking = 0;
            head(homeFeeder() instanceof SuetFeederBlockEntity feeder ? feeder.hold() : null);
        }

        @Override
        public void tick() {
            if (ticks > 400) {
                setHungry(false); // something's in the way: it'll try again later
                return;
            }
            if (!flyToTrunk()) {
                return;
            }
            if (++pecking % 10 == 0) {
                peck();
                playSound(Woodpeckers.TAP.get(), 0.3F, kind().pitch() * 1.2F);
            }
            FeederBlockEntity feeder = homeFeeder();
            if (pecking >= MEAL_TIME && feeder != null) {
                eatAt(feeder);
            }
        }
    }

    /** It spots a crop with pests on it, flies down onto it and picks the bugs off. */
    private final class PestGoal extends Goal {
        @Nullable
        private BlockPos crop;
        private int ticks;
        private int nextLook;

        PestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            crop = spotPests();
            return crop != null;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean canContinueToUse() {
            return crop != null && ticks < 300 && isOut() && !isScared() && level() instanceof ServerLevel level
                    && CropDiseases.getAffliction(level, crop) == Affliction.PESTS;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (crop == null) {
                return;
            }
            Vec3 at = Vec3.atBottomCenterOf(crop).add(0.0, 0.6, 0.0);
            getLookControl().setLookAt(at);
            if (position().distanceToSqr(at) < PICK_REACH * PICK_REACH) {
                eatPests(crop);
                crop = null;
            } else {
                steer(at, 0.35, 0.3);
            }
        }

        @Override
        public void stop() {
            crop = null;
        }
    }

    /**
     * It flies to a trunk near its feeder and works it over: in the early morning (and now and then all day) it drums on it a few
     * times; otherwise it hitches up the trunk, tapping for bugs, and may knock some wood chips loose.
     */
    private final class TrunkGoal extends ClingGoal {
        private boolean drums;
        private int working;
        private int rolls;
        private int nextLook;

        @Override
        public boolean canUse() {
            if (!isOut() || isScared() || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(60);
            trunk = Woodpeckers.pickTrunk(level, centre(), homeRadius(), random);
            return trunk != null;
        }

        @Override
        public void start() {
            drums = random.nextInt(WildBirds.isDawn(level()) ? 2 : 5) == 0;
            rolls = 3 + random.nextInt(3);
            working = 0;
            head(trunk);
        }

        @Override
        public boolean canContinueToUse() {
            return isOut() && !isScared() && (trunk != null ? ticks < 400 : isClinging() && working < (drums ? rolls * DRUM_GAP : 300));
        }

        @Override
        public void tick() {
            if (!flyToTrunk()) {
                return;
            }
            working++;
            if (drums) {
                if (working % DRUM_GAP == 20) {
                    drum();
                }
                return;
            }
            if (working % 80 < 40) {
                if (working % 8 == 0) {
                    tap();
                }
            } else if (working % 80 == 40) {
                hitchUp();
            }
            if (working == 280) {
                dropChips();
            }
        }
    }

    /** It hitches itself half a block up the trunk it's on, if there's more trunk there and room beside it. Returns whether it did. */
    public boolean hitchUp() {
        if (clingingTo == null) {
            return false;
        }
        Vec3 up = position().add(0.0, 0.5, 0.0);
        BlockPos log = BlockPos.containing(clingingTo.getX(), up.y, clingingTo.getZ());
        if (!Woodpeckers.isTrunk(level().getBlockState(log)) || !level().noCollision(this, getBoundingBox().move(0.0, 0.5, 0.0))) {
            return false;
        }
        cling(log, side(), up);
        return true;
    }
}
