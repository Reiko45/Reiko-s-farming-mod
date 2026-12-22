package io.github.reiko45.reikosfarming.crag;

import io.github.reiko45.reikosfarming.elk.KeepWithHerdGoal;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What bighorn sheep, mountain goats and vicuñas have in common: herds at home in the mountains. See {@link CragAnimals}.
 *
 * <ul>
 *   <li>They spring from ledge to ledge, up to {@value LedgeLeapGoal#HIGHEST} blocks at a bound ({@link LedgeLeapGoal}), and come
 *       down a cliff in drops that would hurt anything else. (Vicuñas keep their feet on the ground: {@link #leapsLedges()}.)</li>
 *   <li>Wild ones are wary ({@value #SHY_DISTANCE} blocks, crouching half that). When one takes fright they all bolt, and always
 *       for higher ground.</li>
 *   <li>Fed by hand they're won over now and then ({@code mountainTameChance}); only trusting ones breed, and their young are born
 *       trusting.</li>
 * </ul>
 */
public abstract class CragAnimal extends Animal {
    /** How far off a wild one notices someone coming. */
    public static final float SHY_DISTANCE = 9.0F;
    /** How far off they see a hunter: one that shows itself, and one that's creeping up on them. */
    public static final double SEES_HUNTER = 9.0;
    public static final double SEES_STALKER = 3.5;
    /** How far a fright spreads through the herd. */
    public static final double HERD_ALARM = 18.0;
    /** How long a bolt lasts, in ticks. */
    public static final int BOLT_TIME = 120;
    /** How far down it'll step off a ledge. */
    public static final int DROP = 8;

    private static final byte WON_OVER = 7;
    private static final byte STILL_WARY = 6;
    private static final EntityDataAccessor<Integer> DATA_COAT = SynchedEntityData.defineId(CragAnimal.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_LEAPING = SynchedEntityData.defineId(CragAnimal.class, EntityDataSerializers.BOOLEAN);

    private boolean tame;
    private long boltUntil;
    @Nullable
    private Vec3 boltFrom;
    /** How many leaps it has landed. Not saved. */
    private int leaps;

    protected CragAnimal(EntityType<? extends CragAnimal> type, Level level) {
        super(type, level);
    }

    protected static AttributeSupplier.Builder baseAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.SAFE_FALL_DISTANCE, 14.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24);
    }

    /** The names of its coats, the first the usual one. */
    public abstract List<String> coatNames();

    /** The coat of one met in the wild. */
    protected abstract int wildCoat(RandomSource random);

    /** Adds its own goals, at priority 6: between being tempted and following its mother. */
    protected abstract void addOwnGoals(GoalSelector goals);

    protected abstract SoundEvent leapSound();

    /** Whether it's one that springs from ledge to ledge. */
    protected boolean leapsLedges() {
        return true;
    }

    @Override
    protected final void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new LedgeLeapGoal(this));
        goalSelector.addGoal(2, new BoltGoal());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, SHY_DISTANCE, 1.3, 1.7, this::scares));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
        addOwnGoals(goalSelector);
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new KeepWithHerdGoal<>(this, CragAnimal.class, 1.0));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COAT, 0);
        builder.define(DATA_LEAPING, false);
    }

    public int getCoat() {
        int coat = entityData.get(DATA_COAT);
        return coat >= 0 && coat < coatNames().size() ? coat : 0;
    }

    public void setCoat(int coat) {
        entityData.set(DATA_COAT, coat);
    }

    public String coatName() {
        return coatNames().get(getCoat());
    }

    /** Whether it's in the air on its way up to a ledge. Works on the client too. */
    public boolean isLeaping() {
        return entityData.get(DATA_LEAPING);
    }

    void setLeaping(boolean leaping) {
        entityData.set(DATA_LEAPING, leaping);
    }

    void countLeap() {
        leaps++;
    }

    public int leaps() {
        return leaps;
    }

    public boolean isTame() {
        return tame;
    }

    public void setTame(boolean tame) {
        this.tame = tame;
    }

    // --- Fear

    /**
     * Whether {@code entity} is something to keep away from: a hunter ({@link CragAnimals#THREATS}; one creeping up isn't seen till
     * it's close), or, for a wild one, a person without food for it in hand.
     */
    public boolean scares(LivingEntity entity) {
        if (!entity.isAlive()) {
            return false;
        }
        double distance = distanceToSqr(entity);
        if (entity instanceof Player player) {
            if (tame || !EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(player) || isFood(player.getMainHandItem()) || isFood(player.getOffhandItem())) {
                return false;
            }
            double shy = player.isCrouching() ? SHY_DISTANCE / 2.0 : SHY_DISTANCE;
            return distance < shy * shy;
        }
        if (!entity.getType().is(CragAnimals.THREATS)) {
            return false;
        }
        double sight = entity instanceof SnowLeopardEntity leopard && leopard.isStalking() ? SEES_STALKER : SEES_HUNTER;
        return distance < sight * sight && !(entity instanceof SnowLeopardEntity sleeper && sleeper.isAsleep());
    }

    /** Hurt, it bolts, and the herd with it. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        Entity attacker = source.getEntity();
        if (hurt && !level().isClientSide() && attacker != null) {
            CragAnimals.alarm(level(), position(), HERD_ALARM, attacker.position());
        }
        return hurt;
    }

    /** Sets it running from {@code from}, and up. */
    public void bolt(Vec3 from) {
        boltFrom = from;
        boltUntil = level().getGameTime() + BOLT_TIME;
    }

    public boolean isBolting() {
        return boltFrom != null && level().getGameTime() < boltUntil;
    }

    /** What it's running from, or null if it isn't. */
    @Nullable
    public Vec3 boltingFrom() {
        return isBolting() ? boltFrom : null;
    }

    /** It thinks nothing of a drop. */
    @Override
    public int getMaxFallDistance() {
        return DROP;
    }

    // --- Winning it over

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!tame && isFood(stack)) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                boolean won = random.nextDouble() < CragAnimals.tameChance();
                if (won) {
                    tame = true;
                    setPersistenceRequired();
                }
                level().broadcastEntityEvent(this, won ? WON_OVER : STILL_WARY);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == WON_OVER || id == STILL_WARY) {
            ParticleOptions particle = id == WON_OVER ? ParticleTypes.HEART : ParticleTypes.SMOKE;
            for (int i = 0; i < 7; i++) {
                level().addParticle(particle, getRandomX(0.8), getRandomY() + 0.4, getRandomZ(0.8), random.nextGaussian() * 0.02,
                        random.nextGaussian() * 0.02, random.nextGaussian() * 0.02);
            }
        } else {
            super.handleEntityEvent(id);
        }
    }

    @Override
    public boolean canFallInLove() {
        return tame && super.canFallInLove();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        if (!(getType().create(level) instanceof CragAnimal young)) {
            return null;
        }
        young.setCoat(otherParent instanceof CragAnimal other && random.nextBoolean() ? other.getCoat() : getCoat());
        young.setTame(true);
        young.born(random);
        return young;
    }

    /** It has just been born, or come into the world: what else there is to decide about it. */
    protected void born(RandomSource random) {
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType,
            @Nullable SpawnGroupData groupData) {
        setCoat(wildCoat(level.getRandom()));
        born(level.getRandom());
        // Out in the wild they're wary; from a spawn egg or the like, tame.
        tame = spawnType != MobSpawnType.NATURAL && spawnType != MobSpawnType.CHUNK_GENERATION;
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.GOAT_STEP, 0.15F, 1.0F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("Coat", coatName());
        tag.putBoolean("Tame", tame);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setCoat(Math.max(0, coatNames().indexOf(tag.getString("Coat"))));
        tame = tag.getBoolean("Tame");
    }

    /** Frightened, it runs for the highest ground it can find away from the danger. */
    private final class BoltGoal extends PanicGoal {
        private static final int TRIES = 8;

        BoltGoal() {
            super(CragAnimal.this, 1.8);
        }

        @Override
        protected boolean shouldPanic() {
            return isBolting() || super.shouldPanic();
        }

        @Override
        protected boolean findRandomPosition() {
            Vec3 from = boltingFrom();
            Vec3 best = null;
            for (int i = 0; from != null && i < TRIES; i++) {
                Vec3 away = DefaultRandomPos.getPosAway(CragAnimal.this, 14, 8, from);
                if (away != null && (best == null || away.y > best.y)) {
                    best = away;
                }
            }
            if (best == null) {
                return super.findRandomPosition();
            }
            posX = best.x;
            posY = best.y;
            posZ = best.z;
            return true;
        }
    }
}
