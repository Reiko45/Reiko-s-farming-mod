package io.github.reiko45.reikosfarming.shorebird;

import io.github.reiko45.reikosfarming.sealife.SeaLife;
import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A flamingo (see {@link Shorebirds}): pink, long in the leg and longer in the neck.
 *
 * <ul>
 *   <li>It wades in the shallows and feeds with its head upside down ({@link FilterGoal}), and rests on one leg.</li>
 *   <li>Three or more of them dance: all together, heads up, left, right, wings out ({@link DanceGoal}).</li>
 *   <li>It's as pink as what it eats: each krill from the hand makes it a shade pinker, up to scarlet, and it fades again without
 *       ({@link #FADE_TIME}).</li>
 *   <li>Now and then in the morning it drops a Flamingo Feather ({@code flamingoFeatherChance}); the pinkest most often.</li>
 * </ul>
 */
public class FlamingoEntity extends ShoreBird {
    /** The shades, from almost white to scarlet, and what a wild one is. */
    public static final int PALEST = 0;
    public static final int WILD = 1;
    public static final int PINKEST = 3;
    /** How long a shade lasts without krill, in ticks: three days. */
    public static final int FADE_TIME = 72000;
    /** How many it takes to dance, how near one another, and how long they do. */
    public static final int DANCERS = 3;
    public static final double DANCE_RANGE = 10.0;
    public static final int DANCE_TIME = 400;

    /** What it's doing: nothing in particular, feeding upside down, resting on one leg, or dancing. */
    public enum Action {
        NONE, FILTERING, RESTING, DANCING
    }

    private int fadeTicks;
    private long featherDay = NEVER;
    private int danceTicks;
    /** Not saved. */
    private int dances;

    public FlamingoEntity(EntityType<? extends FlamingoEntity> type, Level level) {
        super(type, level);
        getNavigation().setCanFloat(false); // it wades
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new DanceGoal());
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new RestGoal());
        goalSelector.addGoal(6, new FilterGoal());
        goalSelector.addGoal(7, new RoamGoal(4000) {
            @Override
            protected boolean suits(BlockPos pos) {
                return Shores.isWater(level(), pos);
            }
        });
        goalSelector.addGoal(8, new RandomStrollGoal(this, 0.8, 200));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    /** How pink it is, from {@value #PALEST} to {@value #PINKEST}. */
    public int getPinkness() {
        return kindId();
    }

    public void setPinkness(int pinkness) {
        setKindId(Mth.clamp(pinkness, PALEST, PINKEST));
        fadeTicks = 0;
    }

    public Action getAction() {
        int action = actionId();
        return action >= 0 && action < Action.values().length ? Action.values()[action] : Action.NONE;
    }

    private void setAction(Action action) {
        setActionId(action.ordinal());
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    protected int hungerTime() {
        return 4000;
    }

    @Override
    protected double flushRadius() {
        return 5.0;
    }

    @Override
    protected double cruise() {
        return 0.38;
    }

    @Override
    protected SoundEvent call() {
        return Shorebirds.FLAMINGO_HONK.get();
    }

    public int dances() {
        return dances;
    }

    /** Whether it's standing in the shallows, or could at {@code pos}: water one block deep on a firm bottom. */
    public static boolean isWading(Level level, BlockPos pos) {
        return Shores.isWater(level, pos) && Shores.isOpen(level, pos.above()) && level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (++fadeTicks >= FADE_TIME) {
            fadeTicks = 0;
            if (getPinkness() > WILD) {
                setPinkness(getPinkness() - 1);
            }
        }
        if (tickCount % 200 == 0 && !isBaby() && !isFlying()) {
            long day = level.getDayTime() / 24000L;
            if (featherDay == NEVER) {
                featherDay = day;
            } else if (day != featherDay && isOut()) {
                featherDay = day;
                moult();
            }
        }
    }

    /** A feather may come loose, twice as often from a bright one. Returns whether it did. */
    public boolean moult() {
        if (random.nextDouble() >= Shorebirds.featherChance() * (getPinkness() >= 2 ? 2.0 : 1.0)) {
            return false;
        }
        spawnAtLocation(new ItemStack(Shorebirds.FLAMINGO_FEATHER.get()), 0.8F);
        return true;
    }

    // --- Hand feeding and chicks

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(SeaLife.KRILL.get());
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!isFood(stack) || isBaby()) {
            return super.mobInteract(player, hand);
        }
        InteractionResult result = super.mobInteract(player, hand);
        if (!result.consumesAction()) {
            if (isTrusting() && getPinkness() >= PINKEST && !isHungry()) {
                return InteractionResult.PASS;
            }
            usePlayerItem(player, hand, stack);
            result = InteractionResult.sidedSuccess(level().isClientSide());
        }
        if (level() instanceof ServerLevel level) {
            fed();
            setTrusting(true);
            setPinkness(getPinkness() + 1);
            level.sendParticles(ParticleTypes.CHERRY_LEAVES, getX(), getY() + 1.2, getZ(), 6, 0.3, 0.2, 0.3, 0.02);
            playSound(net.minecraft.sounds.SoundEvents.PARROT_EAT, 0.8F, 0.7F);
        }
        return result;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob otherParent) {
        FlamingoEntity chick = Shorebirds.FLAMINGO.get().create(level);
        if (chick != null) {
            chick.setPinkness(WILD);
            chick.setTrusting(true);
        }
        return chick;
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        int roll = level.getRandom().nextInt(10);
        setPinkness(roll < 2 ? PALEST : roll < 9 ? WILD : 2);
        return super.finalizeSpawn(level, difficulty, spawnType, groupData);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? Shorebirds.CHICK.get() : super.getAmbientSound();
    }

    // --- Saving

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Pinkness", getPinkness());
        tag.putInt("FadeTicks", fadeTicks);
        if (featherDay != NEVER) {
            tag.putLong("FeatherDay", featherDay);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setPinkness(tag.contains("Pinkness") ? tag.getInt("Pinkness") : WILD);
        fadeTicks = tag.getInt("FadeTicks");
        featherDay = tag.contains("FeatherDay") ? tag.getLong("FeatherDay") : NEVER;
    }

    // --- Dancing

    /** Starts them all dancing, it and every flamingo about, if there are enough of them. Returns how many. */
    public int startDance() {
        List<FlamingoEntity> flock = level().getEntitiesOfClass(FlamingoEntity.class, getBoundingBox().inflate(DANCE_RANGE, 4.0, DANCE_RANGE),
                bird -> bird.isAlive() && !bird.isBaby() && !bird.isFlying() && bird.danceTicks == 0);
        if (flock.size() < DANCERS) {
            return 0;
        }
        for (FlamingoEntity bird : flock) {
            bird.danceTicks = DANCE_TIME;
            bird.dances++;
        }
        playSound(call(), 1.2F, getVoicePitch());
        return flock.size();
    }

    public boolean isDancing() {
        return danceTicks > 0;
    }

    /** All of them together: a step this way, a step that way, heads turning in time. */
    private final class DanceGoal extends Goal {
        private float facing;

        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (danceTicks > 0) {
                return true;
            }
            return !isBaby() && isOut() && !isFlying() && random.nextInt(reducedTickDelay(5000)) == 0 && startDance() > 0;
        }

        @Override
        public boolean canContinueToUse() {
            return danceTicks > 0 && !isFlying();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.DANCING);
            facing = getYRot();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            danceTicks--;
            // Up and down the shallows together: everyone turns at the same moment, by the world's clock.
            long beat = level().getGameTime() / 60L;
            float way = beat % 2 == 0 ? 90.0F : -90.0F;
            setYRot(Mth.approachDegrees(getYRot(), way, 12.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            Vec3 step = Vec3.directionFromRotation(0.0F, way).scale(0.6);
            BlockPos ahead = BlockPos.containing(position().add(step));
            if (isWading(level(), ahead) || Shores.isOpen(level(), ahead) && !level().getBlockState(ahead.below()).getCollisionShape(level(), ahead.below()).isEmpty()) {
                getMoveControl().setWantedPosition(getX() + step.x, getY(), getZ() + step.z, 0.45);
            }
            if (danceTicks % 90 == 0 && random.nextInt(3) == 0) {
                playSound(call(), 0.8F, getVoicePitch());
            }
        }

        @Override
        public void stop() {
            danceTicks = 0;
            setAction(Action.NONE);
        }
    }

    // --- Feeding and resting

    /** It wades out into the shallows, puts its head down between its feet, and sifts the water. */
    private final class FilterGoal extends Goal {
        @Nullable
        private BlockPos spot;
        private int ticks;
        private int time;

        FilterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlying() || !isOut() || random.nextInt(reducedTickDelay(isHungry() ? 80 : 400)) != 0) {
                return false;
            }
            spot = isWading(level(), blockPosition()) && random.nextInt(3) != 0 ? blockPosition()
                    : Shores.nearest(level(), blockPosition(), 14, 4, pos -> isWading(level(), pos) && random.nextInt(4) == 0);
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return spot != null && isWading(level(), spot) && ticks < 700 && time > 0;
        }

        @Override
        public void start() {
            ticks = 0;
            time = 160 + random.nextInt(240);
            if (spot != null) {
                getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.9);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (spot == null) {
                return;
            }
            if (!isWading(level(), blockPosition()) && getAction() != Action.FILTERING) {
                if (ticks % 40 == 0) {
                    getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0.9);
                }
                if (ticks == 200 && getNavigation().isDone()) {
                    flyTo(Vec3.atBottomCenterOf(spot), 3.0);
                }
                return;
            }
            getNavigation().stop();
            setAction(Action.FILTERING);
            if (--time % 30 == 0 && level() instanceof ServerLevel level) {
                Vec3 bill = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(0.5));
                level.sendParticles(ParticleTypes.SPLASH, bill.x, spot.getY() + 0.95, bill.z, 5, 0.12, 0.02, 0.12, 0.02);
                playSound(Shorebirds.DABBLE.get(), 0.4F, 1.0F);
            }
            if (time <= 0) {
                fed();
            }
        }

        @Override
        public void stop() {
            spot = null;
            setAction(Action.NONE);
        }
    }

    /** It stands on one leg, its neck curled back, for a good while; all night if it's dark. */
    private final class RestGoal extends Goal {
        private int time;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return !isBaby() && !isFlying() && getAction() == Action.NONE && getNavigation().isDone() && (onGround() || isInWater())
                    && random.nextInt(reducedTickDelay(isOut() ? 900 : 60)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return !isFlying() && (--time > 0 || !isOut());
        }

        @Override
        public void start() {
            time = 100 + random.nextInt(200);
            getNavigation().stop();
            setAction(Action.RESTING);
        }

        @Override
        public void stop() {
            setAction(Action.NONE);
        }
    }
}
