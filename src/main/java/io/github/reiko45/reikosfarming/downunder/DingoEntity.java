package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.predator.GuardLivestockGoal;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A dingo, the wild dog of the outback. See {@link DownUnder}.
 *
 * <ul>
 *   <li>A wild one hunts at night the way a coyote does ({@link PredatorEntity}), young kangaroos and emus included, and howls to the
 *       rest of its pack.</li>
 *   <li>A wild pup hasn't learnt to be afraid of people. Feed it meat and it grows up on your side: it doesn't touch your animals, it
 *       keeps within {@code dingoWatchRadius} blocks of its home, and it sees off foxes, coyotes and the like, and the kangaroos and
 *       whatever else comes after the crops. Right-click it with an empty hand to make its home where it stands.</li>
 * </ul>
 */
public class DingoEntity extends PredatorEntity {
    public static final double PACK_RANGE = 24.0;
    public static final int HOWL_TIME = 70;
    private static final int HOWL_INTERVAL = 3000;
    /** The chance a pup that's fed is won over. */
    public static final float TRUST_CHANCE = 0.4F;
    /** How long it leaves the kangaroos and such alone after it's run one off, in ticks. */
    private static final int BREATHER = 60;

    private static final List<String> COATS = List.of("ginger", "cream", "black_tan", "white");
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(DingoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte HOWL_EVENT = 124;

    @Nullable
    private BlockPos home;
    /** Ticks until it answers a howl, or -1. */
    private int answerIn = -1;
    /** How many times it has howled, and how many it has seen off. Not saved. */
    private int howls;
    private int seenOff;
    /** Client side: ticks left of a howl. */
    private int howlTicks;

    public DingoEntity(EntityType<? extends DingoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 2.5)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        super.addOwnGoals(goals);
        goals.addGoal(3, new WatchGoal());
        goals.addGoal(5, new HowlGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TRUSTING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Ginger, most of them; some cream, some black and tan, a few white. */
    @Override
    protected int wildVariant(RandomSource random) {
        int roll = random.nextInt(20);
        return roll < 12 ? 0 : roll < 16 ? 1 : roll < 19 ? 2 : 3;
    }

    // --- Raised by hand

    /** Whether it was raised by hand. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
        if (!trusting) {
            setHome(null);
        } else if (home == null) {
            setHome(blockPosition());
        }
    }

    @Nullable
    public BlockPos home() {
        return home;
    }

    public void setHome(@Nullable BlockPos pos) {
        home = pos == null ? null : pos.immutable();
        if (home != null) {
            restrictTo(home, DownUnder.dingoWatchRadius());
        } else {
            clearRestriction();
        }
    }

    /** Meat, if it's a pup, or was raised by hand. */
    @Override
    public boolean isFood(ItemStack stack) {
        return (isBaby() || isTrusting()) && stack.is(DownUnder.DINGO_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (level() instanceof ServerLevel level && !isTrusting() && random.nextFloat() < TRUST_CHANCE) {
                setTrusting(true);
                setPersistenceRequired();
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
                if (player instanceof ServerPlayer server) {
                    CriteriaTriggers.TAME_ANIMAL.trigger(server, this);
                }
            }
            if (getHealth() < getMaxHealth()) {
                if (!level().isClientSide()) {
                    usePlayerItem(player, hand, stack);
                    heal(4.0F);
                    playSound(SoundEvents.FOX_EAT, 0.7F, getVoicePitch());
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        } else if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && isTrusting()) {
            if (!level().isClientSide()) {
                setHome(blockPosition());
                playSound(DownUnder.DINGO_WHINE.get(), 0.7F, getVoicePitch());
                player.displayClientMessage(Component.translatable("entity.reikosfarming.dingo.home", getName(), DownUnder.dingoWatchRadius()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** A pup takes after its parents, and has no more reason to be wild than they have. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        AgeableMob pup = super.getBreedOffspring(level, otherParent);
        if (pup instanceof DingoEntity dingo && isTrusting()) {
            dingo.setTrusting(true);
            dingo.setHome(home);
        }
        return pup;
    }

    /** Raised by hand, it's about by day as well as by night. */
    @Override
    public boolean isOut() {
        return isTrusting() || super.isOut();
    }

    @Override
    public boolean hunts() {
        return !isTrusting() && super.hunts();
    }

    /** What any predator hunts, and young kangaroos, emus and the like. */
    @Override
    public boolean isPrey(LivingEntity entity) {
        return super.isPrey(entity) || entity.isBaby() && entity.getType().is(DownUnder.DINGO_YOUNG_PREY) && Predators.isFairGame(entity);
    }

    /** A pup isn't afraid of people yet, and one raised by hand never will be, or of the farm's dogs. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !isTrusting() && !(entity instanceof Player player && isBaby() && !player.isSprinting()) && super.isThreat(entity, range);
    }

    /** Raised by hand, it stands up for itself. */
    @Override
    protected void onHurt(DamageSource source) {
        if (!isTrusting()) {
            super.onHurt(source);
        }
    }

    // --- The pack

    /** The others of its pack: wild ones within {@value #PACK_RANGE} blocks. */
    public List<DingoEntity> packmates() {
        return level().getEntitiesOfClass(DingoEntity.class, getBoundingBox().inflate(PACK_RANGE),
                other -> other != this && other.isAlive() && other.isTrusting() == isTrusting());
    }

    /** One kill feeds the pack. */
    @Override
    protected void onKill(LivingEntity prey) {
        super.onKill(prey);
        packmates().forEach(DingoEntity::countKill);
    }

    /** See one off, and the rest of the pack goes too. */
    @Override
    public void seeOff(Vec3 from) {
        super.seeOff(from);
        for (DingoEntity mate : packmates()) {
            if (!mate.isFleeing()) {
                mate.leaveWith(from);
            }
        }
    }

    private void leaveWith(Vec3 from) {
        super.seeOff(from);
    }

    /** It lifts its head and howls, and the others that hear it join in after a moment. */
    public void howl() {
        howls++;
        level().broadcastEntityEvent(this, HOWL_EVENT);
        playSound(DownUnder.DINGO_HOWL.get(), 3.0F, getVoicePitch());
        for (DingoEntity other : level().getEntitiesOfClass(DingoEntity.class, getBoundingBox().inflate(48.0),
                other -> other != this && other.isAlive() && other.isOut() && !other.isFleeing())) {
            if (other.answerIn < 0) {
                other.answerIn = 20 + random.nextInt(50);
            }
        }
    }

    public int howls() {
        return howls;
    }

    /** How many foxes, kangaroos and the like it has run off the place. */
    public int seenOff() {
        return seenOff;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            howlTicks = Math.max(0, howlTicks - 1);
        } else if (answerIn > 0) {
            answerIn--;
        }
    }

    /** Client side: how far up its head is, howling, 0 to 1. */
    public float getHowl(float partialTick) {
        if (howlTicks <= 0) {
            return 0.0F;
        }
        float t = howlTicks - partialTick;
        return Mth.clamp(Math.min(t, HOWL_TIME - t) / 8.0F, 0.0F, 1.0F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == HOWL_EVENT) {
            howlTicks = HOWL_TIME;
        } else {
            super.handleEntityEvent(id);
        }
    }

    // --- Sounds

    @Override
    protected SoundEvent getAlarmSound() {
        return DownUnder.DINGO_WHINE.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || isStalking() ? null : DownUnder.DINGO_WHINE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DownUnder.DINGO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DownUnder.DINGO_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOLF_STEP, 0.12F, 1.05F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", isTrusting());
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DATA_TRUSTING, tag.getBoolean("Trusting"));
        setHome(NbtUtils.readBlockPos(tag, "Home").orElse(null));
    }

    // --- Goals

    /** Whether {@code mob} is one of those it keeps off the farm: wild, and after the crops. */
    public boolean isNuisance(PathfinderMob mob) {
        return mob.isAlive() && mob.getType().is(DownUnder.DINGO_SEES_OFF) && !mob.isLeashed() && !mob.hasCustomName() && !mob.isPassenger() && !mob.isVehicle()
                && !(mob instanceof MarsupialEntity marsupial && (marsupial.isTrusting() || marsupial.isBolting()));
    }

    /** Raised by hand, it runs at whatever has no business on the place, and sees it off. */
    private final class WatchGoal extends Goal {
        @Nullable
        private LivingEntity intruder;
        private int ticks;
        private int nextLook;
        private boolean done;

        WatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isOnWatch() {
            return isTrusting() && !isBaby() && !isLeashed() && !isPassenger() && !isInLove();
        }

        private boolean isOnThePlace(LivingEntity entity) {
            return home == null || home.closerToCenterThan(entity.position(), DownUnder.dingoWatchRadius() + 4.0);
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isOnWatch() || DownUnder.dingoWatchRadius() <= 0) {
                return false;
            }
            nextLook = 10;
            intruder = GuardLivestockGoal.findIntruder(DingoEntity.this);
            if (intruder == null) {
                intruder = level().getEntitiesOfClass(PathfinderMob.class, getBoundingBox().inflate(16.0, 4.0, 16.0),
                                mob -> isNuisance(mob) && isOnThePlace(mob) && hasLineOfSight(mob)).stream()
                        .min(Comparator.comparingDouble(DingoEntity.this::distanceToSqr)).orElse(null);
            }
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && intruder != null && intruder.isAlive() && isOnWatch() && ticks < 300 && distanceToSqr(intruder) < 24.0 * 24.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            playSound(DownUnder.DINGO_GROWL.get(), 1.0F, getVoicePitch());
        }

        @Override
        public void stop() {
            intruder = null;
            nextLook = BREATHER / 2; // canUse is only asked every other tick
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (intruder == null || done) {
                return;
            }
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            double reach = getBbWidth() * 0.5 + intruder.getBbWidth() * 0.5 + 1.6;
            if (distanceToSqr(intruder) <= reach * reach) {
                seeOff(intruder);
                done = true;
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(intruder, 1.6);
            }
            ticks++;
        }

        private void seeOff(LivingEntity entity) {
            seenOff++;
            playSound(DownUnder.DINGO_GROWL.get(), 1.2F, getVoicePitch());
            if (entity instanceof PredatorEntity predator) {
                predator.seeOff(position());
            } else if (entity instanceof MarsupialEntity marsupial) {
                marsupial.bolt(position(), 200);
            } else if (entity instanceof PathfinderMob mob) {
                Herding.scare(mob, position());
            }
        }
    }

    /** Now and then in the night, or when it hears another, it stops, lifts its head and howls. */
    private final class HowlGoal extends Goal {
        private int ticks;

        HowlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!level().isNight() || isAsleep() || isBaby() || isFleeing() || !(level() instanceof ServerLevel)) {
                return false;
            }
            return answerIn == 0 || random.nextInt(reducedTickDelay(HOWL_INTERVAL)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < reducedTickDelay(HOWL_TIME) && !isFleeing();
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            howl();
            answerIn = HOWL_TIME * 4; // that's its say for now
        }

        @Override
        public void tick() {
            ticks++;
        }

        @Override
        public void stop() {
            answerIn = -1;
        }
    }
}
