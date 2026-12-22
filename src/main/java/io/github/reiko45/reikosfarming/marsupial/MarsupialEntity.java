package io.github.reiko45.reikosfarming.marsupial;

import io.github.reiko45.reikosfarming.parlor.MilkingParlor;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;

/**
 * A marsupial: a kangaroo, a koala or a wombat. See {@link Marsupials}.
 *
 * <ul>
 *   <li>A pair's young isn't born into the world: its mother carries it ({@link #isCarrying}), in her pouch or on her back, for
 *       {@code joeyPouchTime}, and it looks out at you from there. Then it climbs out and follows her about.</li>
 *   <li>While it's still small it goes back aboard whenever she takes fright, and for as long as she rests
 *       ({@link #isRestTime}). If she dies it tumbles out.</li>
 *   <li>A wild one is wary of people ({@link #scares}). Fed by hand it may come to trust them, and a joey on its own that's given a
 *       Milk Bottle trusts them for good.</li>
 * </ul>
 */
public abstract class MarsupialEntity extends Animal {
    /** How long one runs once it takes fright, in ticks. */
    public static final int BOLT_TIME = 100;
    /** How old a joey is when it first climbs out: a third of the way to grown. */
    public static final int JOEY_AGE = -16000;
    /** A joey older than this is too big to climb back aboard. */
    public static final int TOO_BIG = -5000;
    /** How long one that hopped in stays there at the least, in ticks. */
    public static final int HOP_IN_TIME = 60;
    /** How near its mother has to be for it to make for her, in blocks. */
    public static final double MOTHER_RANGE = 12.0;
    /** The longest a frightened mother waits for her joey, in ticks. */
    public static final int WAIT_TIME = 60;
    /** The chance someone feeding a wild one by hand wins its trust. */
    public static final float TRUST_CHANCE = 0.34F;

    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(MarsupialEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CARRYING = SynchedEntityData.defineId(MarsupialEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_TRUSTING = SynchedEntityData.defineId(MarsupialEntity.class, EntityDataSerializers.BOOLEAN);

    /** The joey she's carrying, saved whole, or null. */
    @Nullable
    private CompoundTag joey;
    /** Ticks till it may come out (0 and it's only waiting till it's safe), and whether it's never been out. */
    private int joeyTicks;
    private boolean newborn;
    /** How long the joey aboard has been aboard, in ticks: it goes on growing in there. */
    private int aboard;

    private int boltTicks;
    @Nullable
    private Vec3 boltFrom;
    /** How long a frightened mother goes on standing for her joey, and how long she has already. */
    private int waitTicks;
    private int waited;
    private boolean makingForMother;

    protected MarsupialEntity(EntityType<? extends MarsupialEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_CARRYING, false);
        builder.define(DATA_TRUSTING, false);
    }

    // --- Its coat

    /** The names of its coats, as saved and in its textures' names. */
    public abstract List<String> coatNames();

    /** A wild one's coat. */
    protected abstract int wildCoat(ServerLevelAccessor level, RandomSource random);

    /** Which of its coats it has. Works on the client too. */
    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat >= 0 && coat < coatNames().size() ? coat : 0);
    }

    public String coatName() {
        return coatNames().get(getCoat());
    }

    // --- Trust

    /** Whether it's used to people. Works on the client too. */
    public boolean isTrusting() {
        return entityData.get(DATA_TRUSTING);
    }

    public void setTrusting(boolean trusting) {
        entityData.set(DATA_TRUSTING, trusting);
    }

    /** How far off a wild one notices someone coming, in blocks. */
    protected abstract double shyDistance();

    /**
     * Whether {@code entity} frightens it: one of {@link Marsupials#THREATS}, or someone running, or walking up within half
     * its shy distance, unless it trusts people, they're crouching, or they're holding out something it eats.
     */
    public boolean scares(LivingEntity entity) {
        if (entity == this || !entity.isAlive() || distanceToSqr(entity) > Mth.square(shyDistance())) {
            return false;
        }
        if (!(entity instanceof Player player)) {
            return entity.getType().is(Marsupials.THREATS) && !entity.isBaby();
        }
        if (isTrusting() || player.isCreative() || player.isSpectator() || player.isCrouching() || isFood(player.getMainHandItem())
                || isFood(player.getOffhandItem())) {
            return false;
        }
        return player.isSprinting() || distanceToSqr(player) < Mth.square(shyDistance() / 2.0);
    }

    // --- Taking fright

    /** Sets it running from {@code from} for {@code ticks}. */
    public void bolt(Vec3 from, int ticks) {
        if (boltTicks == 0) {
            waited = 0;
        }
        boltTicks = Math.max(boltTicks, ticks);
        boltFrom = from;
    }

    /** It stops running. */
    public void calmDown() {
        boltTicks = 0;
        boltFrom = null;
    }

    /** Whether it's running from something. */
    public boolean isBolting() {
        return boltTicks > 0;
    }

    /** Where it's running from, or null if it isn't. */
    @Nullable
    public Vec3 boltingFrom() {
        return isBolting() ? boltFrom : null;
    }

    /** It has noticed {@code threat}: it runs. */
    protected void takeFright(LivingEntity threat) {
        bolt(threat.position(), BOLT_TIME);
    }

    /** Whether it can take fright just now (not up a tree, say). */
    protected boolean isWary() {
        return !isPassenger() && !isLeashed();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive() && source.getEntity() instanceof LivingEntity attacker) {
            onHurtBy(attacker);
        }
        return hurt;
    }

    /** {@code attacker} has just hurt it. */
    protected void onHurtBy(LivingEntity attacker) {
        bolt(attacker.position(), BOLT_TIME);
    }

    /** Whether it's standing still for a joey that's on its way back to it. */
    public boolean isWaitingForJoey() {
        return waitTicks > 0;
    }

    private void waitForJoey() {
        if (waited < WAIT_TIME) {
            waitTicks = 5;
            boltTicks = Math.max(boltTicks, WAIT_TIME); // she still has all her running to do
        }
    }

    /** Whether it's a joey on its way back to a frightened mother. */
    public boolean isMakingForMother() {
        return makingForMother;
    }

    // --- Its joey

    /** Whether it's carrying a joey. Works on the client too. */
    public boolean isCarrying() {
        return entityData.get(DATA_CARRYING);
    }

    /** Whether it could carry a joey (it's a grown female, say), and isn't already. */
    public boolean canCarry() {
        return !isBaby() && !isCarrying() && isAlive();
    }

    /** Whether this is when it rests, with its young aboard: by night, for most. */
    public boolean isRestTime() {
        return level().isNight();
    }

    /** Whether a small joey should come back aboard now. */
    public boolean wantsJoeyAboard() {
        return canCarry() && (isBolting() || isRestTime());
    }

    /** Whether its joey can come out now, once it's old enough: on the ground, with nothing to be afraid of, not at bedtime. */
    public boolean canLetOut() {
        return onGround() && !isInWater() && !isBolting() && !isRestTime();
    }

    /** Ticks till the joey it's carrying may come out. */
    public int joeyTicks() {
        return joeyTicks;
    }

    /** Takes {@code young} aboard for {@code ticks} at least; it leaves the world. Returns whether there was room. */
    public boolean carry(MarsupialEntity young, int ticks, boolean isNewborn) {
        if (!canCarry() || young.getType() != getType() || !young.isBaby()) {
            return false;
        }
        CompoundTag saved = new CompoundTag();
        young.stopRiding();
        young.dropLeash(true, true);
        if (!young.save(saved)) {
            return false;
        }
        young.discard();
        joey = saved;
        joeyTicks = ticks;
        newborn = isNewborn;
        aboard = 0;
        waitTicks = 0;
        entityData.set(DATA_CARRYING, true);
        return true;
    }

    /** Its joey climbs out beside it. Returns it, or null if there's none. */
    @Nullable
    public MarsupialEntity letOut() {
        if (joey == null || !(level() instanceof ServerLevel level)) {
            return null;
        }
        CompoundTag saved = joey;
        boolean first = newborn;
        int time = aboard;
        joey = null;
        newborn = false;
        entityData.set(DATA_CARRYING, false);
        UUID id = saved.hasUUID("UUID") ? saved.getUUID("UUID") : null;
        if (id != null && level.getEntity(id) != null) {
            saved.remove("UUID");
        }
        Entity entity = EntityType.loadEntityRecursive(saved, level, loaded -> loaded);
        if (!(entity instanceof MarsupialEntity young)) {
            return null;
        }
        Vec3 beside = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(0.4));
        young.moveTo(beside.x, getY() + 0.1, beside.z, yBodyRot, 0.0F);
        if (!level.noCollision(young)) {
            young.setPos(position());
        }
        young.setAge(first ? JOEY_AGE : Math.min(-1, young.getAge() + time));
        young.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(young);
        return young;
    }

    /** The young of a pair isn't out in the world yet: its mother carries it. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        AgeableMob born = getBreedOffspring(level, mate);
        BabyEntitySpawnEvent event = new BabyEntitySpawnEvent(this, mate, born);
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            setAge(6000);
            mate.setAge(6000);
            resetLove();
            mate.resetLove();
            return;
        }
        AgeableMob child = event.getChild();
        if (child == null) {
            return;
        }
        child.setBaby(true);
        child.moveTo(getX(), getY(), getZ(), 0.0F, 0.0F);
        finalizeSpawnChildFromBreeding(level, mate, child);
        MarsupialEntity mother = canCarry() || !(mate instanceof MarsupialEntity other && other.canCarry()) ? this : (MarsupialEntity) mate;
        if (!(child instanceof MarsupialEntity young) || !mother.carry(young, Marsupials.pouchTime(), true)) {
            level.addFreshEntityWithPassengers(child);
        }
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isCarrying();
    }

    /** A joey takes after one of its parents' coats. */
    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof MarsupialEntity young)) {
            return null;
        }
        young.setCoat(random.nextBoolean() && otherParent instanceof MarsupialEntity other ? other.getCoat() : getCoat());
        young.setTrusting(isTrusting() && otherParent instanceof MarsupialEntity mate && mate.isTrusting());
        return young;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) {
            MarsupialEntity young = letOut();
            if (young != null && source.getEntity() instanceof LivingEntity attacker) {
                young.bolt(attacker.position(), BOLT_TIME);
            }
        }
        super.die(source);
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (boltTicks > 0 && --boltTicks == 0) {
            boltFrom = null;
        }
        if (waitTicks > 0) {
            waitTicks--;
            waited++;
        }
        if (joey != null) {
            aboard++;
            if (joeyTicks > 0) {
                joeyTicks--;
            } else if ((tickCount + getId()) % 10 == 0 && canLetOut()) {
                letOut();
            }
        }
        if ((tickCount + getId()) % 10 == 0 && !isBolting() && isWary()) {
            level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(shyDistance()), this::scares).stream()
                    .min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).ifPresent(this::takeFright);
        }
    }

    // --- From the hand

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isBaby() && stack.is(MilkingParlor.MILK_BOTTLE.get())) {
            if (level() instanceof ServerLevel level) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                playSound(SoundEvents.GENERIC_DRINK, 0.6F, 1.4F);
                heal(4.0F);
                ageUp(getSpeedUpSecondsWhenFeeding(-getAge()), true);
                winTrust(level, player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack)) {
            if (level() instanceof ServerLevel level && !isTrusting() && random.nextFloat() < TRUST_CHANCE) {
                winTrust(level, player);
            }
            if (getHealth() < getMaxHealth()) {
                if (!level().isClientSide()) {
                    usePlayerItem(player, hand, stack);
                    heal(4.0F);
                    playSound(SoundEvents.GENERIC_EAT, 0.6F, getVoicePitch());
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
        }
        return super.mobInteract(player, hand);
    }

    /** It comes to trust {@code player}, and people. */
    protected void winTrust(ServerLevel level, Player player) {
        calmDown();
        if (!isTrusting()) {
            setTrusting(true);
            setPersistenceRequired();
            if (player instanceof ServerPlayer server) {
                CriteriaTriggers.TAME_ANIMAL.trigger(server, this);
            }
        }
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
    }

    /** Light on its feet, or slow on them: it doesn't trample farmland. */
    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        tag.putBoolean("Trusting", isTrusting());
        if (joey != null) {
            tag.put("Joey", joey.copy());
            tag.putInt("JoeyTicks", joeyTicks);
            tag.putBoolean("Newborn", newborn);
            tag.putInt("Aboard", aboard);
            tag.putLong("SavedAt", level().getGameTime());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Math.max(0, coatNames().indexOf(tag.getString("Coat"))));
        setTrusting(tag.getBoolean("Trusting"));
        joey = tag.contains("Joey") ? tag.getCompound("Joey").copy() : null;
        joeyTicks = tag.getInt("JoeyTicks");
        newborn = tag.getBoolean("Newborn");
        aboard = tag.getInt("Aboard");
        if (joey != null && tag.contains("SavedAt")) {
            // It goes on growing while she's down a burrow, or nobody's about.
            int away = (int) Mth.clamp(level().getGameTime() - tag.getLong("SavedAt"), 0L, 48000L);
            joeyTicks = Math.max(0, joeyTicks - away);
            aboard += away;
        }
        entityData.set(DATA_CARRYING, joey != null);
    }

    // --- Goals

    /** Frightened, it runs, once it has its joey back aboard. */
    protected class BoltGoal extends Goal {
        private final double speed;

        public BoltGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return isBolting() && !isPassenger();
        }

        @Override
        public void start() {
            run();
        }

        @Override
        public void tick() {
            if (isWaitingForJoey()) {
                getNavigation().stop();
            } else if (getNavigation().isDone()) {
                run();
            }
        }

        private void run() {
            Vec3 from = boltingFrom();
            Vec3 away = from == null ? null : DefaultRandomPos.getPosAway(MarsupialEntity.this, 16, 5, from);
            if (away != null && !isWaitingForJoey()) {
                getNavigation().moveTo(away.x, away.y, away.z, speed);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }
    }

    /** A small joey makes for its mother, and climbs aboard, when she's frightened or it's time to rest. */
    protected class HopInGoal extends Goal {
        private final double speed;
        @Nullable
        private MarsupialEntity mother;
        private int ticks;

        public HopInGoal(double speed) {
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isSmall() {
            return getAge() < TOO_BIG;
        }

        @Override
        public boolean canUse() {
            if (!isSmall() || (tickCount + getId()) % 4 != 0 || isLeashed() || isPassenger()) {
                return false;
            }
            mother = level().getEntitiesOfClass(MarsupialEntity.class, getBoundingBox().inflate(MOTHER_RANGE, 4.0, MOTHER_RANGE),
                            other -> other.getType() == getType() && Math.abs(other.getY() - getY()) < 2.0 && other.wantsJoeyAboard())
                    .stream().min((a, b) -> Double.compare(distanceToSqr(a), distanceToSqr(b))).orElse(null);
            return mother != null;
        }

        @Override
        public boolean canContinueToUse() {
            return mother != null && mother.isAlive() && mother.wantsJoeyAboard() && isSmall() && ticks < 300;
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
            if (mother == null) {
                return;
            }
            makingForMother = mother.isBolting();
            if (makingForMother) {
                mother.waitForJoey();
            }
            getLookControl().setLookAt(mother);
            if (getBoundingBox().inflate(0.4, 0.8, 0.4).intersects(mother.getBoundingBox())) {
                mother.carry(MarsupialEntity.this, HOP_IN_TIME, false);
                return;
            }
            double pace = makingForMother ? speed * 1.4 : speed;
            ticks++;
            if (distanceToSqr(mother) < 4.0) {
                // The way to her ends a step short of her: the last of it is straight there.
                getNavigation().stop();
                getMoveControl().setWantedPosition(mother.getX(), mother.getY(), mother.getZ(), pace);
            } else if (ticks % 5 == 1) {
                getNavigation().moveTo(mother, pace);
            }
        }

        @Override
        public void stop() {
            makingForMother = false;
            mother = null;
            getNavigation().stop();
        }
    }
}
