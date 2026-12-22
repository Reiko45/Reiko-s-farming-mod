package io.github.reiko45.reikosfarming.kelpcoast;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shellfish.Shellfish;
import io.github.reiko45.reikosfarming.shellfish.ShuckingKnifeItem;
import io.github.reiko45.reikosfarming.shore.ShoreAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A sea otter: a round pale face and a thick brown coat, on its back at the top of the sea (see {@link KelpCoast}). The river otters of
 * {@link io.github.reiko45.reikosfarming.otter.Otters} are its long, sleek cousins.
 *
 * <ul>
 *   <li>It floats about on its back, grooming ({@link FloatGoal}), and two of them hold paws so they don't drift apart.</li>
 *   <li>Hungry, it dives for a sea urchin, or digs shellfish out of the bottom ({@link ForageGoal}), and cracks it open on a stone on its
 *       belly ({@link CrackGoal}). One that trusts you often throws you what's in it ({@code seaOtterShareChance}).</li>
 *   <li>At night it wraps itself in kelp and sleeps ({@link KelpBedGoal}).</li>
 *   <li>Kelp grows better where it lives ({@code seaOtterKelpRadius}).</li>
 *   <li>Its pups ride on its belly.</li>
 * </ul>
 */
public class SeaOtterEntity extends ShoreAnimal {
    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(SeaOtterEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_PAW = SynchedEntityData.defineId(SeaOtterEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_WRAPPED = SynchedEntityData.defineId(SeaOtterEntity.class, EntityDataSerializers.BOOLEAN);

    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 3600;
    /** How long it hammers at a shell, and how long it digs for one, in ticks. */
    public static final int CRACK_TIME = 70;
    public static final int DIG_TIME = 40;
    /** How deep it dives, in blocks. */
    public static final int DIVE = 24;
    /** How far off it sees an urchin, and another otter to hold paws with, in blocks. */
    public static final int URCHIN_RANGE = 16;
    public static final double PAW_RANGE = 7.0;
    /** How far apart two that hold paws are, in blocks. */
    private static final double SIDE_BY_SIDE = 0.85;
    /** How much of it is under water when it floats on its back. */
    private static final double WATER_LINE = 0.4;
    /** How far it looks for kelp to sleep in, in blocks, and how far down it may be. */
    private static final int KELP_RANGE = 16;
    private static final int KELP_DEPTH = 5;
    /** How far it throws to somebody, in blocks. */
    private static final double THROW = 12.0;
    /** How often the kelp round it gets a little help, in ticks. */
    public static final int TEND_TIME = 1200;

    /** What it's doing: nothing in particular, or something on its back. */
    public enum Action {
        NONE, FLOATING, GROOMING, CRACKING, SLEEPING;

        public boolean isOnBack() {
            return this != NONE;
        }

        static Action byId(int id) {
            return id >= 0 && id < values().length ? values()[id] : NONE;
        }
    }

    private boolean trusting;
    private long nextDive = NEVER;
    /** The one it's holding paws with, or making for. Not saved. */
    @Nullable
    private SeaOtterEntity partner;
    /** Shells cracked, and what it has thrown to people. Not saved. */
    private int cracked;
    private int shared;

    /** Client side: how far over on its back it is, and ticks since what it's doing changed. */
    private float back;
    private float oldBack;
    /** How far it's drawn above where it is, so that it lies half out of the water. Client side. */
    private float lift;
    private float oldLift;
    private int actionTicks;
    private Action shown = Action.NONE;

    public SeaOtterEntity(EntityType<? extends SeaOtterEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.STEP_HEIGHT, 1.1)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** At sea, not too far out for it to dive to the bottom: if it's down in the water, it's on its way up. */
    public static boolean checkSeaOtterSpawnRules(EntityType<SeaOtterEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return pos.getY() <= level.getSeaLevel() && pos.getY() >= level.getSeaLevel() - 12 && SeaAnimal.hasRoom(level, pos, 2, 1)
                && SeaAnimal.waterUnder(level, pos, DIVE) < DIVE;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new SurfaceGoal());
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new CrackGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.2, this::isFood, false));
        goalSelector.addGoal(5, new ForageGoal());
        goalSelector.addGoal(6, new GoToSeaGoal(1.0) {
            @Override
            protected boolean wanted() {
                return isThreatened() || random.nextInt(6) == 0;
            }
        });
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.3) {
            @Override
            public boolean canUse() {
                return !isPassenger() && super.canUse();
            }
        });
        goalSelector.addGoal(8, new KelpBedGoal());
        goalSelector.addGoal(9, new FloatGoal());
        goalSelector.addGoal(10, new SwimAboutGoal() {
            @Override
            public boolean canUse() {
                return level().isDay() && super.canUse();
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, (byte) 0);
        builder.define(DATA_PAW, (byte) 0);
        builder.define(DATA_WRAPPED, false);
    }

    // --- What it's doing

    public Action getAction() {
        return Action.byId(entityData.get(DATA_ACTION));
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** Which side it's holding another's paw on: 0 for neither, 1 for its right and 2 for its left. */
    public int getPaw() {
        return entityData.get(DATA_PAW);
    }

    /** Whether it's asleep with a strand of kelp round it. */
    public boolean isWrapped() {
        return entityData.get(DATA_WRAPPED);
    }

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    public int cracked() {
        return cracked;
    }

    public int shared() {
        return shared;
    }

    /** How far over on its back it is, from 0 to 1. Client side. */
    public float onBack(float partialTick) {
        return Mth.lerp(partialTick, oldBack, back);
    }

    /** How far above where it is it should be drawn: fur full of air rides high, and a pup on its mother goes up with her. Client side. */
    public float lift(float partialTick) {
        return getVehicle() instanceof SeaOtterEntity mother ? mother.lift(partialTick) : Mth.lerp(partialTick, oldLift, lift);
    }

    /** Ticks since it started what it's doing. Client side. */
    public float actionTicks(float partialTick) {
        return actionTicks + partialTick;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    /** It's a poor walker: those feet are flippers. */
    @Override
    protected float landPace() {
        return 0.45F;
    }

    @Override
    protected SoundEvent munchSound() {
        return io.github.reiko45.reikosfarming.otter.Otters.MUNCH.get();
    }

    @Override
    public int getMaxAirSupply() {
        return 2400;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldBack = back;
            back = Mth.clamp(back + (getAction().isOnBack() ? 0.1F : -0.14F), 0.0F, 1.0F);
            oldLift = lift;
            lift += ((float) Mth.clamp(getFluidHeight(FluidTags.WATER) - getBbHeight() * WATER_LINE, -0.3, 0.5) * back - lift) * 0.3F;
            if (shown != getAction()) {
                shown = getAction();
                actionTicks = 0;
            } else {
                actionTicks++;
            }
            return;
        }
        if (partner != null && (partner.partner != this || !partner.isAfloatOnBack() || !isAfloatOnBack() || distanceToSqr(partner) > PAW_RANGE * PAW_RANGE * 2.0)) {
            letGo();
        }
        if (level() instanceof ServerLevel level && isInWater() && !isBaby() && (tickCount + getId()) % TEND_TIME == 0) {
            KelpCoast.tendKelp(level, blockPosition(), random);
        }
        if (isPassenger() && getVehicle() instanceof SeaOtterEntity mother && !mother.getAction().isOnBack()) {
            stopRiding();
        } else if (isBaby() && !isPassenger() && isInWater() && (tickCount + getId()) % 20 == 0) {
            for (SeaOtterEntity mother : level().getEntitiesOfClass(SeaOtterEntity.class, getBoundingBox().inflate(1.5), one -> one.hasRoomFor(this))) {
                startRiding(mother);
                break;
            }
        }
    }

    // --- On its back

    /** Whether it's floating on its back with its paws free. */
    private boolean isAfloatOnBack() {
        return isAlive() && isInWater() && (getAction() == Action.FLOATING || getAction() == Action.GROOMING || getAction() == Action.SLEEPING);
    }

    /** Whether it's at the top of open water, with its head out. */
    public boolean isAtSurface() {
        return isInWater() && !isEyeInFluid(FluidTags.WATER) && (Shores.isSurface(level(), blockPosition()) || Shores.isSurface(level(), blockPosition().below()));
    }

    /** Its fur's full of air: it comes up, and lies on the water with half of itself out of it. */
    private void rideHigh() {
        double up = SeaAnimal.surfaceOver(level(), blockPosition()) - 1.0 / 9.0 - getBbHeight() * WATER_LINE - getY();
        Vec3 motion = getDeltaMovement();
        setDeltaMovement(motion.x, Mth.clamp(up * 0.2, -0.08, 0.12), motion.z);
    }

    /** The one it's holding paws with, or null. */
    @Nullable
    public SeaOtterEntity getPartner() {
        return getPaw() == 0 ? null : partner;
    }

    /** It takes the paw of {@code other}, or swims over to it to. */
    public void pairWith(SeaOtterEntity other) {
        letGo();
        other.letGo();
        partner = other;
        other.partner = this;
    }

    private void letGo() {
        SeaOtterEntity other = partner;
        partner = null;
        entityData.set(DATA_PAW, (byte) 0);
        if (other != null && other.partner == this) {
            other.letGo();
        }
    }

    /** It drifts to the side of its partner, and takes its paw. Only one of the two does the drifting. */
    private void drift() {
        if (partner == null || partner.getId() > getId()) {
            return;
        }
        SeaOtterEntity other = partner;
        Vec3 right = Vec3.directionFromRotation(0.0F, other.yBodyRot + 90.0F);
        Vec3 way = position().subtract(other.position());
        double side = way.dot(right) >= 0.0 ? 1.0 : -1.0; // whichever side it's on already
        Vec3 to = other.position().add(right.scale(side * SIDE_BY_SIDE)).subtract(position());
        double far = to.horizontalDistance();
        setYRot(Mth.approachDegrees(getYRot(), other.yBodyRot, 6.0F));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
        if (far > 0.08) {
            Vec3 push = new Vec3(to.x, 0.0, to.z).scale(Math.min(0.012, far * 0.05) / far);
            setDeltaMovement(getDeltaMovement().add(push));
        }
        boolean close = far < 0.35;
        entityData.set(DATA_PAW, (byte) (!close ? 0 : side > 0.0 ? 2 : 1));
        other.entityData.set(DATA_PAW, (byte) (!close ? 0 : side > 0.0 ? 1 : 2));
    }

    /** Whether there's kelp reaching up to within a few blocks under {@code surface}. */
    private boolean isOverKelp(BlockPos surface) {
        for (int down = 0; down <= KELP_DEPTH; down++) {
            if (level().getBlockState(surface.below(down)).is(KelpCoast.OTTERS_WRAP_IN)) {
                return true;
            }
        }
        return false;
    }

    // --- Pups

    private boolean hasRoomFor(SeaOtterEntity pup) {
        return !isBaby() && isAfloatOnBack() && getPassengers().isEmpty() && pup.isBaby();
    }

    /** It goes where it likes: a pup on its belly doesn't steer it. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        SeaOtterEntity pup = KelpCoast.SEA_OTTER.get().create(level);
        if (pup != null) {
            pup.setTrusting(true);
            pup.setPersistenceRequired();
        }
        return pup;
    }

    // --- Shells

    /** It opens what it's holding: eats what's in it, or throws it to somebody it trusts, and drops the shell. */
    public void crack() {
        ItemStack shell = getCarried();
        if (!(level() instanceof ServerLevel level) || shell.isEmpty()) {
            return;
        }
        carry(ItemStack.EMPTY);
        cracked++;
        fed();
        heal(2.0F);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, shell), getX(), getY() + getBbHeight(), getZ(), 10, 0.15, 0.1, 0.15, 0.06);
        playSound(SoundEvents.TURTLE_EGG_CRACK, 0.8F, 1.2F);
        List<ItemStack> inside = shell.is(Shellfish.SHUCKABLE) ? ShuckingKnifeItem.opened(shell, random) : List.of(shell);
        Player friend = trusting ? level.getNearestPlayer(this, THROW) : null;
        if (friend != null && random.nextDouble() < KelpCoast.otterShareChance()) {
            shared++;
            for (ItemStack one : inside) {
                BehaviorUtils.throwItem(this, one.copy(), friend.position());
            }
            playSound(KelpCoast.SEA_OTTER_SQUEAK.get(), 0.7F, getVoicePitch());
            return;
        }
        playSound(munchSound(), 0.8F, getVoicePitch());
        for (ItemStack one : inside) {
            if (!one.has(DataComponents.FOOD) && level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 32.0)) {
                spawnAtLocation(one.copy());
            }
        }
    }

    /** A shellfish or an urchin it takes from the hand and cracks there and then; anything else it likes it just eats. */
    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(KelpCoast.SEA_OTTER_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        ItemStack one = stack.copyWithCount(1);
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (!getCarried().isEmpty() || isBaby()) {
                return InteractionResult.PASS; // it only has the two paws
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            trusting = true;
            setPersistenceRequired();
            heal(3.0F);
            if (one.is(Shellfish.SHUCKABLE) && isInWater() && getCarried().isEmpty() && !isBaby()) {
                carry(one);
            } else {
                fed();
                playSound(munchSound(), 0.8F, getVoicePitch());
            }
        }
        return result;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return !trusting && !hasCustomName();
    }

    /** It turns up out at sea, not on the shore. */
    @Override
    public boolean checkSpawnObstruction(LevelReader level) {
        return level.isUnobstructed(this);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return Shores.isWater(level, pos) ? 10.0F : 0.0F;
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return getAction() == Action.SLEEPING || isUnderWater() ? null : KelpCoast.SEA_OTTER_SQUEAK.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isBaby() ? 1.0F : 0.85F);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return io.github.reiko45.reikosfarming.otter.Otters.HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return io.github.reiko45.reikosfarming.otter.Otters.DEATH.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
    }

    // --- Goals

    /** With nothing to do it lies on its back at the top of the water, and grooms, holds paws, or at night, sleeps. */
    private final class FloatGoal extends Goal {
        private int left;

        FloatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !isPassenger() && isInWater() && getNavigation().isDone() && (!level().isDay() || random.nextInt(reducedTickDelay(20)) == 0) && isUnderOpenSky();
        }

        /** Whether there's nothing but a bit of water between it and the air. */
        private boolean isUnderOpenSky() {
            double top = SeaAnimal.surfaceOver(level(), blockPosition());
            return top - getY() < 6.0 && Shores.isSurface(level(), BlockPos.containing(getX(), top - 1.0, getZ()));
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && isInWater() && !isThreatened();
        }

        @Override
        public void start() {
            left = 300 + random.nextInt(600);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            boolean night = !level().isDay();
            if (!night || !isAtSurface()) {
                left--;
            }
            setXRot(0.0F);
            rideHigh();
            if (!getAction().isOnBack()) {
                if (isAtSurface()) {
                    setAction(Action.FLOATING);
                }
                return;
            }
            if (night) {
                if (getAction() != Action.SLEEPING) {
                    setAction(Action.SLEEPING);
                    entityData.set(DATA_WRAPPED, isOverKelp(blockPosition()));
                }
            } else if (getAction() == Action.SLEEPING) {
                wake();
                setAction(Action.FLOATING);
            } else if (left % 80 == 0 && getPaw() == 0) {
                setAction(random.nextInt(3) == 0 ? Action.GROOMING : Action.FLOATING);
            }
            if (partner == null && !isBaby() && (tickCount + getId()) % 40 == 0) {
                for (SeaOtterEntity other : level().getEntitiesOfClass(SeaOtterEntity.class, getBoundingBox().inflate(PAW_RANGE, 1.0, PAW_RANGE),
                        one -> one != SeaOtterEntity.this && !one.isBaby() && one.partner == null && one.isAfloatOnBack())) {
                    pairWith(other);
                    break;
                }
            }
            if (getPaw() != 0 && getAction() == Action.GROOMING) {
                setAction(Action.FLOATING);
            }
            drift();
        }

        private void wake() {
            entityData.set(DATA_WRAPPED, false);
        }

        @Override
        public void stop() {
            letGo();
            wake();
            if (getAction() != Action.CRACKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** At night it goes where the kelp comes up to the top, so it has something to hold on to while it sleeps. */
    private final class KelpBedGoal extends Goal {
        @Nullable
        private BlockPos bed;
        private int ticks;

        KelpBedGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (level().isDay() || isPassenger() || !isInWater() || getAction() == Action.SLEEPING || (tickCount + getId()) % 40 > 1) {
                return false;
            }
            bed = Shores.nearest(level(), blockPosition(), KELP_RANGE, 3, at -> Shores.isSurface(level(), at) && isOverKelp(at));
            return bed != null && Vec3.atBottomCenterOf(bed).subtract(position()).horizontalDistance() > 1.0;
        }

        @Override
        public boolean canContinueToUse() {
            return bed != null && ticks < 400 && Vec3.atBottomCenterOf(bed).subtract(position()).horizontalDistance() > 0.6;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (bed != null) {
                getMoveControl().setWantedPosition(bed.getX() + 0.5, bed.getY() + 0.5, bed.getZ() + 0.5, 1.0);
            }
        }

        @Override
        public void stop() {
            bed = null;
        }
    }

    /** With a shell in its paws, it comes up, rolls over, and hammers it on a stone on its belly till it breaks. */
    private final class CrackGoal extends Goal {
        private int hammering;

        CrackGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty();
        }

        @Override
        public void start() {
            hammering = 0;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (isInWater() && !isAtSurface() && hammering == 0) {
                double top = SeaAnimal.surfaceOver(level(), blockPosition());
                if (top - getY() > 1.2) {
                    getMoveControl().setWantedPosition(getX(), top, getZ(), 1.5);
                } else {
                    rideHigh();
                }
                return;
            }
            if (isInWater()) {
                rideHigh();
            }
            setAction(Action.CRACKING);
            setXRot(0.0F);
            if (++hammering % 12 == 0) {
                playSound(KelpCoast.SEA_OTTER_CRACK.get(), 0.8F, 0.9F + random.nextFloat() * 0.2F);
            }
            if (hammering >= CRACK_TIME) {
                crack();
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.CRACKING) {
                setAction(Action.NONE);
            }
        }
    }

    /** Hungry, it dives: for an urchin if it sees one, or else to dig on the bottom. */
    private final class ForageGoal extends Goal {
        @Nullable
        private SeaUrchinEntity urchin;
        @Nullable
        private Vec3 bottom;
        private int ticks;
        private int digging;

        ForageGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isInWater() || !isHungry() || !getCarried().isEmpty() || (tickCount + getId()) % 20 > 1
                    || nextDive != NEVER && level().getGameTime() < nextDive) {
                return false;
            }
            urchin = null;
            for (SeaUrchinEntity one : level().getEntitiesOfClass(SeaUrchinEntity.class, getBoundingBox().inflate(URCHIN_RANGE, DIVE, URCHIN_RANGE),
                    one -> one.isAlive() && one.isInWater() && !one.hasCustomName())) {
                if (urchin == null || one.distanceToSqr(SeaOtterEntity.this) < urchin.distanceToSqr(SeaOtterEntity.this)) {
                    urchin = one;
                }
            }
            bottom = urchin != null ? null : pickBottom();
            return urchin != null || bottom != null;
        }

        @Nullable
        private Vec3 pickBottom() {
            for (int tries = 0; tries < 8; tries++) {
                BlockPos over = blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
                int deep = SeaAnimal.waterUnder(level(), over, DIVE);
                if (deep >= 1 && deep < DIVE) {
                    return Vec3.atBottomCenterOf(over.below(deep - 1));
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 500 && isInWater() && getCarried().isEmpty() && (urchin != null ? urchin.isAlive() : bottom != null);
        }

        @Override
        public void start() {
            ticks = 0;
            digging = 0;
            getNavigation().stop();
            nextDive = level().getGameTime() + 400;
        }

        @Override
        public void stop() {
            urchin = null;
            bottom = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            Vec3 to = urchin != null ? urchin.position() : bottom;
            if (to == null) {
                return;
            }
            if (position().add(0.0, getBbHeight() / 2.0, 0.0).distanceTo(to) > 1.1) {
                getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.6);
                return;
            }
            if (urchin != null) {
                carry(SeaUrchinItem.of(urchin));
                urchin.discard();
                return;
            }
            BlockState ground = level().getBlockState(BlockPos.containing(to).below());
            if (++digging % 8 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), to.x, to.y + 0.1, to.z, 6, 0.25, 0.05, 0.25, 0.05);
                playSound(ground.getSoundType().getHitSound(), 0.4F, 0.8F);
            }
            if (digging >= DIG_TIME && level() instanceof ServerLevel level) {
                List<ItemStack> found = ArcticLife.forage(level, SeaOtterEntity.this, KelpCoast.OTTER_DIVE_LOOT);
                bottom = null;
                if (!found.isEmpty()) {
                    carry(found.getFirst());
                }
            }
        }
    }
}
