package io.github.reiko45.reikosfarming.reptile;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.disease.Affliction;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A lizard: quick as anything once it's warm. It runs up walls, snaps the bugs off crops, does push-ups on its favourite stone,
 * and leaves its tail behind for whatever grabs it. Which kind it is depends on where it's from. See {@link Reptiles}.
 */
public class LizardEntity extends ReptileEntity {
    /** How long it takes to grow a new tail, in ticks: a day. */
    public static final int TAIL_TIME = 24000;
    /** How long a dash without its tail lasts, in ticks. */
    public static final int DASH_TIME = 80;

    private static final EntityDataAccessor<Boolean> DATA_TAIL = SynchedEntityData.defineId(LizardEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_CLIMBING = SynchedEntityData.defineId(LizardEntity.class, EntityDataSerializers.BOOLEAN);

    /** The kinds of lizard. */
    public enum Kind {
        /** A fence lizard: grey-brown and rough, with a blue belly. */
        FENCE("fence_lizard"),
        /** A green anole of the warm, wet woods, with a pink throat fan. */
        ANOLE("green_anole"),
        /** A five-lined skink: black, with pale stripes and a bright blue tail. */
        SKINK("blue_tailed_skink"),
        /** A collared lizard of the deserts: turquoise and gold, with a double black collar. */
        COLLARED("collared_lizard");

        private final String name;

        Kind(String name) {
            this.name = name;
        }

        public String getSerializedName() {
            return name;
        }

        public static Kind byId(int id) {
            Kind[] kinds = values();
            return id >= 0 && id < kinds.length ? kinds[id] : FENCE;
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.name.equals(name)) {
                    return kind;
                }
            }
            return FENCE;
        }

        /** The kind that lives in {@code biome}. */
        public static Kind wild(Holder<Biome> biome, RandomSource random) {
            if (biome.is(Reptiles.COLLARED_LIZARD_BIOMES)) {
                return COLLARED;
            }
            if (biome.is(Reptiles.ANOLE_BIOMES)) {
                return ANOLE;
            }
            return random.nextInt(3) == 0 ? SKINK : FENCE;
        }
    }

    /** Ticks till its new tail has grown, while it has none. */
    private int tailTime;
    private long mealDay = Long.MIN_VALUE;
    private int mealsToday;

    public LizardEntity(EntityType<? extends LizardEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerHunting() {
        goalSelector.addGoal(7, new HuntBugsGoal());
    }

    @Override
    protected TagKey<Item> food() {
        return Reptiles.LIZARD_FOOD;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TAIL, true);
        builder.define(DATA_CLIMBING, false);
    }

    public Kind getKind() {
        return Kind.byId(kindId());
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    // --- Its tail

    /** Whether it has its tail. Works on the client too. */
    public boolean hasTail() {
        return entityData.get(DATA_TAIL);
    }

    /** Sets how long till its new tail has grown, in ticks. */
    public void setTailTime(int ticks) {
        tailTime = ticks;
    }

    /** It drops its tail, which wriggles while the lizard runs for it: whatever had hold of it has only the tail. */
    public void dropTail(@Nullable LivingEntity grabber) {
        if (!hasTail() || !(level() instanceof ServerLevel level)) {
            return;
        }
        entityData.set(DATA_TAIL, false);
        tailTime = TAIL_TIME;
        level.sendParticles(ParticleTypes.POOF, getX(), getY() + 0.1, getZ(), 5, 0.1, 0.05, 0.1, 0.02);
        playSound(Reptiles.SCUTTLE.get(), 0.8F, 1.3F);
        addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, DASH_TIME, 1, false, false));
        if (grabber instanceof Mob mob && mob.getTarget() == this) {
            mob.setTarget(null);
        }
    }

    /** Grabbed by something, it drops its tail and takes hardly any harm; without one it has to take its chance. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean grabbed = !level().isClientSide() && hasTail() && !isBaby() && source.getEntity() instanceof LivingEntity && !isInvulnerableTo(source);
        boolean hurt = super.hurt(source, grabbed ? Math.min(amount, 1.0F) : amount);
        if (hurt && grabbed) {
            dropTail((LivingEntity) source.getEntity());
        }
        return hurt;
    }

    // --- Up walls

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    /** Whether it's running up a wall. Works on the client too. */
    public boolean isClimbing() {
        return entityData.get(DATA_CLIMBING);
    }

    @Override
    public boolean onClimbable() {
        return isClimbing();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            entityData.set(DATA_CLIMBING, horizontalCollision);
        }
    }

    // --- Bugs

    /** How many more crops it'll clear of pests today. */
    public int mealsLeft() {
        return Reptiles.lizardAppetite() - (mealDay == Badgers.dayOf(level()) ? mealsToday : 0);
    }

    /** It snaps the bugs off the crop at {@code crop}, and the crop's well again. */
    public void eatBugsOff(ServerLevel level, BlockPos crop) {
        CropDiseases.forget(level, crop);
        level.sendParticles(ParticleTypes.POOF, crop.getX() + 0.5, crop.getY() + 0.25, crop.getZ() + 0.5, 3, 0.2, 0.1, 0.2, 0.0);
        playSound(Reptiles.SNAP.get(), 0.8F, getVoicePitch());
        long day = Badgers.dayOf(level);
        mealsToday = mealDay == day ? mealsToday + 1 : 1;
        mealDay = day;
        heal(1.0F);
        RockPileBlockEntity pile = pile();
        if (pile != null) {
            pile.recordBugs();
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!hasTail() && --tailTime <= 0) {
            entityData.set(DATA_TAIL, true);
        }
    }

    // --- Breeding and spawning

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        LizardEntity young = Reptiles.LIZARD.get().create(level);
        if (young != null) {
            young.setKind(otherParent instanceof LizardEntity other && random.nextBoolean() ? other.getKind() : getKind());
        }
        return young;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getBiome(blockPosition()), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBasking() ? null : Reptiles.SCUTTLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return Reptiles.LIZARD_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Reptiles.LIZARD_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.02F, 2.0F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putBoolean("Tail", hasTail());
        tag.putInt("TailTime", tailTime);
        if (mealDay != Long.MIN_VALUE) {
            tag.putLong("MealDay", mealDay);
            tag.putInt("Meals", mealsToday);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        entityData.set(DATA_TAIL, !tag.contains("Tail") || tag.getBoolean("Tail"));
        tailTime = tag.getInt("TailTime");
        mealDay = tag.contains("MealDay") ? tag.getLong("MealDay") : Long.MIN_VALUE;
        mealsToday = tag.getInt("Meals");
    }

    // --- Hunting

    /** Warm, on a fine day, it runs to the nearest crop with bugs on it within {@code lizardRadius} blocks of home and snaps them up. */
    private final class HuntBugsGoal extends Goal {
        /** How long it leaves a crop it couldn't get to, in ticks. */
        private static final int IGNORE_TIME = 600;

        private final Map<Long, Long> ignored = new HashMap<>();
        @Nullable
        private BlockPos crop;
        private int ticks;
        private int nextLook;
        private boolean done;

        HuntBugsGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 20 + random.nextInt(20);
            if (isBaby() || !isWarm() || isInLove() || mealsLeft() <= 0 || !PondTurtles.fineDay(level()) || !CropDiseases.enabled()
                    || !(level() instanceof ServerLevel level)) {
                return false;
            }
            crop = nearestBuggyCrop(level);
            return crop != null;
        }

        @Nullable
        private BlockPos nearestBuggyCrop(ServerLevel level) {
            long now = level.getGameTime();
            ignored.values().removeIf(until -> until < now);
            int radius = Reptiles.lizardRadius();
            BlockPos home = pile() != null ? getDenPos() : null;
            Vec3 centre = Vec3.atBottomCenterOf(home != null ? home : blockPosition());
            return CropDiseases.afflictedIn(level, AABB.ofSize(centre, 2.0 * radius + 1.0, 7.0, 2.0 * radius + 1.0), Affliction.PESTS).stream()
                    .filter(pos -> !ignored.containsKey(pos.asLong()))
                    .filter(pos -> Vec3.atBottomCenterOf(pos).distanceToSqr(centre.x, pos.getY(), centre.z) <= (double) radius * radius)
                    .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(position()))).orElse(null);
        }

        @Override
        public boolean canContinueToUse() {
            return !done && crop != null && !isInLove();
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            walk();
        }

        @Override
        public void stop() {
            crop = null;
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (crop != null) {
                getNavigation().moveTo(getNavigation().createPath(crop, 0), 1.3);
            }
        }

        @Override
        public void tick() {
            if (crop == null || !(level() instanceof ServerLevel level) || CropDiseases.getAffliction(level, crop) != Affliction.PESTS) {
                done = true;
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(crop);
            getLookControl().setLookAt(at.x, at.y + 0.4, at.z);
            double away = Mth.square(getX() - at.x) + Mth.square(getZ() - at.z);
            if (away < 1.0 && Math.abs(getY() - at.y) < 1.2 || getNavigation().isDone() && away < 2.6 && ticks > 5) {
                eatBugsOff(level, crop);
                done = true;
            } else if (ticks > 240) {
                ignored.put(crop.asLong(), level.getGameTime() + IGNORE_TIME);
                done = true;
            } else if (ticks % 10 == 0 || getNavigation().isDone()) {
                walk();
            }
        }
    }
}
