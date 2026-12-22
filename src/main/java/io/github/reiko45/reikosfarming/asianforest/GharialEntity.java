package io.github.reiko45.reikosfarming.asianforest;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.otter.Otters;
import io.github.reiko45.reikosfarming.savanna.BankBaskGoal;
import io.github.reiko45.reikosfarming.savanna.Basker;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.savanna.HerdAnimal;
import io.github.reiko45.reikosfarming.savanna.LieInWaterGoal;
import io.github.reiko45.reikosfarming.savanna.SafariAnimal;
import io.github.reiko45.reikosfarming.savanna.Savanna;
import io.github.reiko45.reikosfarming.savanna.WateringHoles;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A gharial, the fishing crocodile of the great Asian rivers: jaws as thin as a pair of tongs with a hundred teeth in them, and on the end of
 * an old male's a knob like a clay pot. See {@link AsianForests}.
 *
 * <ul>
 *   <li>It eats fish and nothing else, with a sideways snap ({@link SnapGoal}). It never goes for anybody: come too close and it slides into
 *       the water.</li>
 *   <li>It lies out in the sun on a sandbank, and a male calls up a cloud of bubbles through the pot on his nose.</li>
 *   <li>It drives the fish into the shallows. Fish Traps within {@code gharialTrapRadius} blocks of grown ones in the water fill sooner
 *       ({@link #trapPace}).</li>
 *   <li>A female buries her eggs in a sandbank ({@link GharialNestBlock}). Her hatchlings climb on their father's back, up to
 *       {@value #PASSENGERS} at a time, and he carries them round.</li>
 * </ul>
 */
public class GharialEntity extends HerdAnimal implements Basker {
    public static final List<String> COATS = List.of("olive", "sand", "slate");
    /** How near people may come to a wild one, in blocks. */
    public static final float SHY_RANGE = 6.0F;
    /** How near a fish has to be, and how long it is before it's hungry again, in ticks. */
    public static final double SNAP_SEARCH = 7.0;
    public static final int HUNGRY_AGAIN = 4800;
    /** How many ride on a father's back, and up to what age. */
    public static final int PASSENGERS = 4;
    private static final int RIDING_AGE = -9000;
    /** How much sooner a Fish Trap fills for each of them near it, and how many count. */
    public static final double TRAP_HELP = 0.12;
    public static final int TRAP_MOST = 3;
    /** How long she digs, in ticks. */
    public static final int DIG_TIME = 100;
    /** How many of them live near each other before there are no more eggs. */
    public static final int FULL = 7;

    private static final EntityDataAccessor<Boolean> DATA_BASKING = SynchedEntityData.defineId(GharialEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(GharialEntity.class, EntityDataSerializers.BOOLEAN);

    private int baskTicks;
    private long nextBask;
    private long nextMeal;
    /** Whether she has eggs to lay. */
    private boolean withEggs;
    /** Fish it has caught. Not saved. */
    private int fish;
    /** Client side: how far it has settled down for a bask. */
    private final Ease bask = new Ease(0.05F);

    public GharialEntity(EntityType<? extends GharialEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 34.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.17)
                .add(Attributes.WATER_MOVEMENT_EFFICIENCY, 1.0) // or it'd hang there in deep water, hardly moving
                .add(NeoForgeMod.SWIM_SPEED, 1.7)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(5, new NestGoal());
        goalSelector.addGoal(7, new SnapGoal());
        goalSelector.addGoal(8, new BankBaskGoal<>(this));
        goalSelector.addGoal(9, new LieInWaterGoal(this, () -> isBasking() || withEggs));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BASKING, false);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return AsianForests.GHARIAL_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_RANGE;
    }

    @Override
    protected boolean fearsCats() {
        return false;
    }

    @Override
    public double warnDistance() {
        return 0.0;
    }

    @Override
    public double guardDistance() {
        return 0.0;
    }

    @Override
    protected boolean charges() {
        return false;
    }

    @Override
    protected int herdFull() {
        return FULL;
    }

    /** It has all the water it wants. */
    @Override
    public boolean isThirsty() {
        return false;
    }

    @Override
    protected boolean canGraze() {
        return false;
    }

    /** Whether it has a knob on the end of its nose: the grown males do. */
    public boolean hasGhara() {
        return isMale() && !isBaby();
    }

    // --- In the water

    /** Only its eyes and nostrils show. */
    @Override
    public double getFluidJumpThreshold() {
        return getEyeHeight() - 0.06;
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.94F;
    }

    /** What the wait of a Fish Trap at {@code pos} is multiplied by for the gharials that drive the fish into it: 1 if there are none. */
    public static double trapPace(@Nullable Level level, BlockPos pos) {
        int radius = AsianForests.gharialTrapRadius();
        if (level == null || radius <= 0) {
            return 1.0;
        }
        int near = level.getEntitiesOfClass(GharialEntity.class, new AABB(pos).inflate(radius, 6.0, radius),
                gharial -> gharial.isAlive() && !gharial.isBaby() && gharial.isInWater()).size();
        return 1.0 - TRAP_HELP * Math.min(TRAP_MOST, near);
    }

    // --- Basking

    @Override
    public boolean isBasking() {
        return entityData.get(DATA_BASKING);
    }

    @Override
    public void setBasking(int ticks) {
        baskTicks = ticks;
        entityData.set(DATA_BASKING, ticks > 0);
        if (ticks <= 0) {
            nextBask = level().getGameTime() + BASK_INTERVAL;
        } else {
            getNavigation().stop();
        }
    }

    @Override
    public long nextBask() {
        return nextBask;
    }

    /** How far it has settled down for a bask, 0 to 1. Client side. */
    public float getBask(float partialTick) {
        return bask.at(partialTick);
    }

    // --- Fishing

    /** How many fish it has caught. Not saved. */
    public int fish() {
        return fish;
    }

    /** Makes it hungry now, or not before game time {@code time}. */
    public void setNextMeal(long time) {
        nextMeal = time;
    }

    /** The nearest wild fish it could go for from the water, or null. */
    @Nullable
    public Entity findFish() {
        return level().getEntities(this, getBoundingBox().inflate(SNAP_SEARCH, 4.0, SNAP_SEARCH), Otters::isPrey).stream()
                .min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It has {@code prey} between its jaws, tosses it round, and down it goes head first. */
    public void snapUp(ServerLevel level, Entity prey) {
        blow();
        playSound(AsianForests.GHARIAL_SNAP.get(), 0.9F, getVoicePitch());
        level.sendParticles(ParticleTypes.SPLASH, prey.getX(), prey.getY() + 0.4, prey.getZ(), 12, 0.3, 0.1, 0.3, 0.1);
        prey.discard();
        fish++;
        heal(6.0F);
        nextMeal = level.getGameTime() + HUNGRY_AGAIN;
    }

    // --- Eggs

    public boolean isWithEggs() {
        return withEggs;
    }

    public void setWithEggs(boolean eggs) {
        withEggs = eggs;
    }

    /** Whether she's scraping sand over her eggs. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    /** Two that are fed have eggs, not young. */
    @Override
    public void spawnChildFromBreeding(ServerLevel level, Animal partner) {
        GharialEntity mother = isMale() && partner instanceof GharialEntity other ? other : this;
        mother.setWithEggs(true);
        finalizeSpawnChildFromBreeding(level, partner, null);
    }

    /** A new day: a wild female with a male about may have eggs. */
    @Nullable
    @Override
    public SafariAnimal newDay(ServerLevel level) {
        if (isTrusting() || isBaby() || isMale() || withEggs || random.nextDouble() >= Savanna.birthChance()) {
            return null;
        }
        List<HerdAnimal> others = herd();
        withEggs = others.size() + 1 < herdFull() && others.stream().anyMatch(other -> other.isMale() && !other.isBaby());
        return null;
    }

    /** Whether there could be a nest at {@code pos}: on a sandbank, out in the open. */
    public static boolean canNestAt(Level level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced() && level.getFluidState(pos).isEmpty() && level.canSeeSky(pos)
                && level.getBlockState(pos.below()).is(AsianForests.GHARIAL_NEST_GROUND);
    }

    /** She has covered them over at {@code pos}. */
    public void lay(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, AsianForests.GHARIAL_NEST.get().defaultBlockState().setValue(GharialNestBlock.TRUSTING, isTrusting()), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.TURTLE_LAY_EGG, SoundSource.BLOCKS, 0.6F, 0.8F);
        withEggs = false;
    }

    // --- On father's back

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return hasGhara() && passenger instanceof GharialEntity young && young.isBaby() && getPassengers().size() < PASSENGERS;
    }

    /** They don't steer him. */
    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    /** One behind the other and two abreast, from his shoulders back. */
    @Override
    protected void positionRider(Entity passenger, MoveFunction callback) {
        int place = getPassengers().indexOf(passenger);
        if (place < 0) {
            return;
        }
        double back = 0.25 - (place / 2) * 0.55;
        double side = place % 2 == 0 ? 0.15 : -0.15;
        Vec3 at = new Vec3(side, getBbHeight() * 0.86, back).yRot(-yBodyRot * Mth.DEG_TO_RAD);
        callback.accept(passenger, getX() + at.x, getY() + at.y, getZ() + at.z);
    }

    private void climbOnFather() {
        if (getVehicle() instanceof GharialEntity father) {
            if (getAge() > RIDING_AGE) {
                stopRiding();
            } else {
                yBodyRot = father.yBodyRot + (getId() % 5 - 2) * 9.0F;
                setYRot(yBodyRot);
            }
            return;
        }
        if (isPassenger() || isLeashed() || getAge() > RIDING_AGE || (tickCount + getId()) % 20 != 0) {
            return;
        }
        level().getEntitiesOfClass(GharialEntity.class, getBoundingBox().inflate(2.0), father -> father.isAlive() && father.canAddPassenger(this))
                .stream().findFirst().ifPresent(this::startRiding);
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            bask.tick(isBasking());
            return;
        }
        if (isBasking() && (--baskTicks <= 0 || isInWater() || !isSunny() || isLeashed() || isFleeing())) {
            setBasking(0);
        }
        if (isBaby()) {
            climbOnFather();
        }
        if (hasGhara() && isInWater() && !isFleeing() && random.nextInt(900) == 0) {
            courtBubbles(level);
        }
    }

    /** He calls through the pot on his nose: a buzz, and a cloud of bubbles. */
    private void courtBubbles(ServerLevel level) {
        call(AsianForests.GHARIAL_BUZZ.get(), 1.2F);
        Vec3 nose = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(1.7));
        level.sendParticles(ParticleTypes.BUBBLE_POP, nose.x, getY() + 0.75, nose.z, 24, 0.35, 0.05, 0.35, 0.02);
        level.sendParticles(ParticleTypes.BUBBLE, nose.x, getY() + 0.45, nose.z, 24, 0.3, 0.1, 0.3, 0.05);
    }

    // --- The rest

    @Override
    protected SoundEvent getWarningSound() {
        return AsianForests.GHARIAL_HISS.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return AsianForests.GHARIAL_HISS.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() || isInWater() ? null : AsianForests.GHARIAL_HISS.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 700;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return AsianForests.GHARIAL_HISS.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return AsianForests.GHARIAL_HISS.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.TURTLE_SHAMBLE, 0.2F, 0.7F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("WithEggs", withEggs);
        tag.putLong("NextMeal", nextMeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        withEggs = tag.getBoolean("WithEggs");
        nextMeal = tag.getLong("NextMeal");
    }

    // --- Goals

    /** From the water it goes for a fish, and takes it with a sideways snap of its jaws. */
    private final class SnapGoal extends Goal {
        @Nullable
        private Entity prey;
        private int nextLook;
        private int ticks;

        SnapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isInWater() || isBaby() || isFleeing() || isPassenger() || level().getGameTime() < nextMeal) {
                return false;
            }
            nextLook = reducedTickDelay(40);
            prey = findFish();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && Otters.isPrey(prey) && !isFleeing() && ticks < 160;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
        }

        @Override
        public void tick() {
            if (prey == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 30.0F, 30.0F);
            Vec3 to = prey.position().subtract(position());
            double away = to.horizontalDistance();
            if (away > 2.1 || Math.abs(to.y) > 2.0) {
                // Straight at it: a fish doesn't wait for a path.
                Vec3 push = new Vec3(to.x, 0.0, to.z).normalize().scale(0.035);
                setDeltaMovement(getDeltaMovement().add(push));
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F, 9.0F));
                yBodyRot = getYRot();
                return;
            }
            snapUp(level, prey);
            prey = null;
        }

        @Override
        public void stop() {
            prey = null;
            nextLook = reducedTickDelay(100);
        }
    }

    /** She looks out a sandbank by the water, digs, and buries her eggs. */
    private final class NestGoal extends Goal {
        private static final int SEARCH = 12;

        @Nullable
        private BlockPos bank;
        private int nextLook;
        private int ticks;
        private int digging;

        NestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); // not JUMP: afloat, that's taken
        }

        @Override
        public boolean canUse() {
            if (!withEggs || --nextLook > 0 || isFleeing() || isLeashed() || isPassenger() || !(level() instanceof ServerLevel level)
                    || !EventHooks.canEntityGrief(level, GharialEntity.this)) {
                return false;
            }
            nextLook = reducedTickDelay(100);
            bank = findBank(level);
            return bank != null;
        }

        @Nullable
        private BlockPos findBank(ServerLevel level) {
            BlockPos at = blockPosition();
            for (int tries = 0; tries < 40; tries++) {
                BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        at.offset(random.nextInt(SEARCH * 2 + 1) - SEARCH, 0, random.nextInt(SEARCH * 2 + 1) - SEARCH));
                if (Math.abs(pos.getY() - at.getY()) > 4 || !canNestAt(level, pos) || !isByWater(level, pos)) {
                    continue;
                }
                var way = WayThere.planBeside(GharialEntity.this, pos, 0);
                if (way != null && way.canReach()) {
                    return pos;
                }
            }
            return null;
        }

        private boolean isByWater(ServerLevel level, BlockPos pos) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-5, -2, -5), pos.offset(5, -1, 5))) {
                if (WateringHoles.isOpenWater(level, near)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return withEggs && bank != null && !isFleeing() && ticks < 600 && canNestAt(level(), bank);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            digging = 0;
            walk();
        }

        private void walk() {
            if (bank != null) {
                getNavigation().moveTo(WayThere.planBeside(GharialEntity.this, bank, 0), 1.0);
            }
        }

        @Override
        public void tick() {
            if (bank == null || !withEggs || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atBottomCenterOf(bank);
            getLookControl().setLookAt(at);
            if (digging == 0 && position().subtract(at).horizontalDistance() > 1.9) {
                if (ticks % 20 == 0) {
                    walk();
                } else if (getNavigation().isDone()) {
                    closeIn(at);
                }
                return;
            }
            getNavigation().stop();
            entityData.set(DATA_DIGGING, true);
            if (++digging % 10 == 0) {
                BlockState ground = level.getBlockState(bank.below());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), at.x, at.y + 0.1, at.z, 10, 0.3, 0.1, 0.3, 0.1);
                playSound(ground.is(BlockTags.SAND) ? SoundEvents.SAND_HIT : SoundEvents.GRAVEL_HIT, 0.7F, 0.8F);
            }
            if (digging >= DIG_TIME) {
                lay(level, bank);
            }
        }

        @Override
        public void stop() {
            entityData.set(DATA_DIGGING, false);
            bank = null;
            getNavigation().stop();
        }
    }
}
