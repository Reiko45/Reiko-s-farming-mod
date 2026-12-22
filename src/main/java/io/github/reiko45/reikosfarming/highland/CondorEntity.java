package io.github.reiko45.reikosfarming.highland;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.crag.CragAnimals;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import java.util.Comparator;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An Andean condor: black, with a white ruff, a bald pink head and great square wings with white in them and fingers at the ends (see
 * {@link Highlands}). He has a comb and wattles; a young one is brown all over till it's {@value #BROWN_TIME} ticks grown.
 *
 * <ul>
 *   <li>It hardly ever beats its wings: it goes round and round on them, high up, for minutes on end ({@link CircleGoal}).</li>
 *   <li>It sees a farm animal that's sick or badly hurt from {@code condorWatchRadius} blocks off, and circles over it. It never touches
 *       it, but you can tell from the other side of the farm where help's needed; and one that trusts you shows it up besides.</li>
 *   <li>Hungry, it comes down on meat left lying about, rotten or not ({@link ScavengeGoal}), and now and then leaves a feather behind
 *       ({@code condorPlumeChance}). Whoever threw it the meat, it trusts.</li>
 *   <li>First thing in the morning it stands with its wings held out to the sun.</li>
 * </ul>
 */
public class CondorEntity extends ShoreBird {
    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 12000;
    /** How far off it sees something to eat, in blocks. */
    public static final double SIGHT = 32.0;
    /** How long it takes over a meal, in ticks. */
    public static final int EAT_TIME = 60;
    /** How long it keeps its brown feathers once it's grown, in ticks. */
    public static final int BROWN_TIME = 72000;
    /** Below this share of its health a farm animal draws condors. */
    public static final float FAILING = 0.35F;
    /** Till when in the morning it suns itself, in ticks of the day. */
    private static final int SUNNING_TILL = 2500;

    /** What it's doing: nothing in particular, eating, or sunning its wings. */
    public enum Action {
        NONE, EATING, SUNNING
    }

    /** Its feathers: hers, his with the comb, and a young one's brown ones. */
    private static final int FEMALE = 0;
    private static final int MALE = 1;
    private static final int BROWN = 2;

    private boolean male;
    /** Ticks left of its brown feathers. */
    private int brownFor;
    /** Whether it's going round up there of its own accord. Not saved. */
    private boolean circling;
    @Nullable
    private Animal watching;
    /** How many meals it has had, and feathers it has left. Not saved. */
    private int meals;
    private int plumes;

    public CondorEntity(EntityType<? extends CondorEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ShoreBird.createAttributes(20.0, 0.2);
    }

    /** On open ground up in the mountains, by day. */
    public static boolean checkCondorSpawnRules(EntityType<CondorEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(CragAnimals.SPAWNABLE_ON) && Animal.isBrightEnoughToSpawn(level, pos) && level.canSeeSky(pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new ScavengeGoal());
        goalSelector.addGoal(5, new SunGoal());
        goalSelector.addGoal(6, new CircleGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new RoamGoal(1600) {
            /** Somewhere up high with room to take off from. */
            @Override
            protected boolean suits(BlockPos pos) {
                return !Shores.isWater(level(), pos) && !level().getBlockState(pos.below()).is(BlockTags.LEAVES) && pos.getY() >= getBlockY() - 4;
            }
        });
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.7, 240));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 14.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    // --- What it is and what it's doing

    /** Whether it's a he. Only the server knows till he has his black feathers and his comb. */
    public boolean isMale() {
        return level().isClientSide() ? kindId() == MALE : male;
    }

    public void setMale(boolean male) {
        this.male = male;
        updateKind();
    }

    /** Whether it's grown, but hasn't its black feathers yet. Works on the client too. */
    public boolean isBrown() {
        return kindId() == BROWN;
    }

    /** It keeps its brown feathers for {@code ticks} more. */
    public void setBrownFor(int ticks) {
        brownFor = ticks;
        updateKind();
    }

    private void updateKind() {
        setKindId(brownFor > 0 ? BROWN : male ? MALE : FEMALE);
    }

    /** The name of its feathers' texture. */
    public String coat() {
        return "condor/" + (isBaby() ? "chick" : switch (kindId()) {
            case MALE -> "male";
            case BROWN -> "young";
            default -> "female";
        });
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    public int meals() {
        return meals;
    }

    public int plumes() {
        return plumes;
    }

    /** Whether it's circling. Only the server knows. */
    public boolean isCircling() {
        return circling;
    }

    /** The animal it's circling over, or null. */
    @Nullable
    public Animal watching() {
        return circling ? watching : null;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    @Override
    protected double flushRadius() {
        return 9.0;
    }

    @Override
    protected double cruise() {
        return 0.42;
    }

    @Override
    protected double climb() {
        return 0.22;
    }

    /** It has no voice: it hisses, and grunts. */
    @Override
    protected SoundEvent call() {
        return Highlands.CONDOR_HISS.get();
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return true;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && brownFor > 0 && !isBaby() && --brownFor == 0) {
            updateKind();
        }
    }

    /** Grown up, it has its brown feathers for a while yet. */
    @Override
    protected void ageBoundaryReached() {
        super.ageBoundaryReached();
        if (!isBaby()) {
            setBrownFor(BROWN_TIME);
        }
    }

    // --- Looking out for those that are failing

    /** Whether {@code animal} is a farm animal in a bad way: sick, or badly hurt. */
    public static boolean isFailing(Animal animal) {
        return animal.isAlive() && AnimalCare.isCaredFor(animal)
                && (AnimalCare.isSick(animal) || animal.getHealth() <= animal.getMaxHealth() * FAILING);
    }

    /** The nearest failing farm animal under the open sky within {@code condorWatchRadius}, or null. */
    @Nullable
    public Animal findFailing() {
        int radius = Highlands.condorWatchRadius();
        if (radius <= 0) {
            return null;
        }
        return level().getEntitiesOfClass(Animal.class, getBoundingBox().inflate(radius, 40.0, radius),
                        animal -> isFailing(animal) && level().canSeeSky(animal.blockPosition()))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    // --- Meat

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Highlands.CONDOR_FOOD);
    }

    /** It has eaten its fill. Now and then a feather comes away. Returns whether one did. */
    public boolean finishMeal() {
        fed();
        heal(4.0F);
        meals++;
        if (random.nextDouble() >= Highlands.condorPlumeChance()) {
            return false;
        }
        plumes++;
        spawnAtLocation(new ItemStack(Highlands.CONDOR_PLUME.get()));
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack)) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (!level().isClientSide()) {
            if (isHungry() && !isBaby()) {
                finishMeal();
            }
            fed();
            setTrusting(true);
            setPersistenceRequired();
            playSound(SoundEvents.PARROT_EAT, 0.9F, 0.6F);
        }
        return result;
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof CondorEntity condor && condor.isMale() != isMale();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        CondorEntity chick = Highlands.CONDOR.get().create(level);
        if (chick != null) {
            chick.setMale(random.nextBoolean());
            chick.setTrusting(true);
            chick.setPersistenceRequired();
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        RandomSource random = level.getRandom();
        setMale(random.nextBoolean());
        if (random.nextInt(5) == 0) {
            setBrownFor(1 + random.nextInt(BROWN_TIME));
        }
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Override
    public int getAmbientSoundInterval() {
        return 700;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Highlands.CONDOR_GRUNT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Highlands.CONDOR_GRUNT.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.12F, 0.9F);
    }

    /** Its wings are far wider than it is. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.2, 0.8, 2.2);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", male);
        if (brownFor > 0) {
            tag.putInt("BrownFor", brownFor);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        male = tag.getBoolean("Male");
        brownFor = tag.getInt("BrownFor");
        updateKind();
    }

    // --- Goals

    /** It goes round and round on still wings, high up: over an animal that's failing if it has seen one, or else wherever it was. */
    private final class CircleGoal extends Goal {
        private Vec3 middle = Vec3.ZERO;
        private double angle;
        private double radius;
        private int ticks;
        private int time;

        CircleGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || !isOut() || isFlying() || isInLove() || level().isRaining() || getAction() != Action.NONE
                    || !level().canSeeSky(blockPosition().above())) {
                return false;
            }
            if ((tickCount + getId()) % 60 < 2) {
                watching = findFailing();
                return watching != null;
            }
            watching = null;
            return random.nextInt(reducedTickDelay(500)) == 0;
        }

        @Override
        public void start() {
            radius = 8.0 + random.nextInt(6);
            angle = Mth.atan2(getZ(), getX());
            middle = over(watching != null ? watching.position() : position());
            time = 900 + random.nextInt(900);
            ticks = 0;
            circling = takeOff();
        }

        /** High over {@code spot}, and well clear of the ground there. */
        private Vec3 over(Vec3 spot) {
            int ground = level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(spot.x), Mth.floor(spot.z));
            return new Vec3(spot.x, Math.max(spot.y, ground) + 13.0, spot.z);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < time && isFlying() && getLanding() == null && isOut() && !level().isRaining();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (++ticks % 40 == 0) {
                watching = findFailing();
                if (watching != null) {
                    time = Math.max(time, Math.min(ticks + 200, 4800)); // it stays with it
                    if (isTrusting()) {
                        watching.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, true, false));
                    }
                }
            }
            if (watching != null) {
                middle = middle.lerp(over(watching.position()), 0.05);
            }
            if (horizontalCollision) {
                middle = middle.add(0.0, 0.5, 0.0);
            }
            angle += cruise() * 0.8 / radius;
            steer(middle.add(Math.cos(angle) * radius, Math.sin(ticks * 0.015) * 1.5, Math.sin(angle) * radius), cruise());
        }

        @Override
        public void stop() {
            circling = false;
            watching = null;
            release();
        }
    }

    /** Hungry, it sees meat lying on the ground, comes down beside it, and eats it. */
    private final class ScavengeGoal extends Goal {
        @Nullable
        private ItemEntity meat;
        private int ticks;
        private int eaten;

        ScavengeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean isGood(ItemEntity item) {
            return item.isAlive() && isFood(item.getItem()) && !item.isInWater();
        }

        @Override
        public boolean canUse() {
            if (!isOut() || !isHungry() || isInLove() || isLeashed() || isFlying() && !circling || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            meat = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(SIGHT, 28.0, SIGHT), this::isGood)
                    .stream().min(Comparator.comparingDouble(CondorEntity.this::distanceToSqr)).orElse(null);
            return meat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return meat != null && isGood(meat) && ticks < 900 && getLanding() == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            eaten = 0;
            if (meat != null && (isFlying() || distanceToSqr(meat) > 16.0)) {
                takeOff();
            }
        }

        @Override
        public void tick() {
            if (meat == null || !isGood(meat) || getLanding() != null) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(meat);
            Vec3 to = meat.position().subtract(position());
            double flat = to.horizontalDistance();
            if (isFlying()) {
                if (flat < 1.3 && Math.abs(to.y) < 0.6 || flat < 2.5 && onGround()) {
                    land();
                } else {
                    // Down in a long slant, and in low at the end.
                    steer(meat.position().add(0.0, Math.min(12.0, Math.max(0.0, flat - 1.0) * 0.5), 0.0), Math.min(cruise(), 0.12 + flat * 0.08));
                }
                return;
            }
            if (flat > 1.7 || Math.abs(to.y) > 1.2) {
                setAction(Action.NONE);
                if (ticks % 10 == 0 || getNavigation().isDone()) {
                    getNavigation().moveTo(meat, 1.2);
                }
                return;
            }
            getNavigation().stop();
            setAction(Action.EATING);
            eaten++;
            if (eaten % 14 == 0 && level() instanceof ServerLevel level) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, meat.getItem()), meat.getX(), meat.getY() + 0.2, meat.getZ(), 4, 0.1, 0.05, 0.1, 0.05);
                playSound(SoundEvents.PARROT_EAT, 0.8F, 0.6F);
            }
            if (eaten >= EAT_TIME) {
                if (meat.getOwner() instanceof Player) {
                    setTrusting(true);
                    setPersistenceRequired();
                }
                ItemStack left = meat.getItem().copy();
                left.shrink(1);
                if (left.isEmpty()) {
                    meat.discard();
                } else {
                    meat.setItem(left);
                }
                meat = null;
                finishMeal();
            }
        }

        @Override
        public void stop() {
            meat = null;
            if (getAction() == Action.EATING) {
                setAction(Action.NONE);
            }
            getNavigation().stop();
            release();
        }
    }

    /** First thing in the morning it stands with its wings held out, warming up. */
    private final class SunGoal extends Goal {
        private int ticks;

        SunGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean isSunny() {
            return level().getDayTime() % 24000L < SUNNING_TILL && !level().isRaining() && level().canSeeSky(blockPosition().above());
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isFlying() && onGround() && !isInLove() && getAction() == Action.NONE && isSunny()
                    && random.nextInt(reducedTickDelay(120)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && !isFlying() && isSunny();
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(200 + random.nextInt(200));
            getNavigation().stop();
            setAction(Action.SUNNING);
        }

        @Override
        public void tick() {
            ticks--;
        }

        @Override
        public void stop() {
            if (getAction() == Action.SUNNING) {
                setAction(Action.NONE);
            }
        }
    }
}
