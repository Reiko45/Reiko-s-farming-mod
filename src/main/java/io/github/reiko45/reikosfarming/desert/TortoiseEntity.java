package io.github.reiko45.reikosfarming.desert;

import io.github.reiko45.reikosfarming.compost.Composting;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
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
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A tortoise: a tall, domed shell on four stumpy legs, in no hurry at all. See {@link DesertAnimals}.
 *
 * <ul>
 *   <li>Frightened or hit, it pulls everything in and shuts up shop ({@link #tuck}): next to nothing gets through its shell, and
 *       nothing shoves it about. It sleeps that way too.</li>
 *   <li>It keeps the weeds down round the place, and every few meals it leaves a little Manure behind it.</li>
 *   <li>Grown up at last, a young one sheds a Turtle Scute.</li>
 * </ul>
 */
public class TortoiseEntity extends DesertAnimal {
    /** How long it stays in its shell after a fright, in ticks. */
    public static final int TUCK_TIME = 120;
    /** How much of a blow gets through its shell. */
    public static final float THROUGH_SHELL = 0.2F;
    /** From how near a monster or a hunter, and someone running, sends it into its shell. */
    public static final double THREAT_RANGE = 4.0;
    public static final double RUNNER_RANGE = 3.0;
    /** How far off it sees something to eat, and how long it takes over it. */
    public static final int GRAZE_SEARCH = 5;
    public static final int GRAZE_TIME = 60;

    private static final List<String> COATS = List.of("desert", "star", "sulcata");
    private static final EntityDataAccessor<Boolean> DATA_TUCKED = SynchedEntityData.defineId(TortoiseEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_EATING = SynchedEntityData.defineId(TortoiseEntity.class, EntityDataSerializers.BOOLEAN);

    private int tuckTime;
    private int meals;
    /** Client side: how far into its shell it is, 0 to 1. */
    private float tucked;
    private float tuckedO;

    public TortoiseEntity(EntityType<? extends TortoiseEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.11)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TuckGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.4, this::isFood, false));
        goalSelector.addGoal(4, new GrazeGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TUCKED, false);
        builder.define(DATA_EATING, false);
    }

    @Override
    public List<String> coatNames() {
        return COATS;
    }

    /** Plain desert tortoises in the desert; the big sulcata and the odd star-patterned one on the savanna. */
    @Override
    protected int wildCoat(ServerLevelAccessor level, RandomSource random) {
        int roll = random.nextInt(10);
        return level.getBiome(blockPosition()).is(BiomeTags.IS_SAVANNA) ? roll < 7 ? 2 : 1 : roll < 7 ? 0 : roll < 9 ? 1 : 2;
    }

    @Override
    public TagKey<Item> food() {
        return DesertAnimals.TORTOISE_FOOD;
    }

    // --- Its shell

    /** Whether it's in its shell. Works on the client too. */
    public boolean isTucked() {
        return entityData.get(DATA_TUCKED);
    }

    public boolean isEating() {
        return entityData.get(DATA_EATING);
    }

    /** It pulls in its head and legs for at least {@code ticks}. */
    public void tuck(int ticks) {
        if (level().isClientSide()) {
            return;
        }
        tuckTime = Math.max(tuckTime, ticks);
        if (!isTucked()) {
            entityData.set(DATA_TUCKED, true);
            getNavigation().stop();
            playSound(DesertAnimals.TORTOISE_TUCK.get(), 0.8F, getVoicePitch());
        }
    }

    /** What would send it into its shell: a monster or a hunter close by, or someone running up. */
    public boolean isScary(LivingEntity entity) {
        if (!entity.isAlive() || entity.isSpectator()) {
            return false;
        }
        double distance = distanceToSqr(entity);
        return entity instanceof Player player ? player.isSprinting() && distance < RUNNER_RANGE * RUNNER_RANGE
                : (entity instanceof Enemy || entity.getType().is(DesertAnimals.TORTOISE_THREATS)) && distance < THREAT_RANGE * THREAT_RANGE;
    }

    private boolean isDanger() {
        return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(THREAT_RANGE, 2.0, THREAT_RANGE), this::isScary).isEmpty();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tuckTime > 0) {
            tuckTime--;
        }
        if ((tickCount + getId()) % 10 == 0) {
            if (isDanger()) {
                tuck(TUCK_TIME);
            } else if (isInWater()) {
                tuckTime = 0; // it can't swim shut up
            } else if (!level().isDay() && onGround() && !isInLove()) {
                tuck(30); // asleep
            }
        }
        if (isTucked() && tuckTime <= 0) {
            entityData.set(DATA_TUCKED, false);
        }
    }

    /** Shut up in its shell, a fifth of a blow is all that gets through. Open, it takes the blow and shuts up after. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean shut = isTucked() && !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        boolean hurt = super.hurt(source, shut ? amount * THROUGH_SHELL : amount);
        if (hurt && isAlive() && !isInWater()) {
            tuck(TUCK_TIME);
            if (shut) {
                playSound(SoundEvents.SHIELD_BLOCK, 0.5F, 1.3F);
            }
        }
        return hurt;
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!isTucked()) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            tuckedO = tucked;
            tucked = Mth.approach(tucked, isTucked() ? 1.0F : 0.0F, isTucked() ? 0.25F : 0.05F);
        }
    }

    /** Client side: how far into its shell it is, 0 to 1. */
    public float getTucked(float partialTick) {
        return Mth.lerp(partialTick, tuckedO, tucked);
    }

    // --- Meals

    /** It has eaten something: it's good for it, and good for the compost heap every few meals. Returns whether it left manure. */
    public boolean hadMeal() {
        heal(2.0F);
        if (isBaby()) {
            ageUp(getSpeedUpSecondsWhenFeeding(-getAge()), true);
        }
        int every = DesertAnimals.tortoiseDroppingMeals();
        if (every <= 0 || isBaby() || ++meals < every) {
            return false;
        }
        meals = 0;
        spawnAtLocation(Composting.MANURE.get());
        playSound(SoundEvents.CHICKEN_EGG, 0.5F, 0.6F);
        return true;
    }

    public int meals() {
        return meals;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean food = isFood(stack);
        InteractionResult result = super.mobInteract(player, hand);
        if (food && !level().isClientSide()) {
            tuckTime = 0; // it'll come out for that
            if (!result.consumesAction()) {
                usePlayerItem(player, hand, stack);
                playSound(getEatingSound(stack), 0.6F, getVoicePitch());
                result = InteractionResult.SUCCESS;
            }
            hadMeal();
        }
        return food ? InteractionResult.sidedSuccess(level().isClientSide()) : result;
    }

    /** Whether it'd graze on the plant at {@code pos}. */
    public static boolean canGraze(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(DesertAnimals.TORTOISE_GRAZES);
    }

    /** Grown up, it sheds one of the scutes it's too big for. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby() && !level().isClientSide() && level().getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)) {
            spawnAtLocation(Items.TURTLE_SCUTE);
        }
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isTucked() ? null : DesertAnimals.TORTOISE_AMBIENT.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 1200;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return DesertAnimals.TORTOISE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return DesertAnimals.TORTOISE_HURT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.12F, 0.8F);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TuckTime", tuckTime);
        tag.putInt("Meals", meals);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tuckTime = tag.getInt("TuckTime");
        entityData.set(DATA_TUCKED, tuckTime > 0);
        meals = tag.getInt("Meals");
    }

    // --- Goals

    /** In its shell, it does nothing whatever. */
    private final class TuckGoal extends Goal {
        TuckGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return isTucked();
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    /** It plods up to a plant it likes and munches it. */
    private final class GrazeGoal extends Goal {
        @Nullable
        private BlockPos plant;
        private int ticks;
        private int eating;
        private long nextGraze;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (level().getGameTime() < nextGraze || isTucked() || isInLove() || random.nextInt(reducedTickDelay(20)) != 0
                    || !EventHooks.canEntityGrief(level(), TortoiseEntity.this)) {
                return false;
            }
            BlockPos at = blockPosition();
            plant = null;
            double best = Double.MAX_VALUE;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-GRAZE_SEARCH, -1, -GRAZE_SEARCH), at.offset(GRAZE_SEARCH, 1, GRAZE_SEARCH))) {
                double distance = pos.distSqr(at) + random.nextDouble();
                if (distance < best && canGraze(level(), pos)) {
                    best = distance;
                    plant = pos.immutable();
                }
            }
            if (plant == null) {
                nextGraze = level().getGameTime() + 200;
                return false;
            }
            var path = io.github.reiko45.reikosfarming.critter.WayThere.plan(TortoiseEntity.this, plant, 1);
            if (path == null || !path.canReach()) {
                nextGraze = level().getGameTime() + 200;
                return false;
            }
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return plant != null && ticks < 500 && canGraze(level(), plant);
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
            entityData.set(DATA_EATING, false);
            plant = null;
            getNavigation().stop();
            nextGraze = level().getGameTime() + 600 + random.nextInt(1200);
        }

        @Override
        public void tick() {
            if (plant == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(plant);
            getLookControl().setLookAt(at.x, at.y + 0.2, at.z);
            if (eating == 0 && position().distanceToSqr(at) > 1.3) {
                if (ticks % 10 == 1) {
                    getNavigation().moveTo(getNavigation().createPath(plant, 0), 1.0);
                }
                return;
            }
            if (eating++ == 0) {
                getNavigation().stop();
                entityData.set(DATA_EATING, true);
            }
            BlockState state = level.getBlockState(plant);
            if (eating % 12 == 1) {
                playSound(SoundEvents.GENERIC_EAT, 0.4F, 0.8F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), at.x, at.y + 0.2, at.z, 4, 0.15, 0.1, 0.15, 0.0);
            }
            if (eating >= GRAZE_TIME) {
                // The lower half of a tall plant holds up the upper.
                BlockPos root = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)
                        && state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER ? plant.below() : plant;
                level.levelEvent(2001, root, Block.getId(state));
                level.removeBlock(root, false);
                hadMeal();
                plant = null;
            }
        }
    }
}
