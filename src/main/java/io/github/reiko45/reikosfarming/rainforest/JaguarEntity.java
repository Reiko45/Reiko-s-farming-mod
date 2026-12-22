package io.github.reiko45.reikosfarming.rainforest;

import io.github.reiko45.reikosfarming.bigcat.BigCatEntity;
import io.github.reiko45.reikosfarming.bigcat.BigCats;
import io.github.reiko45.reikosfarming.critter.WayThere;
import java.util.Comparator;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.AbstractFish;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;

/**
 * A jaguar: a leopard's heavier cousin, with a spot in the middle of each rosette and the hardest bite of any cat. It's at home in
 * water. Where another cat gives up at the bank, it goes in after its dinner: fish, turtles, tapirs, even alligators
 * ({@link Rainforest#JAGUAR_PREY}). One in ten is black.
 */
public class JaguarEntity extends BigCatEntity {
    public static final List<String> COATS = List.of("spotted", "black");
    public static final double WARN_RANGE = 6.0;
    public static final double CUB_RANGE = 10.0;
    /** One wild jaguar in this many is black. */
    public static final int BLACK_ODDS = 10;
    /** How much harder it bites what it catches in the water: right through the skull, or the shell. */
    public static final float SKULL_BITE = 2.0F;
    /** How far off it goes for a pool to lie in. */
    private static final int POOL_SEARCH = 8;

    public JaguarEntity(EntityType<? extends JaguarEntity> type, Level level) {
        super(type, level);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return attributes(42.0, 0.26, 10.0);
    }

    @Override
    public List<String> coats() {
        return COATS;
    }

    @Override
    public double warnDistance() {
        return WARN_RANGE;
    }

    @Override
    public double guardDistance() {
        return CUB_RANGE;
    }

    @Override
    public boolean huntsLargePrey() {
        return false;
    }

    @Override
    protected boolean keepsOutOfSight() {
        return false;
    }

    // --- Hunting

    /** Whether {@code entity} is something it goes into the water for, that isn't anybody's (fish somebody put or bred there aren't wild). */
    public boolean isWaterPrey(LivingEntity entity) {
        return entity.isAlive() && !entity.isInvulnerable() && !entity.isPassenger() && entity.getType().is(Rainforest.JAGUAR_PREY)
                && !BigCats.isSomebodys(entity) && !BigCats.isFarmed(entity)
                && !(entity instanceof AbstractFish fish && (fish.fromBucket() || fish.isPersistenceRequired()));
    }

    /** What any big cat would have, or else what there is in the water: the nearest it can get to. */
    @Nullable
    @Override
    public LivingEntity findPrey() {
        LivingEntity ashore = super.findPrey();
        if (ashore != null) {
            return ashore;
        }
        int radius = BigCats.huntRadius();
        List<LivingEntity> near = level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius, 6.0, radius),
                entity -> entity != this && isWaterPrey(entity) && distanceToSqr(entity) <= (double) radius * radius);
        for (LivingEntity one : near.stream().sorted(Comparator.comparingDouble(this::distanceToSqr)).limit(4).toList()) {
            // Never the last of its kind here.
            if (near.stream().filter(other -> other.getType() == one.getType()).count() < BigCats.spareHerdsUnder()) {
                continue;
            }
            Path way = WayThere.plan(this, one.blockPosition(), 1);
            if (way != null && way.canReach()) {
                return one;
            }
        }
        return null;
    }

    /** It bites through skulls and shells. */
    @Override
    public boolean strike(LivingEntity one) {
        if (isWaterPrey(one)) {
            var damage = getAttribute(Attributes.ATTACK_DAMAGE);
            if (damage != null) {
                damage.addOrUpdateTransientModifier(Rainforest.SKULL_BITE);
                try {
                    return super.strike(one);
                } finally {
                    damage.removeModifier(Rainforest.SKULL_BITE);
                }
            }
        }
        return super.strike(one);
    }

    // --- Water

    /** Shallow water close by if there is any, or else what any cat would like. */
    @Override
    protected BlockPos restingPlace() {
        BlockPos pool = poolNearby(POOL_SEARCH, 2);
        return pool != null ? pool : super.restingPlace();
    }

    @Override
    protected boolean canSleepHere() {
        return super.canSleepHere() || isInWater() && isShallows(level(), blockPosition());
    }

    @Override
    protected float getWaterSlowDown() {
        return 0.94F;
    }

    // --- The rest

    @Override
    protected String wildCoat(ServerLevelAccessor level) {
        return random.nextInt(BLACK_ODDS) == 0 ? "black" : "spotted";
    }

    @Override
    protected SoundEvent getWarningSound() {
        return Rainforest.JAGUAR_SAW.get();
    }

    @Nullable
    @Override
    protected SoundEvent getAwakeSound() {
        return Rainforest.JAGUAR_SAW.get();
    }
}
