package io.github.reiko45.reikosfarming.wombat;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/** A wombat. See {@link Wombats}. */
public class WombatEntity extends MarsupialEntity implements DenDweller {
    private static final EntityDimensions JOEY_DIMENSIONS = EntityDimensions.scalable(0.5F, 0.42F).withEyeHeight(0.28F);
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(WombatEntity.class, EntityDataSerializers.BYTE);

    public static final double SHY_DISTANCE = 7.0;
    /** How long it stays down a burrow it dived into, in ticks. */
    public static final int HIDE_TIME = 200;

    /** What it's up to. */
    public enum Action {
        NONE, GRAZING, DIGGING, ASLEEP;

        static Action byId(int id) {
            Action[] actions = values();
            return id >= 0 && id < actions.length ? actions[id] : NONE;
        }
    }

    @Nullable
    private BlockPos den;
    /** The last night it left its cubes, or thought about it. */
    private long markedNight = -1L;

    // Client side: how far it has got its nose down.
    private float graze;
    private float grazeO;

    public WombatEntity(EntityType<? extends WombatEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.19)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HopInGoal(1.4));
        goalSelector.addGoal(2, new EnterDenGoal<>(this, () -> isBolting() && !isWaitingForJoey(), this::nearestBurrow, () -> 2.0,
                () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(3, new BoltGoal(2.0));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(Wombats.FOOD), false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, this::isRestTime, this::den, () -> 1.2, () -> 0L));
        goalSelector.addGoal(7, new BurrowGoal());
        goalSelector.addGoal(8, new SleepRoughGoal());
        goalSelector.addGoal(9, new MarkGoal());
        goalSelector.addGoal(10, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(11, new GrazeGoal());
        goalSelector.addGoal(12, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(13, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(14, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

    @Override
    public List<String> coatNames() {
        return Wombats.COATS;
    }

    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        return random.nextInt(Wombats.COATS.size());
    }

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    public void setAction(Action action) {
        if (action != getAction()) {
            entityData.set(DATA_ACTION, (byte) action.ordinal());
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Wombats.FOOD);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? JOEY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    /** It sleeps by day. */
    @Override
    public boolean isRestTime() {
        return level().isDay();
    }

    @Override
    protected double shyDistance() {
        return SHY_DISTANCE;
    }

    // --- Its rump

    /** Whether a blow from {@code from} lands on its rump: it comes from behind it. */
    public boolean isFromBehind(Vec3 from) {
        Vec3 toward = new Vec3(from.x - getX(), 0.0, from.z - getZ());
        return toward.lengthSqr() > 1.0E-4 && toward.normalize().dot(Vec3.directionFromRotation(0.0F, yBodyRot)) < -0.35;
    }

    /** From behind, a blow hardly gets through: there's nothing there but gristle and bone. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 from = source.getSourcePosition();
        if (!isBaby() && from != null && isFromBehind(from)) {
            amount *= Wombats.RUMP_ARMOUR;
            if (!level().isClientSide()) {
                playSound(Wombats.RUMP.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
            }
        }
        return super.hurt(source, amount);
    }

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
        if (den != null) {
            restrictTo(den, Wombats.BURROW_SEARCH);
        } else {
            clearRestriction();
        }
    }

    /** The nearest burrow it can dive into, its own or not. */
    @Nullable
    private DenBlockEntity nearestBurrow() {
        return level() instanceof ServerLevel level
                ? Wombats.burrowsNear(level, blockPosition(), Wombats.BURROW_SEARCH).stream().filter(burrow -> burrow.canAdmit(this)).findFirst().orElse(null)
                : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            grazeO = graze;
            graze = Mth.approach(graze, getAction() == Action.GRAZING || getAction() == Action.DIGGING ? 1.0F : 0.0F, 0.12F);
        }
    }

    /** Client side: how far it has its nose down, 0 to 1. */
    public float getGraze(float partialTick) {
        return Mth.lerp(partialTick, grazeO, graze);
    }

    /** Leaves its cubes at {@code pos}, on the pile there if there is one. Returns whether it did. */
    public boolean leaveCubes(ServerLevel level, BlockPos pos, int count) {
        BlockState there = level.getBlockState(pos);
        BlockState cubes = Wombats.CUBES.get().defaultBlockState();
        if (there.is(Wombats.CUBES)) {
            count += there.getValue(WombatCubesBlock.CUBES);
        } else if (!there.isAir()) {
            return false;
        }
        cubes = cubes.setValue(WombatCubesBlock.CUBES, Mth.clamp(count, 1, WombatCubesBlock.MAX_CUBES));
        if (!cubes.canSurvive(level, pos)) {
            return false;
        }
        level.setBlock(pos, cubes, Block.UPDATE_ALL);
        playSound(cubes.getSoundType(level, pos, this).getPlaceSound(), 0.6F, 1.3F);
        return true;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.ASLEEP ? null : Wombats.AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Wombats.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Wombats.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        tag.putLong("MarkedNight", markedNight);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDenPos(NbtUtils.readBlockPos(tag, "Den").orElse(null));
        markedNight = tag.contains("MarkedNight") ? tag.getLong("MarkedNight") : -1L;
    }

    // --- Goals

    private boolean isAtEase() {
        return !isBolting() && !isInLove() && onGround() && !isInWater() && !isLeashed() && !isPassenger();
    }

    /** With nowhere to live, it moves into a burrow nearby, or digs one, and it's in as soon as it's dug. */
    private final class BurrowGoal extends DigDenGoal<WombatEntity> {
        private Direction mouth = Direction.NORTH;

        BurrowGoal() {
            super(WombatEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return Wombats.dig() && !isBolting() && den() == null;
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return Wombats.burrowsNear(level, blockPosition(), Wombats.BURROW_SEARCH).stream().filter(burrow -> burrow.hasRoomFor(getType()))
                    .findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            for (int tries = 0; tries < 16; tries++) {
                int x = getBlockX() + random.nextInt(17) - 8;
                int z = getBlockZ() + random.nextInt(17) - 8;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            if (!Dens.canDigAt(level, pos, Wombats.DIGGABLE)) {
                return false;
            }
            Direction side = Wombats.mouthSide(level, pos, getDirection().getOpposite());
            if (side == null) {
                return false;
            }
            mouth = side;
            return true;
        }

        @Override
        protected BlockState newDen() {
            return Wombats.BURROW.get().defaultBlockState().setValue(WombatBurrowBlock.FACING, mouth);
        }

        @Override
        protected SoundEvent digSound() {
            return Wombats.DIG.get();
        }

        @Override
        protected void setDigging(boolean digging) {
            setAction(digging ? Action.DIGGING : Action.NONE);
        }

        @Override
        protected void dug(ServerLevel level, DenBlockEntity burrow) {
            super.dug(level, burrow);
            burrow.admit(WombatEntity.this, level.getGameTime() + HIDE_TIME);
        }
    }

    /** By day, with no burrow to go to, it lies down and sleeps where it is. */
    private final class SleepRoughGoal extends Goal {
        SleepRoughGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isRestTime() && isAtEase() && den() == null && (tickCount + getId()) % 20 == 0 && random.nextInt(10) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isRestTime() && isAtEase() && den() == null;
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.ASLEEP);
        }

        @Override
        public void stop() {
            if (getAction() == Action.ASLEEP) {
                setAction(Action.NONE);
            }
        }
    }

    /** Once a night it goes to some spot near its burrow and leaves a few cubes there. */
    private final class MarkGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;

        MarkGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 20 != 0 || !(level() instanceof ServerLevel level) || !level.isNight() || isBaby() || !isAtEase()
                    || den() == null || random.nextInt(8) != 0) {
                return false;
            }
            long night = Badgers.nightOf(level);
            if (night == markedNight) {
                return false;
            }
            if (random.nextDouble() >= Wombats.cubeChance() || !EventHooks.canEntityGrief(level, WombatEntity.this)) {
                markedNight = night;
                return false;
            }
            spot = findSpot(level);
            return spot != null;
        }

        /** Onto a pile that's not full, or a new one, if there aren't enough of them already. */
        @Nullable
        private BlockPos findSpot(ServerLevel level) {
            BlockPos home = getDenPos();
            if (home == null) {
                return null;
            }
            boolean enough = Wombats.pilesNear(level, home) >= Wombats.MAX_PILES;
            int reach = Wombats.MARK_REACH;
            for (int tries = 0; tries < (enough ? 60 : 20); tries++) {
                BlockPos at = home.offset(random.nextInt(2 * reach + 1) - reach, 0, random.nextInt(2 * reach + 1) - reach);
                at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at);
                BlockState there = level.getBlockState(at);
                boolean pile = there.is(Wombats.CUBES) && there.getValue(WombatCubesBlock.CUBES) < WombatCubesBlock.MAX_CUBES;
                if ((pile || !enough && there.isAir() && level.getBlockState(at.below()).is(Wombats.DIGGABLE)) && Math.abs(at.getY() - home.getY()) <= 2) {
                    return at.immutable();
                }
            }
            return null;
        }

        @Override
        public void start() {
            ticks = 0;
            if (spot != null) {
                getNavigation().moveTo(getNavigation().createPath(spot, 1), 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 200 && isAtEase();
        }

        @Override
        public void tick() {
            ticks++;
            if (spot != null && getNavigation().isDone() && level() instanceof ServerLevel level) {
                if (distanceToSqr(Vec3.atBottomCenterOf(spot)) < 6.0) {
                    leaveCubes(level, spot, 1 + random.nextInt(3));
                }
                markedNight = Badgers.nightOf(level);
                spot = null;
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    /** It mows the grass, nose down. */
    private final class GrazeGoal extends Goal {
        private int ticks;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return (tickCount + getId()) % 10 == 0 && random.nextInt(12) == 0 && isAtEase() && level().getBlockState(getOnPos()).is(BlockTags.DIRT);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && isAtEase();
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(60 + random.nextInt(100));
            getNavigation().stop();
            setAction(Action.GRAZING);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            if (getAction() == Action.GRAZING) {
                setAction(Action.NONE);
            }
        }
    }
}
