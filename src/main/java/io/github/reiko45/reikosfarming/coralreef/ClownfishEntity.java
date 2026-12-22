package io.github.reiko45.reikosfarming.coralreef;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A clownfish: orange and white, no longer than your finger, and afraid of nobody so long as it's at home in its
 * {@link SeaAnemoneBlock sea anemone} (see {@link CoralReef}).
 *
 * <ul>
 *   <li>One without an anemone looks for one. Up to {@value SeaAnemoneBlock#ROOM} live in each, and whoever has been there longest is
 *       the biggest: she's the mother of the family, the next one down is the father, and the little ones wait their turn. If she's gone,
 *       they all move up, and the father turns into the next mother.</li>
 *   <li>They dive in among the stings when there's danger ({@link HideGoal}), and sleep there at night ({@link SleepGoal}).</li>
 *   <li>The mother and the father rush out at anyone who comes too close to their anemone, and bump their mask ({@link ScoldGoal}). It
 *       doesn't hurt. They leave you be once you've fed them.</li>
 *   <li>When both of them have been fed, there are eggs, and {@value #BROOD_TIME} ticks later, young.</li>
 * </ul>
 */
public class ClownfishEntity extends ReefFish {
    /** How far from home they go, in blocks. */
    public static final double RANGE = 4.0;
    /** How far off one looks for an anemone to live in, in blocks. */
    public static final int SEARCH = 24;
    /** How close to their home anyone can come before they've had enough, in blocks. */
    public static final double SCOLD_RANGE = 3.5;
    /** How long the eggs take, and how long the mother rests after, in ticks. */
    public static final int BROOD_TIME = 1200;
    public static final int BROOD_REST = 6000;
    /** How long a meal counts for, in ticks: the other one has to be fed before it's up. */
    public static final int FED_TIME = 1200;
    private static final float[] SIZES = {1.3F, 1.0F, 0.75F, 0.65F};
    /** Whoever has been there longest first. */
    public static final Comparator<ClownfishEntity> SENIORITY = Comparator.comparingLong((ClownfishEntity fish) -> fish.since).thenComparingInt(ClownfishEntity::getId);

    private static final EntityDataAccessor<Byte> DATA_RANK = SynchedEntityData.defineId(ClownfishEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> DATA_NESTLED = SynchedEntityData.defineId(ClownfishEntity.class, EntityDataSerializers.BOOLEAN);

    /** The kinds there are. */
    public enum Kind implements StringRepresentable {
        /** Orange, with three white bands. */
        ORANGE,
        /** Black, with the same white bands. */
        BLACK,
        /** Dark red, with a single band behind its eye. */
        TOMATO,
        /** Pink, with a white stripe down its back. */
        PINK;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return ORANGE;
        }

        static Kind wild(RandomSource random) {
            int pick = random.nextInt(10);
            return pick < 5 ? ORANGE : pick < 7 ? TOMATO : pick < 9 ? PINK : BLACK;
        }
    }

    @Nullable
    private BlockPos home;
    /** The game time it moved in at. */
    private long since;
    /** Ticks till her eggs hatch, and till there can be more. */
    private int brood;
    private int rest;
    /** Not saved. */
    private int scoldIn;
    private int scoldings;

    public ClownfishEntity(EntityType<? extends ClownfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 3.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new HideGoal());
        goalSelector.addGoal(1, new DartOffGoal());
        goalSelector.addGoal(2, new ScoldGoal());
        goalSelector.addGoal(3, new SleepGoal());
        // Up and down and in and out: it's never still for long, and never far.
        goalSelector.addGoal(4, new PokeAboutGoal(12, 0.11) {
            @Override
            protected Vec3 pick() {
                if (home == null) {
                    return super.pick();
                }
                double angle = random.nextDouble() * Math.TAU;
                double out = 0.5 + random.nextDouble() * (getRank() < 2 ? 1.6 : 1.0);
                return middle().add(Math.cos(angle) * out, 0.2 + random.nextDouble() * 1.3, Math.sin(angle) * out);
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RANK, (byte) 1);
        builder.define(DATA_NESTLED, false);
    }

    // --- What it is

    public Kind getKind() {
        return Kind.values()[Math.floorMod(kindId(), Kind.values().length)];
    }

    public void setKind(Kind kind) {
        setKindId(kind.ordinal());
    }

    @Override
    protected String kindName() {
        return getKind().getSerializedName();
    }

    @Override
    protected void setKindName(String name) {
        setKind(Kind.byName(name));
    }

    /** Where it comes in its family: 0 for the mother, 1 for the father, and then the young. */
    public int getRank() {
        return entityData.get(DATA_RANK);
    }

    public void setRank(int rank) {
        entityData.set(DATA_RANK, (byte) rank);
        AttributeInstance scale = getAttribute(Attributes.SCALE);
        if (scale != null) {
            scale.setBaseValue(SIZES[Math.clamp(rank, 0, SIZES.length - 1)]);
        }
    }

    /** Whether it's down among the tentacles. Works on the client too. */
    public boolean isNestled() {
        return entityData.get(DATA_NESTLED);
    }

    private void setNestled(boolean nestled) {
        entityData.set(DATA_NESTLED, nestled);
    }

    public int scoldings() {
        return scoldings;
    }

    // --- Home and family

    /** Where the anemone it lives in is, or null. */
    @Nullable
    public BlockPos getHome() {
        return home;
    }

    /** It lives at {@code home} from now on. */
    public void setHome(@Nullable BlockPos home) {
        this.home = home == null ? null : home.immutable();
        since = level().getGameTime();
        if (home == null) {
            setNestled(false);
        }
    }

    /** The middle of its anemone. */
    private Vec3 middle() {
        return home == null ? position() : Vec3.atBottomCenterOf(home).add(0.0, 0.45, 0.0);
    }

    private boolean isHomeOpen() {
        return home != null && SeaAnemoneBlock.isOpen(level().getBlockState(home));
    }

    /** It moves into the nearest anemone with room. Returns whether there was one. */
    public boolean lookForHome(ServerLevel level) {
        for (BlockPos at : Shores.blocksNear(level, CoralReef.ANEMONE_POI.getKey(), blockPosition(), SEARCH)) {
            if (SeaAnemoneBlock.isOpen(level.getBlockState(at)) && SeaAnemoneBlock.residents(level, at).size() < SeaAnemoneBlock.ROOM) {
                setHome(at);
                return true;
            }
        }
        return false;
    }

    /** It takes its place in the family; and if she's the mother, and she and the father have both been fed, there'll be eggs. */
    public void takeStock(ServerLevel level) {
        if (home != null && level.isLoaded(home) && !isHomeOpen()) {
            setHome(null);
        }
        if (home == null) {
            lookForHome(level);
        }
        if (home == null || !level.isLoaded(home)) {
            return;
        }
        List<ClownfishEntity> family = SeaAnemoneBlock.residents(level, home);
        int rank = family.indexOf(this);
        if (rank >= 0 && rank != getRank()) {
            setRank(rank);
        }
        if (rank == 0 && family.size() > 1 && brood <= 0 && rest <= 0 && wasFedWithin(FED_TIME) && family.get(1).wasFedWithin(FED_TIME)) {
            forgetMeal();
            family.get(1).forgetMeal();
            brood = BROOD_TIME;
            level.sendParticles(ParticleTypes.HEART, middle().x, middle().y + 0.5, middle().z, 5, 0.4, 0.2, 0.4, 0.0);
        }
    }

    /** Whether there are eggs under its anemone. */
    public boolean hasEggs() {
        return brood > 0;
    }

    public void hatchSoon() {
        brood = Math.min(brood, 1);
    }

    /** The eggs hatch: two or three little ones, that move in if there's room, and look for an anemone of their own if there isn't. */
    public void hatch(ServerLevel level) {
        brood = 0;
        rest = BROOD_REST;
        List<ClownfishEntity> family = home == null ? List.of(this) : SeaAnemoneBlock.residents(level, home);
        Kind other = family.size() > 1 ? family.get(1).getKind() : getKind();
        int young = 2 + random.nextInt(2);
        for (int i = 0; i < young; i++) {
            ClownfishEntity little = CoralReef.CLOWNFISH.get().create(level);
            if (little != null) {
                Vec3 at = middle();
                little.setKind(random.nextBoolean() ? getKind() : other);
                little.setRank(3);
                little.setPersistenceRequired();
                little.moveTo(at.x + (random.nextDouble() - 0.5) * 0.4, at.y + 0.1, at.z + (random.nextDouble() - 0.5) * 0.4, random.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(little);
                little.lookForHome(level);
            }
        }
        level.sendParticles(ParticleTypes.BUBBLE, middle().x, middle().y, middle().z, 12, 0.3, 0.2, 0.3, 0.03);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (scoldIn > 0) {
            scoldIn--;
        }
        if (rest > 0) {
            rest--;
        }
        if (brood > 0 && --brood == 0) {
            hatch(level);
        }
        if ((tickCount + getId()) % 40 == 0) {
            takeStock(level);
        }
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    /** One with a home doesn't go away. */
    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || home != null;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return home == null && super.removeWhenFarAway(distance);
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CoralReef.CLOWNFISH_BUCKET.get());
    }

    /** They really do pop and grunt at each other. */
    @Override
    protected SoundEvent getAmbientSound() {
        return CoralReef.CLOWNFISH_POP.get();
    }

    @Override
    protected float getSoundVolume() {
        return 0.4F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putByte("Rank", (byte) getRank());
        tag.putInt("Brood", brood);
        tag.putInt("Rest", rest);
        if (home != null) {
            tag.put("Home", NbtUtils.writeBlockPos(home));
            tag.putLong("Since", since);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setRank(tag.contains("Rank") ? tag.getByte("Rank") : 1);
        brood = tag.getInt("Brood");
        rest = tag.getInt("Rest");
        home = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        since = tag.getLong("Since");
    }

    // --- Goals

    /** Down it goes, into the middle of the anemone, and stays there as long as {@link #wants}. */
    private abstract class NestleGoal extends Goal {
        NestleGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        protected abstract boolean wants();

        @Override
        public boolean canUse() {
            return isInWater() && isHomeOpen() && wants();
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && isHomeOpen() && wants();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            // Each has a place of its own in it.
            double angle = getRank() * Math.PI / 2.0 + 0.6;
            Vec3 bed = middle().add(Math.cos(angle) * 0.22, 0.02, Math.sin(angle) * 0.22);
            dart(bed, 0.3);
            if (position().distanceToSqr(bed) < 0.06) {
                setNestled(true);
                setDeltaMovement(getDeltaMovement().scale(0.6));
            }
        }

        @Override
        public void stop() {
            setNestled(false);
        }
    }

    /** Someone hurt it, or something with teeth is about: it dives into its anemone, and doesn't come out till it's gone. */
    private final class HideGoal extends NestleGoal {
        private int ticks;

        private boolean isFrightening(LivingEntity one) {
            return one instanceof Enemy || one instanceof LionfishEntity;
        }

        @Override
        protected boolean wants() {
            if (getLastHurtByMob() != null && tickCount - getLastHurtByMobTimestamp() < 160) {
                return true;
            }
            return ticks > 0 && --ticks > 0;
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 10 < 2 && !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(5.0), one -> one.isAlive() && isFrightening(one)).isEmpty()) {
                ticks = 60;
            }
            return super.canUse();
        }
    }

    /** Night: it sleeps where nothing can get at it. */
    private final class SleepGoal extends NestleGoal {
        @Override
        protected boolean wants() {
            return level().isNight();
        }
    }

    /** Somebody's too close to home: out it comes, straight at their mask, bumps it, and goes back. */
    private final class ScoldGoal extends Goal {
        @Nullable
        private Player who;
        private int ticks;
        private boolean bumped;

        ScoldGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isTooClose(@Nullable Player player) {
            return player != null && player.isAlive() && !player.isSpectator() && player.isInWater() && player.getEyePosition().distanceToSqr(middle()) < SCOLD_RANGE * SCOLD_RANGE;
        }

        @Override
        public boolean canUse() {
            if (getRank() > 1 || isTrusting() || scoldIn > 0 || !isInWater() || !isHomeOpen()) {
                return false;
            }
            who = level().getNearestPlayer(getX(), getY(), getZ(), SCOLD_RANGE + RANGE, one -> one instanceof Player player && isTooClose(player));
            return who != null;
        }

        @Override
        public boolean canContinueToUse() {
            return who != null && who.isAlive() && ticks < 60 && !bumped && isInWater() && !isTrusting();
        }

        @Override
        public void start() {
            ticks = 0;
            bumped = false;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (who == null) {
                return;
            }
            Vec3 mask = who.getEyePosition().add(who.getViewVector(1.0F).scale(0.35)).subtract(0.0, getBbHeight() / 2.0, 0.0);
            dart(mask, 0.3);
            if (position().distanceToSqr(mask) < 0.2 || getBoundingBox().intersects(who.getBoundingBox())) {
                bump(who);
                bumped = true;
            }
        }

        @Override
        public void stop() {
            scoldIn = 50 + random.nextInt(60);
            who = null;
        }
    }

    /** It bumps {@code who} on the nose, and bounces off. */
    public void bump(LivingEntity who) {
        scoldings++;
        playSound(CoralReef.CLOWNFISH_POP.get(), 1.0F, 0.8F + random.nextFloat() * 0.2F);
        Vec3 off = position().subtract(who.getEyePosition());
        off = off.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 1.0, 0.0) : off.normalize();
        setDeltaMovement(off.scale(0.3));
        who.push(-off.x * 0.06, 0.0, -off.z * 0.06);
        who.hurtMarked = true;
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, getX(), getY() + 0.1, getZ(), 3, 0.05, 0.05, 0.05, 0.0);
        }
    }
}
