package io.github.reiko45.reikosfarming.smallhunter;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import io.github.reiko45.reikosfarming.squirrel.NutCaches;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A wolverine: a stocky, shaggy brown animal with a pale stripe down each side, a bushy tail, and no idea how small it is. See
 * {@link SmallHunters}.
 *
 * <ul>
 *   <li>Nothing scares it. It goes for coyotes, bobcats, wolves and even bears ({@link SmallHunters#WOLVERINE_SEES_OFF}) that come
 *       within {@value #GUARD_RANGE} blocks, and they run. Hit it and it hits back.</li>
 *   <li>At night it helps itself from racks of meat ({@link SmallHunters#WOLVERINE_RAIDS}): the first piece it eats, the second it
 *       buries for later. Dig there and it's yours again.</li>
 *   <li>Give it raw meat from your hand and it stays about where you fed it for {@code wolverineTrustDays} days: it leaves your racks
 *       alone, sees off what comes near, and now and then digs something up.</li>
 * </ul>
 */
public class WolverineEntity extends NightCritter {
    /** How close another animal may come before it's seen off. */
    public static final int GUARD_RANGE = 12;
    /** How far it looks for meat, how close it has to be to a rack, and how long it takes to get a piece off. */
    public static final int RAID_RADIUS = 16;
    public static final double RACK_REACH = 1.7;
    public static final int RAID_TIME = 40;
    public static final int RAIDS_PER_NIGHT = 2;
    /** How long it's angry with whoever hurt it, in ticks. */
    public static final int ANGRY_TIME = 300;
    /** How far from where it was fed it goes, and about how long there is between the things it digs up there. */
    public static final int STAY_RANGE = 18;
    public static final int FIND_TIME = 6000;
    public static final int EAT_TIME = 60;
    public static final int DIG_TIME = 50;

    private static final EntityDataAccessor<ItemStack> DATA_CARRIED = SynchedEntityData.defineId(WolverineEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(WolverineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_SNARLING = SynchedEntityData.defineId(WolverineEntity.class, EntityDataSerializers.BOOLEAN);
    private static final List<String> COATS = List.of("wolverine");

    private int raidsTonight;
    private long raidNight = Long.MIN_VALUE;
    private int anger;
    private int snarl;
    /** Who fed it, where, and until when it stays: a game time. */
    @Nullable
    private UUID friend;
    @Nullable
    private BlockPos fedAt;
    private long trustsUntil;
    private long nextFind;
    /** How many animals it has seen off, pieces it has buried, and things it has dug up. */
    private int seenOff;
    private int buried;
    private int found;

    public WolverineEntity(EntityType<? extends WolverineEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(2, new MeleeAttackGoal(this, 1.5, true));
        goals.addGoal(4, new SeeOffGoal());
        goals.addGoal(4, new MeatGoal());
        goals.addGoal(5, new TemptGoal(this, 1.1, stack -> stack.is(SmallHunters.WOLVERINE_FOOD), false));
        goals.addGoal(5, new RaidGoal());
        goals.addGoal(6, new DigGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
        builder.define(DATA_DIGGING, false);
        builder.define(DATA_SNARLING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    @Override
    protected int wildVariant(RandomSource random) {
        return 0;
    }

    // --- Its day

    /** Always on the go, but for a nap in the middle of the day. */
    @Override
    public boolean isOut() {
        long time = Math.floorMod(level().getDayTime(), 24000L);
        return level().dimensionType().hasFixedTime() || time < 4000L || time >= 8500L || getTarget() != null || trusts();
    }

    /** Nothing scares it. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return false;
    }

    /** The meat in its mouth, or nothing. Works on the client too. */
    public ItemStack getCarried() {
        return entityData.get(DATA_CARRIED);
    }

    public void carry(ItemStack stack) {
        entityData.set(DATA_CARRIED, stack.copy());
    }

    /** Whether it's digging. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    private void setDigging(boolean digging) {
        entityData.set(DATA_DIGGING, digging);
    }

    /** Whether it's showing its teeth. Works on the client too. */
    public boolean isSnarling() {
        return entityData.get(DATA_SNARLING);
    }

    /** It snarls: teeth bared, hackles up. */
    public void snarl() {
        snarl = 30;
        entityData.set(DATA_SNARLING, true);
        playSound(SmallHunters.WOLVERINE_GROWL.get(), 1.3F, getVoicePitch());
    }

    // --- Its friend

    /** Whether it's staying with somebody who fed it. */
    public boolean trusts() {
        return friend != null && level().getGameTime() < trustsUntil;
    }

    public boolean trusts(Player player) {
        return trusts() && player.getUUID().equals(friend);
    }

    /** Where it was fed, and stays about; null if it goes where it likes. */
    @Nullable
    public BlockPos fedAt() {
        return trusts() ? fedAt : null;
    }

    /** {@code player} has fed it: it stays round here for {@code wolverineTrustDays} from now. */
    public void trust(Player player) {
        int days = SmallHunters.wolverineTrustDays();
        if (days <= 0) {
            return;
        }
        friend = player.getUUID();
        fedAt = blockPosition();
        trustsUntil = level().getGameTime() + days * 24000L;
        nextFind = Math.max(nextFind, level().getGameTime() + FIND_TIME / 4);
        restrictTo(fedAt, STAY_RANGE);
        setPersistenceRequired();
    }

    private void forgetFriend() {
        friend = null;
        fedAt = null;
        clearRestriction();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(SmallHunters.WOLVERINE_FOOD) || isBaby() || getTarget() == player) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide()) {
            boolean stayed = trusts(player);
            stack.consume(1, player);
            heal(8.0F);
            playSound(SoundEvents.GENERIC_EAT, 0.8F, 0.8F);
            setAsleep(false);
            trust(player);
            if (trusts()) {
                level().broadcastEntityEvent(this, (byte) 18); // hearts
                player.displayClientMessage(Component.translatable(stayed ? "entity.reikosfarming.wolverine.stays"
                        : "entity.reikosfarming.wolverine.trusts", SmallHunters.wolverineTrustDays()), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    /** It isn't bred: a wolverine's its own animal. */
    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return false;
    }

    // --- Its temper

    /** Hurt, it goes for whoever did it, friend or not. */
    @Override
    protected void onHurt(DamageSource source) {
        setAsleep(false);
        if (source.getEntity() instanceof LivingEntity attacker && attacker != this && !(attacker instanceof Player player && player.isCreative())) {
            if (attacker instanceof Player player && trusts(player)) {
                forgetFriend();
            }
            setTarget(attacker);
            anger = ANGRY_TIME;
            snarl();
        }
    }

    /** A face full of Bear Spray sees even a wolverine off. */
    @Override
    public void repel(Vec3 from, int ticks) {
        setTarget(null);
        raidNight = RaccoonEntity.nightOf(level());
        raidsTonight = RAIDS_PER_NIGHT;
        super.repel(from, ticks);
    }

    /** How many animals it has seen off. */
    public int seenOff() {
        return seenOff;
    }

    /** The nearest animal it won't have about, within {@value #GUARD_RANGE} blocks, or null. */
    @Nullable
    public Mob findIntruder() {
        return level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(GUARD_RANGE, 4.0, GUARD_RANGE), this::minds)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    private boolean minds(Mob mob) {
        return SmallHunters.isSeenOffByWolverines(mob) && !SmallHunters.isOnTheRun(mob) && distanceToSqr(mob) <= GUARD_RANGE * GUARD_RANGE
                && hasLineOfSight(mob);
    }

    /** It gives {@code intruder} a piece of its mind, and the other thinks better of it. */
    public void seeOff(Mob intruder) {
        snarl();
        swing(InteractionHand.MAIN_HAND);
        SmallHunters.seeOff(intruder, position());
        seenOff++;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        updateSwingTime();
        if (level().isClientSide()) {
            return;
        }
        if (snarl > 0 && --snarl == 0) {
            entityData.set(DATA_SNARLING, false);
        }
        if (getTarget() != null && (--anger <= 0 || !getTarget().isAlive())) {
            setTarget(null);
        }
        if (friend != null && !trusts()) {
            forgetFriend();
        }
    }

    // --- Meat

    /** How many more pieces it'll take tonight: none from the farm of somebody it trusts. */
    public int raidsLeft() {
        if (!SmallHunters.wolverinesRaidMeat() || trusts()) {
            return 0;
        }
        return raidNight == RaccoonEntity.nightOf(level()) ? Math.max(0, RAIDS_PER_NIGHT - raidsTonight) : RAIDS_PER_NIGHT;
    }

    /** It pulls one piece of meat off the rack at {@code rack}. Returns whether there was one. */
    public boolean raid(ServerLevel level, BlockPos rack) {
        ItemStack meat = SmallHunters.takeMeat(level, rack, false);
        if (meat.isEmpty()) {
            return false;
        }
        carry(meat);
        long night = RaccoonEntity.nightOf(level);
        if (night != raidNight) {
            raidNight = night;
            raidsTonight = 0;
        }
        raidsTonight++;
        return true;
    }

    /** How many pieces of meat it has buried, and how many things it has dug up. */
    public int buried() {
        return buried;
    }

    public int found() {
        return found;
    }

    public void setNextFind(long time) {
        nextFind = time;
    }

    private void dropMeat() {
        if (!getCarried().isEmpty()) {
            spawnAtLocation(getCarried());
            carry(ItemStack.EMPTY);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        dropMeat();
    }

    /** Dirt flies from the ground under its paws. */
    private void digAt(BlockPos ground, int ticks) {
        if (ticks % 5 == 0 && level() instanceof ServerLevel level) {
            BlockState soil = level.getBlockState(ground);
            Vec3 at = position().add(getLookAngle().multiply(0.6, 0.0, 0.6));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, soil), at.x, getY() + 0.1, at.z, 8, 0.15, 0.1, 0.15, 0.05);
            playSound(soil.getSoundType(level, ground, this).getHitSound(), 0.5F, 0.8F);
        }
    }

    /** Whether the block under {@code feet} is soft enough to dig, with nothing in the way on top. */
    private boolean canDigUnder(BlockPos feet) {
        return level().getBlockState(feet.below()).is(Squirrels.CACHE_GROUND) && level().getBlockState(feet).getCollisionShape(level(), feet).isEmpty()
                && level().getFluidState(feet).isEmpty();
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : SmallHunters.WOLVERINE_GRUNT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SmallHunters.WOLVERINE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SmallHunters.WOLVERINE_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.1F, 0.9F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (raidNight != Long.MIN_VALUE) {
            tag.putLong("RaidNight", raidNight);
            tag.putInt("Raids", raidsTonight);
        }
        if (friend != null) {
            tag.putUUID("Friend", friend);
            tag.putLong("TrustsUntil", trustsUntil);
            if (fedAt != null) {
                tag.put("FedAt", NbtUtils.writeBlockPos(fedAt));
            }
        }
        tag.putLong("NextFind", nextFind);
        if (!getCarried().isEmpty()) {
            tag.put("Carried", getCarried().save(registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        raidNight = tag.contains("RaidNight") ? tag.getLong("RaidNight") : Long.MIN_VALUE;
        raidsTonight = tag.getInt("Raids");
        friend = tag.hasUUID("Friend") ? tag.getUUID("Friend") : null;
        trustsUntil = tag.getLong("TrustsUntil");
        fedAt = NbtUtils.readBlockPos(tag, "FedAt").orElse(null);
        if (friend != null && fedAt != null) {
            restrictTo(fedAt, STAY_RANGE);
        } else {
            clearRestriction();
        }
        nextFind = tag.getLong("NextFind");
        carry(ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")));
    }

    // --- Goals

    /** Something it won't have about: straight at it, teeth first, till it runs. */
    private final class SeeOffGoal extends Goal {
        @Nullable
        private Mob intruder;
        private int ticks;
        private int nextLook;

        SeeOffGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isAsleep() || isBaby() || isFleeing() || isPassenger() || isLeashed() || getTarget() != null || --nextLook > 0) {
                return false;
            }
            nextLook = reducedTickDelay(20);
            intruder = findIntruder();
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && intruder.isAlive() && !SmallHunters.isOnTheRun(intruder) && ticks < 200 && getTarget() == null && !isFleeing()
                    && distanceToSqr(intruder) <= Mth.square(GUARD_RANGE + 6.0);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dropMeat();
            snarl();
        }

        @Override
        public void tick() {
            if (intruder == null) {
                return;
            }
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            double reach = getBbWidth() * 0.5 + intruder.getBbWidth() * 0.5 + 1.6;
            if (distanceToSqr(intruder) <= reach * reach) {
                getNavigation().stop();
                seeOff(intruder);
                intruder = null;
            } else if (ticks++ % 10 == 0) {
                getNavigation().moveTo(intruder, 1.6);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            intruder = null;
            nextLook = reducedTickDelay(40);
        }
    }

    /** At night, it helps itself off a rack of meat it can get to. */
    private final class RaidGoal extends Goal {
        private final Map<Long, Long> ignored = new HashMap<>();
        @Nullable
        private BlockPos rack;
        private int ticks;
        private int busy;
        private int nextLook;

        RaidGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wants() {
            return level().isNight() && !isAsleep() && !isBaby() && !isFleeing() && !isPassenger() && !isLeashed() && getTarget() == null
                    && getCarried().isEmpty() && raidsLeft() > 0;
        }

        @Override
        public boolean canUse() {
            if (!wants() || --nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = reducedTickDelay(80) + random.nextInt(20);
            ignored.values().removeIf(until -> until < level.getGameTime());
            rack = SmallHunters.storesNear(level, blockPosition(), RAID_RADIUS,
                            store -> store.getBlockState().is(SmallHunters.WOLVERINE_RAIDS) && !ignored.containsKey(store.getBlockPos().asLong())
                                    && !SmallHunters.takeMeat(level, store.getBlockPos(), true).isEmpty())
                    .stream().findFirst().orElse(null);
            return rack != null;
        }

        @Override
        public boolean canContinueToUse() {
            return rack != null && wants();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            busy = 0;
            walk();
        }

        private void walk() {
            if (rack != null) {
                getNavigation().moveTo(getNavigation().createPath(rack, 1), 1.1);
            }
        }

        @Override
        public void tick() {
            if (rack == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(rack);
            boolean there = Mth.square(at.x - getX()) + Mth.square(at.z - getZ()) <= RACK_REACH * RACK_REACH && Math.abs(at.y - getY()) <= 2.0;
            if (!there) {
                busy = 0;
                if (ticks > 300) {
                    ignored.put(rack.asLong(), level.getGameTime() + 2400);
                    rack = null;
                } else if (ticks % 20 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(at.x, at.y + 0.6, at.z);
            if (++busy % 15 == 1) {
                playSound(SmallHunters.WOLVERINE_GRUNT.get(), 0.7F, getVoicePitch());
            }
            if (busy >= RAID_TIME) {
                raid(level, rack);
                rack = null; // it's got a piece, or somebody's had it already
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            rack = null;
        }
    }

    /** With meat in its mouth it goes off a little way: the night's first piece it eats, the next it buries. */
    private final class MeatGoal extends Goal {
        private int ticks;
        private int busy;

        MeatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isFleeing() && getTarget() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            busy = 0;
            walk();
        }

        private void walk() {
            Vec3 away = LandRandomPos.getPos(WolverineEntity.this, 8, 3);
            if (away != null) {
                getNavigation().moveTo(away.x, away.y, away.z, 1.1);
            }
        }

        @Override
        public void tick() {
            if (getCarried().isEmpty()) {
                return;
            }
            ticks++;
            boolean burying = raidsTonight > 1 && ticks < 600;
            if (busy == 0) {
                if (!getNavigation().isDone() && ticks % 200 != 0) {
                    return;
                }
                if (burying && !canDigUnder(blockPosition())) {
                    walk(); // too hard here: somewhere else
                    return;
                }
            }
            getNavigation().stop();
            busy++;
            if (burying) {
                BlockPos ground = blockPosition().below();
                setDigging(true);
                digAt(ground, busy);
                if (busy >= DIG_TIME && level() instanceof ServerLevel level) {
                    if (NutCaches.get(level).bury(ground, getCarried(), getUUID(), level.getGameTime(), null)) {
                        buried++;
                        carry(ItemStack.EMPTY);
                    }
                    setDigging(false);
                    busy = 0;
                }
            } else {
                if (busy % 10 == 0 && level() instanceof ServerLevel level) {
                    Vec3 mouth = getEyePosition().add(getLookAngle().scale(0.6));
                    level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, getCarried()), mouth.x, mouth.y - 0.1, mouth.z, 5, 0.08, 0.08, 0.08, 0.03);
                    playSound(SoundEvents.GENERIC_EAT, 0.6F, 0.7F);
                }
                if (busy >= EAT_TIME) {
                    carry(ItemStack.EMPTY);
                    heal(6.0F);
                }
            }
        }

        @Override
        public void stop() {
            setDigging(false);
            getNavigation().stop();
        }
    }

    /** Staying with somebody, it digs something up now and then, and leaves it lying. */
    private final class DigGoal extends Goal {
        private int ticks;
        private int busy;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return trusts() && !isAsleep() && !isBaby() && !isFleeing() && getTarget() == null && getCarried().isEmpty() && onGround()
                    && level().getGameTime() >= nextFind;
        }

        @Override
        public boolean canContinueToUse() {
            return trusts() && !isFleeing() && getTarget() == null && level().getGameTime() >= nextFind && ticks < 400;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            busy = 0;
            walk();
        }

        private void walk() {
            Vec3 spot = LandRandomPos.getPos(WolverineEntity.this, 7, 3);
            if (spot != null) {
                getNavigation().moveTo(spot.x, spot.y, spot.z, 1.0);
            }
        }

        @Override
        public void tick() {
            if (level().getGameTime() < nextFind) {
                return;
            }
            ticks++;
            if (busy == 0) {
                if (!getNavigation().isDone()) {
                    return;
                }
                if (!canDigUnder(blockPosition())) {
                    walk();
                    return;
                }
            }
            getNavigation().stop();
            setDigging(true);
            digAt(blockPosition().below(), ++busy);
            if (busy >= DIG_TIME && level() instanceof ServerLevel level) {
                for (ItemStack find : SmallHunters.finds(level, WolverineEntity.this)) {
                    spawnAtLocation(find, 0.2F);
                }
                found++;
                nextFind = level.getGameTime() + FIND_TIME + random.nextInt(FIND_TIME / 2);
            }
        }

        @Override
        public void stop() {
            setDigging(false);
            getNavigation().stop();
            if (level().getGameTime() >= nextFind) {
                nextFind = level().getGameTime() + 600; // no luck: it tries again in a while
            }
        }
    }
}
