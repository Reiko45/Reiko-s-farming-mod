package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Dalmatian: the firehouse and carriage dog. Puppies are born pure white, and their spots come in as they grow. Following you while
 * you ride, it runs along by your horse, which goes {@code dalmatianHorseBoost} faster for the company. Told to work, it's the fire
 * watch: it stamps out any fire {@code dalmatianFireRadius} blocks round its spot (fires on netherrack and the like, that never go out,
 * it leaves), and puts out whoever is burning there. Fire doesn't hurt it.
 */
public class DalmatianEntity extends PetDogEntity {
    /** How near a ridden horse it must be to run with it, in blocks. */
    public static final double CARRIAGE_RANGE = 14.0;
    private static final List<DogCoat> COATS = List.of(DogCoat.BLACK_SPOTTED, DogCoat.LIVER_SPOTTED);
    private static final String[] SPOTS = {"_puppy", "_half", ""};
    private static final EntityDataAccessor<Byte> DATA_SPOTS = SynchedEntityData.defineId(DalmatianEntity.class, EntityDataSerializers.BYTE);

    private int firesOut;

    public DalmatianEntity(EntityType<? extends DalmatianEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(22.0, 0.35, 4.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SPOTS, (byte) 2);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new StampOutFireGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.dalmatianFireRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.dalmatian";
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.dalmatian", getDisplayName(), firesOut);
    }

    /** How many fires it has put out. */
    public int firesOut() {
        return firesOut;
    }

    // --- Its spots

    /** How far its spots have come in: 0 not at all, 1 faintly, 2 all of them. */
    public int getSpots() {
        return entityData.get(DATA_SPOTS);
    }

    @Override
    public String skin() {
        return super.skin() + SPOTS[Math.clamp(getSpots(), 0, 2)];
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        byte spots = (byte) (!isBaby() ? 2 : getAge() < PUPPY_AGE / 2 ? 0 : 1);
        if (getSpots() != spots) {
            entityData.set(DATA_SPOTS, spots);
        }
        if (tickCount % 10 == 0) {
            keepUpWithHorse();
        }
    }

    // --- Running with a horse

    /** Whether it's running along with {@code horse}, its owner in the saddle. */
    public boolean isRunningWith(AbstractHorse horse) {
        LivingEntity owner = ownerWithin(CARRIAGE_RANGE * 2.0);
        return isKeepingCompany() && owner != null && owner.getVehicle() == horse && distanceToSqr(horse) <= CARRIAGE_RANGE * CARRIAGE_RANGE;
    }

    /** Its owner's on a horse: it stretches out to keep up. */
    private void keepUpWithHorse() {
        LivingEntity owner = isKeepingCompany() ? ownerWithin(32.0) : null;
        boolean run = owner != null && owner.getVehicle() instanceof AbstractHorse;
        AttributeInstance speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && run != speed.hasModifier(PetDogs.CARRIAGE_DOG)) {
            if (run) {
                speed.addTransientModifier(new AttributeModifier(PetDogs.CARRIAGE_DOG, 0.9, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            } else {
                speed.removeModifier(PetDogs.CARRIAGE_DOG);
            }
        }
    }

    // --- Fires

    /** Fire doesn't hurt it, though lava does. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypeTags.IS_FIRE) && !isInLava() || super.isInvulnerableTo(source);
    }

    /** Whether there's a fire at {@code pos} that it would put out: not one on something that burns for ever. */
    public static boolean isWildfire(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.FIRE) && !level.getBlockState(pos.below()).is(level.dimensionType().infiniburn())
                && !level.getBlockState(pos.below()).is(BlockTags.SOUL_FIRE_BASE_BLOCKS);
    }

    /** The nearest fire in its field to put out, but not {@code skip}. */
    @Nullable
    public BlockPos nearestFire(@Nullable BlockPos skip) {
        AABB field = field();
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        BlockPos from = BlockPos.containing(field.minX, field.minY, field.minZ);
        BlockPos to = BlockPos.containing(field.maxX - 0.01, field.maxY - 0.01, field.maxZ - 0.01);
        SectionPos low = SectionPos.of(from);
        SectionPos high = SectionPos.of(to);
        for (SectionPos section : SectionPos.betweenClosedStream(low.x(), low.y(), low.z(), high.x(), high.y(), high.z()).toList()) {
            LevelChunk chunk = level().getChunkSource().getChunkNow(section.x(), section.z());
            int index = level().getSectionIndexFromSectionY(section.y());
            if (chunk == null || index < 0 || index >= chunk.getSectionsCount()) {
                continue;
            }
            LevelChunkSection blocks = chunk.getSection(index);
            if (blocks.hasOnlyAir() || !blocks.maybeHas(state -> state.is(BlockTags.FIRE))) {
                continue; // nearly always: there's nothing burning, and no need to go through it
            }
            for (BlockPos pos : BlockPos.betweenClosed(Math.max(from.getX(), section.minBlockX()), Math.max(from.getY(), section.minBlockY()),
                    Math.max(from.getZ(), section.minBlockZ()), Math.min(to.getX(), section.maxBlockX()), Math.min(to.getY(), section.maxBlockY()),
                    Math.min(to.getZ(), section.maxBlockZ()))) {
                double off = pos.distToCenterSqr(position());
                if (off < nearest && !pos.equals(skip) && isWildfire(level(), pos)) {
                    nearest = off;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    /** Puts out whoever is burning beside it. */
    private void dampDown(ServerLevel level) {
        for (LivingEntity burning : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.5), mob -> mob.isOnFire() && !mob.getType().is(EntityTypeTags.UNDEAD))) {
            burning.clearFire();
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FiresOut", firesOut);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        firesOut = tag.getInt("FiresOut");
    }

    /** The fire watch: it barks, runs, and stamps the fire out. */
    private final class StampOutFireGoal extends WorkSpotGoal {
        StampOutFireGoal() {
            super(DalmatianEntity.this, DalmatianEntity.this::isWorking, Doing.STAMPING, 20, 12, 1.4, 1.6);
        }

        @Nullable
        @Override
        protected BlockPos find(ServerLevel level, @Nullable BlockPos skip) {
            return nearestFire(skip);
        }

        @Override
        protected boolean stillThere(ServerLevel level, BlockPos pos) {
            return isWildfire(level, pos);
        }

        @Override
        protected void setOff() {
            bark();
        }

        @Override
        protected void working(ServerLevel level, BlockPos pos, int ticks) {
            if (ticks % 4 == 1) {
                Vec3 at = Vec3.atBottomCenterOf(pos);
                level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.2, at.z, 5, 0.25, 0.1, 0.25, 0.01);
            }
        }

        @Override
        protected void finish(ServerLevel level, BlockPos pos) {
            level.removeBlock(pos, false);
            playSound(SoundEvents.FIRE_EXTINGUISH, 0.6F, 1.4F);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.01);
            firesOut++;
            clearFire();
            dampDown(level);
        }
    }
}
