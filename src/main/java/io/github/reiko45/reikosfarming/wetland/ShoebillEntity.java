package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.otter.Otters;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/**
 * A shoebill (see {@link WetlandBirds}): a huge grey stork of the swamps with a bill like a clog. Mostly it stands there.
 *
 * <ul>
 *   <li>It stands dead still and waits for a fish to come by, and then falls on it ({@link StrikeGoal}).</li>
 *   <li>It's polite, and expects the same: crouch in front of it, and it bows back and lets you come near ({@link #bow}). Walk straight
 *       up to it and it's gone.</li>
 *   <li>Nothing likes to be stared at by it: a monster it can see within {@value #STARE_RANGE} blocks slows down and loses heart
 *       ({@code shoebillStares}).</li>
 * </ul>
 */
public class ShoebillEntity extends MarshBird {
    public static final String GREY = "grey";
    public static final List<String> KINDS = List.of(GREY);
    public static final int STARE_RANGE = 10;
    /** How near someone bows to it, for how long before it bows back, and how long that takes, in blocks and ticks. */
    public static final double BOW_RANGE = 7.0;
    public static final int BOW_WAIT = 15;
    public static final int BOW_TIME = 44;
    /** How near a fish has to come, in blocks. */
    public static final double STRIKE_RANGE = 3.5;
    public static final int STRIKE_TIME = 24;

    private int bowTicks;
    private int actionLeft;
    private int bowRest;
    /** Not saved. */
    private int caught;
    private int bows;

    public ShoebillEntity(EntityType<? extends ShoebillEntity> type, Level level) {
        super(type, level);
        getNavigation().setCanFloat(false); // it wades
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BusyGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 0.9));
        goalSelector.addGoal(3, new TemptGoal(this, 0.9, this::isFood, false));
        goalSelector.addGoal(4, new StrikeGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(6, new RoamGoal(9000) {
            @Override
            protected boolean suits(BlockPos pos) {
                return Shores.isWater(level(), pos);
            }
        });
        goalSelector.addGoal(7, new RandomStrollGoal(this, 0.6, 900)); // it's in no hurry
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F, 0.06F));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() {
                return random.nextInt(4) == 0 && super.canUse();
            }
        });
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return Shores.FISH;
    }

    @Override
    protected boolean floats() {
        return false;
    }

    @Override
    protected int hungerTime() {
        return 6000;
    }

    @Override
    protected double flushRadius() {
        return 4.5;
    }

    @Override
    protected double cruise() {
        return 0.3;
    }

    @Override
    protected SoundEvent call() {
        return WetlandBirds.SHOEBILL_CLATTER.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return 1200;
    }

    public int caught() {
        return caught;
    }

    public int bows() {
        return bows;
    }

    private void act(Action action, int ticks) {
        setAction(action);
        actionLeft = ticks;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || isBaby()) {
            return;
        }
        if (actionLeft > 0 && --actionLeft == 0) {
            setAction(Action.NONE);
        }
        if (bowRest > 0) {
            bowRest--;
        }
        if (tickCount % 5 == 0 && !isFlying()) {
            Player polite = bowingPlayer(level);
            bowTicks = polite == null ? 0 : bowTicks + 5;
            if (polite != null && bowTicks >= BOW_WAIT && bowRest == 0 && getAction() == Action.NONE) {
                bow(polite);
            }
        }
        if (tickCount % 10 == 0 && !isFlying() && WetlandBirds.shoebillStares()) {
            stareDown(level);
        }
    }

    // --- Manners

    /** Someone close by, in front of it or not, who's bowing (crouching) to it, or null. */
    @Nullable
    private Player bowingPlayer(ServerLevel level) {
        for (Player player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && player.isShiftKeyDown() && player.distanceToSqr(this) < BOW_RANGE * BOW_RANGE && hasLineOfSight(player)) {
                return player;
            }
        }
        return null;
    }

    /** It bows to {@code player}, and trusts people from then on. */
    public void bow(Player player) {
        getNavigation().stop();
        lookAt(player, 360.0F, 30.0F);
        yBodyRot = getYRot();
        act(Action.BOWING, BOW_TIME);
        bowRest = 160;
        bows++;
        playSound(call(), 1.0F, getVoicePitch());
        if (!isTrusting() && level() instanceof ServerLevel level) {
            setTrusting(true);
            level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.7, getZ(), 3, 0.3, 0.2, 0.3, 0.0);
        }
    }

    // --- The stare

    /** Every monster it can see near it slows down and weakens. Returns how many. */
    public int stareDown(ServerLevel level) {
        LivingEntity nearest = null;
        int stared = 0;
        for (LivingEntity monster : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(STARE_RANGE),
                entity -> entity instanceof Enemy && entity.isAlive() && entity.distanceToSqr(this) < STARE_RANGE * STARE_RANGE && hasLineOfSight(entity))) {
            monster.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), this);
            monster.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 40, 0), this);
            stared++;
            if (nearest == null || monster.distanceToSqr(this) < nearest.distanceToSqr(this)) {
                nearest = monster;
            }
        }
        if (nearest != null) {
            getLookControl().setLookAt(nearest, 30.0F, 30.0F);
            if (getAction() == Action.NONE) {
                act(Action.STARING, 25);
            } else if (getAction() == Action.STARING) {
                actionLeft = 25;
            }
        }
        return stared;
    }

    /** While it bows, stares or swallows it does nothing else. */
    private final class BusyGoal extends Goal {
        BusyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return actionLeft > 0;
        }

        @Override
        public void start() {
            getNavigation().stop();
        }
    }

    // --- Fishing

    /** Hungry, with a wild fish right in front of it, it falls on it bill first. */
    private final class StrikeGoal extends Goal {
        @Nullable
        private Entity prey;

        StrikeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlying() || !isHungry() || getAction() != Action.NONE || (tickCount + getId()) % 10 > 1) {
                return false;
            }
            List<Entity> near = level().getEntities(ShoebillEntity.this, getBoundingBox().inflate(STRIKE_RANGE, 2.0, STRIKE_RANGE), Shores::isWildFish);
            prey = near.isEmpty() ? null : near.getFirst();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            if (prey != null && level() instanceof ServerLevel level) {
                strike(level, prey);
            }
        }
    }

    /** It lunges at {@code fish} and swallows it whole. */
    public void strike(ServerLevel level, Entity fish) {
        lookAt(fish, 360.0F, 60.0F);
        yBodyRot = getYRot();
        act(Action.STRIKING, STRIKE_TIME);
        level.sendParticles(ParticleTypes.SPLASH, fish.getX(), fish.getY() + 0.6, fish.getZ(), 30, 0.4, 0.1, 0.4, 0.15);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, Otters.catchOf(fish)), fish.getX(), fish.getY() + 0.5, fish.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
        fish.discard();
        caught++;
        fed();
        heal(4.0F);
        playSound(WetlandBirds.BILL_SNAP.get(), 1.2F, 0.6F);
        playSound(SoundEvents.GENERIC_SPLASH, 0.5F, 0.9F);
    }
}
