package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import io.github.reiko45.reikosfarming.voice.Voices;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.gossip.GossipType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

/**
 * A Pug: a wrinkled face with a curly tail behind it. Villagers can't resist one: each that meets it thinks better of you, once a day, and
 * gives you a better price ({@code pugCharm}). Told to work in a village, it makes the rounds. Whenever nothing's going on it drops
 * off to sleep, and snores.
 */
public class PugEntity extends PetDogEntity {
    /** How near a villager must be to be won over, in blocks. */
    public static final double CHARM_RANGE = 3.5;
    /** How long it has nothing to do before it drops off, in ticks. */
    public static final int DROWSY_AFTER = 300;
    private static final int SNORE_EVERY = 70;
    private static final List<DogCoat> COATS = List.of(DogCoat.FAWN, DogCoat.BLACK, DogCoat.SILVER);

    /** The day each villager it knows last made a fuss of it. */
    private final Map<UUID, Long> met = new HashMap<>();
    private int charmed;
    private int idle;

    public PugEntity(EntityType<? extends PugEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(14.0, 0.27, 2.0);
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new VisitGoal());
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.PUG_ROUNDS;
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.pug";
    }

    @Override
    protected Component workStatus() {
        return Component.translatable("dog.reikosfarming.status.pug", getDisplayName(), charmed);
    }

    /** How many times a villager has made a fuss of it. */
    public int charmed() {
        return charmed;
    }

    // --- Charm

    /** Whether {@code villager} hasn't seen it yet today. */
    public boolean isNewsTo(Villager villager) {
        return villager.isAlive() && !villager.isSleeping() && met.getOrDefault(villager.getUUID(), -1L) != level().getDayTime() / Level.TICKS_PER_DAY;
    }

    /** {@code villager} makes a fuss of it, and thinks better of its owner. */
    public void charm(Villager villager) {
        met.put(villager.getUUID(), level().getDayTime() / Level.TICKS_PER_DAY);
        charmed++;
        if (getOwnerUUID() != null && PetDogs.pugCharm() > 0) {
            villager.getGossips().add(getOwnerUUID(), GossipType.MINOR_POSITIVE, PetDogs.pugCharm());
        }
        villager.getLookControl().setLookAt(this);
        villager.playSound(SoundEvents.VILLAGER_YES, 0.7F, villager.getVoicePitch());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, villager.getX(), villager.getEyeY() + 0.5, villager.getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (tickCount % 20 == 0 && isTame() && !isPassenger()) {
            for (Villager villager : level().getEntitiesOfClass(Villager.class, getBoundingBox().inflate(CHARM_RANGE), this::isNewsTo)) {
                charm(villager);
            }
            if (met.size() > 64) {
                met.values().removeIf(day -> day != level().getDayTime() / Level.TICKS_PER_DAY);
            }
        }
        dozeOff();
    }

    // --- Naps

    /** Drops off once nothing has gone on for a while, and wakes when it has to be somewhere. */
    private void dozeOff() {
        LivingEntity owner = getMode() == Mode.FOLLOW ? getOwner() : null;
        boolean busy = !onGround() || isInWater() || !getNavigation().isDone() || isPassenger() || isLeashed() || hurtTime > 0 || isInLove()
                || !getMainHandItem().isEmpty() || getAction() != ACTION_NONE || owner != null && distanceToSqr(owner) > 64.0;
        idle = busy ? 0 : idle + 1;
        boolean asleep = getDoing() == Doing.NAPPING;
        if (busy && asleep) {
            setDoing(Doing.NOTHING);
        } else if (!asleep && idle >= DROWSY_AFTER) {
            setDoing(Doing.NAPPING);
        } else if (asleep && idle % SNORE_EVERY == 0) {
            playSound(Voices.DOG_SNORE.get(), 0.7F, 0.95F + random.nextFloat() * 0.1F);
        }
    }

    public boolean isNapping() {
        return getDoing() == Doing.NAPPING;
    }

    /** Napping, its eyes are shut. */
    @Override
    public String skin() {
        return isNapping() ? super.skin() + "_asleep" : super.skin();
    }

    /** Asleep it doesn't yap. */
    @Override
    public void playAmbientSound() {
        if (!isNapping()) {
            super.playAmbientSound();
        }
    }

    @Override
    protected SoundEvent getBarkSound() {
        return Voices.SMALL_DOG_BARK.get();
    }

    @Override
    protected float pitchScale() {
        return 0.97F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Charmed", charmed);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        charmed = tag.getInt("Charmed");
    }

    /** Round to the next villager who hasn't seen it today. */
    private final class VisitGoal extends Goal {
        private static final int LOOK_INTERVAL = 60;
        private static final int WALK_TIME = 300;

        @Nullable
        private Villager host;
        private int nextLook;
        private int ticks;

        VisitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isWorking()) {
                return false;
            }
            nextLook = reducedTickDelay(LOOK_INTERVAL);
            host = level().getEntitiesOfClass(Villager.class, field(), villager -> isNewsTo(villager) && !isIgnored(villager)).stream()
                    .min(Comparator.comparingDouble(PugEntity.this::distanceToSqr)).orElse(null);
            return host != null;
        }

        @Override
        public boolean canContinueToUse() {
            return host != null && isWorking() && isNewsTo(host) && ticks < WALK_TIME;
        }

        @Override
        public void start() {
            ticks = 0;
            workingAt(true);
        }

        @Override
        public void tick() {
            ticks += 2;
            getLookControl().setLookAt(host, 30.0F, 30.0F);
            if (ticks % 10 == 2) {
                getNavigation().moveTo(host, 1.1);
            }
        }

        @Override
        public void stop() {
            if (host != null && ticks >= WALK_TIME) {
                ignore(host, 1200);
            }
            host = null;
            workingAt(false);
            getNavigation().stop();
        }
    }
}
