package io.github.reiko45.reikosfarming.dog;

import io.github.reiko45.reikosfarming.mole.MoleEntity;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A Jack Russell Terrier: a small white dog with a painted face, a big opinion of itself and no patience with vermin.
 *
 * <ul>
 *   <li>Told to work, it looks after the stores {@code terrierRadius} blocks round its spot: any mouse that shows its nose there (or
 *       anything else in {@link WorkingDogs#TERRIER_CATCHES}) it runs down and nips, before it has had more than a bite or two.</li>
 *   <li>A mole under its ground it digs out ({@code terriersDigOutMoles}), {@value #DIG_TIME} ticks of flying earth, and chases it off
 *       for good.</li>
 *   <li>It keeps count, and it'll tell you, if you ask it how it's doing.</li>
 * </ul>
 */
public class JackRussellEntity extends FarmDogEntity {
    /** How long it takes to dig a mole out, in ticks. */
    public static final int DIG_TIME = 60;
    private static final List<DogCoat> COATS = List.of(DogCoat.WHITE_AND_TAN, DogCoat.WHITE_AND_BLACK, DogCoat.WHITE_AND_TRICOLOUR);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(JackRussellEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many it has caught, and how many moles it has dug out. */
    private int caught;
    private int moles;
    /** Client side: how far it is into digging. */
    private final Ease digging = new Ease(0.15F);

    public JackRussellEntity(EntityType<? extends JackRussellEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new CatchVerminGoal());
        goalSelector.addGoal(6, new SniffAboutGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public int fieldRadius() {
        return WorkingDogs.terrierRadius();
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    protected DogCoat randomCoat(RandomSource random) {
        int roll = random.nextInt(10);
        return roll < 5 ? DogCoat.WHITE_AND_TAN : roll < 8 ? DogCoat.WHITE_AND_TRICOLOUR : DogCoat.WHITE_AND_BLACK;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.jack_russell";
    }

    // --- Vermin

    /** The mice and the like in its field, and the moles under it, the nearest first. */
    public List<Mob> vermin() {
        if (getHome() == null) {
            return List.of();
        }
        List<Mob> vermin = new ArrayList<>(level().getEntitiesOfClass(Mob.class, field(), this::isVermin));
        vermin.sort(Comparator.comparingDouble(this::distanceToSqr));
        return vermin;
    }

    private boolean isVermin(Mob mob) {
        return mob.isAlive() && !mob.hasCustomName() && !mob.isLeashed() && !mob.isPassenger() && !isIgnored(mob)
                && (mob instanceof MoleEntity ? WorkingDogs.terriersDigOutMoles() : mob.getType().is(WorkingDogs.TERRIER_CATCHES));
    }

    /** It has got hold of {@code mob}. A mole it only sees off: that one goes to find another field. */
    public void nab(Mob mob) {
        swing(InteractionHand.MAIN_HAND);
        playSound(SoundEvents.FOX_BITE, 0.8F, 1.5F);
        if (mob instanceof MoleEntity mole) {
            moles++;
            mole.playSound(Moles.SQUEAK.get(), 1.0F, mole.getVoicePitch());
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.POOF, mole.getX(), mole.getY() + 0.2, mole.getZ(), 8, 0.2, 0.1, 0.2, 0.02);
            }
            mole.discard();
        } else {
            doHurtTarget(mob);
            if (!mob.isAlive()) {
                caught++;
            }
        }
    }

    /** How many mice and the like it has caught, and how many moles it has dug out. */
    public int caught() {
        return caught;
    }

    public int molesDugOut() {
        return moles;
    }

    /** Whether it's digging, earth flying. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    private void setDigging(boolean dig) {
        entityData.set(DATA_DIGGING, dig);
    }

    /** How far it is into digging, 0 to 1. Client side. */
    public float getDig(float partialTick) {
        return digging.at(partialTick);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            digging.tick(isDigging());
        }
    }

    @Override
    protected Component workStatus() {
        int about = vermin().size();
        return about > 0 ? Component.translatable("dog.reikosfarming.status.terrier.busy", getDisplayName(), about, caught, moles)
                : Component.translatable("dog.reikosfarming.status.terrier", getDisplayName(), caught, moles);
    }

    // --- The rest

    @Override
    protected SoundEvent getBarkSound() {
        return WorkingDogs.TERRIER_YAP.get();
    }

    @Override
    protected float pitchScale() {
        return 1.05F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Caught", caught);
        tag.putInt("Moles", moles);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        caught = tag.getInt("Caught");
        moles = tag.getInt("Moles");
    }

    // --- Goals

    /** After a mouse, or down after a mole. */
    private final class CatchVerminGoal extends Goal {
        private static final int LOOK_INTERVAL = 15;
        private static final int CHASE_TIME = 400;
        private static final int GIVE_UP_TIME = 1200;

        @Nullable
        private Mob quarry;
        private int nextLook;
        private int ticks;
        private int dug;

        CatchVerminGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isWorking()) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL);
            List<Mob> vermin = vermin();
            quarry = vermin.isEmpty() ? null : vermin.getFirst();
            return quarry != null;
        }

        @Override
        public boolean canContinueToUse() {
            return quarry != null && quarry.isAlive() && isWorking() && ticks < CHASE_TIME && isVermin(quarry)
                    && isInField(quarry.position());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dug = 0;
            setAction(ACTION_ON_THE_JOB);
            bark();
        }

        @Override
        public void tick() {
            if (quarry == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            boolean under = quarry instanceof MoleEntity mole && mole.isBurrowed();
            Vec3 at = under ? quarry.position().add(0.0, 1.0, 0.0) : quarry.position();
            getLookControl().setLookAt(at.x, at.y, at.z, 30.0F, 40.0F);
            double reach = under ? 1.3 : getBbWidth() * 0.5 + quarry.getBbWidth() * 0.5 + 0.7;
            if (position().distanceToSqr(at) > reach * reach) {
                setDigging(false);
                if (ticks % 4 == 1 || getNavigation().isDone()) {
                    if (distanceToSqr(at) < 4.0) {
                        getMoveControl().setWantedPosition(at.x, at.y, at.z, 1.5); // the last step or two: a path stops short of it
                    } else {
                        getNavigation().moveTo(at.x, at.y, at.z, 1.6);
                    }
                }
                return;
            }
            getNavigation().stop();
            if (quarry instanceof MoleEntity mole && under) {
                dig(level, mole);
            } else {
                setDigging(false);
                nab(quarry);
            }
        }

        private void dig(ServerLevel level, MoleEntity mole) {
            setDigging(true);
            BlockPos soil = mole.blockPosition();
            if (++dug % 4 == 0) {
                Vec3 behind = getLookAngle().multiply(1.0, 0.0, 1.0).scale(-0.35);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(soil)), getX() - behind.x, getY() + 0.1,
                        getZ() - behind.z, 0, behind.x, 0.35, behind.z, 1.0);
                playSound(Moles.DIG.get(), 0.4F, 1.3F);
            }
            if (dug >= DIG_TIME) {
                dug = 0;
                setDigging(false);
                if (mole.surface(MoleEntity.SURFACE_TIME)) {
                    bark();
                }
            }
        }

        @Override
        public void stop() {
            if (quarry != null && quarry.isAlive() && ticks >= CHASE_TIME) {
                ignore(quarry, GIVE_UP_TIME);
            }
            quarry = null;
            setDigging(false);
            setAction(ACTION_NONE);
            getNavigation().stop();
            nextLook = 0;
        }
    }

    /** Nothing doing: it has a good sniff where it is, in case. */
    private final class SniffAboutGoal extends Goal {
        private int ticks;

        SniffAboutGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isWorking() && onGround() && random.nextInt(reducedTickDelay(240)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && isWorking();
        }

        @Override
        public void start() {
            ticks = reducedTickDelay(40);
            getNavigation().stop();
            setAction(ACTION_SNIFFING);
            playSound(Voices.DOG_SNIFF.get(), 0.8F, 1.15F);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            setAction(ACTION_NONE);
        }
    }
}
