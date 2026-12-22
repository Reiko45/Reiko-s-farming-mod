package io.github.reiko45.reikosfarming.woodland;

import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.savanna.Ease;
import io.github.reiko45.reikosfarming.squirrel.SquirrelEntity;
import io.github.reiko45.reikosfarming.squirrel.Squirrels;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * A pine marten: chocolate brown, long and quick, with a custard yellow bib and a tail like a bottle brush.
 *
 * <ul>
 *   <li>It hunts through the treetops ({@code pineMartensHunt}): mice, and grey squirrels, that aren't used to it and don't get away. The
 *       red ones it lets be, and where the greys have gone the reds come back ({@code redSquirrelReturnChance}).</li>
 *   <li>It can't leave berries alone, and they go right through it: sooner or later a new sweet berry bush comes up behind it
 *       ({@code pineMartenSowChance}).</li>
 *   <li>It's won over with jam, eggs, honey and berries, and sleeps through the middle of the day in a
 *       {@linkplain Woodlands#MARTEN_DEN_BOX Marten Den Box}.</li>
 * </ul>
 */
public class PineMartenEntity extends BoxSleeper {
    public static final List<String> COATS = List.of("chocolate", "chestnut", "dark");
    /** How far off it sees something to hunt, how long it's after it, and how long before it hunts again, in ticks. */
    public static final double HUNT_RANGE = 20.0;
    public static final int HUNT_TIME = 400;
    public static final int HUNT_REST = 3600;
    /** How far off it goes for berries, how long it picks at them, and how long they take, in ticks. */
    public static final int BERRY_SEARCH = 12;
    public static final int BERRY_TIME = 40;
    public static final int BERRY_REST = 4800;
    /** With this many bushes within {@value #BUSH_RANGE} blocks no more come up. */
    public static final int BUSHES_FULL = 5;
    public static final int BUSH_RANGE = 8;

    private static final EntityDataAccessor<Boolean> DATA_HUNTING = SynchedEntityData.defineId(PineMartenEntity.class, EntityDataSerializers.BOOLEAN);

    private long nextHunt;
    private long nextBerries;
    /** When the seeds in it want out, as a game time, or -1 for none. */
    private long sowAt = -1;
    /** Not saved. */
    private int greysCaught;
    private int miceCaught;
    private int sown;
    /** Client side: how far into its running stretch it is. */
    private final Ease hunting = new Ease(0.15F);

    public PineMartenEntity(EntityType<? extends PineMartenEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new FleeUpGoal());
        goalSelector.addGoal(3, new TamableAnimalPanicGoal(1.5));
        goalSelector.addGoal(4, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(7, new HuntGoal());
        goalSelector.addGoal(8, new BoxGoal());
        goalSelector.addGoal(9, new RoostGoal());
        goalSelector.addGoal(10, new CurlUpGoal());
        goalSelector.addGoal(11, new BerryGoal());
        goalSelector.addGoal(12, new FollowOwnerGoal(this, 1.3, 10.0F, 3.0F));
        goalSelector.addGoal(13, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(14, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(15, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(16, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_HUNTING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Woodlands.PINE_MARTEN_FOOD;
    }

    @Override
    public SleepBoxBlock.Kind box() {
        return SleepBoxBlock.Kind.MARTEN;
    }

    @Override
    protected double spring() {
        return 0.33;
    }

    /** Through the middle of the day. */
    public static boolean sleepsNow(Level level, BlockPos pos) {
        long time = Math.floorMod(level.getDayTime(), 24000L);
        return time > 3000L && time < 9000L;
    }

    // --- Hunting

    /** Whether it's after something. Works on the client too. */
    public boolean isHunting() {
        return entityData.get(DATA_HUNTING);
    }

    public int greysCaught() {
        return greysCaught;
    }

    public int miceCaught() {
        return miceCaught;
    }

    /** How many bushes have come up behind it. Not saved. */
    public int sown() {
        return sown;
    }

    /** Whether it's hungry enough to hunt. */
    public boolean wantsToHunt() {
        return Woodlands.pineMartensHunt() && !isBaby() && !isOrderedToSit() && !isLeashed() && !isInLove() && alarm <= 0 && level().getGameTime() >= nextHunt;
    }

    /** Whether it hunts {@code animal}: a grey squirrel or a mouse, never a red squirrel, nor anything that's somebody's. */
    public static boolean isPrey(LivingEntity animal) {
        if (!animal.isAlive() || animal.hasCustomName() || animal instanceof Mob mob && mob.isLeashed() || !animal.getType().is(Woodlands.PINE_MARTEN_PREY)) {
            return false;
        }
        return !(animal instanceof SquirrelEntity squirrel) || squirrel.getCoat() != SquirrelEntity.Coat.RED;
    }

    /** The nearest it can see, or null. */
    @Nullable
    public LivingEntity findPrey() {
        return level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(HUNT_RANGE, 8.0, HUNT_RANGE), animal -> isPrey(animal) && hasLineOfSight(animal))
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** It has caught {@code prey}, and it's had enough for now. */
    public void caught(ServerLevel level, LivingEntity prey, double returnChance) {
        nextHunt = level.getGameTime() + HUNT_REST;
        heal(4.0F);
        level.sendParticles(ParticleTypes.POOF, prey.getX(), prey.getY() + 0.2, prey.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
        if (!(prey instanceof SquirrelEntity)) {
            miceCaught++;
            return;
        }
        greysCaught++;
        if (random.nextDouble() < returnChance) {
            redComesBack(level, prey.blockPosition());
        }
    }

    /** With one grey fewer about, a red squirrel comes in from somewhere near {@code pos}. Returns it, or null if there wasn't room. */
    @Nullable
    public SquirrelEntity redComesBack(ServerLevel level, BlockPos pos) {
        for (int tries = 0; tries < 24; tries++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            float distance = 6.0F + random.nextFloat() * 8.0F;
            BlockPos column = BlockPos.containing(pos.getX() + Mth.cos(angle) * distance, pos.getY(), pos.getZ() + Mth.sin(angle) * distance);
            if (!level.isLoaded(column)) {
                continue;
            }
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
            if (Math.abs(spot.getY() - pos.getY()) > 8 || !level.getBlockState(spot.below()).is(BlockTags.DIRT)) {
                continue;
            }
            SquirrelEntity red = Squirrels.ENTITY.get().create(level);
            if (red == null) {
                return null;
            }
            red.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            red.finalizeSpawn(level, level.getCurrentDifficultyAt(spot), MobSpawnType.EVENT, null);
            red.setCoat(SquirrelEntity.Coat.RED);
            level.addFreshEntity(red);
            return red;
        }
        return null;
    }

    // --- Berries

    @Override
    protected void onFed(Player player, ItemStack food) {
        if (food.is(Items.SWEET_BERRIES)) {
            eatBerries();
        }
    }

    /** It has had some, seeds and all. */
    public void eatBerries() {
        long now = level().getGameTime();
        nextBerries = now + BERRY_REST;
        sowAt = now + 300 + random.nextInt(900);
        heal(1.0F);
    }

    /** What it swallowed comes out where it is, {@code chance} of the time with a bush in it. Returns whether one came up. */
    public boolean sow(ServerLevel level, double chance) {
        sowAt = -1;
        BlockPos at = blockPosition();
        BlockState there = level.getBlockState(at);
        BlockState bush = Blocks.SWEET_BERRY_BUSH.defaultBlockState();
        if (!there.isAir() && !there.is(Blocks.SHORT_GRASS) || !bush.canSurvive(level, at) || random.nextDouble() >= chance) {
            return false;
        }
        int about = 0;
        for (BlockPos near : BlockPos.betweenClosed(at.offset(-BUSH_RANGE, -3, -BUSH_RANGE), at.offset(BUSH_RANGE, 3, BUSH_RANGE))) {
            if (level.getBlockState(near).is(Blocks.SWEET_BERRY_BUSH) && ++about >= BUSHES_FULL) {
                return false;
            }
        }
        level.setBlock(at, bush, Block.UPDATE_ALL);
        level.playSound(null, at, SoundEvents.SWEET_BERRY_BUSH_PLACE, getSoundSource(), 0.7F, 1.0F);
        sown++;
        return true;
    }

    /** Prickles don't bother it. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return source.is(DamageTypes.SWEET_BERRY_BUSH) || super.isInvulnerableTo(source);
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motionMultiplier) {
        if (!state.is(Blocks.SWEET_BERRY_BUSH)) {
            super.makeStuckInBlock(state, motionMultiplier);
        }
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level) {
            if (sowAt >= 0 && level.getGameTime() >= sowAt && onGround() && !isAsleep() && level.getBlockState(blockPosition().below()).is(BlockTags.DIRT)) {
                sow(level, EventHooks.canEntityGrief(level, this) ? Woodlands.pineMartenSowChance() : 0.0);
            }
        } else {
            hunting.tick(isHunting());
        }
    }

    /** How flat out it's running after something, 0 to 1. Client side. */
    public float getHunting(float partialTick) {
        return hunting.at(partialTick);
    }

    // --- Sounds

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : level().isNight() && !isTame() && random.nextInt(4) == 0 ? Woodlands.PINE_MARTEN_CRY.get() : Woodlands.PINE_MARTEN_CHATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 320;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Woodlands.PINE_MARTEN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Woodlands.PINE_MARTEN_HURT.get();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("NextHunt", nextHunt);
        tag.putLong("NextBerries", nextBerries);
        tag.putLong("SowAt", sowAt);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextHunt = tag.getLong("NextHunt");
        nextBerries = tag.getLong("NextBerries");
        sowAt = tag.contains("SowAt") ? tag.getLong("SowAt") : -1;
    }

    // --- Goals

    /** Over the ground, and up the trunk after it. */
    private final class HuntGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;
        private boolean climbing;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if ((tickCount + getId()) % 40 > 1 || !wantsToHunt() || isBedtime() || isInWater()) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < HUNT_TIME && wantsToHunt() && isPrey(prey) && distanceToSqr(prey) < 32.0 * 32.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            climbing = false;
            setAsleep(false);
            entityData.set(DATA_HUNTING, true);
        }

        @Override
        public void tick() {
            if (prey == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey, 30.0F, 30.0F);
            Vec3 to = prey.position().add(0.0, prey.getBbHeight() * 0.4, 0.0).subtract(position());
            if (distanceToSqr(prey) < 1.7 && ticks > 5) {
                swing(InteractionHand.MAIN_HAND);
                prey.hurt(damageSources().mobAttack(PineMartenEntity.this), 8.0F);
                if (!prey.isAlive()) {
                    LivingEntity dinner = prey;
                    prey = null;
                    caught(level, dinner, Woodlands.redSquirrelReturnChance());
                }
                return;
            }
            boolean up = to.y > 1.2 && to.horizontalDistanceSqr() < 2.5 * 2.5;
            if (up != climbing) {
                climbing = up;
                setNoGravity(up);
            }
            if (up) {
                // It's gone up its tree, and it's not the only one who can do that.
                getNavigation().stop();
                fallDistance = 0.0F;
                setDeltaMovement(to.normalize().scale(0.26));
                float heading = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(heading);
                yBodyRot = heading;
            } else if (ticks % 8 == 1 || getNavigation().isDone()) {
                getNavigation().moveTo(prey, 1.7);
            }
        }

        @Override
        public void stop() {
            if (prey != null) {
                // It got away. It'll be a while before it tries again.
                nextHunt = Math.max(nextHunt, level().getGameTime() + HUNT_REST / 6);
            }
            prey = null;
            setNoGravity(false);
            entityData.set(DATA_HUNTING, false);
            getNavigation().stop();
        }
    }

    /** To a bush with ripe berries on, for some of them. */
    private final class BerryGoal extends Goal {
        @Nullable
        private BlockPos bush;
        @Nullable
        private Path path;
        private int ticks;
        private int picking;
        private int nextLook;

        BerryGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean isRipe(BlockPos pos) {
            BlockState state = level().getBlockState(pos);
            return state.is(Blocks.SWEET_BERRY_BUSH) && state.getValue(SweetBerryBushBlock.AGE) >= 2;
        }

        private boolean isUpForIt() {
            return EventHooks.canEntityGrief(level(), PineMartenEntity.this) && !isBaby() && !isAsleep() && !isOrderedToSit() && !isLeashed() && !isInLove() && alarm <= 0 && level().getGameTime() >= nextBerries;
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !onGround() || !isUpForIt()) {
                return false;
            }
            nextLook = reducedTickDelay(80 + random.nextInt(40));
            int tries = 0;
            for (BlockPos pos : BlockPos.withinManhattan(blockPosition(), BERRY_SEARCH, 3, BERRY_SEARCH)) {
                if (isRipe(pos)) {
                    Path way = WayThere.planBeside(PineMartenEntity.this, pos.immutable(), 0);
                    if (way != null && way.canReach()) {
                        bush = pos.immutable();
                        path = way;
                        return true;
                    }
                    if (++tries >= 3) {
                        break;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return bush != null && ticks < 260 && isUpForIt() && isRipe(bush);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            picking = 0;
            getNavigation().moveTo(path, 1.0);
        }

        @Override
        public void tick() {
            if (bush == null) {
                return;
            }
            ticks++;
            Vec3 at = Vec3.atCenterOf(bush);
            getLookControl().setLookAt(at);
            if (picking == 0 && position().subtract(at).horizontalDistanceSqr() > 1.7 * 1.7) {
                if (getNavigation().isDone() && ticks % 10 == 0) {
                    getNavigation().moveTo(at.x, bush.getY(), at.z, 1.0);
                }
                return;
            }
            if (picking++ == 0) {
                getNavigation().stop();
            }
            if (picking >= BERRY_TIME) {
                BlockPos eaten = bush;
                bush = null;
                level().setBlock(eaten, level().getBlockState(eaten).setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_ALL);
                playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.8F, 1.1F);
                eatBerries();
            }
        }

        @Override
        public void stop() {
            bush = null;
            path = null;
            getNavigation().stop();
        }
    }
}
