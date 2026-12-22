package io.github.reiko45.reikosfarming.coralreef;

import io.github.reiko45.reikosfarming.reef.ReefLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A lionfish: striped from nose to tail, with fins like a lady's fans and a row of long spines down its back. It's in no hurry, because
 * nothing on the reef would dream of eating it (see {@link CoralReef}).
 *
 * <ul>
 *   <li>It hangs in the water, hardly moving. When somebody comes close it turns its back on them, spines up ({@link WarnGoal}).</li>
 *   <li>Whoever touches it is stung, and so is whoever hits it with a bare hand: {@value #STING} damage, and poison
 *       ({@code lionfishSting}). Crouch and it lets you by. It doesn't sting whoever has fed it.</li>
 *   <li>Hungry, it spreads its fins wide and drives a small fish into a corner, then swallows it whole ({@link CornerGoal}).</li>
 *   <li>It's very good to eat, once it's cooked, and its spines ({@code lionfishSpineChance}) poison arrows.</li>
 * </ul>
 */
public class LionfishEntity extends ReefFish {
    public static final float STING = 2.0F;
    public static final int POISON_TIME = 100;
    /** How close anyone can come before it puts its spines up, in blocks. */
    public static final double WARY = 3.0;
    /** How long it's had enough for once it has eaten, in ticks. */
    public static final int FULL_TIME = 4800;
    private static final long NEVER = Long.MIN_VALUE;

    private static final EntityDataAccessor<Byte> DATA_ACTION = SynchedEntityData.defineId(LionfishEntity.class, EntityDataSerializers.BYTE);

    /** The kinds there are. */
    public enum Kind implements StringRepresentable {
        /** Red-brown and white. */
        RED,
        /** Near black, with plum-coloured fins. */
        BLACK,
        /** Gold and cream. */
        GOLDEN;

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
            return RED;
        }

        static Kind wild(RandomSource random) {
            int pick = random.nextInt(10);
            return pick < 7 ? RED : pick < 9 ? BLACK : GOLDEN;
        }
    }

    /** What it's doing: nothing in particular, standing its ground with its spines up, or after a fish with its fins out. */
    public enum Action {
        NONE, WARNING, CORNERING
    }

    private long fullUntil = NEVER;
    private int stingIn;
    /** Not saved. */
    private int stings;
    private int catches;

    /** Client side: how far its fins are out. */
    private float spread;
    private float oldSpread;

    public LionfishEntity(EntityType<? extends LionfishEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return AbstractFish.createAttributes().add(Attributes.MAX_HEALTH, 8.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new WarnGoal());
        goalSelector.addGoal(1, new CornerGoal());
        goalSelector.addGoal(2, new PokeAboutGoal(120, 0.035));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, (byte) 0);
    }

    // --- What it is and what it's doing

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

    public Action getAction() {
        return Action.values()[Math.floorMod(entityData.get(DATA_ACTION), Action.values().length)];
    }

    private void setAction(Action action) {
        entityData.set(DATA_ACTION, (byte) action.ordinal());
    }

    /** How far its fins are spread, from 0 to 1. Client side. */
    public float getSpread(float partialTick) {
        return Mth.lerp(partialTick, oldSpread, spread);
    }

    public int stings() {
        return stings;
    }

    public int catches() {
        return catches;
    }

    public boolean isHungry() {
        return fullUntil == NEVER || level().getGameTime() >= fullUntil;
    }

    public void setHungry() {
        fullUntil = NEVER;
    }

    @Override
    protected void eat() {
        super.eat();
        fullUntil = level().getGameTime() + FULL_TIME;
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getRandom()));
        fullUntil = level.getLevel().getGameTime() + level.getRandom().nextInt(FULL_TIME);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Its spines

    /** Whether it would sting {@code one} for touching it. */
    private boolean stings(LivingEntity one) {
        return one != this && one.isAlive() && !(one instanceof WaterAnimal) && !(one instanceof SeaAnimal) && !one.getType().is(ReefLife.STING_PROOF)
                && !(one instanceof Player player && (player.isCreative() || player.isSpectator() || player.isShiftKeyDown() || isTrusting()));
    }

    /** {@code one} has run onto its spines. */
    public void sting(LivingEntity one) {
        if (stingIn > 0 || !CoralReef.lionfishSting()) {
            return;
        }
        stingIn = 30;
        stings++;
        one.hurt(damageSources().thorns(this), STING);
        one.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TIME), this);
        playSound(ReefLife.STINGRAY_STING.get(), 0.8F, 1.3F);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            if (source.getEntity() instanceof Player) {
                setTrusting(false);
            }
            if (source.getDirectEntity() instanceof LivingEntity one && one.getMainHandItem().isEmpty() && stings(one)) {
                sting(one);
            }
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel)) {
            oldSpread = spread;
            spread = Mth.approach(spread, getAction() == Action.NONE ? 0.0F : 1.0F, 0.12F);
            return;
        }
        if (stingIn > 0) {
            stingIn--;
        } else if (isInWater() && (tickCount + getId()) % 4 == 0) {
            for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.12), this::stings)) {
                sting(one);
                break;
            }
        }
    }

    /** It may leave one of its spines, still full of venom. */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (random.nextDouble() < CoralReef.spineChance()) {
            spawnAtLocation(new ItemStack(CoralReef.LIONFISH_SPINE.get()));
        }
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(CoralReef.LIONFISH_BUCKET.get());
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (fullUntil != NEVER) {
            tag.putLong("FullUntil", fullUntil);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fullUntil = tag.contains("FullUntil") ? tag.getLong("FullUntil") : NEVER;
    }

    // --- Goals

    /** Someone's close. It doesn't move off: it tips its spines at them, and waits for them to think better of it. */
    private final class WarnGoal extends Goal {
        @Nullable
        private Player who;

        WarnGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean bothers(@Nullable Player player) {
            return player != null && player.isAlive() && !player.isSpectator() && !player.isShiftKeyDown() && distanceToSqr(player) < WARY * WARY;
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isTrusting()) {
                return false;
            }
            who = level().getNearestPlayer(getX(), getY(), getZ(), WARY, one -> one instanceof Player player && bothers(player));
            return who != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && bothers(who) && !isTrusting();
        }

        @Override
        public void start() {
            setAction(Action.WARNING);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            who = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (who != null) {
                // Its back to them: that's where the spines are.
                face(position().subtract(who.position()), 6.0F);
                setDeltaMovement(getDeltaMovement().scale(0.8));
            }
        }
    }

    /** It comes on slowly with its fins spread like a net, and the little fish has nowhere left to go. */
    private final class CornerGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;

        CornerGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private boolean isPrey(LivingEntity one) {
            return one != LionfishEntity.this && Shores.isWildFish(one) && one.getBbWidth() < 0.8F;
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || !isHungry() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            prey = level().getNearestEntity(level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(7.0, 4.0, 7.0), one -> isPrey(one) && isClearTo(one.position())),
                    TargetingConditions.forNonCombat().ignoreInvisibilityTesting(), LionfishEntity.this, getX(), getY(), getZ());
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return isInWater() && prey != null && prey.isAlive() && prey.isInWater() && ticks < 300 && distanceToSqr(prey) < 144.0;
        }

        @Override
        public void start() {
            ticks = 0;
            setAction(Action.CORNERING);
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
            prey = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (prey == null) {
                return;
            }
            Vec3 at = prey.position();
            double off = position().distanceToSqr(at);
            // Slowly, and then all at once.
            dart(at, off < 2.2 ? 0.34 : 0.1);
            if (off < 6.0 && prey instanceof AbstractFish fish) {
                fish.getNavigation().stop();
                fish.setDeltaMovement(fish.getDeltaMovement().scale(0.7));
            }
            if (off < 0.5) {
                swallow(prey);
            }
        }
    }

    /** It opens its mouth, and {@code prey} isn't there any more. */
    public void swallow(LivingEntity prey) {
        catches++;
        fullUntil = level().getGameTime() + FULL_TIME;
        heal(3.0F);
        playSound(SoundEvents.GENERIC_EAT, 0.5F, 1.4F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.BUBBLE, prey.getX(), prey.getY() + 0.1, prey.getZ(), 8, 0.1, 0.1, 0.1, 0.05);
        }
        prey.discard();
    }
}
