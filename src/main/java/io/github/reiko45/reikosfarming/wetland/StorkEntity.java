package io.github.reiko45.reikosfarming.wetland;

import io.github.reiko45.reikosfarming.shore.Shores;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

/**
 * A stork (see {@link WetlandBirds}): a big bird that likes to live on people's roofs.
 *
 * <ul>
 *   <li>It has no voice, and clatters its bill instead, its head thrown right back ({@link ClatterGoal}).</li>
 *   <li>It nests in a {@link StorkNestBlock Stork Nest} up high. Farm animals near a nest that's lived in have twins now and then
 *       ({@code storkTwinChance}), as everyone's grandmother knew.</li>
 *   <li>It stalks about the fields after mice and other small pests ({@link HuntGoal}).</li>
 * </ul>
 */
public class StorkEntity extends MarshBird {
    public static final String WHITE = "white";
    public static final String BLACK = "black";
    public static final List<String> KINDS = List.of(WHITE, BLACK);
    /** How long it clatters, in ticks. */
    public static final int CLATTER_TIME = 60;
    /** How far off it sees something to eat, in blocks. */
    public static final double SIGHT = 12.0;

    /** Not saved. */
    private int kills;
    private int clatters;

    public StorkEntity(EntityType<? extends StorkEntity> type, Level level) {
        super(type, level);
        getNavigation().setCanFloat(false); // it wades
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new BreedGoal(this, 1.0));
        goalSelector.addGoal(2, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(3, new HuntGoal());
        goalSelector.addGoal(4, new ClatterGoal());
        goalSelector.addGoal(5, new FollowParentGoal(this, 1.2));
        goalSelector.addGoal(6, new RestGoal());
        goalSelector.addGoal(7, new ProbeGoal(400));
        goalSelector.addGoal(8, new RoamGoal(1600) {
            @Override
            protected Vec3 homeSpot() {
                return getHome() == null ? null : StorkNestBlock.bed(getHome());
            }

            @Override
            protected boolean suits(BlockPos pos) {
                return isFooting(level(), pos);
            }
        });
        goalSelector.addGoal(9, new SoarGoal(5000));
        goalSelector.addGoal(10, new RandomStrollGoal(this, 0.8, 160) {
            @Override
            public boolean canUse() {
                return !isOnNest() && super.canUse();
            }
        });
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return WetlandBirds.STORK_FOOD;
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
        return 4.0;
    }

    @Override
    protected double cruise() {
        return 0.36;
    }

    @Override
    protected SoundEvent call() {
        return WetlandBirds.STORK_CLATTER.get();
    }

    /** It only clatters when it means to. */
    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return isBaby() ? super.getAmbientSound() : null;
    }

    public int kills() {
        return kills;
    }

    public int clatters() {
        return clatters;
    }

    /** Whether it's up on its nest, where it stays put. */
    public boolean isOnNest() {
        return getHome() != null && getHome().closerToCenterThan(position(), 1.3);
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(WetlandBirds.STORK_NEST.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos nest : Shores.blocksNear(level, WetlandBirds.STORK_NEST_POI.getKey(), blockPosition(), RANGE)) {
                if (StorkNestBlock.residents(level, nest).size() < StorkNestBlock.PAIR && StorkNestBlock.isHigh(level, nest)) {
                    setHome(nest);
                    break;
                }
            }
        }
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType spawnType, @Nullable SpawnGroupData groupData) {
        PairData pair = groupData instanceof PairData data ? data : new PairData(level.getRandom().nextInt(4) == 0 ? BLACK : WHITE);
        setKind(pair.kind);
        return super.finalizeSpawn(level, difficulty, spawnType, pair);
    }

    private static final class PairData extends AgeableMob.AgeableMobGroupData {
        private final String kind;

        PairData(String kind) {
            super(0.1F);
            this.kind = kind;
        }
    }

    // --- Clattering

    /** It throws its head back and clatters, and the others round it answer. */
    public void clatter() {
        if (getAction() == Action.NONE && !isFlying()) {
            setAction(Action.CLATTERING);
            clatters++;
            playSound(call(), 1.6F, getVoicePitch());
        }
    }

    private final class ClatterGoal extends Goal {
        private int time;

        ClatterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (getAction() == Action.CLATTERING) {
                return true;
            }
            if (isBaby() || isFlying() || !isOut() || getAction() != Action.NONE || random.nextInt(reducedTickDelay(isOnNest() ? 500 : 1500)) != 0) {
                return false;
            }
            clatter();
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !isFlying();
        }

        @Override
        public void start() {
            time = reducedTickDelay(CLATTER_TIME);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            if (getAction() == Action.CLATTERING) {
                setAction(Action.NONE);
            }
            for (StorkEntity other : level().getEntitiesOfClass(StorkEntity.class, getBoundingBox().inflate(8.0), other -> other != StorkEntity.this && !other.isBaby())) {
                if (random.nextInt(3) == 0) {
                    other.clatter();
                }
            }
        }
    }

    // --- Hunting

    /** The nearest mouse or other pest it would eat, or null. */
    @Nullable
    public LivingEntity findPrey() {
        LivingEntity best = null;
        for (LivingEntity prey : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SIGHT, 4.0, SIGHT),
                prey -> prey.isAlive() && prey.getType().is(WetlandBirds.STORK_PREY) && !prey.hasCustomName() && hasLineOfSight(prey))) {
            if (best == null || prey.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = prey;
            }
        }
        return best;
    }

    /** Slow long steps, then a quick stab. */
    private final class HuntGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;

        HuntGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isFlying() || !isOut() || isInLove() || !isHungry() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            prey = findPrey();
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < 300 && !isFlying() && prey.distanceToSqr(StorkEntity.this) < 400.0;
        }

        @Override
        public void start() {
            ticks = 0;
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
            getLookControl().setLookAt(prey);
            if (ticks++ % 10 == 0) {
                getNavigation().moveTo(prey, 1.25);
            }
            if (prey.distanceToSqr(StorkEntity.this) < 3.2) {
                setAction(Action.PROBING);
                prey.hurt(damageSources().mobAttack(StorkEntity.this), 8.0F);
                playSound(WetlandBirds.BILL_SNAP.get(), 0.8F, 1.1F);
                if (!prey.isAlive()) {
                    kills++;
                    fed();
                    heal(2.0F);
                    if (level() instanceof ServerLevel level) {
                        level.sendParticles(ParticleTypes.POOF, prey.getX(), prey.getY() + 0.2, prey.getZ(), 4, 0.1, 0.1, 0.1, 0.02);
                    }
                    playSound(SoundEvents.PARROT_EAT, 0.8F, 0.6F);
                }
            }
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
            if (getAction() == Action.PROBING) {
                setAction(Action.NONE);
            }
        }
    }
}
