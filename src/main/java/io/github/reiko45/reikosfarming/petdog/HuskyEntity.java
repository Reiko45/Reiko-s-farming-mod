package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * A Husky: a sled dog, with ice-blue eyes and a tail curled over its back. Up to six of them pull a {@link DogSledEntity Dog Sled}.
 * It never freezes, and walks on powder snow. Told to work, it digs the snow away {@code huskyDigRadius} blocks round its spot, and
 * keeps it clear. On a clear night a husky throws its head back and howls now and then, and every husky within hearing joins in.
 */
public class HuskyEntity extends PetDogEntity {
    /** How long a howl lasts, in ticks, and how far it carries to other huskies, in blocks. */
    public static final int HOWL_TIME = 70;
    public static final double HOWL_RANGE = 32.0;
    /** Huskies out at night howl about this often, in ticks: one starts, and the rest join in. */
    private static final int HOWL_EVERY = 3600;
    private static final List<DogCoat> COATS = List.of(DogCoat.GREY_AND_WHITE, DogCoat.BLACK_AND_WHITE, DogCoat.RED_AND_WHITE);

    /** How many ticks till it joins in with a howl it has heard. */
    private int joinIn;
    private long howledAt = Long.MIN_VALUE / 2;
    private int dugAway;

    public HuskyEntity(EntityType<? extends HuskyEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(24.0, 0.33, 4.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new DigSnowGoal());
        goalSelector.addGoal(6, new HowlGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.huskyDigRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.husky";
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.husky", getDisplayName(), dugAway);
    }

    /** How many blocks it has dug the snow off. */
    public int dugAway() {
        return dugAway;
    }

    // --- Howling

    /** Whether it would howl: at night, or in a thunderstorm, out under the sky. */
    public boolean feelsLikeHowling() {
        return !isBaby() && (level().isNight() || level().isThundering()) && level().canSeeSky(blockPosition());
    }

    /** Throws its head back and howls. Other huskies that hear it join in, one after another. */
    public void howl() {
        howledAt = level().getGameTime();
        joinIn = 0;
        setDoing(Doing.HOWLING);
        playSound(Voices.DOG_HOWL.get(), 1.6F, 0.92F + random.nextFloat() * 0.16F);
        for (HuskyEntity other : level().getEntitiesOfClass(HuskyEntity.class, getBoundingBox().inflate(HOWL_RANGE), husky -> husky != this)) {
            other.hearHowl();
        }
    }

    /** Hears another howl: it can't help joining in, unless it has only just howled. */
    public void hearHowl() {
        if (joinIn == 0 && level().getGameTime() - howledAt > 1200 && !isBaby() && !isHitched()) {
            joinIn = 15 + random.nextInt(45);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (joinIn > 0 && --joinIn == 0) {
            howl();
        }
        if (getDoing() == Doing.HOWLING) {
            getNavigation().stop();
            if (level().getGameTime() - howledAt >= HOWL_TIME) {
                setDoing(Doing.NOTHING);
            }
        }
    }

    // --- Snow

    /** It's made for the cold. */
    @Override
    public boolean canFreeze() {
        return false;
    }

    /** Clears the snow off {@code pos}. */
    public void digOff(ServerLevel level, BlockPos pos) {
        BlockState snow = level.getBlockState(pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, snow), pos.getX() + 0.5, pos.getY() + 0.3, pos.getZ() + 0.5, 12, 0.3, 0.2, 0.3, 0.1);
        level.removeBlock(pos, false);
        dugAway++;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DugAway", dugAway);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        dugAway = tag.getInt("DugAway");
    }

    // --- Goals

    /** Digs away the snow round its spot. */
    private final class DigSnowGoal extends WorkSpotGoal {
        DigSnowGoal() {
            super(HuskyEntity.this, HuskyEntity.this::isWorking, Doing.DIGGING, 30, 16, 1.2, 1.1);
        }

        @Nullable
        @Override
        protected BlockPos find(ServerLevel level, @Nullable BlockPos skip) {
            AABB field = field();
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(field.minX, field.minY, field.minZ),
                    BlockPos.containing(field.maxX - 0.01, field.maxY - 0.01, field.maxZ - 0.01))) {
                double off = pos.distToCenterSqr(position());
                if (off < nearest && !pos.equals(skip) && stillThere(level, pos)) {
                    nearest = off;
                    best = pos.immutable();
                }
            }
            return best;
        }

        @Override
        protected boolean stillThere(ServerLevel level, BlockPos pos) {
            return level.getBlockState(pos).is(Blocks.SNOW);
        }

        @Override
        protected void working(ServerLevel level, BlockPos pos, int ticks) {
            if (ticks % 5 == 1) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(pos)), pos.getX() + 0.5, pos.getY() + 0.2,
                        pos.getZ() + 0.5, 4, 0.2, 0.1, 0.2, 0.15);
                playSound(level.getBlockState(pos).is(BlockTags.SNOW) ? SoundEvents.SNOW_HIT : SoundEvents.GRAVEL_HIT, 0.5F, 1.2F);
            }
        }

        @Override
        protected void finish(ServerLevel level, BlockPos pos) {
            digOff(level, pos);
        }
    }

    /** With nothing better to do on a clear night, it starts a howl. */
    private final class HowlGoal extends Goal {
        HowlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return joinIn == 0 && random.nextInt(reducedTickDelay(HOWL_EVERY)) == 0 && feelsLikeHowling() && level().getGameTime() - howledAt > 1200;
        }

        @Override
        public boolean canContinueToUse() {
            return getDoing() == Doing.HOWLING;
        }

        @Override
        public void start() {
            howl();
        }
    }
}
