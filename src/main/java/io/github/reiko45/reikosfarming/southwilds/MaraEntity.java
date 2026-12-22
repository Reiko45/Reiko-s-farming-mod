package io.github.reiko45.reikosfarming.southwilds;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A mara, the hare of the pampas that isn't a hare at all but a guinea pig on long legs: a white skirt over its rump, and a sprinter's build.
 * See {@link SouthWilds}.
 *
 * <ul>
 *   <li>It pairs for life, and he's never more than a few steps behind her ({@link StayCloseGoal}).</li>
 *   <li>All the pairs about leave their pups in the same {@link MaraDenBlock Mara Den}, dug by one of the mothers ({@code marasDig}).</li>
 *   <li>It keeps the grass short, and what it leaves behind is good Manure ({@code maraManureChance}).</li>
 *   <li>Frightened, it goes off in great bounds with all four feet off the ground.</li>
 * </ul>
 */
public class MaraEntity extends HerdAnimal implements DenDweller {
    public static final List<String> COATS = List.of("grey", "brown", "chacoan");
    public static final float SHY_DISTANCE = 7.0F;
    /** How far off it looks for a den, and how long a pup stays down one it bolted into, in ticks. */
    public static final int DEN_SEARCH = 24;
    public static final int HIDE_TIME = 240;
    /** How far off a single one finds itself a mate, and how far the two may get from each other, in blocks. */
    public static final double MATE_SEARCH = 20.0;
    public static final double STRAY = 6.0;
    private static final double CLOSE = 2.5;
    /** How long it has its head down before the grass is gone, in ticks. */
    private static final int GRAZE_TIME = 45;

    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(MaraEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos den;
    @Nullable
    private UUID mateId;
    private int grazing;
    /** Tufts it has eaten. Not saved. */
    private int grazed;
    /** Client side: how far into a bound it is, and into digging. */
    private final Ease bounding = new Ease(0.25F);
    private final Ease digging = new Ease(0.12F);

    public MaraEntity(EntityType<? extends MaraEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new EnterDenGoal<>(this, () -> isBaby() && isFleeing(), this::nearestDen, () -> 1.8, () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(7, new EnterDenGoal<>(this, () -> isBaby() && level().isNight(), this::nearestDen, () -> 1.2, () -> 0L));
        goalSelector.addGoal(7, new NurseryGoal());
        goalSelector.addGoal(8, new StayCloseGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return SouthWilds.MARA_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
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
    protected double runSpeed() {
        return 1.95;
    }

    @Override
    protected int herdFull() {
        return 14;
    }

    /** One of each to a pair. */
    @Override
    protected int cowsPerBull() {
        return 2;
    }

    // --- Two by two

    /** Its mate, if that's near enough to be seen. */
    @Nullable
    public MaraEntity mate() {
        return mateId != null && level() instanceof ServerLevel level && level.getEntity(mateId) instanceof MaraEntity mara && mara.isAlive() ? mara : null;
    }

    public boolean hasMate() {
        return mateId != null;
    }

    /** The two of them are a pair from now on. */
    public void pairWith(MaraEntity other) {
        mateId = other.getUUID();
        other.mateId = getUUID();
        if (level() instanceof ServerLevel level) {
            for (MaraEntity one : List.of(this, other)) {
                level.sendParticles(ParticleTypes.HEART, one.getX(), one.getY() + one.getBbHeight() + 0.2, one.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
            }
        }
    }

    /** A single one finds itself a mate; one that's been widowed looks for another. */
    private void lookForMate(ServerLevel level) {
        if (mateId != null && mate() == null && level.getEntity(mateId) == null && random.nextInt(20) == 0) {
            mateId = null; // it isn't coming back
        }
        if (mateId != null) {
            return;
        }
        level.getEntitiesOfClass(MaraEntity.class, getBoundingBox().inflate(MATE_SEARCH, 6.0, MATE_SEARCH),
                        other -> other != this && other.isAlive() && !other.isBaby() && !other.hasMate() && other.isMale() != isMale())
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).ifPresent(this::pairWith);
    }

    /** Two bred by hand are a pair, if neither has a mate already. */
    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof MaraEntity mara && (mateId == null || mateId.equals(mara.getUUID()))
                && (mara.mateId == null || mara.mateId.equals(getUUID()));
    }

    /** A new day: a wild pair may have a pup. */
    @Nullable
    @Override
    public SafariAnimal newDay(ServerLevel level) {
        MaraEntity father = mate();
        if (isTrusting() || isBaby() || isMale() || father == null || distanceToSqr(father) > MATE_SEARCH * MATE_SEARCH
                || random.nextDouble() >= Savanna.birthChance() || herd().size() + 1 >= herdFull()) {
            return null;
        }
        return bearYoung(level, father);
    }

    // --- The nursery

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
    }

    @Nullable
    private DenBlockEntity nearestDen() {
        return level() instanceof ServerLevel level ? SouthWilds.maraDensNear(level, blockPosition(), DEN_SEARCH).stream()
                .filter(one -> one.canAdmit(this)).findFirst().orElse(null) : null;
    }

    /** Whether it's digging a den. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    // --- Grass

    /** How many tufts of grass it has eaten. Not saved. */
    public int grazed() {
        return grazed;
    }

    /** It has the tuft of grass nearest its nose, and leaves something behind. Returns whether there was one. */
    public boolean graze(ServerLevel level) {
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 1, 0, 1)) {
            if (level.getBlockState(pos).is(SouthWilds.MARA_GRAZES) && EventHooks.canEntityGrief(level, this)) {
                level.destroyBlock(pos, false, this);
                grazed++;
                heal(1.0F);
                if (random.nextDouble() < SouthWilds.maraManureChance()) {
                    spawnAtLocation(Composting.MANURE.get());
                }
                return true;
            }
        }
        return false;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            bounding.tick(!onGround());
            digging.tick(isDigging());
            return;
        }
        if (isFleeing() && onGround() && !isInWater() && getDeltaMovement().horizontalDistanceSqr() > 0.01 && random.nextInt(6) == 0) {
            Vec3 on = getDeltaMovement();
            setDeltaMovement(on.x * 1.25, 0.36, on.z * 1.25); // off it goes, all four feet at once
            hasImpulse = true;
        }
        grazing = isHeadDown() ? grazing + 1 : 0;
        if (grazing == GRAZE_TIME) {
            graze(level);
        }
        if (!isBaby() && (tickCount + getId()) % 100 == 0) {
            lookForMate(level);
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return super.causeFallDamage(Math.max(0.0F, fallDistance - 2.0F), multiplier, source);
    }

    /** How far it's off the ground in a bound, 0 to 1. Client side. */
    public float getBounding(float partialTick) {
        return bounding.at(partialTick);
    }

    public float getDigging(float partialTick) {
        return digging.at(partialTick);
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return SouthWilds.MARA_WHEET.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected SoundEvent getWarningSound() {
        return SouthWilds.MARA_GRUNT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return SouthWilds.MARA_WHEET.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SouthWilds.MARA_GRUNT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SouthWilds.MARA_GRUNT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.07F, 1.4F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        if (mateId != null) {
            tag.putUUID("Mate", mateId);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
        mateId = tag.hasUUID("Mate") ? tag.getUUID("Mate") : null;
    }

    // --- Goals

    /** He follows her about; she only looks round for him if he's really gone. */
    private final class StayCloseGoal extends Goal {
        @Nullable
        private MaraEntity mate;
        private int nextLook;
        private int repath;

        StayCloseGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || isBaby() || isLeashed() || isFleeing()) {
                return false;
            }
            nextLook = reducedTickDelay(20 + random.nextInt(20));
            mate = mate();
            double stray = isMale() ? STRAY : STRAY * 2.0;
            return mate != null && !mate.isLeashed() && distanceToSqr(mate) > stray * stray && distanceToSqr(mate) < 48.0 * 48.0;
        }

        @Override
        public boolean canContinueToUse() {
            return mate != null && mate.isAlive() && !isFleeing() && distanceToSqr(mate) > CLOSE * CLOSE && !getNavigation().isStuck();
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void tick() {
            if (mate != null && --repath <= 0) {
                repath = adjustedTickDelay(15);
                getNavigation().moveTo(mate, 1.15);
            }
        }

        @Override
        public void stop() {
            mate = null;
            getNavigation().stop();
        }
    }

    /** With pups about and nowhere to put them, one of the mothers digs a den. */
    private final class NurseryGoal extends DigDenGoal<MaraEntity> {
        private Direction mouth = Direction.NORTH;

        NurseryGoal() {
            super(MaraEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return SouthWilds.marasDig() && !isMale() && !isFleeing() && den() == null && !young().isEmpty();
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return SouthWilds.maraDensNear(level, blockPosition(), DEN_SEARCH).stream().filter(one -> one.hasRoomFor(getType())).findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            for (int tries = 0; tries < 16; tries++) {
                int x = getBlockX() + random.nextInt(13) - 6;
                int z = getBlockZ() + random.nextInt(13) - 6;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            if (!Dens.canDigAt(level, pos, SouthWilds.MARA_DIGGABLE)) {
                return false;
            }
            Direction side = Dens.mouthSide(level, pos, getDirection().getOpposite());
            if (side == null) {
                return false;
            }
            mouth = side;
            return true;
        }

        @Override
        protected BlockState newDen() {
            return SouthWilds.MARA_DEN.get().defaultBlockState().setValue(MouthedDenBlock.FACING, mouth);
        }

        @Override
        protected SoundEvent digSound() {
            return SoundEvents.ROOTED_DIRT_BREAK;
        }

        @Override
        protected void setDigging(boolean digging) {
            entityData.set(DATA_DIGGING, digging);
        }
    }
}
