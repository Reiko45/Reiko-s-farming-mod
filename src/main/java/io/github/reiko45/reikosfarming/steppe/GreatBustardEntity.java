package io.github.reiko45.reikosfarming.steppe;

import io.github.reiko45.reikosfarming.rainforest.PestGoal;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A great bustard: the heaviest thing on wings, a big rust and grey bird that walks the steppe like a lord. He has long white whiskers. See
 * {@link Steppes}.
 *
 * <ul>
 *   <li>It would sooner run than fly, and only takes off when there's no help for it.</li>
 *   <li>By day it walks the fields and picks the bugs off the crops ({@code bustardPestRadius}).</li>
 *   <li>Every so often ({@code bustardDisplayTime}) he turns himself inside out for a hen: his wings and tail go over, and there's nothing
 *       left of him but a great ball of white feathers. It works: she lays an egg in a {@link BustardNestBlock Bustard Nest}, or scrapes one
 *       in the grass, and sits on it till it hatches ({@code bustardHatchTime}). While he's at it she stays and watches.</li>
 * </ul>
 */
public class GreatBustardEntity extends ShoreBird {
    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 2400;
    /** Nearer than this and it flies; farther off, it runs. In blocks. */
    public static final double TOO_NEAR = 4.0;
    /** How long he stays a ball of feathers, in ticks, and how far off a hen may be to see it, in blocks. */
    public static final int FOAM_TIME = 160;
    public static final double SEEN_FROM = 12.0;

    /** What it's doing: nothing in particular, picking off bugs, showing off, or sitting on eggs. */
    public enum Action {
        NONE, PECKING, FOAM, BROODING
    }

    private boolean male;
    private int foamIn;
    /** How long the eggs have been sat on, in ticks. */
    private int brooded;
    private int peckTicks;
    /** How much longer she stands and watches a cock show off, in ticks. Not saved. */
    private int watching;
    /** What it's running from, or null. Not saved, nor are the rest. */
    @Nullable
    private Vec3 trouble;
    private int runs;
    private int pecks;
    private int displays;

    public GreatBustardEntity(EntityType<? extends GreatBustardEntity> type, Level level) {
        super(type, level);
        foamIn = 200 + random.nextInt(2000);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ShoreBird.createAttributes(16.0, 0.24);
    }

    /** Out on the grass, by day, under the sky. */
    public static boolean checkBustardSpawnRules(EntityType<GreatBustardEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON) && Animal.isBrightEnoughToSpawn(level, pos) && level.canSeeSky(pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new RunGoal());
        goalSelector.addGoal(3, new BreedGoal(this, 1.0));
        goalSelector.addGoal(4, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(5, new BroodGoal());
        goalSelector.addGoal(6, new FoamGoal());
        goalSelector.addGoal(7, new PestGoal(this, Steppes::bustardPestRadius, () -> isOut() && !isBaby() && !isFlying() && !isInLove() && !isLeashed(), this::peck, this::pecked));
        goalSelector.addGoal(8, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(9, new RoamGoal(6000) {
            @Override
            public boolean canUse() {
                return watching == 0 && super.canUse();
            }

            @Nullable
            @Override
            protected Vec3 homeSpot() {
                return getHome() == null ? null : BustardNestBlock.top(getHome());
            }

            @Override
            protected boolean suits(BlockPos pos) {
                return level().getBlockState(pos.below()).is(BlockTags.ANIMALS_SPAWNABLE_ON);
            }
        });
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override
            public boolean canUse() {
                return getAction() == Action.NONE && watching == 0 && !isFlying() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return watching == 0 && super.canContinueToUse();
            }
        });
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    // --- What it is and what it's doing

    public boolean isMale() {
        return kindId() == 1;
    }

    public void setMale(boolean male) {
        this.male = male;
        setKindId(male ? 1 : 0);
    }

    /** The name of its feathers' texture. */
    public String coat() {
        return "great_bustard/" + (isBaby() ? "chick" : isMale() ? "male" : "female");
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    /** How often it has run for it, picked a crop clean, and shown off. */
    public int runs() {
        return runs;
    }

    public int pecks() {
        return pecks;
    }

    public int displays() {
        return displays;
    }

    /** He shows off again in {@code ticks}, if there's anyone to see it. */
    public void setFoamIn(int ticks) {
        foamIn = ticks;
    }

    /** How long she has sat on her eggs, in ticks. */
    public void setBrooded(int ticks) {
        brooded = ticks;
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

    /** It's a lot of bird to get off the ground. */
    @Override
    protected double climb() {
        return 0.16;
    }

    @Override
    protected SoundEvent call() {
        return isBaby() ? Steppes.BUSTARD_PEEP.get() : Steppes.BUSTARD_GRUNT.get();
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return true;
    }

    private void peck() {
        setAction(Action.PECKING);
        peckTicks = PestGoal.LICK_TIME + 5;
    }

    private void pecked() {
        pecks++;
        fed();
        heal(1.0F);
        playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (foamIn > 0) {
            foamIn--;
        }
        if (watching > 0) {
            watching--;
        }
        if (peckTicks > 0 && --peckTicks == 0 && getAction() == Action.PECKING) {
            setAction(Action.NONE);
        }
    }

    // --- Getting away

    /** Off its nest it won't go, and unless whoever it is has got too near, it runs. */
    @Override
    public boolean flush(Vec3 from) {
        if (isOnEggs()) {
            return false;
        }
        if (from.distanceTo(position()) > TOO_NEAR) {
            trouble = from;
            return false;
        }
        return super.flush(from);
    }

    // --- Its nest

    /** Whether it's on its nest. */
    public boolean isOnNest() {
        BlockPos home = getHome();
        if (home == null || !(level().getBlockState(home).getBlock() instanceof BustardNestBlock)) {
            return false;
        }
        Vec3 nest = BustardNestBlock.top(home);
        return !isFlying() && position().subtract(nest).horizontalDistanceSqr() < 0.3 && Math.abs(getY() - nest.y) < 0.6;
    }

    private boolean hasEggs() {
        BlockPos home = getHome();
        return home != null && BustardNestBlock.eggs(level().getBlockState(home)) > 0;
    }

    private boolean isOnEggs() {
        return !isMale() && hasEggs() && isOnNest();
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !(level.getBlockState(home).getBlock() instanceof BustardNestBlock)) {
            setHome(null);
            brooded = 0;
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos nest : Shores.blocksNear(level, Steppes.BUSTARD_NEST_POI.getKey(), blockPosition(), RANGE)) {
                if (BustardNestBlock.takeIn(level, nest, this)) {
                    break;
                }
            }
        }
    }

    /** She was quite taken with it: she lays an egg in her nest, or scrapes one if she has none. Returns whether she did. */
    public boolean layFor(GreatBustardEntity cock) {
        if (isMale() || isBaby() || !(level() instanceof ServerLevel level)) {
            return false;
        }
        AABB round = getBoundingBox().inflate(24.0);
        BlockPos home = getHome();
        if (home != null && level.getBlockState(home).getBlock() instanceof BustardNestBlock) {
            BlockState nest = level.getBlockState(home);
            int eggs = BustardNestBlock.eggs(nest);
            if (eggs >= BustardNestBlock.MAX_EGGS || level.getEntitiesOfClass(GreatBustardEntity.class, round).size() + eggs >= BustardNestBlock.CROWD) {
                return false;
            }
            level.setBlockAndUpdate(home, nest.setValue(BustardNestBlock.EGGS, eggs + 1));
        } else {
            BlockPos here = blockPosition();
            if (!level.getBlockState(here.below()).is(BlockTags.DIRT)) {
                here = getOnPos().above(); // she's on the edge of something, with her middle past it
            }
            if (!EventHooks.canEntityGrief(level, this) || !level.getBlockState(here.below()).is(BlockTags.DIRT) || !level.getBlockState(here).canBeReplaced()
                    || !level.getFluidState(here).isEmpty() || level.getEntitiesOfClass(GreatBustardEntity.class, round).size() >= BustardNestBlock.CROWD) {
                return false;
            }
            level.setBlockAndUpdate(here, Steppes.BUSTARD_NEST.get().defaultBlockState().setValue(BustardNestBlock.EGGS, 1));
            setHome(here);
        }
        if (cock.getHome() == null) {
            BustardNestBlock.takeIn(level, getHome(), cock);
        }
        setPersistenceRequired();
        brooded = 0;
        playSound(SoundEvents.CHICKEN_EGG, 1.0F, 0.6F);
        return true;
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(Steppes.BUSTARD_FOOD);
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
            fed();
            heal(2.0F);
            setTrusting(true);
            setPersistenceRequired();
            playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
        }
        return result;
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof GreatBustardEntity bustard && bustard.isMale() != isMale();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return chick(level, random, isTrusting());
    }

    @Nullable
    static GreatBustardEntity chick(ServerLevel level, RandomSource random, boolean trusting) {
        GreatBustardEntity chick = Steppes.GREAT_BUSTARD.get().create(level);
        if (chick != null) {
            chick.setMale(random.nextBoolean());
            chick.setTrusting(trusting);
            chick.setPersistenceRequired();
        }
        return chick;
    }

    /** One he to a flock, or thereabouts. */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setMale(groupData == null ? level.getRandom().nextBoolean() : level.getRandom().nextInt(3) == 0);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", male);
        tag.putInt("FoamIn", foamIn);
        tag.putInt("Brooded", brooded);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMale(tag.getBoolean("Male"));
        foamIn = tag.getInt("FoamIn");
        brooded = tag.getInt("Brooded");
    }

    /** Its wings are far wider than it is, and so is he when he shows off. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(1.0);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.12F, 1.0F);
    }

    // --- Goals

    /** Something's coming: it legs it. */
    private final class RunGoal extends Goal {
        RunGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean run() {
            Vec3 from = trouble;
            trouble = null;
            Vec3 to = from == null || isBaby() || isFlying() ? null : DefaultRandomPos.getPosAway(GreatBustardEntity.this, 14, 5, from);
            if (to == null || to.distanceToSqr(from) < position().distanceToSqr(from)) {
                return false;
            }
            return getNavigation().moveTo(to.x, to.y, to.z, 1.7);
        }

        @Override
        public boolean canUse() {
            return trouble != null && run();
        }

        @Override
        public void start() {
            runs++;
            if (getAction() != Action.NONE) {
                setAction(Action.NONE);
            }
            playSound(call(), 1.0F, getVoicePitch());
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && !getNavigation().isDone();
        }

        @Override
        public void stop() {
            trouble = null;
            getNavigation().stop();
        }
    }

    /** He picks his spot in front of a hen, turns inside out, and shuffles round so that she sees all of it. */
    private final class FoamGoal extends Goal {
        @Nullable
        private GreatBustardEntity hen;
        private int ticks;
        private boolean done;

        FoamGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean upForIt() {
            return isMale() && isOut() && !isBaby() && !isFlying() && !isInLove() && !isLeashed() && onGround();
        }

        @Override
        public boolean canUse() {
            if (foamIn > 0 || !upForIt() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            List<GreatBustardEntity> hens = level().getEntitiesOfClass(GreatBustardEntity.class, getBoundingBox().inflate(SEEN_FROM, 4.0, SEEN_FROM),
                    other -> !other.isMale() && !other.isBaby() && other.isAlive() && !other.isFlying() && hasLineOfSight(other));
            hen = hens.stream().min(Comparator.comparingDouble(GreatBustardEntity.this::distanceToSqr)).orElse(null);
            return hen != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !done && hen != null && hen.isAlive() && !hen.isFlying() && upForIt() && hen.distanceToSqr(GreatBustardEntity.this) < 400.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
            getNavigation().stop();
            setAction(Action.FOAM);
        }

        @Override
        public void tick() {
            if (done || hen == null) {
                return;
            }
            ticks++;
            setYRot(getYRot() + 2.5F);
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            hen.watching = 10;
            hen.getLookControl().setLookAt(GreatBustardEntity.this);
            if (ticks % 40 == 20) {
                playSound(Steppes.BUSTARD_BOOM.get(), 1.4F, getVoicePitch());
                level().gameEvent(GreatBustardEntity.this, net.minecraft.world.level.gameevent.GameEvent.ENTITY_ACTION, position());
            }
            if (ticks >= FOAM_TIME) {
                done = true;
                displays++;
                foamIn = Steppes.bustardDisplayTime();
                if (level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.HEART, hen.getX(), hen.getY() + 1.2, hen.getZ(), 4, 0.3, 0.3, 0.3, 0.0);
                }
                hen.layFor(GreatBustardEntity.this);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.FOAM) {
                setAction(Action.NONE);
            }
            if (!done) {
                foamIn = 400; // put off for now
            }
            hen = null;
        }
    }

    /** While there are eggs, she sits on them; and when they've been sat on long enough, they hatch. */
    private final class BroodGoal extends Goal {
        private int away;

        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean sits() {
            return !isMale() && !isBaby() && !isFlying() && !isInLove() && !isLeashed() && hasEggs();
        }

        @Override
        public boolean canUse() {
            return (tickCount + getId()) % 20 < 2 && sits();
        }

        @Override
        public boolean canContinueToUse() {
            return sits();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            away = 0;
        }

        @Override
        public void tick() {
            BlockPos home = getHome();
            if (home == null || !sits()) {
                return;
            }
            Vec3 nest = BustardNestBlock.top(home);
            if (isOnNest()) {
                getNavigation().stop();
                setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
                if (getAction() == Action.NONE) {
                    setAction(Action.BROODING);
                }
                if (++brooded >= Steppes.bustardHatchTime() && level() instanceof ServerLevel level) {
                    brooded = 0;
                    BustardNestBlock.hatch(level, home, random, isTrusting());
                }
                return;
            }
            if (getAction() == Action.BROODING) {
                setAction(Action.NONE);
            }
            if (away++ % 30 == 0) {
                if (position().distanceTo(nest) > 1.8) {
                    if (!getNavigation().moveTo(nest.x, nest.y, nest.z, 1.1) && away > 60) {
                        flyTo(nest, 2.0);
                    }
                } else {
                    getNavigation().stop();
                }
            }
            if (getNavigation().isDone()) {
                getMoveControl().setWantedPosition(nest.x, nest.y, nest.z, 1.0);
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.BROODING) {
                setAction(Action.NONE);
            }
        }
    }
}
