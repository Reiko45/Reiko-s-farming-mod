package io.github.reiko45.reikosfarming.cleanup;

import io.github.reiko45.reikosfarming.badger.Badgers;
import io.github.reiko45.reikosfarming.reptile.Reptiles;
import io.github.reiko45.reikosfarming.shore.Shores;
import io.github.reiko45.reikosfarming.showybird.LandBird;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A secretary bird: an eagle on a crane's legs, with a crest like a bunch of quill pens stuck behind its ear. It walks the plains all day
 * and stamps on snakes. See {@link CleanupCrew}.
 *
 * <ul>
 *   <li>It runs down snakes, mice and other vermin near it or its {@link ThornNestBlock Thorn Nest} ({@code secretaryBirdRadius}) and
 *       kicks them to death. Venom does nothing to it, and a snake it has killed leaves its skin.</li>
 *   <li>Of a morning a grown one may drop a Secretary Quill ({@code secretaryQuillChance}), which is just the thing to write with.</li>
 *   <li>Its chicks grow up on the nest.</li>
 * </ul>
 */
public class SecretaryBirdEntity extends LandBird {
    public static final String KIND = "secretary_bird";
    public static final List<String> KINDS = List.of(KIND);
    /** How hard it kicks, and how often, in ticks: five times its own weight, in the blink of an eye. */
    public static final float KICK = 6.0F;
    public static final int KICK_EVERY = 10;
    public static final double REACH = 1.9;
    /** How far off it sees prey when it hasn't a nest, in blocks. */
    public static final double SIGHT = 16.0;

    private int kills;
    private long quillDay = -1L;

    public SecretaryBirdEntity(EntityType<? extends SecretaryBirdEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(0, new FlyGoal());
        goalSelector.addGoal(1, new StompGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.1, this::isFood, false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.1));
        goalSelector.addGoal(5, new ForageGoal(700));
        goalSelector.addGoal(6, new NapGoal());
        goalSelector.addGoal(7, new NestFlitGoal(3600));
        goalSelector.addGoal(8, new StrollGoal(0.8));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    @Override
    public List<String> kinds() {
        return KINDS;
    }

    @Override
    protected String wildKind(ServerLevelAccessor level, BlockPos pos, RandomSource random) {
        return KIND;
    }

    @Override
    public String coat() {
        return isBaby() ? KIND + "_young" : KIND;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return CleanupCrew.SECRETARY_BIRD_FOOD;
    }

    @Override
    protected int hungerTime() {
        return 4000;
    }

    /** It would rather walk away than fly, and stands its ground a long while. */
    @Override
    protected double flushRadius() {
        return 3.5;
    }

    @Override
    protected double cruise() {
        return 0.34;
    }

    @Override
    protected float perchShare() {
        return 0.1F;
    }

    @Override
    protected SoundEvent call() {
        return CleanupCrew.SECRETARY_BIRD_CROAK.get();
    }

    /** What it hunts may bite as it likes. */
    @Override
    protected boolean standsUpTo(@Nullable Entity attacker) {
        return attacker != null && attacker.getType().is(CleanupCrew.SECRETARY_BIRD_PREY);
    }

    /** Scales all the way down its legs. */
    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    protected void checkHome(ServerLevel level) {
        BlockPos home = getHome();
        if (home != null && level.isLoaded(home) && !level.getBlockState(home).is(CleanupCrew.THORN_NEST.get())) {
            setHome(null);
        }
        if (getHome() == null && !isBaby()) {
            for (BlockPos nest : Shores.blocksNear(level, CleanupCrew.THORN_NEST_POI.getKey(), blockPosition(), RANGE)) {
                if (ThornNestBlock.hasRoom(level, nest)) {
                    setHome(nest);
                    break;
                }
            }
        }
    }

    // --- Quills

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && !isBaby() && (tickCount + getId()) % 100 == 0 && isOut()) {
            long day = Badgers.dayOf(level);
            if (quillDay != day) {
                if (quillDay >= 0L && random.nextDouble() < CleanupCrew.secretaryQuillChance()) {
                    spawnAtLocation(CleanupCrew.SECRETARY_QUILL.get());
                }
                quillDay = day;
            }
        }
    }

    // --- Stamping on snakes

    public int kills() {
        return kills;
    }

    /** The nearest snake or other vermin it would go for, or null. */
    @Nullable
    public LivingEntity findPrey() {
        double radius = getHome() == null ? SIGHT : CleanupCrew.secretaryBirdRadius();
        Vec3 centre = getHome() == null ? position() : Vec3.atCenterOf(getHome());
        LivingEntity best = null;
        for (LivingEntity prey : level().getEntitiesOfClass(LivingEntity.class, AABB.ofSize(centre, radius * 2.0, 24.0, radius * 2.0),
                prey -> prey.isAlive() && prey.getType().is(CleanupCrew.SECRETARY_BIRD_PREY) && !prey.hasCustomName() && prey.distanceToSqr(this) < 40.0 * 40.0)) {
            if (best == null || prey.distanceToSqr(this) < best.distanceToSqr(this)) {
                best = prey;
            }
        }
        return best;
    }

    /** One stamp with all it has. */
    public void kick(ServerLevel level, LivingEntity prey) {
        BlockState ground = level.getBlockState(prey.getOnPos());
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), prey.getX(), prey.getY() + 0.1, prey.getZ(), 8, 0.25, 0.05, 0.25, 0.1);
        }
        playSound(CleanupCrew.SECRETARY_BIRD_STOMP.get(), 0.9F, 0.9F + random.nextFloat() * 0.2F);
        prey.invulnerableTime = 0;
        prey.hurt(damageSources().mobAttack(this), KICK);
        if (!prey.isAlive()) {
            kills++;
            fed();
            heal(3.0F);
            if (prey.getType().is(CleanupCrew.SNAKES)) {
                prey.spawnAtLocation(Reptiles.SNAKESKIN_ITEM);
            }
        }
    }

    /** After it at a run, and then the legs go like hammers. */
    private final class StompGoal extends Goal {
        @Nullable
        private LivingEntity prey;
        private int ticks;
        private int nextKick;

        StompGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || !isIdle() || !isOut() || isLeashed() || (tickCount + getId()) % 20 > 1) {
                return false;
            }
            prey = findPrey();
            if (prey != null && getHome() != null && position().distanceToSqr(prey.position()) > 8.0 * 8.0 && getY() > prey.getY() + 2.5 && onGround()) {
                // Down off the nest first.
                Vec3 beside = landingNear(prey.position(), 2.0, 5.0, pos -> true);
                if (beside != null) {
                    flyTo(beside, 1.0);
                }
                return false;
            }
            return prey != null;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && ticks < 400 && !isFlying() && distanceToSqr(prey) < 32.0 * 32.0;
        }

        @Override
        public void start() {
            ticks = 0;
            nextKick = 0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (prey == null || !prey.isAlive() || !(level() instanceof ServerLevel level)) {
                return;
            }
            ticks++;
            getLookControl().setLookAt(prey);
            double reach = REACH + prey.getBbWidth() * 0.5;
            if (distanceToSqr(prey) > reach * reach) {
                SecretaryBirdEntity.this.stop(Action.STOMPING);
                if (ticks % 5 == 1) {
                    getNavigation().moveTo(prey, 1.7);
                }
                return;
            }
            getNavigation().stop();
            setAction(Action.STOMPING);
            if (ticks >= nextKick) {
                nextKick = ticks + KICK_EVERY;
                kick(level, prey);
            }
        }

        @Override
        public void stop() {
            prey = null;
            getNavigation().stop();
            SecretaryBirdEntity.this.stop(Action.STOMPING);
        }
    }

    /** Back to its nest now and then, and for the night. */
    private final class NestFlitGoal extends FlitGoal {
        NestFlitGoal(int interval) {
            super(interval);
        }

        @Override
        protected Vec3 homeSpot() {
            return getHome() == null ? null : ThornNestBlock.bed(getHome());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Kills", kills);
        tag.putLong("QuillDay", quillDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        kills = tag.getInt("Kills");
        quillDay = tag.contains("QuillDay") ? tag.getLong("QuillDay") : -1L;
    }
}
