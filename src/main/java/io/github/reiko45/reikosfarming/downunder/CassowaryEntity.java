package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.gamefence.FenceLeapGoal;
import io.github.reiko45.reikosfarming.ratite.BroodingRatiteEntity;
import io.github.reiko45.reikosfarming.ratite.Ratites;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;

/**
 * A cassowary: a shaggy black bird as tall as you are, with a blue neck, a horn helmet and a dagger on each foot. See
 * {@link DownUnder}.
 *
 * <ul>
 *   <li>It keeps its distance and expects you to keep yours. Come within {@value #WARN_RANGE} blocks and it booms at you; if you stay,
 *       it kicks. Backing off, crouching or holding out fruit is enough to keep the peace, and one that's been given some doesn't mind
 *       you for the rest of the day.</li>
 *   <li>It swallows fruit whole, and where the stones come out again a tree may grow: there's manure thrown in.</li>
 *   <li>Its great green eggs are the father's to sit on, as a rhea's are ({@link BroodingRatiteEntity}), and the striped chicks follow
 *       him about.</li>
 * </ul>
 */
public class CassowaryEntity extends BroodingRatiteEntity {
    public static final double WARN_RANGE = 5.0;
    /** How long it warns someone before it kicks, in ticks. */
    public static final int WARN_TIME = 60;
    /** How long a bit of fruit keeps it sweet, in ticks. */
    public static final int CALM_TIME = 24000;
    /** How long it is before a fruit's stones come out again, in ticks. */
    public static final int SEED_TIME = 1200;
    public static final int SEED_RADIUS = 3;
    private static final int KICK_REST = 100;

    private static final List<String> KINDS = List.of("southern", "dwarf", "northern");
    private static final EntityDimensions CHICK_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.6F).withEyeHeight(0.5F);
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(CassowaryEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_WARNING = SynchedEntityData.defineId(CassowaryEntity.class, EntityDataSerializers.BOOLEAN);
    private static final byte KICK_EVENT = 61;

    /** The game time till which it minds nobody. */
    private long calmUntil = Long.MIN_VALUE;
    /** The fruit in it, and ticks till its stones come out. */
    private ItemStack swallowed = ItemStack.EMPTY;
    private int seedIn;
    private int planted;
    /** Client side. */
    private int kickedAgo = 100;
    private float boom;
    private float boomO;

    public CassowaryEntity(EntityType<? extends CassowaryEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.4)
                .add(Attributes.FOLLOW_RANGE, 20.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BroodGoal());
        goalSelector.addGoal(2, new KickGoal());
        goalSelector.addGoal(3, new FenceLeapGoal(this, this::fenceLeaper, () -> null));
        goalSelector.addGoal(4, new WarnGoal());
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, 0);
        builder.define(DATA_WARNING, false);
    }

    // ---- its kind

    /** The names of its kinds, as saved and in their textures' names: southern (two wattles), dwarf (none) and northern (one). */
    public static List<String> kinds() {
        return KINDS;
    }

    public int getKind() {
        return Mth.clamp(entityData.get(DATA_KIND), 0, KINDS.size() - 1);
    }

    public void setKind(int kind) {
        entityData.set(DATA_KIND, Mth.clamp(kind, 0, KINDS.size() - 1));
    }

    public String kindName() {
        return KINDS.get(getKind());
    }

    // ---- its temper

    /** Whether it's booming at somebody, to keep off. Works on the client too. */
    public boolean isWarning() {
        return entityData.get(DATA_WARNING);
    }

    /** Whether it minds nobody, having been given something to eat. */
    public boolean isCalm() {
        return level().getGameTime() < calmUntil;
    }

    public void calmFor(int ticks) {
        calmUntil = level().getGameTime() + ticks;
        setTarget(null);
    }

    /** Whether {@code player} is too close for its liking. */
    public boolean isBotheredBy(Player player) {
        return !isBaby() && !isCalm() && !isBrooding() && !isLeashed() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) && player.isAlive()
                && !player.isCrouching() && distanceToSqr(player) < WARN_RANGE * WARN_RANGE && !isFood(player.getMainHandItem())
                && !isFood(player.getOffhandItem());
    }

    /** It leaps at {@code target} and kicks with both feet, and that's that. */
    public void kick(LivingEntity target) {
        level().broadcastEntityEvent(this, KICK_EVENT);
        playSound(DownUnder.CASSOWARY_KICK.get(), 1.0F, getVoicePitch());
        doHurtTarget(target);
        setTarget(null);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive() && !level().isClientSide() && !isBaby() && !isBrooding() && source.getEntity() instanceof LivingEntity attacker
                && canAttack(attacker) && (DownUnder.cassowariesKick() || !(attacker instanceof Player))) {
            calmUntil = Long.MIN_VALUE;
            setTarget(attacker);
        }
        return hurt;
    }

    // ---- fruit

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(DownUnder.CASSOWARY_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack) && !isBaby()) {
            ItemStack fruit = stack.copyWithCount(1);
            boolean wasCalm = isCalm();
            InteractionResult result = super.mobInteract(player, hand);
            if (!result.consumesAction() && !wasCalm) {
                // Not in the mood for more, but it'll take one to be going on with.
                if (!level().isClientSide()) {
                    usePlayerItem(player, hand, stack);
                    playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.8F);
                }
                result = InteractionResult.sidedSuccess(level().isClientSide());
            }
            if (result.consumesAction() && !level().isClientSide()) {
                swallow(fruit);
                calmFor(CALM_TIME);
                setPersistenceRequired();
            }
            return result;
        }
        return super.mobInteract(player, hand);
    }

    /** It swallows {@code fruit}, stones and all. */
    public void swallow(ItemStack fruit) {
        swallowed = fruit;
        seedIn = SEED_TIME;
    }

    /** What's in it, on the way to being planted. */
    public ItemStack swallowed() {
        return swallowed;
    }

    /** How many saplings have come up behind it. Not saved. */
    public int planted() {
        return planted;
    }

    /** The stones of the fruit it had come out again, in a heap of manure; with {@code chance}, there's a tree in it. Returns where, or null. */
    @Nullable
    public BlockPos plantSeed(ServerLevel level, double chance) {
        Block sapling = Squirrels.sproutOf(swallowed);
        swallowed = ItemStack.EMPTY;
        if (sapling == null || random.nextDouble() >= chance) {
            spawnAtLocation(Composting.MANURE.get());
            return null;
        }
        BlockPos spot = Squirrels.plantNear(level, blockPosition(), sapling, SEED_RADIUS, random);
        if (spot == null) {
            spawnAtLocation(Composting.MANURE.get());
        } else {
            planted++;
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.4, spot.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
        }
        return spot;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            kickedAgo++;
            boomO = boom;
            boom = Mth.approach(boom, isWarning() ? 1.0F : 0.0F, 0.1F);
        } else if (seedIn > 0 && --seedIn == 0 && level() instanceof ServerLevel level) {
            plantSeed(level, DownUnder.cassowarySeedChance());
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == KICK_EVENT) {
            kickedAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Client side: how far through a kick it is, 0 to 1 and back. */
    public float getKick(float partialTick) {
        float time = (kickedAgo + partialTick) / 12.0F;
        return time < 1.0F ? Mth.sin(time * Mth.PI) : 0.0F;
    }

    /** Client side: how far down its head is, booming, 0 to 1. */
    public float getBoom(float partialTick) {
        return Mth.lerp(partialTick, boomO, boom);
    }

    // ---- the big bird

    @Override
    protected int nextEggTime(RandomSource random) {
        int time = Ratites.giantEggTime();
        return time + random.nextInt(time + 1);
    }

    @Override
    protected ItemStack egg() {
        return new ItemStack(DownUnder.CASSOWARY_EGG.get());
    }

    @Override
    protected ItemStack feathers(int count) {
        return new ItemStack(DownUnder.CASSOWARY_PLUME.get(), count);
    }

    @Override
    protected SoundEvent getHissSound() {
        return DownUnder.CASSOWARY_HISS.get();
    }

    @Nullable
    @Override
    protected CassowaryEntity chick(ServerLevel level) {
        CassowaryEntity chick = DownUnder.CASSOWARY.get().create(level);
        if (chick != null) {
            chick.setKind(getKind());
        }
        return chick;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob partner) {
        CassowaryEntity chick = chick(level);
        if (chick != null) {
            chick.setHen(random.nextBoolean());
            if (random.nextBoolean() && partner instanceof CassowaryEntity other) {
                chick.setKind(other.getKind());
            }
        }
        return chick;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? CHICK_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData spawnGroupData) {
        int roll = level.getRandom().nextInt(10);
        setKind(roll < 6 ? 0 : roll < 8 ? 1 : 2);
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        if (isBaby()) {
            return DownUnder.CASSOWARY_CHICK.get();
        }
        return random.nextInt(3) == 0 ? DownUnder.CASSOWARY_BOOM.get() : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? DownUnder.CASSOWARY_CHICK_HURT.get() : DownUnder.CASSOWARY_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? DownUnder.CASSOWARY_CHICK_HURT.get() : DownUnder.CASSOWARY_HURT.get();
    }

    /** The chicks have clips of their own, so theirs aren't played higher, as other young animals' are. */
    @Override
    public float getVoicePitch() {
        return (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", kindName());
        if (calmUntil != Long.MIN_VALUE) {
            tag.putLong("CalmUntil", calmUntil);
        }
        if (!swallowed.isEmpty()) {
            tag.put("Swallowed", swallowed.save(registryAccess()));
            tag.putInt("SeedIn", seedIn);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Math.max(0, KINDS.indexOf(tag.getString("Kind"))));
        calmUntil = tag.contains("CalmUntil") ? tag.getLong("CalmUntil") : Long.MIN_VALUE;
        swallowed = tag.contains("Swallowed") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Swallowed")) : ItemStack.EMPTY;
        seedIn = tag.getInt("SeedIn");
    }

    // ---- goals

    /** Someone's too close: it lowers its head and booms at them, and if they stay where they are, it goes for them. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player intruder;
        private int ticks;
        private int nextLook;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || --nextLook > 0) {
                return false;
            }
            nextLook = 5;
            intruder = level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(WARN_RANGE, 2.0, WARN_RANGE),
                            player -> isBotheredBy(player) && hasLineOfSight(player)).stream()
                    .min(Comparator.comparingDouble(CassowaryEntity.this::distanceToSqr)).orElse(null);
            return intruder != null;
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && getTarget() == null && (isBotheredBy(intruder) || ticks < 20 && !isCalm());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            getNavigation().stop();
            entityData.set(DATA_WARNING, true);
        }

        @Override
        public void stop() {
            intruder = null;
            entityData.set(DATA_WARNING, false);
            nextLook = ticks >= WARN_TIME ? 40 : 10;
        }

        @Override
        public void tick() {
            if (intruder == null) {
                return;
            }
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            if (ticks % 30 == 0) {
                playSound(DownUnder.CASSOWARY_BOOM.get(), 1.5F, getVoicePitch());
            }
            if (++ticks >= WARN_TIME) {
                if (DownUnder.cassowariesKick() && canAttack(intruder)) {
                    setTarget(intruder);
                }
                intruder = null;
            }
        }
    }

    /** It runs at whoever it's after, and kicks them, once. */
    private final class KickGoal extends Goal {
        private int ticks;
        private int rest;

        KickGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (rest > 0) {
                rest--;
            }
            return target != null && target.isAlive() && rest <= 0 && !isBrooding();
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = getTarget();
            return target != null && target.isAlive() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target) && !isCalm() && ticks < 120
                    && distanceToSqr(target) < 14.0 * 14.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void stop() {
            setTarget(null);
            rest = KICK_REST / 2; // canUse is only asked every other tick
            getNavigation().stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (isWithinMeleeAttackRange(target)) {
                kick(target);
            } else if (ticks % 5 == 0) {
                getNavigation().moveTo(target, 1.9);
            }
            ticks++;
        }
    }
}
