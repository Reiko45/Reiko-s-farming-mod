package io.github.reiko45.reikosfarming.showybird;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A bird whose cock dances for his hens on a stage of his own: a lyrebird or a bird of paradise. He clears a patch in the woods, or has a
 * {@link BirdStageBlock Bird Stage} that someone has put up for him. He sweeps it first, then shows off everything he has got; the hens
 * come and look, and may take a liking to him; and now and then he lets fall a plume.
 */
public abstract class StageBird extends LandBird {
    /** How long a display goes on, in ticks. */
    public static final int DISPLAY_TIME = 260;
    /** How far off the audience can see him from, in blocks. */
    public static final double AUDIENCE = 10.0;
    /** How often a hen who has seen a whole display takes a liking to him. */
    private static final float LIKING = 0.35F;
    /** How many of them there may be round one stage before the hens lose interest. */
    private static final int CROWD = 6;

    private int displays;
    /** Whether he's to start as soon as he's down on his stage. Not saved. */
    private boolean called;

    protected StageBird(EntityType<? extends StageBird> type, Level level) {
        super(type, level);
    }

    /** What he sings while he's at it. {@code ticks} is how far along he is. */
    protected abstract void perform(ServerLevel level, int ticks);

    /** What {@code player} gets out of having watched. */
    protected void watched(ServerLevel level, Player player) {
    }

    /** What he does for everyone else when it's over. */
    protected void bow(ServerLevel level) {
    }

    /** The feather he may let fall. */
    protected abstract Item plume();

    protected abstract double plumeChance();

    /** Whether it's on the Bird Stage at {@code stage}. */
    protected boolean isOnStage(BlockPos stage) {
        return position().distanceToSqr(BirdStageBlock.perch(stage)) < 2.0;
    }

    /** Only the cocks are something to look at. */
    @Override
    public String coat() {
        return isFemale() || isBaby() ? getKind() + "_hen" : getKind();
    }

    /** Two hens to every cock: they come to look, and he does the dancing. */
    @Override
    protected boolean isHen(int place) {
        return place % BirdStageBlock.PARTY != 0;
    }

    @Override
    public boolean canMate(Animal other) {
        return super.canMate(other) && other instanceof StageBird bird && bird.isFemale() != isFemale();
    }

    /** They spend more of their time on the ground than up in the trees. */
    @Override
    protected float perchShare() {
        return 0.4F;
    }

    public int displays() {
        return displays;
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(ShowyBirds.BIRD_STAGE.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos stage : Shores.blocksNear(level, ShowyBirds.BIRD_STAGE_POI.getKey(), blockPosition(), RANGE)) {
                if (BirdStageBlock.hasRoomFor(level, stage, this)) {
                    setHome(stage);
                    break;
                }
            }
        }
    }

    // --- The show

    /** The hen nearest him that's free to watch, or else the nearest person, or null. */
    @Nullable
    private LivingEntity audience() {
        List<StageBird> hens = hensNear(AUDIENCE);
        return hens.isEmpty() ? level().getNearestPlayer(this, AUDIENCE) : hens.getFirst();
    }

    private List<StageBird> hensNear(double range) {
        return level().getEntitiesOfClass(StageBird.class, getBoundingBox().inflate(range, 4.0, range),
                bird -> bird.isAlive() && bird.getType() == getType() && bird.isFemale() && !bird.isBaby());
    }

    /** He kicks whatever's lying about off his stage. */
    private void tidyUp() {
        for (ItemEntity litter : level().getEntitiesOfClass(ItemEntity.class, new AABB(blockPosition()).inflate(1.0, 0.5, 1.0))) {
            Vec3 out = litter.position().subtract(position()).multiply(1.0, 0.0, 1.0);
            out = out.lengthSqr() < 0.01 ? new Vec3(random.nextGaussian(), 0.0, random.nextGaussian()) : out;
            litter.setDeltaMovement(out.normalize().scale(0.28).add(0.0, 0.24, 0.0));
            litter.hasImpulse = true;
        }
        playSound(SoundEvents.GRASS_STEP, 0.6F, 1.1F);
    }

    /** It's over: whoever has watched to the end gets something out of it. */
    public void finishDisplay(ServerLevel level) {
        displays++;
        for (Player player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < AUDIENCE * AUDIENCE && player.hasLineOfSight(this)) {
                watched(level, player);
            }
        }
        bow(level);
        List<StageBird> hens = hensNear(AUDIENCE * 0.6);
        if (!hens.isEmpty() && canFallInLove() && random.nextFloat() < LIKING
                && level.getEntitiesOfClass(StageBird.class, getBoundingBox().inflate(RANGE), bird -> bird.getType() == getType()).size() < CROWD) {
            StageBird hen = hens.getFirst();
            if (hen.canFallInLove() && hen.getAge() == 0 && getAge() == 0) {
                setInLove(null);
                hen.setInLove(null);
            }
        }
        if (random.nextDouble() < plumeChance()) {
            spawnAtLocation(plume());
        }
    }

    /** Has him start his display as soon as he's down on his stage. */
    public void callToStage() {
        called = true;
    }

    /** The cock at his show; oftener on his own stage. */
    protected class DisplayGoal extends Goal {
        private int ticks;
        private boolean done;

        public DisplayGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isFemale() || isBaby() || !isIdle() || !isOut() || level().isRaining()) {
                return false;
            }
            BlockPos home = getHome();
            boolean onStage = home != null && isOnStage(home);
            if (called && (home == null || onStage)) {
                return true;
            }
            if (random.nextInt(reducedTickDelay(onStage ? 500 : home != null ? 1500 : 4000)) != 0) {
                return false;
            }
            if (home != null && !onStage) {
                // Off to his stage first.
                callToStage();
                flyTo(BirdStageBlock.perch(home), 3.0);
                return false;
            }
            return home != null || onGround() && !isPerched();
        }

        @Override
        public boolean canContinueToUse() {
            return !done && !isFlying() && getAction() == Action.DISPLAYING;
        }

        @Override
        public void start() {
            called = false;
            ticks = 0;
            done = false;
            getNavigation().stop();
            tidyUp();
            setAction(Action.DISPLAYING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (done || !(level() instanceof ServerLevel level)) {
                return;
            }
            LivingEntity audience = audience();
            if (audience != null) {
                Vec3 to = audience.position().subtract(position());
                float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 6.0F));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
            perform(level, ticks);
            if (++ticks >= DISPLAY_TIME) {
                done = true;
                finishDisplay(level);
            }
        }

        @Override
        public void stop() {
            StageBird.this.stop(Action.DISPLAYING);
        }
    }

    /** A hen comes to see what all the noise is about. */
    protected class WatchGoal extends Goal {
        @Nullable
        private StageBird cock;

        public WatchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!isFemale() || isBaby() || !isIdle() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            cock = level().getEntitiesOfClass(StageBird.class, getBoundingBox().inflate(AUDIENCE * 1.6, 6.0, AUDIENCE * 1.6),
                    bird -> bird.getType() == getType() && bird.getAction() == Action.DISPLAYING).stream().findFirst().orElse(null);
            return cock != null;
        }

        @Override
        public boolean canContinueToUse() {
            return cock != null && cock.isAlive() && cock.getAction() == Action.DISPLAYING && isIdle();
        }

        @Override
        public void tick() {
            if (cock == null) {
                return;
            }
            getLookControl().setLookAt(cock);
            if (distanceToSqr(cock) > 9.0) {
                getNavigation().moveTo(cock, 1.0);
            } else {
                getNavigation().stop();
            }
        }

        @Override
        public void stop() {
            cock = null;
        }
    }

    /** Round about his stage. */
    protected class StageFlitGoal extends FlitGoal {
        public StageFlitGoal(int interval) {
            super(interval);
        }

        @Override
        protected Vec3 homeSpot() {
            return getHome() == null ? null : BirdStageBlock.perch(getHome());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Displays", displays);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        displays = tag.getInt("Displays");
    }
}
