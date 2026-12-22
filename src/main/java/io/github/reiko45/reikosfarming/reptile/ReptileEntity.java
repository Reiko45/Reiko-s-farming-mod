package io.github.reiko45.reikosfarming.reptile;

import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What a lizard and a garden snake have in common: a Rock Pile to live in, a dislike of cats, and cold blood. After a good bask in
 * the sun it's warm, and hunts; till then it only wants a sunny stone. See {@link Reptiles}.
 */
public abstract class ReptileEntity extends Animal implements DenDweller {
    /** How long a bask lasts, at the least, in ticks (up to half as long again). */
    public static final int BASK_TIME = 300;
    /** How long it stays warm after one, in ticks. */
    public static final long WARM_TIME = 6000L;
    /** How near something scary comes before it bolts. */
    public static final float FLEE_RANGE = 6.0F;
    /** How long it keeps under the stones after a fright, in ticks. */
    public static final int HIDE_TIME = 160;

    private static final EntityDataAccessor<Boolean> DATA_BASKING = SynchedEntityData.defineId(ReptileEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ReptileEntity.class, EntityDataSerializers.INT);

    @Nullable
    private BlockPos den;
    /** The game time it's warm till. */
    private long warmUntil;
    private int homeCheck;
    /** Client side: how settled down it is to bask, 0 to 1. */
    private float bask;
    private float baskO;

    protected ReptileEntity(EntityType<? extends ReptileEntity> type, Level level) {
        super(type, level);
    }

    /** What it eats from your hand. */
    protected abstract TagKey<Item> food();

    /** What it hunts, as goals 7 and 8. */
    protected abstract void registerHunting();

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EnterDenGoal<>(this, this::isThreatened, this::den, () -> 1.7, () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(2, new PanicGoal(this, 1.7));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, FLEE_RANGE, 1.3, 1.7, this::isScary));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.0, stack -> stack.is(food()), false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, () -> !PondTurtles.fineDay(level()), this::den, () -> 1.15, () -> 0L));
        registerHunting();
        goalSelector.addGoal(9, new BaskGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BASKING, false);
        builder.define(DATA_KIND, 0);
    }

    protected int kindId() {
        return entityData.get(DATA_KIND);
    }

    protected void setKindId(int id) {
        entityData.set(DATA_KIND, id);
    }

    // --- Its Rock Pile

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
        if (den != null) {
            restrictTo(den, 14);
        } else {
            clearRestriction();
        }
    }

    /** Its Rock Pile, if it has one. */
    @Nullable
    public RockPileBlockEntity pile() {
        return den() instanceof RockPileBlockEntity pile ? pile : null;
    }

    // --- Warmth

    /** Whether it has basked lately, and is warm enough to hunt. */
    public boolean isWarm() {
        return level().getGameTime() < warmUntil;
    }

    /** It has had its bask. */
    public void warmUp() {
        warmUntil = level().getGameTime() + WARM_TIME;
    }

    /** Whether it's lying in the sun. Works on the client too. */
    public boolean isBasking() {
        return entityData.get(DATA_BASKING);
    }

    /** Client side: how settled down it is to bask, 0 to 1. */
    public float getBask(float partialTick) {
        return Mth.lerp(partialTick, baskO, bask);
    }

    // --- Fear

    /** Whether {@code entity} frightens it: a cat, ferret, fox, owl or the like, or a player who doesn't tread softly. */
    public boolean isScary(LivingEntity entity) {
        if (entity == this || !entity.isAlive()) {
            return false;
        }
        return entity instanceof Player player ? Dens.isFrightening(player, this, food(), 2.5) : entity.getType().is(Reptiles.THREATS);
    }

    public boolean isThreatened() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLEE_RANGE, 3.0, FLEE_RANGE), this::isScary).isEmpty();
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            baskO = bask;
            bask = Mth.approach(bask, isBasking() ? 1.0F : 0.0F, 0.08F);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // Homeless, it looks for a Rock Pile with room now and then.
        if (--homeCheck <= 0 && level() instanceof ServerLevel level) {
            homeCheck = 60 + random.nextInt(40);
            if (den() == null) {
                Reptiles.pilesNear(level, blockPosition(), Reptiles.PILE_SEARCH).stream().filter(pile -> pile.hasRoomFor(getType())).findFirst()
                        .ifPresent(pile -> pile.settle(this));
            }
        }
    }

    /** Light as they are, falls don't hurt them. */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canTrample(BlockState state, BlockPos pos, float fallDistance) {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(food());
    }

    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        tag.putLong("WarmUntil", warmUntil);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setDenPos(NbtUtils.readBlockPos(tag, "Den").orElse(null));
        warmUntil = tag.getLong("WarmUntil");
    }

    // --- Basking

    /** Cold, on a fine day, it finds a sunny stone (its own Rock Pile for choice), lies down on it and soaks up the warmth. */
    private final class BaskGoal extends Goal {
        @Nullable
        private Vec3 spot;
        private int ticks;
        private int basked;
        private int length;
        private int cooldown;

        BaskGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 20;
            if (isWarm() || isInLove() || !onGround() || !PondTurtles.fineDay(level()) || !(level() instanceof ServerLevel level)) {
                return false;
            }
            spot = Reptiles.findBaskingSpot(level, blockPosition(), Reptiles.BASK_SEARCH);
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && !isWarm() && ticks < 400 && !isInLove() && Reptiles.baskingSpot(level(), BlockPos.containing(spot)) != null;
        }

        @Override
        public void start() {
            ticks = 0;
            basked = 0;
            length = BASK_TIME + random.nextInt(BASK_TIME / 2);
            if (spot != null) {
                // Each has its own place on the stone, so two don't lie in one another.
                double angle = (getId() % 5) * Mth.TWO_PI / 5.0;
                spot = spot.add(Math.cos(angle) * 0.2, 0.0, Math.sin(angle) * 0.2);
            }
            walk();
        }

        @Override
        public void stop() {
            spot = null;
            entityData.set(DATA_BASKING, false);
            getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void walk() {
            if (spot != null) {
                getNavigation().moveTo(getNavigation().createPath(BlockPos.containing(spot), 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (spot == null) {
                return;
            }
            double away = Mth.square(getX() - spot.x) + Mth.square(getZ() - spot.z);
            if (basked == 0 && !(Math.abs(getY() - spot.y) < 0.3 && away < 0.35 || getNavigation().isDone() && away < 1.4 && Math.abs(getY() - spot.y) < 1.1)) {
                ticks++;
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    walk();
                }
                return;
            }
            if (basked++ == 0) {
                getNavigation().stop();
                moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
                entityData.set(DATA_BASKING, true);
            }
            if (basked >= length) {
                warmUp();
            }
        }
    }
}
