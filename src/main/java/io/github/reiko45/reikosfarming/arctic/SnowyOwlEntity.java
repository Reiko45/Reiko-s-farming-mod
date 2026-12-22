package io.github.reiko45.reikosfarming.arctic;

import io.github.reiko45.reikosfarming.owl.BarnOwls;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.shorebird.ShoreBird;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A snowy owl: a great white owl of the open snow, with yellow eyes and feathers down to its claws (see {@link ArcticLife}). He's nearly
 * all white; she's barred with black.
 *
 * <ul>
 *   <li>Up north there's no night to hunt in for half the year, so it hunts by day: it sits on a rise, sees a mouse, and floats down
 *       on it without a sound ({@link HuntGoal}). An Owl Pellet comes up again afterwards ({@code snowyOwlPelletChance}).</li>
 *   <li>A pair nests in the open on an {@link OwlHummockBlock Owl Hummock}: she sits on the eggs, and he brings her mice. No mouse
 *       moves in anywhere near it by day ({@code snowyOwlGuardRadius}).</li>
 * </ul>
 */
public class SnowyOwlEntity extends ShoreBird {
    /** How long after a meal it's hungry again, in ticks. */
    public static final int HUNGER_TIME = 3600;
    /** How far it sees a mouse, in blocks. */
    public static final double SIGHT = 24.0;
    /** How long it spreads its wings at whoever gets too near, in ticks. */
    public static final int THREAT_TIME = 40;

    /** What it's doing: nothing in particular, sitting on eggs, or making itself look big. */
    public enum Action {
        NONE, BROODING, THREATENING
    }

    private boolean male;
    private int threatTicks;
    /** Not saved. */
    private int kills;

    public SnowyOwlEntity(EntityType<? extends SnowyOwlEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return ShoreBird.createAttributes(12.0, 0.2).add(Attributes.ATTACK_DAMAGE, 4.0);
    }

    /** On open snowy ground, by day, wherever there's sky. */
    public static boolean checkOwlSpawnRules(EntityType<SnowyOwlEntity> type, LevelAccessor level, MobSpawnType spawnType, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(ArcticLife.SNOWFIELD) && Animal.isBrightEnoughToSpawn(level, pos) && level.canSeeSky(pos);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new HuntGoal());
        goalSelector.addGoal(5, new BringHomeGoal());
        goalSelector.addGoal(6, new BroodGoal());
        goalSelector.addGoal(7, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(8, new RoamGoal(1000) {
            @Nullable
            @Override
            protected Vec3 homeSpot() {
                return isMale() ? besideHome() : nestSpot();
            }

            /** Somewhere it can see from: no lower than what's round it. */
            @Override
            protected boolean suits(BlockPos pos) {
                return !Shores.isWater(level(), pos) && !level().getBlockState(pos.below()).is(BlockTags.LEAVES) && isRise(pos);
            }
        });
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.7, 240));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 14.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Whether {@code pos} stands higher than most of the ground 4 blocks round it, or as high as all of it. */
    private boolean isRise(BlockPos pos) {
        int higher = 0;
        int all = 0;
        for (int x = -4; x <= 4; x += 4) {
            for (int z = -4; z <= 4; z += 4) {
                if (x != 0 || z != 0) {
                    int y = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX() + x, pos.getZ() + z);
                    all++;
                    if (y > pos.getY()) {
                        higher++;
                    }
                }
            }
        }
        return higher <= all / 4;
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
        return "snowy_owl/" + (isBaby() ? "chick" : isMale() ? "male" : "female");
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    public void setAction(Action action) {
        setActionId(action.ordinal());
    }

    public int kills() {
        return kills;
    }

    @Override
    protected int hungerTime() {
        return HUNGER_TIME;
    }

    @Override
    protected double flushRadius() {
        return 6.0;
    }

    @Override
    protected double cruise() {
        return 0.4;
    }

    @Override
    protected SoundEvent call() {
        return isMale() ? ArcticLife.OWL_HOOT.get() : ArcticLife.OWL_BARK.get();
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    public boolean canFreeze() {
        return false;
    }

    @Override
    public boolean isPushedByFluid() {
        return true;
    }

    // --- Its nest

    @Nullable
    private Vec3 nestSpot() {
        BlockPos home = getHome();
        return home != null && level().getBlockState(home).is(ArcticLife.OWL_HUMMOCK.get()) ? OwlHummockBlock.top(home) : null;
    }

    /** Where he stands guard: a little way off. */
    @Nullable
    private Vec3 besideHome() {
        BlockPos home = getHome();
        return home == null ? null : landingNear(Vec3.atBottomCenterOf(home), 2.0, 7.0, pos -> !Shores.isWater(level(), pos));
    }

    /** Whether it's on its hummock. */
    public boolean isOnNest() {
        Vec3 nest = nestSpot();
        return nest != null && onGround() && position().subtract(nest).horizontalDistanceSqr() < 0.3 && Math.abs(getY() - nest.y) < 0.5;
    }

    private boolean hasEggs() {
        BlockPos home = getHome();
        return home != null && level().getBlockState(home).is(ArcticLife.OWL_HUMMOCK.get()) && level().getBlockState(home).getValue(OwlHummockBlock.EGGS) > 0;
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(ArcticLife.OWL_HUMMOCK.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos hummock : Shores.blocksNear(level, ArcticLife.HUMMOCK_POI.getKey(), blockPosition(), RANGE)) {
                if (OwlHummockBlock.takeIn(level, hummock, this)) {
                    setPersistenceRequired();
                    break;
                }
            }
        }
    }

    /** She doesn't leave her eggs for anyone: she makes herself big, and hisses. */
    @Override
    public boolean flush(Vec3 from) {
        if (hasEggs() && isOnNest()) {
            threaten(from);
            return false;
        }
        return super.flush(from);
    }

    private void threaten(Vec3 at) {
        if (threatTicks <= 0) {
            playSound(ArcticLife.OWL_HISS.get(), 1.0F, getVoicePitch());
        }
        threatTicks = THREAT_TIME;
        setAction(Action.THREATENING);
        getLookControl().setLookAt(at.x, at.y + 1.0, at.z);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && threatTicks > 0 && --threatTicks == 0 && getAction() == Action.THREATENING) {
            setAction(Action.NONE);
        }
    }

    // --- Mice

    /** Whether it would come down on {@code prey}. */
    public boolean isPrey(LivingEntity prey) {
        return prey.isAlive() && prey.getType().is(ArcticLife.OWL_PREY) && !prey.hasCustomName() && !prey.isInWater();
    }

    /** It has eaten something whole. Now and then a pellet comes up again. */
    public void swallowed() {
        fed();
        heal(3.0F);
        if (random.nextDouble() < ArcticLife.owlPelletChance()) {
            spawnAtLocation(new ItemStack(BarnOwls.OWL_PELLET.get()));
        }
    }

    // --- From the hand

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ArcticLife.OWL_FOOD);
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
            heal(3.0F);
            setTrusting(true);
            setPersistenceRequired();
            playSound(SoundEvents.PARROT_EAT, 0.8F, 0.7F);
        }
        return result;
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof SnowyOwlEntity owl && owl.isMale() != isMale();
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        return chick(level, random);
    }

    /** An owlet, used to people already. */
    @Nullable
    static SnowyOwlEntity chick(ServerLevel level, RandomSource random) {
        SnowyOwlEntity chick = ArcticLife.SNOWY_OWL.get().create(level);
        if (chick != null) {
            chick.setMale(random.nextBoolean());
            chick.setTrusting(true);
            chick.setPersistenceRequired();
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        setMale(level.getRandom().nextBoolean());
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? ArcticLife.OWL_CHICK.get() : super.getAmbientSound();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ArcticLife.OWL_HISS.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ArcticLife.OWL_HISS.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Male", male);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setMale(tag.getBoolean("Male"));
    }

    // --- Goals

    /** It sees a mouse, floats over without a sound, and drops on it feet first. One with a chick or a sitting mate takes it home. */
    private final class HuntGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (!canFly() || !isOut() || isFlying() || isInLove() || !isHungry() || !getCarried().isEmpty() || getAction() != Action.NONE
                    || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            List<LivingEntity> seen = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT, 10.0, SIGHT),
                    entity -> isPrey(entity) && level().canSeeSky(entity.blockPosition()) && hasLineOfSight(entity));
            prey = null;
            for (LivingEntity one : seen) {
                if (prey == null || one.distanceToSqr(SnowyOwlEntity.this) < prey.distanceToSqr(SnowyOwlEntity.this)) {
                    prey = one;
                }
            }
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && isPrey(prey) && ticks < 400 && isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            takeOff();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null) {
                return;
            }
            ticks++;
            Vec3 to = prey.position().add(0.0, prey.getBbHeight() * 0.5, 0.0);
            double flat = to.subtract(position()).horizontalDistance();
            boolean stooping = flat < 3.0;
            steer(stooping ? to : to.add(0.0, Math.min(5.0, 1.5 + flat * 0.4), 0.0), stooping ? 0.55 : cruise());
            if (getBoundingBox().inflate(0.35, 0.3, 0.35).intersects(prey.getBoundingBox())) {
                strike(prey);
            }
        }

        private void strike(LivingEntity caught) {
            ItemStack mouse = ArcticLife.asCarried(caught);
            caught.playSound(SoundEvents.PLAYER_ATTACK_WEAK, 0.6F, 1.4F);
            kills++;
            caught.discard();
            prey = null;
            // Someone's waiting for it at home.
            if (getHome() != null && (hasEggs() || !level().getEntitiesOfClass(SnowyOwlEntity.class, getBoundingBox().inflate(RANGE), SnowyOwlEntity::isBaby).isEmpty())) {
                carry(mouse);
                fed();
            } else {
                swallowed();
            }
        }

        @Override
        public void stop() {
            release();
            prey = null;
        }
    }

    /** With a mouse in its bill, it flies home and gives it to an owlet, or to her on the eggs. */
    private final class BringHomeGoal extends Goal {
        private int ticks;

        BringHomeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return !getCarried().isEmpty() && !isFlying();
        }

        @Override
        public void start() {
            ticks = 0;
            Vec3 to = besideHome();
            if (to != null && getHome() != null && getHome().distToCenterSqr(position()) > 9.0) {
                flyTo(to, 3.0);
            }
        }

        @Override
        public void tick() {
            if (!isFlying() && ++ticks > 20) {
                share();
            }
        }
    }

    /** It hands over what it has caught: to an owlet, which grows on it, or to its mate, or it has it itself. */
    public void share() {
        SnowyOwlEntity to = null;
        for (SnowyOwlEntity owl : level().getEntitiesOfClass(SnowyOwlEntity.class, getBoundingBox().inflate(10.0, 4.0, 10.0), owl -> owl != this)) {
            if (owl.isBaby()) {
                to = owl;
                break;
            }
            if (owl.getHome() != null && owl.getHome().equals(getHome())) {
                to = owl;
            }
        }
        carry(ItemStack.EMPTY);
        if (to == null) {
            swallowed();
            return;
        }
        if (to.isBaby()) {
            to.ageUp(150, true);
            to.playSound(ArcticLife.OWL_CHICK.get(), 1.0F, 1.0F);
        }
        to.swallowed();
    }

    /** While there are eggs, she sits on them, day and night. If there's no she about, he does. */
    private final class BroodGoal extends Goal {
        private int away;

        BroodGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        private boolean sits() {
            if (isBaby() || !hasEggs() || !getCarried().isEmpty()) {
                return false;
            }
            if (!isMale() || !(level() instanceof ServerLevel level) || getHome() == null) {
                return true;
            }
            for (SnowyOwlEntity owl : OwlHummockBlock.residents(level, getHome())) {
                if (!owl.isMale()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public boolean canUse() {
            return !isFlying() && !isInLove() && (tickCount + getId()) % 20 < 2 && sits();
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && !isInLove() && sits();
        }

        @Override
        public void start() {
            away = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            Vec3 nest = nestSpot();
            if (nest == null) {
                return;
            }
            if (isOnNest()) {
                getNavigation().stop();
                setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
                if (getAction() == Action.NONE) {
                    setAction(Action.BROODING);
                }
                return;
            }
            if (getAction() == Action.BROODING) {
                setAction(Action.NONE);
            }
            if (away++ % 40 == 0) {
                double far = position().distanceTo(nest);
                if (far > 2.0 || away > 40) {
                    flyTo(nest, Math.min(3.0, far * 0.4));
                } else {
                    getMoveControl().setWantedPosition(nest.x, nest.y, nest.z, 1.0);
                }
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.BROODING) {
                setAction(Action.NONE);
            }
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(state.getSoundType(level(), pos, this).getStepSound(), 0.08F, 1.2F);
    }

    /** Its wings are far wider than it is. */
    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(0.8);
    }

    /** How far its head is turned: an owl can look right behind it. */
    @Override
    public int getMaxHeadYRot() {
        return 160;
    }

    /** And quickly. */
    @Override
    public int getHeadRotSpeed() {
        return 20;
    }
}
