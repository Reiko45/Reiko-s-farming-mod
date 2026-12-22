package io.github.reiko45.reikosfarming.nocturnal;

import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.critter.WayThere;
import io.github.reiko45.reikosfarming.den.DenBlockEntity;
import io.github.reiko45.reikosfarming.den.DenDweller;
import io.github.reiko45.reikosfarming.den.Dens;
import io.github.reiko45.reikosfarming.den.DigDenGoal;
import io.github.reiko45.reikosfarming.den.EnterDenGoal;
import io.github.reiko45.reikosfarming.den.MouthedDenBlock;
import io.github.reiko45.reikosfarming.savanna.Ease;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * An aardvark: a pig's snout, a hare's ears and a kangaroo's tail. It's up all night, and it digs.
 *
 * <ul>
 *   <li>It digs itself an {@link AardvarkBurrowBlock Aardvark Burrow} ({@code aardvarksDig}) in open ground, away from tilled fields, and
 *       sleeps the day in it. Frightened, it bolts down the nearest one. Pangolins may move in with it.</li>
 *   <li>At night it laps up the termites of any Termite Mound near.</li>
 *   <li>The Aardvark Cucumber grows from nothing but a seed that has been through an aardvark: one that has had a cucumber, out of your
 *       hand or off a ripe vine, leaves Manure a while later ({@code aardvarkSeedTime}), and a new vine comes up there.</li>
 * </ul>
 */
public class AardvarkEntity extends NightForager implements DenDweller {
    public static final List<String> COATS = List.of("sandy", "dusky");
    public static final float SHY_DISTANCE = 7.0F;
    /** How near a wild one lets anything that might eat it, in blocks. */
    private static final double SCARE_RANGE = 8.0;
    /** How far it looks for a burrow, and how long it stays down one it bolted into, in ticks. */
    public static final int BURROW_SEARCH = 24;
    public static final int HIDE_TIME = 200;
    /** How far off it can smell a ripe cucumber, and how long it takes to dig one up, in ticks. */
    public static final int VINE_SEARCH = 12;
    public static final int VINE_DIG_TIME = 50;

    private static final EntityDataAccessor<Boolean> DATA_DIGGING = SynchedEntityData.defineId(AardvarkEntity.class, EntityDataSerializers.BOOLEAN);

    @Nullable
    private BlockPos den;
    /** Ticks till the seeds in it come out again, or 0 if there aren't any. */
    private int seedIn;
    /** How many vines have come up after it. Not saved. */
    private int planted;
    /** Client side. */
    private final Ease digging = new Ease(0.12F);

    public AardvarkEntity(EntityType<? extends AardvarkEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 18.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    protected void addOwnGoals() {
        super.addOwnGoals();
        goalSelector.addGoal(0, new EnterDenGoal<>(this, this::isFleeing, this::nearestBurrow, () -> 1.7, () -> level().getGameTime() + HIDE_TIME));
        goalSelector.addGoal(7, new EnterDenGoal<>(this, this::isBedtime, this::den, () -> 1.1, () -> 0L));
        goalSelector.addGoal(8, new BurrowGoal());
        goalSelector.addGoal(8, new CucumberGoal());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DIGGING, false);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    protected TagKey<Item> food() {
        return Nocturnals.AARDVARK_FOOD;
    }

    @Override
    protected float shyDistance() {
        return SHY_DISTANCE;
    }

    @Override
    protected double runSpeed() {
        return 1.6;
    }

    // --- Its burrow

    @Nullable
    @Override
    public BlockPos getDenPos() {
        return den;
    }

    @Override
    public void setDenPos(@Nullable BlockPos pos) {
        den = pos == null ? null : pos.immutable();
    }

    private boolean isBedtime() {
        return !level().isNight() && !isLeashed() && !isInLove();
    }

    /** With a burrow to go to, it sleeps in that. */
    @Override
    protected boolean canSleepHere() {
        return super.canSleepHere() && den() == null;
    }

    /** The nearest burrow it can bolt into, its own or not. */
    @Nullable
    private DenBlockEntity nearestBurrow() {
        return level() instanceof ServerLevel level ? Nocturnals.burrowsNear(level, blockPosition(), BURROW_SEARCH).stream()
                .filter(burrow -> burrow.canAdmit(this)).findFirst().orElse(null) : null;
    }

    /** Whether it's digging. Works on the client too. */
    public boolean isDigging() {
        return entityData.get(DATA_DIGGING);
    }

    private void setDigging(boolean on) {
        entityData.set(DATA_DIGGING, on);
    }

    /** How far into digging it is, 0 to 1. Client side. */
    public float getDigging(float partialTick) {
        return digging.at(partialTick);
    }

    // --- Cucumbers

    /** It has had a cucumber, seeds and all. */
    public void swallowSeeds() {
        if (seedIn <= 0) {
            seedIn = Math.max(1, Nocturnals.aardvarkSeedTime());
        }
        heal(3.0F);
    }

    /** Whether there are seeds in it still to come out. */
    public boolean isFull() {
        return seedIn > 0;
    }

    /** How many vines have come up after it. Not saved. */
    public int planted() {
        return planted;
    }

    @Override
    protected void usePlayerItem(Player player, InteractionHand hand, ItemStack stack) {
        if (stack.is(Nocturnals.AARDVARK_CUCUMBER.get())) {
            swallowSeeds();
        }
        super.usePlayerItem(player, hand, stack);
    }

    /** Out they come: Manure, and a cucumber vine in the first open ground near its feet. Returns where that is, or null. */
    @Nullable
    public BlockPos leaveSeeds(ServerLevel level) {
        seedIn = 0;
        spawnAtLocation(Composting.MANURE.get());
        playSound(SoundEvents.ROOTED_DIRT_PLACE, 0.6F, 0.9F);
        BlockState vine = Nocturnals.CUCUMBER_VINE.get().defaultBlockState();
        BlockPos at = blockPosition();
        for (int i = 0; i < 16; i++) {
            BlockPos spot = i == 0 ? at : at.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            if (level.getBlockState(spot).canBeReplaced() && level.getFluidState(spot).isEmpty() && !level.getBlockState(spot).is(vine.getBlock())
                    && vine.canSurvive(level, spot)) {
                level.setBlock(spot, vine, Block.UPDATE_ALL);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, spot.getX() + 0.5, spot.getY() + 0.3, spot.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.0);
                planted++;
                return spot;
            }
        }
        return null;
    }

    // --- Each tick

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            digging.tick(isDigging());
            return;
        }
        if (!isTrusting() && !isAsleep() && !isFleeing() && !isPassenger() && (tickCount + getId()) % 10 == 0) {
            level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SCARE_RANGE, 3.0, SCARE_RANGE),
                            other -> other.isAlive() && other.getType().is(Nocturnals.THREATS) && hasLineOfSight(other))
                    .stream().findFirst().ifPresent(threat -> bolt(threat.position()));
        }
        if (seedIn > 0 && --seedIn == 0) {
            if (isAsleep() || isInWater() || !onGround()) {
                seedIn = 100; // not here
            } else {
                leaveSeeds(level);
            }
        }
    }

    // --- The rest

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isAsleep() ? null : Nocturnals.AARDVARK_SNUFFLE.get();
    }

    @Override
    protected SoundEvent getLapSound() {
        return Nocturnals.AARDVARK_SNUFFLE.get();
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Nocturnals.AARDVARK_GRUNT.get();
    }

    @Override
    protected SoundEvent getAlarmSound() {
        return Nocturnals.AARDVARK_GRUNT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Nocturnals.AARDVARK_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Nocturnals.AARDVARK_DEATH.get();
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.PIG_STEP, 0.12F, 0.8F);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (den != null) {
            tag.put("Den", NbtUtils.writeBlockPos(den));
        }
        if (seedIn > 0) {
            tag.putInt("SeedIn", seedIn);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        den = NbtUtils.readBlockPos(tag, "Den").orElse(null);
        seedIn = tag.getInt("SeedIn");
    }

    // --- Goals

    /** With nowhere to live, a wild one moves into a burrow nearby, or digs one. */
    private final class BurrowGoal extends DigDenGoal<AardvarkEntity> {
        private Direction mouth = Direction.NORTH;

        BurrowGoal() {
            super(AardvarkEntity.this);
        }

        @Override
        protected boolean wantsToDig(ServerLevel level) {
            return Nocturnals.aardvarksDig() && !isBaby() && !isTrusting() && isAtEase() && den() == null;
        }

        @Nullable
        @Override
        protected DenBlockEntity findDen(ServerLevel level) {
            return Nocturnals.burrowsNear(level, blockPosition(), BURROW_SEARCH).stream().filter(burrow -> burrow.hasRoomFor(getType()))
                    .findFirst().orElse(null);
        }

        @Nullable
        @Override
        protected BlockPos findSpot(ServerLevel level) {
            for (int tries = 0; tries < 16; tries++) {
                int x = getBlockX() + random.nextInt(17) - 8;
                int z = getBlockZ() + random.nextInt(17) - 8;
                BlockPos spot = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                if (Math.abs(spot.getY() - getBlockY()) <= 3 && isSpot(level, spot)) {
                    return spot;
                }
            }
            return null;
        }

        @Override
        protected boolean isSpot(ServerLevel level, BlockPos pos) {
            if (!Dens.canDigAt(level, pos, Nocturnals.AARDVARK_DIGGABLE) || level.getBlockState(pos).is(Nocturnals.CUCUMBER_VINE)) {
                return false;
            }
            Direction side = Dens.mouthSide(level, pos, getDirection().getOpposite());
            if (side == null) {
                return false;
            }
            mouth = side;
            return true;
        }

        @Override
        protected BlockState newDen() {
            return Nocturnals.AARDVARK_BURROW.get().defaultBlockState().setValue(MouthedDenBlock.FACING, mouth);
        }

        @Override
        protected SoundEvent digSound() {
            return SoundEvents.ROOTED_DIRT_BREAK;
        }

        @Override
        protected void setDigging(boolean digging) {
            AardvarkEntity.this.setDigging(digging);
        }
    }

    /** At night it goes to a ripe cucumber it has got wind of, and digs it up. The vine grows more. */
    private final class CucumberGoal extends Goal {
        private static final int GIVE_UP_TIME = 300;

        @Nullable
        private BlockPos vine;
        @Nullable
        private Path path;
        private int ticks;
        private int dug;
        private int nextLook;

        CucumberGoal() {
            setFlags(java.util.EnumSet.copyOf(BUSY));
        }

        private boolean isHungry() {
            return !isFull() && isAtEase() && !isBaby() && level().isNight();
        }

        @Override
        public boolean canUse() {
            if (--nextLook > 0 || !isHungry()) {
                return false;
            }
            nextLook = reducedTickDelay(60 + random.nextInt(40));
            BlockPos at = blockPosition();
            for (BlockPos pos : BlockPos.withinManhattan(at, VINE_SEARCH, 3, VINE_SEARCH)) {
                if (CucumberVineBlock.isRipe(level().getBlockState(pos))) {
                    Path way = WayThere.plan(AardvarkEntity.this, pos.immutable(), 1);
                    if (way != null && way.canReach()) {
                        vine = pos.immutable();
                        path = way;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return vine != null && isHungry() && ticks < GIVE_UP_TIME && CucumberVineBlock.isRipe(level().getBlockState(vine));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            dug = 0;
            getNavigation().moveTo(path, 1.0);
        }

        @Override
        public void tick() {
            if (vine == null || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            Vec3 middle = Vec3.atBottomCenterOf(vine);
            getLookControl().setLookAt(middle);
            if (dug == 0 && position().multiply(1.0, 0.0, 1.0).distanceToSqr(middle.multiply(1.0, 0.0, 1.0)) > 1.7 * 1.7) {
                if (getNavigation().isDone()) {
                    closeIn(middle);
                }
                return;
            }
            if (dug++ == 0) {
                getNavigation().stop();
                setDigging(true);
            }
            if (dug % 12 == 1) {
                playSound(SoundEvents.ROOTED_DIRT_BREAK, 0.6F, getVoicePitch());
            }
            if (dug >= VINE_DIG_TIME) {
                CucumberVineBlock.pick(level, vine);
                playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.8F);
                swallowSeeds();
                vine = null;
            }
        }

        @Override
        public void stop() {
            vine = null;
            path = null;
            setDigging(false);
            getNavigation().stop();
        }
    }
}
