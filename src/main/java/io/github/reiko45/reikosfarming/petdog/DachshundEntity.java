package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.badger.BadgerEntity;
import io.github.reiko45.reikosfarming.badger.BadgerSettBlockEntity;
import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.dog.WorkingDogs;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A Dachshund: long, low and stubborn, made to go down holes. Told to work, it goes down any badger sett {@code dachshundRadius} blocks
 * round its spot and bolts the badgers, who leave for good; and it noses out the silverfish hidden in stone there, and cleans them out
 * without breaking the block.
 */
public class DachshundEntity extends PetDogEntity {
    private static final List<DogCoat> COATS = List.of(DogCoat.RED, DogCoat.BLACK_AND_TAN, DogCoat.LIVER_AND_TAN);

    private int badgers;
    private int silverfish;

    public DachshundEntity(EntityType<? extends DachshundEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(16.0, 0.29, 4.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new GoToGroundGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.dachshundRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.dachshund";
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.dachshund", getDisplayName(), badgers, silverfish);
    }

    /** How many badgers it has bolted, and how many blocks it has cleaned of silverfish. */
    public int badgersBolted() {
        return badgers;
    }

    public int silverfishFound() {
        return silverfish;
    }

    // --- Going to ground

    /** The nearest hole or infested block in its field to see to, but not {@code skip}. */
    @Nullable
    public BlockPos nearestEarth(ServerLevel level, @Nullable BlockPos skip) {
        AABB field = field();
        BlockPos home = getHome();
        BlockPos best = null;
        double nearest = Double.MAX_VALUE;
        if (home != null) {
            for (BadgerSettBlockEntity sett : Badgers.settsNear(level, home, fieldRadius() + 1)) {
                BlockPos pos = sett.getBlockPos();
                double off = pos.distToCenterSqr(position());
                if (off < nearest && !pos.equals(skip) && sett.isOccupied() && field.contains(Vec3.atCenterOf(pos))) {
                    nearest = off;
                    best = pos.immutable();
                }
            }
        }
        if (best != null) {
            return best;
        }
        // It smells silverfish through the stone, a room's width off.
        for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), 8, 3, 8)) {
            if (level.getBlockState(pos).getBlock() instanceof InfestedBlock && !pos.equals(skip) && field.contains(Vec3.atCenterOf(pos))) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Bolts the badgers of the sett at {@code pos}: out they come, and off they go, to dig somewhere else. */
    public void bolt(ServerLevel level, BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof BadgerSettBlockEntity sett)) {
            return;
        }
        for (BadgerEntity badger : sett.release(level)) {
            sett.leave(badger.getUUID());
            badger.setHome(null);
            WorkingDogs.seeOff(badger, position());
            badgers++;
        }
        bark();
    }

    /** Cleans the silverfish out of the stone at {@code pos}. */
    public void cleanOut(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof InfestedBlock infested) {
            level.setBlockAndUpdate(pos, infested.hostStateByInfested(state));
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
            silverfish++;
        }
    }

    @Override
    protected SoundEvent getBarkSound() {
        return Voices.SMALL_DOG_BARK.get();
    }

    @Override
    protected float pitchScale() {
        return 1.0F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Badgers", badgers);
        tag.putInt("Silverfish", silverfish);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        badgers = tag.getInt("Badgers");
        silverfish = tag.getInt("Silverfish");
    }

    /** Down the hole. */
    private final class GoToGroundGoal extends WorkSpotGoal {
        GoToGroundGoal() {
            super(DachshundEntity.this, DachshundEntity.this::isWorking, Doing.DIGGING, 40, 50, 1.7, 1.2);
        }

        @Nullable
        @Override
        protected BlockPos find(ServerLevel level, @Nullable BlockPos skip) {
            return nearestEarth(level, skip);
        }

        @Override
        protected boolean stillThere(ServerLevel level, BlockPos pos) {
            return level.getBlockEntity(pos) instanceof BadgerSettBlockEntity sett ? sett.isOccupied()
                    : level.getBlockState(pos).getBlock() instanceof InfestedBlock;
        }

        @Override
        protected void setOff() {
            bark();
        }

        @Override
        protected void working(ServerLevel level, BlockPos pos, int ticks) {
            faceNow(pos.getX() + 0.5, pos.getZ() + 0.5);
            if (ticks % 5 == 1) {
                Vec3 behind = getLookAngle().multiply(1.0, 0.0, 1.0).scale(-0.35);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), getX() - behind.x, getY() + 0.1,
                        getZ() - behind.z, 0, behind.x, 0.35, behind.z, 1.0);
                playSound(Badgers.DIG.get(), 0.5F, 1.4F);
            }
        }

        @Override
        protected void finish(ServerLevel level, BlockPos pos) {
            if (level.getBlockEntity(pos) instanceof BadgerSettBlockEntity) {
                bolt(level, pos);
            } else {
                cleanOut(level, pos);
            }
        }
    }
}
