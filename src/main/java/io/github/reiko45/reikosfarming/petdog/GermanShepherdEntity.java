package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.DogCoat;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * A German Shepherd: a guard dog, black-saddled, its big ears up. It goes for whatever attacks you, and whatever you attack. Told to
 * work, it guards the yard {@code guardDogRadius} blocks round its spot, and sets about any monster that comes in. A creeper it
 * only barks at, to warn you, and creepers keep their distance from it, as they do from a cat.
 */
public class GermanShepherdEntity extends PetDogEntity {
    /** How near a creeper may come before it barks, and how often it barks, in ticks. */
    public static final double CREEPER_BARK = 14.0;
    public static final int BARK_EVERY = 30;
    /** Within this of a monster, in blocks, it needs no path to get to it. */
    private static final double LAST_STEP = 2.5;
    private static final List<DogCoat> COATS = List.of(DogCoat.BLACK_AND_TAN, DogCoat.SABLE, DogCoat.BLACK);

    public GermanShepherdEntity(EntityType<? extends GermanShepherdEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createDogAttributes(32.0, 0.34, 6.0).add(Attributes.ARMOR, 4.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::isIntruder));
    }

    @Override
    protected void addWorkGoals() {
        goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.4, true) {
            @Override
            public boolean canUse() {
                return !isBaby() && !isOrderedToSit() && !isPassenger() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                // All over its yard, that is, and not only as far as it strolls from its spot with nothing to do.
                return !isOrderedToSit() && !isPassenger() && (super.canContinueToUse() || getTarget() != null && isIntruder(getTarget()));
            }

            @Override
            public void start() {
                super.start();
                workingAt(true);
                bark();
            }

            @Override
            public void tick() {
                super.tick();
                LivingEntity target = getTarget();
                // A path ends a block short of its target, which can be just out of reach of a bite: the last step it takes without one.
                if (target != null && getNavigation().isDone() && !isWithinMeleeAttackRange(target) && distanceToSqr(target) < LAST_STEP * LAST_STEP) {
                    getMoveControl().setWantedPosition(target.getX(), target.getY(), target.getZ(), 1.4);
                }
            }

            @Override
            public void stop() {
                super.stop();
                workingAt(false);
            }
        });
    }

    @Override
    public List<DogCoat> coats() {
        return COATS;
    }

    @Override
    public int fieldRadius() {
        return PetDogs.guardDogRadius();
    }

    @Override
    protected String workMessageKey() {
        return "dog.reikosfarming.mode.work.german_shepherd";
    }

    @Override
    protected Component workStatus() {
        int about = level().getEntitiesOfClass(Mob.class, field(), this::isIntruder).size();
        return about > 0 ? Component.translatable("dog.reikosfarming.status.german_shepherd.busy", getDisplayName(), about)
                : Component.translatable("dog.reikosfarming.status.german_shepherd", getDisplayName());
    }

    // --- Guarding

    /** A monster in the yard it's guarding. Those that mind their own business till they're bothered it leaves alone. */
    public boolean isIntruder(LivingEntity mob) {
        return isWorking() && mob instanceof Enemy && !(mob instanceof NeutralMob) && !(mob instanceof Creeper) && !(mob instanceof Ghast)
                && mob.isAlive() && isInField(mob.position());
    }

    /** Nobody's pet, no friend of its owner's, and nothing that blows up. */
    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return switch (target) {
            case Creeper creeper -> false;
            case Ghast ghast -> false;
            case ArmorStand stand -> false;
            case Player player -> !(owner instanceof Player other) || other.canHarmPlayer(player);
            case AbstractHorse horse -> !horse.isTamed();
            case TamableAnimal pet -> !pet.isTame();
            default -> true;
        };
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide()) {
            return;
        }
        if (getTarget() != null && isWorking() && !isInField(getTarget().position()) && getLastHurtByMob() != getTarget()) {
            setTarget(null); // off the premises: that'll do
        }
        if (tickCount % BARK_EVERY == 0 && isTame() && !isBaby() && !isHitched()) {
            Creeper creeper = nearestCreeper();
            if (creeper != null) {
                getLookControl().setLookAt(creeper, 60.0F, 60.0F);
                bark();
            }
        }
    }

    /** The nearest creeper it would bark at: in its yard, if it's at work, or near it. */
    private Creeper nearestCreeper() {
        AABB near = getBoundingBox().inflate(CREEPER_BARK, 6.0, CREEPER_BARK);
        Creeper nearest = null;
        for (Creeper creeper : level().getEntitiesOfClass(Creeper.class, near, Creeper::isAlive)) {
            if (hasLineOfSight(creeper) && (nearest == null || distanceToSqr(creeper) < distanceToSqr(nearest))) {
                nearest = creeper;
            }
        }
        return nearest;
    }

    /** A creeper that has come into the world learns to keep away from these. */
    static void teach(Creeper creeper) {
        creeper.goalSelector.addGoal(3, new AvoidEntityGoal<>(creeper, GermanShepherdEntity.class, 7.0F, 1.0, 1.2, dog -> dog instanceof GermanShepherdEntity shepherd
                && shepherd.isTame() && !shepherd.isBaby()));
    }

    @Override
    protected float pitchScale() {
        return 0.88F;
    }
}
