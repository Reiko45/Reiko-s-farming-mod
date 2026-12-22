package io.github.reiko45.reikosfarming.petdog;

import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A Ball in the air. It bounces off the ground and walls a few times, and hurts nobody; where it comes to rest it's an item again. */
public class BallEntity extends ThrowableItemProjectile {
    /** What marks a ball lying on the ground as one somebody threw, for their dogs to fetch (and not one they dropped). */
    public static final String THROWN = "reikosfarming.thrown_ball";
    /** How much of its speed it keeps at each bounce. */
    private static final double BOUNCE = 0.55;
    private static final int MAX_BOUNCES = 4;

    private int bounces;

    public BallEntity(EntityType<? extends BallEntity> type, Level level) {
        super(type, level);
    }

    public BallEntity(Level level, LivingEntity thrower) {
        super(PetDogs.BALL_ENTITY.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return PetDogs.BALL.get();
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        return false; // a dog's nose is no backboard
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
    }

    @Override
    protected void onHitBlock(BlockHitResult result) {
        super.onHitBlock(result);
        Direction.Axis axis = result.getDirection().getAxis();
        Vec3 speed = getDeltaMovement();
        Vec3 back = new Vec3(axis == Direction.Axis.X ? -speed.x : speed.x, axis == Direction.Axis.Y ? -speed.y : speed.y,
                axis == Direction.Axis.Z ? -speed.z : speed.z).scale(BOUNCE);
        playSound(SoundEvents.SLIME_SQUISH_SMALL, (float) Math.min(0.5, speed.length()), 1.6F);
        setPos(result.getLocation().add(Vec3.atLowerCornerOf(result.getDirection().getNormal()).scale(0.13)));
        if (++bounces >= MAX_BOUNCES || back.lengthSqr() < 0.02) {
            settle(back);
        } else {
            setDeltaMovement(back);
            hasImpulse = true;
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
    }

    /** It rolls to a stop, an item again. */
    private void settle(Vec3 roll) {
        if (level().isClientSide() || isRemoved()) {
            return;
        }
        ItemEntity item = new ItemEntity(level(), getX(), getY(), getZ(), getItem().copyWithCount(1), roll.x * 0.5, 0.0, roll.z * 0.5);
        item.setPickUpDelay(20);
        item.addTag(THROWN);
        if (getOwner() != null) {
            item.setThrower(getOwner());
        }
        level().addFreshEntity(item);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (isInWater() && !isRemoved()) {
            settle(getDeltaMovement().scale(0.3)); // plop: it floats, as items do
        }
    }
}
