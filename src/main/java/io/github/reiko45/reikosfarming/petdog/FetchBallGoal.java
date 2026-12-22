package io.github.reiko45.reikosfarming.petdog;

import io.github.reiko45.reikosfarming.dog.FarmDogEntity;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A dog that's following its owner chases the {@link PetDogs#BALL Ball} they throw, takes it in its mouth, brings it back and drops it
 * at their feet. Every tame dog does it, a wolf too; but one told to stay or work sees nothing of any ball.
 */
public class FetchBallGoal extends Goal {
    /** How far off a dog sees a ball fly. */
    public static final double SIGHT = 32.0;
    private static final int LOOK_INTERVAL = 6;
    private static final int GIVE_UP = 500;

    private final TamableAnimal dog;
    @Nullable
    private Entity ball;
    private int nextLook;
    private int ticks;
    private long pauseUntil;

    public FetchBallGoal(TamableAnimal dog) {
        this.dog = dog;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Whether it's free to play: tame, up on its feet and told to follow. */
    private boolean plays() {
        return dog.isTame() && !dog.isOrderedToSit() && !dog.isPassenger() && !dog.isLeashed() && dog.getTarget() == null
                && (!(dog instanceof FarmDogEntity farmDog) || farmDog.getMode() == FarmDogEntity.Mode.FOLLOW);
    }

    private boolean hasBall() {
        return dog.getMainHandItem().is(PetDogs.BALL.get());
    }

    @Nullable
    private LivingEntity thrower() {
        LivingEntity owner = dog.getOwner();
        return owner != null && owner.isAlive() && owner.level() == dog.level() && !owner.isSpectator() ? owner : null;
    }

    private boolean isMine(Entity thing) {
        return thing.isAlive() && dog.getOwnerUUID() != null
                && (thing instanceof BallEntity flying && flying.getOwner() != null && dog.getOwnerUUID().equals(flying.getOwner().getUUID())
                || thing instanceof ItemEntity item && item.getItem().is(PetDogs.BALL.get()) && item.getOwner() != null
                && dog.getOwnerUUID().equals(item.getOwner().getUUID()) && item.getTags().contains(BallEntity.THROWN));
    }

    @Nullable
    private Entity findBall() {
        List<Entity> balls = dog.level().getEntitiesOfClass(Entity.class, dog.getBoundingBox().inflate(SIGHT, 12.0, SIGHT), this::isMine);
        return balls.stream().min(Comparator.comparingDouble(dog::distanceToSqr)).orElse(null);
    }

    @Override
    public boolean canUse() {
        if (!plays() || thrower() == null) {
            return false;
        }
        if (hasBall()) {
            return true;
        }
        if (--nextLook > 0 || !dog.getMainHandItem().isEmpty() || dog.level().getGameTime() < pauseUntil) {
            return false;
        }
        nextLook = reducedTickDelay(LOOK_INTERVAL);
        ball = findBall();
        return ball != null;
    }

    @Override
    public boolean canContinueToUse() {
        return ticks < GIVE_UP && plays() && thrower() != null && (hasBall() || ball != null);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        dog.setInSittingPose(false);
        if (dog instanceof FarmDogEntity farmDog && ball != null) {
            farmDog.bark();
        }
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity owner = thrower();
        if (owner == null) {
            return;
        }
        if (hasBall()) {
            bringBack(owner);
            return;
        }
        if (ball == null || !isMine(ball)) {
            ball = findBall(); // it has come down, or another dog was quicker
            if (ball == null) {
                return;
            }
        }
        dog.getLookControl().setLookAt(ball, 40.0F, 40.0F);
        double reach = dog.getBbWidth() * 0.5 + 0.8;
        if (ball instanceof ItemEntity item && dog.distanceToSqr(item) < reach * reach) {
            take(item);
        } else if (ticks % 4 == 1 || dog.getNavigation().isDone()) {
            goTo(ball.position(), 1.5);
        }
    }

    private void goTo(Vec3 at, double speed) {
        if (dog.distanceToSqr(at) < 4.0) {
            dog.getMoveControl().setWantedPosition(at.x, at.y, at.z, speed);
        } else {
            dog.getNavigation().moveTo(at.x, at.y, at.z, speed);
        }
    }

    private void take(ItemEntity item) {
        ItemStack one = item.getItem().split(1);
        if (item.getItem().isEmpty()) {
            item.discard();
        }
        dog.setItemSlot(EquipmentSlot.MAINHAND, one);
        dog.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        dog.playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.4F);
        ball = null;
    }

    private void bringBack(LivingEntity owner) {
        dog.getLookControl().setLookAt(owner, 30.0F, 30.0F);
        double reach = dog.getBbWidth() * 0.5 + 1.6;
        if (dog.distanceToSqr(owner) > reach * reach) {
            if (ticks % 6 == 1 || dog.getNavigation().isDone()) {
                dog.getNavigation().moveTo(owner, 1.3);
            }
            return;
        }
        dog.getNavigation().stop();
        drop(dog, owner.position());
        if (dog.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.HEART, dog.getX(), dog.getY() + dog.getBbHeight() + 0.2, dog.getZ(), 2, 0.2, 0.1, 0.2, 0.0);
        }
        if (dog instanceof FarmDogEntity farmDog) {
            farmDog.bark();
        }
        pauseUntil = dog.level().getGameTime() + 20;
        ball = null;
        ticks = GIVE_UP;
    }

    /** {@code dog} drops what's in its mouth, towards {@code to}. */
    public static void drop(LivingEntity dog, Vec3 to) {
        ItemStack held = dog.getMainHandItem();
        if (held.isEmpty() || dog.level().isClientSide()) {
            return;
        }
        Vec3 toss = to.subtract(dog.position()).multiply(1.0, 0.0, 1.0);
        toss = toss.lengthSqr() < 0.01 ? Vec3.ZERO : toss.normalize().scale(0.12);
        ItemEntity item = new ItemEntity(dog.level(), dog.getX(), dog.getY() + dog.getBbHeight() * 0.6, dog.getZ(), held.copy(), toss.x, 0.1, toss.z);
        item.setPickUpDelay(5);
        dog.level().addFreshEntity(item);
        dog.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
    }

    @Override
    public void stop() {
        if (hasBall() && !plays()) {
            drop(dog, dog.position()); // told to stay with a ball in its mouth
        }
        if (ticks >= GIVE_UP && ball != null) {
            pauseUntil = dog.level().getGameTime() + 600; // out of reach, up a tree or down a hole
        }
        ball = null;
        nextLook = 0;
        dog.getNavigation().stop();
    }
}
