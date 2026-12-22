package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * A crane (see {@link WetlandBirds}): as tall as you are, and it dances.
 *
 * <ul>
 *   <li>Two of them together bow, leap with their wings out, and toss a stick in the air ({@link DanceGoal}), now and then by day and
 *       when one of a pair is fed. Whoever sees a dance to its end is wished a long life ({@code craneBlessingTime}).</li>
 *   <li>They look after rice: it grows faster in a Paddy Field with a crane about ({@code craneRiceBonus}).</li>
 *   <li>A pair comes to live by Paper Cranes hung near shallow water ({@link PaperCranesBlock}).</li>
 * </ul>
 */
public class CraneEntity extends MarshBird {
    public static final String SANDHILL = "sandhill";
    public static final String WHOOPING = "whooping";
    public static final String RED_CROWNED = "red_crowned";
    public static final String GREY_CROWNED = "grey_crowned";
    public static final List<String> KINDS = List.of(SANDHILL, WHOOPING, RED_CROWNED, GREY_CROWNED);
    /** How near its partner it dances, how long, and how far off people see it, in blocks and ticks. */
    public static final double DANCE_RANGE = 9.0;
    public static final int DANCE_TIME = 360;
    public static final double WATCH_RANGE = 16.0;
    /** One round of the dance, in ticks: a bow, a leap, and a stick tossed up. */
    public static final int ROUND = 120;
    public static final int LEAP_AT = 40;
    public static final int TOSS_AT = 76;

    private int danceTicks;
    @Nullable
    private CraneEntity partner;
    /** Whether it's the one that began the dance. */
    private boolean leads;
    private long danceDay = NEVER;
    /** Not saved. */
    private int dances;

    public CraneEntity(EntityType<? extends CraneEntity> type, Level level) {
        super(type, level);
        getNavigation().setCanFloat(false); // it wades
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new DanceGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(5, new RestGoal());
        goalSelector.addGoal(6, new ProbeGoal(300));
        goalSelector.addGoal(7, new RoamGoal(5000));
        goalSelector.addGoal(8, new SoarGoal(9000));
        goalSelector.addGoal(9, new RandomStrollGoal(this, 0.8, 160));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return WetlandBirds.CRANE_FOOD;
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    protected int hungerTime() {
        return 5000;
    }

    @Override
    protected double flushRadius() {
        return 6.0;
    }

    @Override
    protected double cruise() {
        return 0.38;
    }

    @Override
    protected SoundEvent call() {
        return WetlandBirds.CRANE_CALL.get();
    }

    public int dances() {
        return dances;
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(WetlandBirds.PAPER_CRANES.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos cranes : Shores.blocksNear(level, WetlandBirds.PAPER_CRANES_POI.getKey(), blockPosition(), RANGE)) {
                if (PaperCranesBlock.residents(level, cranes).size() < PaperCranesBlock.PAIR) {
                    setHome(cranes);
                    break;
                }
            }
        }
    }

    /** Feed one with its partner by and, the first time each day, they dance. */
    @Override
    protected void onFed(ServerLevel level, Player player) {
        long day = level.getDayTime() / 24000L;
        if (day != danceDay && isOut()) {
            startDance();
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        FlockData flock = groupData instanceof FlockData data ? data : new FlockData(kindFor(level));
        setKind(flock.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, flock);
    }

    /** Grey crowned cranes where it's hot, red-crowned ones where it's cold, and sandhill and a few whooping cranes between. */
    private String kindFor(ServerLevelAccessor level) {
        float warmth = level.getBiome(blockPosition()).value().getBaseTemperature();
        int roll = level.getRandom().nextInt(10);
        if (warmth >= 1.0F) {
            return roll < 8 ? GREY_CROWNED : SANDHILL;
        }
        if (warmth <= 0.4F) {
            return roll < 7 ? RED_CROWNED : WHOOPING;
        }
        return roll < 5 ? SANDHILL : roll < 7 ? WHOOPING : roll < 9 ? RED_CROWNED : GREY_CROWNED;
    }

    private static final class FlockData extends AgeableMob.AgeableMobGroupData {
        private final String kind;

        FlockData(String kind) {
            super(0.2F);
            this.kind = kind;
        }
    }

    // --- Dancing

    /** Another grown crane close by that's free to dance, or null. */
    @Nullable
    private CraneEntity findPartner() {
        CraneEntity best = null;
        for (CraneEntity other : level().getEntitiesOfClass(CraneEntity.class, getBoundingBox().inflate(DANCE_RANGE, 3.0, DANCE_RANGE),
                other -> other != this && other.isAlive() && !other.isBaby() && !other.isFlying() && other.danceTicks == 0)) {
            if (best == null || other.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = other;
            }
        }
        return best;
    }

    /** It starts to dance with the nearest crane. Returns whether there was one. */
    public boolean startDance() {
        CraneEntity other = isBaby() || isFlying() || danceTicks > 0 ? null : findPartner();
        if (other == null) {
            return false;
        }
        begin(other, true);
        other.begin(this, false);
        playSound(call(), 1.6F, getVoicePitch());
        return true;
    }

    private void begin(CraneEntity with, boolean first) {
        partner = with;
        leads = first;
        danceTicks = DANCE_TIME;
        danceDay = level().getDayTime() / 24000L;
        dances++;
    }

    public boolean isDancing() {
        return danceTicks > 0;
    }

    /** How far into a round of the dance it is, in ticks. The one that follows is a beat behind. Works on the client too. */
    public float danceStep(float partialTick) {
        return (actionTicks(partialTick) + (getId() % 2 == 0 ? 0.0F : ROUND / 2.0F)) % ROUND;
    }

    private int step() {
        return (DANCE_TIME - danceTicks + (getId() % 2 == 0 ? 0 : ROUND / 2)) % ROUND;
    }

    /** The dance is done: everyone who saw it is wished a long life. Returns how many did. */
    public int bless(ServerLevel level) {
        int time = WetlandBirds.craneBlessingTime();
        if (time <= 0) {
            return 0;
        }
        int watched = 0;
        for (Player player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.distanceToSqr(this) < WATCH_RANGE * WATCH_RANGE && player.hasLineOfSight(this)) {
                player.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, time, 0, true, true), this);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, true), this);
                watched++;
            }
        }
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.8, getZ(), 6, 0.6, 0.4, 0.6, 0.0);
        return watched;
    }

    /** The two of them face each other: down in a bow, up in a leap with their wings out, and a stick thrown in the air. */
    private final class DanceGoal extends Goal {
        DanceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (danceTicks > 0) {
                return true;
            }
            return !isBaby() && isOut() && !isFlying() && !isInLove() && getAction() == Action.NONE && random.nextInt(reducedTickDelay(4000)) == 0 && startDance();
        }

        @Override
        public boolean canContinueToUse() {
            return danceTicks > 0 && !isFlying() && partner != null && partner.isAlive();
        }

        @Override
        public void start() {
            getNavigation().stop();
            setAction(Action.DANCING);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            danceTicks--;
            if (partner == null) {
                return;
            }
            double far = partner.position().subtract(position()).horizontalDistance();
            if (far > 3.2) {
                getMoveControl().setWantedPosition(partner.getX(), partner.getY(), partner.getZ(), 0.9);
            } else {
                float yaw = (float) (Mth.atan2(partner.getZ() - getZ(), partner.getX() - getX()) * Mth.RAD_TO_DEG) - 90.0F;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
            int step = step();
            if (step == LEAP_AT && (onGround() || isInWater())) {
                // Up it goes, legs dangling.
                setDeltaMovement(getDeltaMovement().add(0.0, 0.46, 0.0));
                hasImpulse = true;
                playSound(SoundEvents.PARROT_FLY, 0.8F, 0.6F);
            } else if (step > LEAP_AT && step < LEAP_AT + 24 && getDeltaMovement().y < 0.0) {
                setDeltaMovement(getDeltaMovement().multiply(1.0, 0.75, 1.0)); // it floats down on its wings
            } else if (step == TOSS_AT) {
                carry(new ItemStack(Items.STICK));
            } else if (step == TOSS_AT + 22) {
                toss();
            }
            if (step == 0 && random.nextInt(2) == 0) {
                playSound(call(), 1.4F, getVoicePitch());
            }
        }

        /** The stick goes spinning off in splinters. */
        private void toss() {
            if (level() instanceof ServerLevel level && getCarried().is(Items.STICK)) {
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STICK)), getX(), getY() + 2.3, getZ(), 8, 0.15, 0.2, 0.15, 0.12);
            }
            carry(ItemStack.EMPTY);
        }

        @Override
        public void stop() {
            boolean finished = danceTicks <= 0;
            danceTicks = 0;
            carry(ItemStack.EMPTY);
            setAction(Action.NONE);
            if (finished && leads && level() instanceof ServerLevel level) {
                bless(level);
            }
            leads = false;
            partner = null;
        }
    }
}
