package io.github.reiko45.reikosfarming.ratite;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;

/**
 * A big bird whose cocks sit on the eggs: a {@link RheaEntity rhea} or a cassowary. A hen gives her egg to a cock near her
 * ({@value #COCK_REACH} blocks), if he has room; he sits down on the clutch ({@link #isBrooding}) and stays put, and after
 * {@code rheaBroodTime} ticks the eggs all hatch round him at once. A sick cock's eggs wait. He hisses and pecks at anyone within
 * {@value #GUARD_REACH} blocks of him, and at whoever hurts him; right-click him with an empty hand to take an egg out from under him.
 * If he dies his eggs are left behind.
 */
public abstract class BroodingRatiteEntity extends RatiteEntity {
    /** How far a hen looks for a cock to give her egg to, in blocks. */
    public static final double COCK_REACH = 12.0;
    /** How close someone can come to a brooding cock before he pecks at them, in blocks. */
    public static final double GUARD_REACH = 2.5;
    /** Ticks between a brooding cock's pecks. */
    public static final int PECK_COOLDOWN = 30;

    private static final EntityDataAccessor<Boolean> DATA_BROODING = SynchedEntityData.defineId(BroodingRatiteEntity.class, EntityDataSerializers.BOOLEAN);
    private static final long NEVER = Long.MIN_VALUE;

    /** How many eggs a cock is sitting on. */
    private int clutch;
    /** Ticks until his clutch hatches. */
    private int broodTime;
    private long lastPeck = NEVER;

    protected BroodingRatiteEntity(EntityType<? extends BroodingRatiteEntity> type, Level level) {
        super(type, level);
    }

    /** A chick that takes after him, as it hatches out of one of his eggs. */
    @Nullable
    protected abstract BroodingRatiteEntity chick(ServerLevel level);

    /** What he says to whoever comes too near his eggs. */
    protected abstract SoundEvent getHissSound();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BROODING, false);
    }

    // ---- brooding

    /** Whether he's sitting on a clutch of eggs (synced, for his pose). */
    public boolean isBrooding() {
        return entityData.get(DATA_BROODING);
    }

    @Override
    public boolean isSittingDown() {
        return isBrooding();
    }

    /** How many eggs he's sitting on. */
    public int clutch() {
        return clutch;
    }

    /** Ticks until his clutch hatches. */
    public int broodTime() {
        return broodTime;
    }

    /** For game tests: how long until his clutch hatches. */
    public void setBroodTime(int ticks) {
        broodTime = ticks;
    }

    /** Whether he'd take a hen's egg to sit on: he's a grown, healthy cock with room under him. */
    public boolean canTakeAnEgg() {
        return isAlive() && !isHen() && !isBaby() && !AnimalCare.isSick(this) && !isInWater() && clutch < Rheas.clutchSize();
    }

    /** He takes a hen's egg under him (sitting down, if it's his first). Returns false if he can't. */
    public boolean acceptEgg() {
        if (!canTakeAnEgg()) {
            return false;
        }
        if (clutch == 0) {
            broodTime = Rheas.broodTime();
        }
        clutch++;
        updateBrooding();
        getNavigation().stop();
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.5, getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        }
        gameEvent(GameEvent.BLOCK_PLACE);
        return true;
    }

    /** One egg taken out from under him, or nothing if he has none. */
    public ItemStack takeEgg() {
        if (clutch <= 0) {
            return ItemStack.EMPTY;
        }
        clutch--;
        if (clutch == 0) {
            broodTime = 0;
        }
        updateBrooding();
        return egg();
    }

    /** His clutch hatches: a chick for every egg, round him, taking after him. Returns the chicks. */
    public List<BroodingRatiteEntity> hatch() {
        List<BroodingRatiteEntity> chicks = new ArrayList<>();
        if (!(level() instanceof ServerLevel level)) {
            return chicks;
        }
        for (int i = 0; i < clutch; i++) {
            BroodingRatiteEntity chick = chick(level);
            if (chick == null) {
                continue;
            }
            chick.setBaby(true);
            chick.setHen(random.nextBoolean());
            float angle = random.nextFloat() * Mth.TWO_PI;
            chick.moveTo(getX() + Mth.cos(angle) * 0.6, getY(), getZ() + Mth.sin(angle) * 0.6, random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(chick);
            chicks.add(chick);
        }
        if (!chicks.isEmpty()) {
            playSound(SoundEvents.TURTLE_EGG_HATCH, 0.8F, 1.3F);
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 6, 0.5, 0.2, 0.5, 0.0);
        }
        clutch = 0;
        broodTime = 0;
        updateBrooding();
        return chicks;
    }

    private void updateBrooding() {
        entityData.set(DATA_BROODING, clutch > 0 && !isBaby());
    }

    /** The brooding cock of its own kind near this hen who'll take her egg to sit on, or null if there's none with room. */
    @Nullable
    public BroodingRatiteEntity cockNearby() {
        BroodingRatiteEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BroodingRatiteEntity cock : level().getEntitiesOfClass(BroodingRatiteEntity.class, getBoundingBox().inflate(COCK_REACH),
                cock -> cock != this && cock.getType() == getType() && cock.canTakeAnEgg())) {
            double distance = cock.distanceToSqr(this);
            if (distance > COCK_REACH * COCK_REACH) {
                continue;
            }
            // A cock already on a clutch is the one she looks for: she adds to his nest rather than start another.
            if (best == null || cock.isBrooding() && !best.isBrooding()
                    || cock.isBrooding() == best.isBrooding() && distance < bestDistance) {
                bestDistance = distance;
                best = cock;
            }
        }
        return best;
    }

    /** A hen gives her egg to a brooding cock nearby if there's one with room, and otherwise lays it like any big bird. */
    @Override
    protected boolean placeEgg(ItemStack egg) {
        BroodingRatiteEntity cock = cockNearby();
        if (cock != null && cock.acceptEgg()) {
            return true;
        }
        return super.placeEgg(egg);
    }

    // ---- guarding

    /** Which of {@code players} has come within {@value #GUARD_REACH} blocks of him while he broods, or null. */
    @Nullable
    public Player threatAmong(List<? extends Player> players) {
        if (!isBrooding() || !Rheas.guardsNest()) {
            return null;
        }
        Player nearest = null;
        double best = GUARD_REACH * GUARD_REACH;
        for (Player player : players) {
            double distance = player.distanceToSqr(this);
            if (distance <= best && player.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player)) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    /** A hiss and a sharp peck at {@code target}, if he hasn't pecked in the last {@value #PECK_COOLDOWN} ticks. */
    public boolean peck(LivingEntity target) {
        long now = level().getGameTime();
        if (lastPeck != NEVER && now - lastPeck < PECK_COOLDOWN) {
            return false;
        }
        lastPeck = now;
        getLookControl().setLookAt(target, 60.0F, 60.0F);
        swing(InteractionHand.MAIN_HAND);
        playSound(getHissSound(), 1.0F, getVoicePitch());
        return doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        // A cock on his eggs stands his ground: he pecks back at whatever hurt him, if it's close enough.
        if (hurt && !level().isClientSide() && isBrooding() && source.getEntity() instanceof LivingEntity attacker
                && attacker.distanceToSqr(this) <= GUARD_REACH * GUARD_REACH * 2) {
            peck(attacker);
        }
        return hurt;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && isBrooding() && player.getItemInHand(hand).isEmpty()) {
            if (!level().isClientSide()) {
                ItemStack egg = takeEgg();
                if (!egg.isEmpty()) {
                    player.getInventory().placeItemBackInInventory(egg);
                    if (Rheas.guardsNest() && !player.getAbilities().instabuild) {
                        peck(player);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        if (clutch > 0) {
            if (isBaby() || isHen()) {
                clutch = 0; // only a grown cock sits on eggs
                updateBrooding();
            } else if (!AnimalCare.isSick(this) && --broodTime <= 0) {
                hatch();
            } else if ((tickCount + getId()) % 10 == 0) {
                Player threat = threatAmong(level().players());
                if (threat != null) {
                    peck(threat);
                }
            }
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        for (int i = 0; i < clutch; i++) {
            spawnAtLocation(egg());
        }
        clutch = 0;
    }

    // ---- saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Clutch", clutch);
        tag.putInt("BroodTime", broodTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        clutch = tag.getInt("Clutch");
        broodTime = tag.getInt("BroodTime");
        updateBrooding();
    }

    // ---- goals

    /** A cock on his eggs sits tight: nothing moves him but water. */
    protected class BroodGoal extends Goal {
        public BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBrooding() && !isInWater();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getNavigation().stop();
        }
    }
}
