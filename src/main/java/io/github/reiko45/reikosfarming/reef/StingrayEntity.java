package io.github.reiko45.reikosfarming.reef;

import io.github.reiko45.reikosfarming.arctic.ArcticLife;
import io.github.reiko45.reikosfarming.sealife.SeaAnimal;
import io.github.reiko45.reikosfarming.sealife.SeaBaitEntity;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A stingray: a flat round fish that ripples along just over the bottom (see {@link ReefLife}).
 *
 * <ul>
 *   <li>It settles on the sand and shuffles down into it till there's nothing to see but its eyes ({@link BuryGoal}). Tread on it and it
 *       stings ({@code stingraysSting}); shuffle your own feet (sneak), and it's off before you get there.</li>
 *   <li>It digs shellfish out of the sand, and turns up shells as it does ({@link DigGoal}).</li>
 *   <li>Now and then it sheds its spine for a new one ({@code stingraySpineChance}): there's still poison in it.</li>
 *   <li>One that's been fed by hand comes and glides round you in the water.</li>
 * </ul>
 */
public class StingrayEntity extends SeaAnimal {
    /** How long it lies buried (and up to twice as long again), and how long it swims about before it'd like to, in ticks. */
    public static final int BURIED_TIME = 900;
    public static final int SWIM_TIME = 600;
    /** How long it digs, in ticks. */
    public static final int DIG_TIME = 70;
    /** What its sting does. */
    public static final float STING = 3.0F;
    public static final int POISON_TIME = 100;
    private static final long DAY = 24000L;

    /** A kind of stingray. */
    public enum Kind {
        /** Plain sandy brown. */
        BROWN,
        /** Yellow-green with bright blue spots: a ray of the coral reef. */
        BLUE_SPOTTED,
        /** Ringed all over like a leopard. */
        LEOPARD;

        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public static Kind byName(String name) {
            for (Kind kind : values()) {
                if (kind.getSerializedName().equals(name)) {
                    return kind;
                }
            }
            return BROWN;
        }

        static Kind wild(Holder<Biome> biome, RandomSource random) {
            int pick = random.nextInt(10);
            return biome.is(ReefLife.WARM_WATERS) ? pick < 6 ? BLUE_SPOTTED : LEOPARD : pick < 8 ? BROWN : LEOPARD;
        }
    }

    /** What it's doing. */
    public enum Action {
        NONE, BURIED, DIGGING
    }

    private static final EntityDataAccessor<Byte> DATA_KIND = SynchedEntityData.defineId(StingrayEntity.class, EntityDataSerializers.BYTE);

    private int swumFor;
    private int stingIn;
    /** The day it last thought about shedding its spine. */
    private long spineDay = -1L;
    /** Not saved. */
    private int stings;
    private int digs;

    /** Client side: how far it has shuffled down into the sand. */
    private float buried;
    private float oldBuried;

    public StingrayEntity(EntityType<? extends StingrayEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.1)
                .add(Attributes.FOLLOW_RANGE, 16.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FleeGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.2));
        goalSelector.addGoal(2, new DigGoal());
        goalSelector.addGoal(3, new BuryGoal());
        goalSelector.addGoal(4, new CruiseGoal(10) {
            @Nullable
            @Override
            protected Vec3 pick() {
                Player friend = isTrusting() ? level().getNearestPlayer(StingrayEntity.this, 14.0) : null;
                if (friend != null && friend.isInWater()) {
                    // Round and round whoever feeds it.
                    double angle = Math.atan2(getZ() - friend.getZ(), getX() - friend.getX()) + 0.9;
                    Vec3 round = friend.position().add(Math.cos(angle) * 2.4, 0.4, Math.sin(angle) * 2.4);
                    if (isRoomy(round) && isClearTo(round)) {
                        return round;
                    }
                }
                Vec3 spot = pickSpot(getYRot(), 60.0F, 3.0, 10.0);
                return spot == null ? null : overFloor(spot, 0.6 + random.nextDouble());
            }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_KIND, (byte) 0);
    }

    /** The spot {@code up} blocks over the bottom under {@code spot}. */
    private Vec3 overFloor(Vec3 spot, double up) {
        BlockPos at = BlockPos.containing(spot);
        int deep = waterUnder(level(), at, 48);
        return deep == 0 ? spot : new Vec3(spot.x, Math.min(at.getY() - deep + 1.0 + up, Math.max(spot.y, at.getY())), spot.z);
    }

    // --- What it is and what it's doing

    public Kind getKind() {
        int kind = entityData.get(DATA_KIND);
        return kind >= 0 && kind < Kind.values().length ? Kind.values()[kind] : Kind.BROWN;
    }

    public void setKind(Kind kind) {
        entityData.set(DATA_KIND, (byte) kind.ordinal());
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    public boolean isBuried() {
        return getAction() == Action.BURIED;
    }

    /** How far it's down in the sand, from 0 to 1. Client side. */
    public float getBuried(float partialTick) {
        return Mth.lerp(partialTick, oldBuried, buried);
    }

    public int stings() {
        return stings;
    }

    public int digs() {
        return digs;
    }

    /** It settles down as soon as it's over sand. */
    public void setTired() {
        swumFor = SWIM_TIME * 2;
    }

    @Override
    protected float turnRate() {
        return 7.0F;
    }

    @Override
    protected int hungerTime() {
        return 3600;
    }

    @Override
    protected int shallowest() {
        return 1;
    }

    @Override
    protected int deepest() {
        return 40;
    }

    @Override
    public boolean eats(SeaBaitEntity.Kind kind) {
        return false;
    }

    private boolean isOverSand() {
        return isSand(blockPosition().below()) || isSand(blockPosition());
    }

    private boolean isSand(BlockPos pos) {
        return level().getBlockState(pos).is(ReefLife.STINGRAY_DIGS);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            oldBuried = buried;
            buried = Mth.approach(buried, isBuried() ? 1.0F : 0.0F, 0.05F);
            return;
        }
        if (stingIn > 0) {
            stingIn--;
        }
        swumFor = isBuried() ? 0 : swumFor + 1;
        if (isBuried()) {
            for (LivingEntity one : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(-0.1, 0.1, -0.1), this::treadsOnIt)) {
                treadOn(one);
                break;
            }
        }
        if (tickCount % 100 == 0) {
            long day = level().getDayTime() / DAY;
            if (spineDay < 0L) {
                spineDay = day;
            } else if (spineDay != day) {
                spineDay = day;
                newDay();
            }
        }
    }

    /** Another day: it may shed its spine. Returns whether it did. */
    public boolean newDay() {
        if (isBaby() || random.nextDouble() >= ReefLife.spineChance()) {
            return false;
        }
        spawnAtLocation(new ItemStack(ReefLife.STINGRAY_SPINE.get()));
        return true;
    }

    // --- The sting

    private boolean treadsOnIt(LivingEntity one) {
        return one != this && one.isAlive() && !(one instanceof WaterAnimal) && !(one instanceof SeaAnimal) && !one.getType().is(ReefLife.STING_PROOF)
                && !(one instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    /** {@code one} has trodden on it. It's up and away; and unless they were shuffling along, or it knows them, they're stung. */
    public void treadOn(LivingEntity one) {
        boolean careful = one.isShiftKeyDown() || one instanceof Player && isTrusting();
        setAction(Action.NONE);
        cloudOfSand(20);
        Vec3 off = position().subtract(one.position()).multiply(1.0, 0.0, 1.0);
        off = off.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0.0F, getYRot()) : off.normalize();
        setDeltaMovement(off.x * 0.45, 0.2, off.z * 0.45);
        hasImpulse = true;
        if (!careful && stingIn <= 0 && ReefLife.stingraysSting()) {
            stingIn = 40;
            stings++;
            one.hurt(damageSources().mobAttack(this), STING);
            one.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_TIME), this);
            playSound(ReefLife.STINGRAY_STING.get(), 1.0F, 1.0F);
        }
    }

    private void cloudOfSand(int count) {
        if (level() instanceof ServerLevel level) {
            BlockState sand = level.getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()));
            if (!sand.isAir() && sand.getFluidState().isEmpty()) {
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sand), getX(), getY() + 0.15, getZ(), count, 0.45, 0.08, 0.45, 0.03);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide()) {
            setAction(Action.NONE);
            if (source.getEntity() instanceof Player) {
                setTrusting(false);
            }
        }
        return hurt;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ReefLife.STINGRAY_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry() && getHealth() >= getMaxHealth()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            fed();
            heal(3.0F);
            setTrusting(true);
            setAction(Action.NONE);
            playSound(ReefLife.STINGRAY_CRUNCH.get(), 0.8F, 1.0F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        StingrayEntity pup = ReefLife.STINGRAY.get().create(level);
        if (pup != null) {
            pup.setKind(otherParent instanceof StingrayEntity other && random.nextBoolean() ? other.getKind() : getKind());
            pup.setTrusting(true);
        }
        return pup;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setKind(Kind.wild(level.getBiome(blockPosition()), level.getRandom()));
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Digging

    /** It has crunched up what it dug out; sometimes there's something in the hole it has made. */
    public List<ItemStack> digUp(ServerLevel level) {
        digs++;
        fed();
        heal(2.0F);
        playSound(ReefLife.STINGRAY_CRUNCH.get(), 0.8F, 1.0F);
        cloudOfSand(24);
        List<ItemStack> found = ArcticLife.forage(level, this, ReefLife.STINGRAY_DIG_LOOT);
        for (ItemStack stack : found) {
            ItemEntity item = spawnAtLocation(stack, 0.2F);
            if (item != null) {
                item.setExtendedLifetime();
            }
        }
        return found;
    }

    // --- Sounds

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Kind", getKind().getSerializedName());
        tag.putLong("SpineDay", spineDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setKind(Kind.byName(tag.getString("Kind")));
        spineDay = tag.contains("SpineDay") ? tag.getLong("SpineDay") : -1L;
    }

    // --- Goals

    /** Down to the bottom under it, if that's sand. Returns whether it's there. */
    private boolean settle(Vec3 place) {
        Vec3 to = place.subtract(position());
        if (to.horizontalDistanceSqr() < 0.3 && to.y > -0.12) {
            setDeltaMovement(getDeltaMovement().multiply(0.5, 0.0, 0.5).add(0.0, -0.02, 0.0));
            return true;
        }
        swimTo(place, 0.7);
        return false;
    }

    @Nullable
    private Vec3 sandNear() {
        for (int tries = 0; tries < 8; tries++) {
            Vec3 spot = tries == 0 ? position() : pickSpot(getYRot(), 120.0F, 1.0, 6.0);
            if (spot != null) {
                Vec3 floor = overFloor(spot, 0.02);
                if (isSand(BlockPos.containing(floor.x, floor.y - 0.5, floor.z)) && isClearTo(floor.add(0.0, 0.1, 0.0))) {
                    return floor;
                }
            }
        }
        return null;
    }

    /** Tired, it settles on the sand, throws it up over its back with its wings, and lies there with only its eyes out. */
    private final class BuryGoal extends Goal {
        @Nullable
        private Vec3 place;
        private int ticks;
        private int down;
        private int time;

        BuryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || isInLove() || isComing() || swumFor < SWIM_TIME || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            place = sandNear();
            return place != null;
        }

        @Override
        public boolean canContinueToUse() {
            return place != null && isInWater() && !isInLove() && !isComing() && down < time && (down > 0 ? isBuried() && isOverSand() : ticks < 200);
        }

        @Override
        public void start() {
            ticks = 0;
            down = 0;
            time = BURIED_TIME + random.nextInt(BURIED_TIME * 2);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (place != null && settle(place)) {
                if (down++ == 0) {
                    setAction(Action.BURIED);
                    playSound(SoundEvents.SAND_PLACE, 0.6F, 0.8F);
                }
                if (down < 24 && down % 4 == 0) {
                    cloudOfSand(10);
                }
            }
        }

        @Override
        public void stop() {
            if (isBuried()) {
                setAction(Action.NONE);
                cloudOfSand(16);
            }
            swumFor = 0;
        }
    }

    /** Hungry, it flaps the sand away under it, and crunches what it finds there. */
    private final class DigGoal extends Goal {
        @Nullable
        private Vec3 place;
        private int ticks;
        private int dug;

        DigGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isInWater() || isBaby() || isInLove() || isComing() || !isHungry() || isBuried() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            place = sandNear();
            return place != null;
        }

        @Override
        public boolean canContinueToUse() {
            return place != null && isInWater() && dug < DIG_TIME && ticks < 300 && !isComing();
        }

        @Override
        public void start() {
            ticks = 0;
            dug = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (place == null || !settle(place)) {
                return;
            }
            if (dug++ == 0) {
                setAction(Action.DIGGING);
            }
            if (dug % 5 == 0) {
                cloudOfSand(8);
            }
            if (dug == DIG_TIME && level() instanceof ServerLevel level) {
                digUp(level);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.DIGGING) {
                setAction(Action.NONE);
            }
        }
    }
}
