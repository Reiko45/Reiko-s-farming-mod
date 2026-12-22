package io.github.reiko45.reikosfarming.downunder;

import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.dog.Herding;
import io.github.reiko45.reikosfarming.marsupial.MarsupialEntity;
import io.github.reiko45.reikosfarming.predator.PredatorEntity;
import io.github.reiko45.reikosfarming.predator.Predators;
import io.github.reiko45.reikosfarming.wombat.Wombats;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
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
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A Tasmanian devil: a small black scavenger with a big head, a bigger gape, and a scream that carries for miles. See
 * {@link DownUnder}.
 *
 * <ul>
 *   <li>It sleeps by day, down a wombat's burrow if there's one near, and comes out at night to eat whatever's lying about: meat, fresh
 *       or rotten, and bones, which it crunches up. There's more Bone Meal left of one than you'd get out of it by hand.</li>
 *   <li>It screams: at whatever hurts it, and at foxes, coyotes and the like that come within {@code devilScreamRadius} blocks, who
 *       don't stay to argue.</li>
 *   <li>Give it something sweet, and it goes round like a whirlwind for a while.</li>
 * </ul>
 */
public class TasmanianDevilEntity extends MarsupialEntity implements DenDweller {
    public static final double SHY_DISTANCE = 6.0;
    /** How far it smells meat, in blocks. */
    public static final double SMELL_RANGE = 16.0;
    public static final int EAT_TIME = 40;
    /** How long it whirls for, in ticks. */
    public static final int WHIRL_TIME = 120;
    /** How long it is between one scream and the next, in ticks. */
    public static final int SCREAM_REST = 160;
    public static final int SCREAM_TIME = 30;
    private static final float BITE = 3.0F;

    private static final List<String> COATS = List.of("black", "brown", "plain");
    private static final EntityDimensions JOEY_DIMENSIONS = EntityDimensions.scalable(0.4F, 0.35F).withEyeHeight(0.25F);
    private static final EntityDataAccessor<Boolean> DATA_ASLEEP = SynchedEntityData.defineId(TasmanianDevilEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(TasmanianDevilEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_WHIRL = SynchedEntityData.defineId(TasmanianDevilEntity.class, EntityDataSerializers.INT);
    private static final byte SCREAM_EVENT = 61;

    private int nextScream;
    /** The game time it's hungry again. */
    private long hungryAt;
    /** How many foxes and the like it has sent packing. Not saved. */
    private int seenOff;
    /** Client side: how many ticks ago it screamed, and how far round it has whirled, in degrees. */
    private int screamedAgo = 100;
    private float spin;
    private float spinO;

    public TasmanianDevilEntity(EntityType<? extends TasmanianDevilEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, BITE)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new WhirlGoal());
        goalSelector.addGoal(2, new HopInGoal(1.4));
        goalSelector.addGoal(3, new BoltGoal(1.7));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(6, new EnterDenGoal<>(this, () -> isRestTime() && !isWhirling(), this::nearestBurrow, () -> 1.1, () -> 0L));
        goalSelector.addGoal(7, new SleepRoughGoal());
        goalSelector.addGoal(8, new ScavengeGoal());
        goalSelector.addGoal(9, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ASLEEP, false);
        builder.define(DATA_EATING, false);
        builder.define(DATA_WHIRL, 0);
    }

    // --- What it is

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Most are black with a white bib, some browner; one in six has no white on it at all. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        int roll = random.nextInt(12);
        return roll < 7 ? 0 : roll < 10 ? 1 : 2;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(DownUnder.DEVIL_FOOD);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return isBaby() ? JOEY_DIMENSIONS : super.getDefaultDimensions(pose);
    }

    @Override
    public boolean isRestTime() {
        return level().isDay();
    }

    @Override
    protected double shyDistance() {
        return SHY_DISTANCE;
    }

    /** Whether it's asleep, curled up. Works on the client too. */
    public boolean isAsleep() {
        return entityData.get(DATA_ASLEEP);
    }

    /** Whether it has its head down over something to eat. Works on the client too. */
    public boolean isEating() {
        return entityData.get(DATA_EATING);
    }

    /** It never settles anywhere of its own: any burrow will do. */
    @Nullable
    @Override
    public BlockPos getDenPos() {
        return null;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
    }

    @Nullable
    private DenBlockEntity nearestBurrow() {
        return level() instanceof ServerLevel level && (tickCount + getId()) % 20 < 2
                ? Wombats.burrowsNear(level, blockPosition(), Wombats.BURROW_SEARCH).stream().filter(burrow -> burrow.canAdmit(this)).findFirst().orElse(null)
                : null;
    }

    // --- Its scream

    /** It opens its mouth as wide as it goes, and screams. What preys on livestock within earshot runs for it. */
    public void scream() {
        nextScream = SCREAM_REST;
        level().broadcastEntityEvent(this, SCREAM_EVENT);
        playSound(DownUnder.DEVIL_SCREAM.get(), 1.6F, getVoicePitch());
        for (LivingEntity intruder : intruders()) {
            seenOff++;
            if (intruder instanceof PredatorEntity predator) {
                predator.seeOff(position());
            } else if (intruder instanceof PathfinderMob other) {
                Herding.scare(other, position());
            }
        }
    }

    /** The foxes, coyotes and the like near enough to be screamed at. */
    private List<LivingEntity> intruders() {
        int radius = DownUnder.devilScreamRadius();
        return radius <= 0 ? List.of() : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 4.0, radius),
                entity -> entity != this && entity.isAlive() && entity.getType().is(Predators.LIVESTOCK_PREDATORS)
                        && !(entity instanceof DingoEntity dingo && dingo.isTrusting()));
    }

    /** How many foxes and the like it has sent packing. */
    public int seenOff() {
        return seenOff;
    }

    /** It gives as good as it gets, and is off. */
    @Override
    protected void onHurtBy(LivingEntity attacker) {
        entityData.set(DATA_ASLEEP, false);
        if (!isBaby() && nextScream <= 0) {
            scream();
            if (EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(attacker) && distanceToSqr(attacker) < 6.0) {
                doHurtTarget(attacker);
            }
        }
        super.onHurtBy(attacker);
    }

    // --- Whirling

    public boolean isWhirling() {
        return entityData.get(DATA_WHIRL) > 0;
    }

    public void whirl(int ticks) {
        entityData.set(DATA_WHIRL, ticks);
        entityData.set(DATA_ASLEEP, false);
        calmDown();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(DownUnder.DEVIL_SWEETS) && !isBaby() && !isWhirling()) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                playSound(SoundEvents.GENERIC_EAT, 0.7F, 1.3F);
                whirl(WHIRL_TIME);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (stack.is(Items.BONE) && !isBaby()) {
            if (!level().isClientSide()) {
                usePlayerItem(player, hand, stack);
                crunch(position().add(0.0, 0.2, 0.0));
                if (!isTrusting() && level() instanceof ServerLevel level && random.nextFloat() < TRUST_CHANCE) {
                    winTrust(level, player);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    /** A bone, crunched up at {@code at}: that's Bone Meal. */
    private void crunch(Vec3 at) {
        playSound(DownUnder.DEVIL_CRUNCH.get(), 1.0F, getVoicePitch());
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.BONE)), at.x, at.y + 0.1, at.z, 8, 0.1, 0.1, 0.1, 0.04);
        }
        if (DownUnder.devilBoneMeal() > 0) {
            spawnAtLocation(new ItemStack(Items.BONE_MEAL, DownUnder.devilBoneMeal()));
        }
    }

    // --- Each tick

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        nextScream = Math.max(0, nextScream - 1);
        int whirl = entityData.get(DATA_WHIRL);
        if (whirl > 0) {
            entityData.set(DATA_WHIRL, whirl - 1);
        }
        if (nextScream <= 0 && (tickCount + getId()) % 10 == 0 && !isBaby() && !isAsleep() && !isWhirling() && !intruders().isEmpty()) {
            scream();
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            screamedAgo++;
            spinO = spin;
            if (isWhirling()) {
                spin += 47.0F;
                level().addParticle(ParticleTypes.POOF, getRandomX(0.8), getY() + 0.1, getRandomZ(0.8), 0.0, 0.02, 0.0);
            } else {
                spin = spin % 360.0F;
                spinO = spin;
                spin = Mth.approach(spin, 0.0F, 40.0F);
            }
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SCREAM_EVENT) {
            screamedAgo = 0;
        } else {
            super.handleEntityEvent(id);
        }
    }

    /** Client side: how wide its mouth is open, 0 to 1. */
    public float getGape(float partialTick) {
        float time = screamedAgo + partialTick;
        return time < SCREAM_TIME ? Mth.clamp(Math.min(time / 4.0F, (SCREAM_TIME - time) / 6.0F), 0.0F, 1.0F) : 0.0F;
    }

    /** Client side: how far round it has whirled, in degrees. */
    public float getSpin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : DownUnder.DEVIL_GRUMBLE.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 260;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DownUnder.DEVIL_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DownUnder.DEVIL_HURT.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("HungryAt", hungryAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hungryAt = tag.getLong("HungryAt");
    }

    // --- Goals

    private boolean isAtEase() {
        return !isBolting() && !isInLove() && onGround() && !isInWater() && !isLeashed() && !isPassenger() && !isWhirling();
    }

    /** Full of sugar, it tears about in all directions. */
    private final class WhirlGoal extends Goal {
        WhirlGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isWhirling();
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (getNavigation().isDone()) {
                Vec3 to = DefaultRandomPos.getPos(TasmanianDevilEntity.this, 6, 2);
                if (to != null) {
                    getNavigation().moveTo(to.x, to.y, to.z, 2.2);
                }
            }
        }
    }

    /** By day, with no burrow near, it curls up where it is. */
    private final class SleepRoughGoal extends Goal {
        SleepRoughGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isRestTime() && isAtEase() && random.nextInt(reducedTickDelay(200)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return isRestTime() && isAtEase() && isAsleep();
        }

        @Override
        public void start() {
            getNavigation().stop();
            entityData.set(DATA_ASLEEP, true);
        }

        @Override
        public void stop() {
            entityData.set(DATA_ASLEEP, false);
        }
    }

    /** At night it goes after whatever it smells: meat, rotten or not, and bones. */
    private final class ScavengeGoal extends Goal {
        @Nullable
        private ItemEntity find;
        private int ticks;
        private int eating;
        private int nextLook;

        ScavengeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wants(ItemEntity item) {
            boolean bone = item.getItem().is(Items.BONE);
            return item.isAlive() && !item.hasPickUpDelay() && (bone || isFood(item.getItem()) && level().getGameTime() >= hungryAt);
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0) {
                return false;
            }
            nextLook = 10 + random.nextInt(10);
            if (isBaby() || !isAtEase()) {
                return false;
            }
            find = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SMELL_RANGE, 4.0, SMELL_RANGE), this::wants).stream()
                    .min(Comparator.comparingDouble(TasmanianDevilEntity.this::distanceToSqr)).orElse(null);
            return find != null;
        }

        @Override
        public boolean canContinueToUse() {
            return find != null && find.isAlive() && !isBolting() && !isWhirling() && ticks < 500;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eating = 0;
        }

        @Override
        public void stop() {
            find = null;
            nextLook = ticks >= 500 ? 400 : 10;
            entityData.set(DATA_EATING, false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            if (find == null || !find.isAlive()) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(find, 30.0F, 40.0F);
            if (eating == 0 && !getBoundingBox().inflate(0.6, 0.5, 0.6).intersects(find.getBoundingBox())) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(find, 0), 1.2);
                }
                return;
            }
            if (eating++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_EATING, true);
            }
            if (eating % 10 == 0) {
                playSound(SoundEvents.GENERIC_EAT, 0.5F, 0.8F);
            }
            if (eating < EAT_TIME) {
                return;
            }
            boolean bone = find.getItem().is(Items.BONE);
            if (bone) {
                crunch(find.position());
            } else {
                hungryAt = level().getGameTime() + 1200;
            }
            find.getItem().shrink(1);
            if (find.getItem().isEmpty()) {
                find.discard();
            }
            heal(2.0F);
            // Two of them at one supper is a row waiting to happen.
            if (nextScream <= 0 && !level().getEntitiesOfClass(TasmanianDevilEntity.class, getBoundingBox().inflate(5.0), other -> other != TasmanianDevilEntity.this).isEmpty()) {
                scream();
            }
            find = null;
        }
    }
}
