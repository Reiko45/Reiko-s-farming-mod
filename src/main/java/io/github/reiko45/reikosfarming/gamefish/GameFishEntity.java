package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import io.github.reiko45.reikosfarming.mixin.FishingHookAccessor;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.BehaviorUtils;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A freshwater game fish: a bass, a pike, a perch or a walleye. They farm like carp and trout, and there's more to them for anyone with a
 * rod:
 *
 * <ul>
 *   <li>Each has a weight of its own ({@link FishSize}), and is as big as it weighs: a real whopper can be seen from the bank. It keeps it
 *       in a bucket, and fry take after their parents.</li>
 *   <li>One that sees a bobber in the water may well go for it ({@link #keenness}), and then it's that fish that's caught, whatever it
 *       weighs. Big old ones are the wary ones.</li>
 *   <li>They mind people less than other fish do, and don't mind anybody who's sneaking.</li>
 *   <li>Every kind has its haunts ({@link #likes}).</li>
 * </ul>
 */
public abstract class GameFishEntity extends FarmFishEntity {
    /** What it's up to, as far as anyone can see. */
    public enum Mood {
        CALM,
        /** A perch with its fin up. */
        BRISTLING,
        /** A pike drawn up like a spring. */
        COILED,
        /** A bass in the air. */
        LEAPING;

        private static final Mood[] VALUES = values();
    }

    /** How near someone has to come for it to swim off, unless they're sneaking. */
    public static final float SHY = 4.5F;
    /** How near it comes to a bobber to nose at it, and how near it has to be to be on the hook. */
    private static final double NOSE = 1.1;
    private static final double ON_HOOK = 4.0;
    /** How long it is before it looks at a bobber again: at one it has thought better of, and after one that bit back. */
    private static final int THOUGHT_BETTER = 300;
    private static final int STUNG = 900;
    private static final byte GAPE = 72;
    private static final int GAPE_TICKS = 12;

    private static final EntityDataAccessor<Byte> DATA_MOOD = SynchedEntityData.defineId(GameFishEntity.class, EntityDataSerializers.BYTE);

    /** What it weighs, or will once it's grown; 0 until it's known. */
    private float weight;
    /** Ticks until it takes any notice of a bobber again. */
    private int wary;
    /** Ticks it stays where it has got to. */
    private int resting;
    /** The bobber it's after, and whether it has taken it. */
    @Nullable
    private FishingHook lure;
    private boolean bitten;
    private int gape;
    private int gapeO;

    protected GameFishEntity(EntityType<? extends GameFishEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOOD, (byte) 0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        // It keeps its school, and does the rest its own way.
        goalSelector.removeAllGoals(goal -> goal instanceof AvoidEntityGoal || goal instanceof RandomStrollGoal);
        Predicate<LivingEntity> alarming = player -> EntitySelector.NO_SPECTATORS.test(player) && !player.isCrouching();
        goalSelector.addGoal(1, new LureGoal());
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, SHY, 1.5, 1.3, alarming));
        goalSelector.addGoal(6, new HauntGoal());
    }

    // --- What sets the kinds apart

    /** What it is once it's caught. */
    public abstract Item asFish();

    /** How likely it is to go for a bobber it sees, now, from 0 to 1. */
    protected abstract double keenness();

    /** How much it would like to be at {@code pos}, in the water: the more, the better. */
    protected abstract double likes(BlockPos pos);

    /** How long it stays where it likes it, in ticks. */
    protected int stay(RandomSource random) {
        return 20 + random.nextInt(60);
    }

    /** One that's after a bobber leaves its school to it. */
    @Override
    public void pathToLeader() {
        if (lure == null) {
            super.pathToLeader();
        }
    }

    // --- Its weight

    @Nullable
    public FishSize size() {
        return FishSize.of(asFish());
    }

    /** What it weighs, in kilograms; what it's going to weigh, for a fry. */
    public float getWeight() {
        return weight;
    }

    public void setWeight(float weight) {
        this.weight = weight;
        resize();
    }

    /** Whether it's one worth hanging on a wall. */
    public boolean isTrophy() {
        FishSize size = size();
        return size != null && !isFry() && size.isTrophy(weight);
    }

    private void resize() {
        FishSize size = size();
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null && !level().isClientSide()) {
            scale.setBaseValue(isFry() || size == null || weight <= 0.0F ? 1.0 : size.scale(weight));
        }
    }

    @Override
    public void setFry(boolean fry) {
        super.setFry(fry);
        resize();
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData group) {
        FishSize size = size();
        if (weight <= 0.0F && size != null) {
            setWeight(size.roll(random, 0.0F));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, group);
    }

    /** Fry take after their parents, more or less: big ones have big ones. */
    @Override
    public void passOn(FarmFishEntity fry, FarmFishEntity mate, RandomSource random) {
        FishSize size = size();
        if (size != null && fry instanceof GameFishEntity young && mate instanceof GameFishEntity other) {
            young.setWeight(size.roll(random, 0.0F) * 0.65F + (weight + other.weight) * 0.5F * 0.35F);
        }
    }

    // --- Its mood

    public Mood getMood() {
        return Mood.VALUES[Mth.clamp(entityData.get(DATA_MOOD), 0, Mood.VALUES.length - 1)];
    }

    protected void setMood(Mood mood) {
        entityData.set(DATA_MOOD, (byte) mood.ordinal());
    }

    /** Opens its mouth wide, for a moment. */
    public void gape() {
        if (!level().isClientSide()) {
            level().broadcastEntityEvent(this, GAPE);
        }
        gape = GAPE_TICKS;
    }

    /** How far its mouth is open, from 0 to 1. */
    public float getGape(float partialTick) {
        float open = Mth.lerp(partialTick, gapeO, gape) / GAPE_TICKS;
        // Open in a snap, and shut slowly.
        return open <= 0.0F ? 0.0F : Math.min(1.0F, open * 1.5F) * Math.min(1.0F, (1.0F - open) * 5.0F + 0.2F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == GAPE) {
            gape = GAPE_TICKS;
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public void aiStep() {
        gapeO = gape;
        if (gape > 0) {
            gape--;
        }
        if (!level().isClientSide()) {
            wary = Math.max(0, wary - 1);
            resting = Math.max(0, resting - 1);
        }
        super.aiStep();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        wary = Math.max(wary, THOUGHT_BETTER);
        resting = 0;
        return super.hurt(source, amount);
    }

    /** How deep it is under the top of the water, in blocks. */
    protected double depth() {
        return SeaAnimal.surfaceOver(level(), blockPosition()) - getY();
    }

    /** Whether it's as good as night down there. */
    protected boolean isDim() {
        return level().isNight() || level().isRaining() || level().isThundering();
    }

    /** Sunrise or sunset, when everything in the water feeds. */
    protected static boolean isFeedingTime(Level level) {
        long time = level.getDayTime() % 24000L;
        return time >= 22300L || time < 1800L || time >= 11000L && time < 13800L;
    }

    /** Swims a little towards {@code spot}, without looking for a way there: it's close by. */
    protected void nudge(Vec3 spot, double speed) {
        Vec3 way = spot.subtract(position());
        double far = way.length();
        if (far > 0.05) {
            setDeltaMovement(getDeltaMovement().add(way.scale(Math.min(speed, far * 0.2) / far)));
        }
    }

    protected void face(Vec3 spot) {
        float turn = (float) (Mth.atan2(spot.z - getZ(), spot.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        setYRot(Mth.approachDegrees(getYRot(), turn, 25.0F));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    // --- On the hook

    /** The bobber it's after, if any. */
    @Nullable
    public FishingHook getLure() {
        return lure;
    }

    /** Whether it has {@code hook} in its mouth. */
    public boolean isOn(FishingHook hook) {
        return lure == hook && bitten && isAlive() && distanceToSqr(hook) <= ON_HOOK * ON_HOOK;
    }

    /** Takes {@code hook} in its mouth: the bobber goes under, and there's a moment to reel it in. */
    public void take(FishingHook hook) {
        lure = hook;
        bitten = true;
        gape();
        FishingHookAccessor line = (FishingHookAccessor) hook;
        line.reikosfarming$setTimeUntilLured(0);
        line.reikosfarming$setTimeUntilHooked(1);
    }

    /** Whether it could be after a bobber now at all. */
    public boolean takesLures() {
        return !isFry() && wary <= 0 && isInWater() && GameFish.lureRange() > 0;
    }

    /** The chance it goes for a bobber it has seen. The bigger it is, the more of them it has seen before. */
    public double chanceOfABite() {
        FishSize size = size();
        double old = size == null ? 0.0 : Mth.clamp((weight / size.typical() - 1.0) / 4.0, 0.0, 1.0);
        return Mth.clamp(keenness() * (1.0 - 0.5 * old), 0.0, 1.0);
    }

    /** Whether {@code hook} lies in the water with nothing on it. A bobber sits right on top of the water, so it's the block it's in that counts. */
    private static boolean isFloating(FishingHook hook) {
        return hook.isAlive() && hook.getHookedIn() == null && hook.getPlayerOwner() != null
                && (hook.level().getFluidState(hook.blockPosition()).is(FluidTags.WATER) || hook.level().getFluidState(BlockPos.containing(hook.getX(), hook.getY() - 0.3, hook.getZ())).is(FluidTags.WATER));
    }

    /** It has seen a bobber: it swims up, noses at it, and takes it. */
    private class LureGoal extends Goal {
        private int look;
        private int nosing;
        private int patience;
        private boolean held;

        LureGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!takesLures() || --look > 0) {
                return false;
            }
            look = 5 + random.nextInt(5);
            double range = GameFish.lureRange();
            FishingHook nearest = level().getEntitiesOfClass(FishingHook.class, getBoundingBox().inflate(range), GameFishEntity::isFloating).stream()
                    .filter(hook -> distanceToSqr(hook) <= range * range && isFree(hook))
                    .min(Comparator.comparingDouble(GameFishEntity.this::distanceToSqr)).orElse(null);
            if (nearest == null) {
                return false;
            }
            if (random.nextDouble() >= chanceOfABite()) {
                wary = THOUGHT_BETTER;
                return false;
            }
            lure = nearest;
            return true;
        }

        /** Whether nothing's on {@code hook}, nor after it. */
        private boolean isFree(FishingHook hook) {
            return ((FishingHookAccessor) hook).reikosfarming$nibble() <= 0
                    && level().getEntitiesOfClass(GameFishEntity.class, hook.getBoundingBox().inflate(GameFish.lureRange() + 2.0), fish -> fish.lure == hook).isEmpty();
        }

        @Override
        public void start() {
            bitten = false;
            held = false;
            nosing = 12 + random.nextInt(24);
            patience = 260;
        }

        @Override
        public boolean canContinueToUse() {
            return lure != null && isFloating(lure) && isInWater() && --patience > 0 && !(held && ((FishingHookAccessor) lure).reikosfarming$nibble() <= 0);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            FishingHookAccessor line = (FishingHookAccessor) lure;
            Vec3 under = lure.position().add(0.0, -0.25 - getBbHeight() * 0.5, 0.0);
            double far = position().distanceTo(under);
            face(lure.position());
            if (bitten) {
                getNavigation().stop();
                nudge(under, 0.05);
                held |= line.reikosfarming$nibble() > 0;
                return;
            }
            // It's this one's bobber: nothing nobody can see is going to take it first.
            if (line.reikosfarming$nibble() <= 0) {
                line.reikosfarming$setTimeUntilHooked(0);
                line.reikosfarming$setTimeUntilLured(Math.max(80, line.reikosfarming$timeUntilLured()));
            }
            if (far > NOSE + getBbWidth() * 0.5) {
                if (patience % 5 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(under.x, under.y, under.z, far > 3.0 ? 1.2 : 0.9);
                }
                if (far < 3.0) {
                    nudge(under, 0.02);
                }
                return;
            }
            getNavigation().stop();
            nudge(under, 0.015);
            if (--nosing % 9 == 0 && level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.FISHING, lure.getX(), SeaAnimal.surfaceOver(server, blockPosition()), lure.getZ(), 4, 0.2, 0.0, 0.2, 0.0);
            }
            if (nosing <= 0) {
                patience = 60;
                take(lure);
            }
        }

        @Override
        public void stop() {
            wary = bitten ? STUNG : THOUGHT_BETTER;
            lure = null;
            bitten = false;
            getNavigation().stop();
        }
    }

    // --- Where it lives

    /** It goes to wherever it likes best of a few places near by, and stays there a while. */
    private class HauntGoal extends Goal {
        HauntGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return resting <= 0 && isInWater() && canRandomSwim() && random.nextInt(reducedTickDelay(20)) == 0;
        }

        @Override
        public void start() {
            Vec3 best = null;
            double most = -1.0E9;
            for (int tries = 0; tries < 12; tries++) {
                Vec3 spot = BehaviorUtils.getRandomSwimmablePos(GameFishEntity.this, 9, 5);
                if (spot == null) {
                    continue;
                }
                double liked = likes(BlockPos.containing(spot)) + random.nextDouble() * 0.6;
                if (liked > most) {
                    most = liked;
                    best = spot;
                }
            }
            // It doesn't leave a good place for a worse one.
            if (best != null && most + 0.3 >= likes(blockPosition())) {
                getNavigation().moveTo(best.x, best.y, best.z, 1.0);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return !getNavigation().isDone();
        }

        @Override
        public void stop() {
            resting = stay(random);
        }
    }

    // --- Buckets and saving

    @Override
    public void saveToBucketTag(ItemStack stack) {
        super.saveToBucketTag(stack);
        CustomData.update(DataComponents.BUCKET_ENTITY_DATA, stack, tag -> tag.putFloat("Weight", weight));
    }

    @Override
    public void loadFromBucketTag(CompoundTag tag) {
        super.loadFromBucketTag(tag);
        if (tag.getFloat("Weight") > 0.0F) {
            setWeight(tag.getFloat("Weight"));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Weight", weight);
        tag.putInt("Wary", wary);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.getFloat("Weight") > 0.0F) {
            setWeight(tag.getFloat("Weight"));
        }
        wary = tag.getInt("Wary");
    }

    // --- Sounds: a fish's

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SALMON_AMBIENT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SALMON_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SALMON_HURT;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.SALMON_FLOP;
    }
}
