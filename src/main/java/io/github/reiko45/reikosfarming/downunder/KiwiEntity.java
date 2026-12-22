package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.soil.Soils;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A kiwi: a round, shaggy bird with no wings to speak of, whiskers like a cat's and its nostrils at the very tip of its bill. See
 * {@link DownUnder}.
 *
 * <ul>
 *   <li>It sleeps the day away under a bush, and comes out at night to probe the ground for worms. It takes the pests off crops it
 *       finds on its way, and now and then turns up a worm it has no room for.</li>
 *   <li>Two of them fed worms have one egg between them, a quarter as big as she is, and it's the father who sits on it, for
 *       {@code kiwiEggTime}. With an empty hand you can take it out from under him, for an Incubator.</li>
 *   <li>Shy of people, till it's had a few worms from them.</li>
 * </ul>
 */
public class KiwiEntity extends NightCritter {
    public static final int PROBE_TIME = 60;
    /** How far it looks for crops with pests on them, in blocks. */
    public static final int PEST_SEARCH = 6;
    private static final float TRUST_CHANCE = 0.34F;

    private static final List<String> COATS = List.of("brown", "spotted", "white");
    private static final EntityDataAccessor<Boolean> DATA_PROBING = SynchedEntityData.defineId(KiwiEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_BROODING = SynchedEntityData.defineId(KiwiEntity.class, EntityDataSerializers.BOOLEAN);

    private boolean trusting;
    /** Ticks till the egg he's sitting on hatches, and the coat of the chick in it. */
    private int eggTicks;
    private int eggCoat;
    /** Client side: how far down it has its bill, 0 to 1. */
    private float probe;
    private float probeO;

    public KiwiEntity(EntityType<? extends KiwiEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void addOwnGoals(GoalSelector goals) {
        goals.addGoal(1, new BroodGoal());
        goals.addGoal(4, new ProbeGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_PROBING, false);
        builder.define(DATA_BROODING, false);
    }

    @Override
    public List<String> variantNames() {
        return COATS;
    }

    /** Brown, or little and spotted; and one in thirty white. */
    @Override
    protected int wildVariant(RandomSource random) {
        return random.nextInt(30) == 0 ? 2 : random.nextInt(3) == 0 ? 1 : 0;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(DownUnder.KIWI_FOOD);
    }

    @Override
    public boolean isBait(ItemStack stack) {
        return isFood(stack);
    }

    // --- People

    public boolean isTrusting() {
        return trusting;
    }

    public void setTrusting(boolean trusting) {
        this.trusting = trusting;
    }

    /** One that's used to people isn't afraid of them. */
    @Override
    public boolean isThreat(LivingEntity entity, double range) {
        return !(entity instanceof Player player && (trusting || isFood(player.getMainHandItem()))) && super.isThreat(entity, range);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand == InteractionHand.MAIN_HAND && isBrooding() && stack.isEmpty()) {
            if (!level().isClientSide()) {
                player.getInventory().placeItemBackInInventory(takeEgg());
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (isFood(stack)) {
            boolean fed = false;
            if (level() instanceof ServerLevel level && !trusting && random.nextFloat() < TRUST_CHANCE) {
                trusting = true;
                setPersistenceRequired();
                level.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 4, 0.2, 0.2, 0.2, 0.0);
                if (player instanceof ServerPlayer server) {
                    CriteriaTriggers.TAME_ANIMAL.trigger(server, this);
                }
                fed = true;
            }
            InteractionResult result = isBrooding() ? InteractionResult.PASS : super.mobInteract(player, hand);
            if (!result.consumesAction() && (fed || getHealth() < getMaxHealth())) {
                if (!level().isClientSide()) {
                    usePlayerItem(player, hand, stack);
                    heal(3.0F);
                    playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.6F);
                }
                return InteractionResult.sidedSuccess(level().isClientSide());
            }
            return result;
        }
        return super.mobInteract(player, hand);
    }

    // --- The egg

    /** Whether he's sitting on an egg. Works on the client too. */
    public boolean isBrooding() {
        return entityData.get(DATA_BROODING);
    }

    /** Ticks till the egg he's on hatches. */
    public int eggTicks() {
        return eggTicks;
    }

    /** He sits down on an egg, with a chick in it with the coat {@code coat}, that hatches in {@code ticks}. */
    public void sitOnEgg(int coat, int ticks) {
        eggCoat = coat;
        eggTicks = Math.max(1, ticks);
        entityData.set(DATA_BROODING, true);
        setAsleep(false);
        setPersistenceRequired();
        getNavigation().stop();
    }

    /** The egg's taken from under him. */
    public ItemStack takeEgg() {
        if (!isBrooding()) {
            return ItemStack.EMPTY;
        }
        eggTicks = 0;
        entityData.set(DATA_BROODING, false);
        playSound(DownUnder.KIWI_SNUFFLE.get(), 0.8F, 1.2F);
        return new ItemStack(DownUnder.KIWI_EGG.get());
    }

    /** She has laid, and he's on it. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal mate) {
        ServerPlayer breeder = getLoveCause() != null ? getLoveCause() : mate.getLoveCause();
        KiwiEntity father = mate instanceof KiwiEntity other ? other : this;
        if (breeder != null) {
            CriteriaTriggers.BRED_ANIMALS.trigger(breeder, this, mate, null);
        }
        setAge(6000);
        mate.setAge(6000);
        resetLove();
        mate.resetLove();
        level.broadcastEntityEvent(this, (byte) 18);
        playSound(SoundEvents.TURTLE_LAY_EGG, 0.8F, 1.2F);
        father.sitOnEgg(random.nextBoolean() ? getVariant() : father.getVariant(), DownUnder.kiwiEggTime());
    }

    @Override
    public boolean canFallInLove() {
        return super.canFallInLove() && !isBrooding();
    }

    /** The egg hatches: a chick like a small shaggy kiwi, as they all are. */
    private void hatch(ServerLevel level) {
        eggTicks = 0;
        entityData.set(DATA_BROODING, false);
        KiwiEntity chick = DownUnder.KIWI.get().create(level);
        if (chick != null) {
            chick.setVariant(eggCoat);
            chick.trusting = trusting;
            chick.setAge(AgeableMob.BABY_START_AGE);
            chick.setPersistenceRequired();
            chick.moveTo(getX(), getY(), getZ(), getYRot(), 0.0F);
            level.addFreshEntity(chick);
        }
        playSound(SoundEvents.TURTLE_EGG_HATCH, 0.8F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.3, getZ(), 5, 0.3, 0.2, 0.3, 0.0);
        gameEvent(GameEvent.ENTITY_PLACE);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (isBrooding()) {
            spawnAtLocation(takeEgg());
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            probeO = probe;
            probe = Mth.approach(probe, isProbing() ? 1.0F : 0.0F, 0.14F);
            return;
        }
        if (isBrooding()) {
            if (--eggTicks <= 0 && level() instanceof ServerLevel level) {
                hatch(level);
            }
        } else if ((tickCount + getId()) % 5 == 0 && !isFleeing()) {
            LivingEntity threat = nearestThreat(5.0);
            if (threat != null) {
                startle(threat, FLEE_TIME);
            }
        }
    }

    public boolean isProbing() {
        return entityData.get(DATA_PROBING);
    }

    /** Client side: how far down it has its bill, 0 to 1. */
    public float getProbe(float partialTick) {
        return Mth.lerp(partialTick, probeO, probe);
    }

    /** It has probed the ground under {@code spot}: it takes the pests off the crop there, or it may turn up a worm too many. */
    public void probed(ServerLevel level, BlockPos spot) {
        if (CropDiseases.getAffliction(level, spot) == Affliction.PESTS) {
            CropDiseases.forget(level, spot);
            level.sendParticles(ParticleTypes.POOF, spot.getX() + 0.5, spot.getY() + 0.2, spot.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        } else if (random.nextDouble() < DownUnder.kiwiWormChance()) {
            spawnAtLocation(Soils.EARTHWORM.get());
        }
        heal(1.0F);
        playSound(DownUnder.KIWI_SNUFFLE.get(), 0.8F, getVoicePitch());
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() || !isOut() || isBrooding() ? null : random.nextInt(3) == 0 ? DownUnder.KIWI_CALL.get() : DownUnder.KIWI_SNUFFLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DownUnder.KIWI_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DownUnder.KIWI_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.06F, 1.5F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Trusting", trusting);
        tag.putInt("EggTicks", eggTicks);
        tag.putString("EggCoat", COATS.get(Mth.clamp(eggCoat, 0, COATS.size() - 1)));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trusting = tag.getBoolean("Trusting");
        eggTicks = tag.getInt("EggTicks");
        eggCoat = Math.max(0, COATS.indexOf(tag.getString("EggCoat")));
        entityData.set(DATA_BROODING, eggTicks > 0);
    }

    // --- Goals

    /** He doesn't stir off his egg, but for something frightening. */
    private final class BroodGoal extends Goal {
        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isBrooding() && !isFleeing() && !isInWater();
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

    /** At night it goes from place to place, sticking its bill in the ground up to the eyes. */
    private final class ProbeGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int probing;
        private int nextLook = 40;

        ProbeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !(level() instanceof ServerLevel level)) {
                return false;
            }
            nextLook = 100 + random.nextInt(150);
            if (!isOut() || isAsleep() || isBaby() || isFleeing() || isInLove() || isBrooding() || !onGround() || isPassenger()) {
                return false;
            }
            spot = findSpot(level);
            return spot != null;
        }

        @Nullable
        private BlockPos findSpot(ServerLevel level) {
            if (CropDiseases.enabled()) {
                double across = 2.0 * PEST_SEARCH + 1.0;
                BlockPos crop = CropDiseases.afflictedIn(level, AABB.ofSize(position(), across, 5.0, across), Affliction.PESTS).stream()
                        .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position()))).orElse(null);
                if (crop != null) {
                    return crop;
                }
            }
            for (int tries = 0; tries < 10; tries++) {
                BlockPos at = blockPosition().offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
                if (level.getBlockState(at.below()).is(DownUnder.WORMY_GROUND) && level.getBlockState(at).getCollisionShape(level, at).isEmpty()
                        && level.getFluidState(at).isEmpty()) {
                    return at;
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && ticks < 400 && isOut() && !isFleeing() && !isInLove();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            probing = 0;
        }

        @Override
        public void stop() {
            entityData.set(DATA_PROBING, false);
            spot = null;
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (spot == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(spot);
            getLookControl().setLookAt(at.x, at.y, at.z);
            double away = Mth.square(getX() - at.x) + Mth.square(getZ() - at.z);
            boolean there = away < 0.9 && Math.abs(getY() - at.y) < 1.1 || getNavigation().isDone() && away < 2.6 && ticks > 5;
            if (probing == 0 && !there) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(spot, 0), 1.0);
                }
                return;
            }
            if (probing++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_PROBING, true);
            }
            if (probing % 12 == 0) {
                BlockState ground = level.getBlockState(spot.below());
                if (!ground.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.05, at.z, 2, 0.08, 0.02, 0.08, 0.02);
                }
            }
            if (probing >= PROBE_TIME) {
                probed(level, spot);
                spot = null;
            }
        }
    }
}
