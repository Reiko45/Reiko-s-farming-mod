package io.github.reiko45.reikosfarming.cart;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Something on wheels that a player pushes along by its handles: the {@link io.github.reiko45.reikosfarming.drill.SeedDrillEntity
 * Seed Drill} and the {@link WheelbarrowEntity Wheelbarrow}.
 *
 * <p>Right-click it to take hold of the handles: it then stays in front of you, facing the way you look. Right-click it
 * again to let go; it also lets go if you're carried off (riding, gliding, a teleport) or leave. Sneak and right-click it to
 * open what it carries, and hit it to pick it up as an item, which keeps what it carried. A player pushes one at a time:
 * taking hold of another lets go of the first.
 *
 * <p>Like the Farm Wagon it isn't a passenger and doesn't collide with anything: it follows the player itself. Who's pushing
 * it isn't saved, so one in a world that's loaded again stands where it was left. Its messages are keyed under its entity
 * type's name: {@code .taken_hold}, {@code .let_go}, {@code .taken} and {@code .on_foot}.
 */
public abstract class PushCartEntity extends Entity {
    /** A jump further than this in one tick is a teleport, not walking. */
    public static final double MAX_MOVE = 4.0;
    /** The player moving further than this in a tick has gone somewhere it can't follow: it lets go. */
    public static final double LOST_STEP = 8.0;
    /** How fast it climbs and drops after the player, in blocks a tick: it doesn't leap when they jump. */
    private static final double CLIMB = 0.35;
    private static final double DROP = 0.6;
    /** How far around (in radians) {@link #spin} goes before it starts again, a whole number of turns. */
    private static final float SPIN_WRAP = Mth.TWO_PI * 64.0F;

    private static final EntityDataAccessor<Integer> DATA_PUSHER = SynchedEntityData.defineId(PushCartEntity.class, EntityDataSerializers.INT);

    /** The player holding its handles, on the server. Not saved. */
    @Nullable
    private Player pusher;
    /** Where the player pushing it was last tick, so a teleport can be told from a step. */
    @Nullable
    private Vec3 lastPusherPos;
    /** How far its wheels have turned, on the client, in radians. */
    private float spin;
    private float spinO;

    protected PushCartEntity(EntityType<? extends PushCartEntity> type, Level level) {
        super(type, level);
    }

    /** How far ahead of the player pushing it its middle is, in blocks: its handles reach back to their hands. */
    public abstract double reach();

    /** Its wheels' radius, in blocks. */
    protected abstract double wheelRadius();

    /** How far it turns in a tick to face the way the player pushing it looks, in degrees. */
    protected float maxTurn() {
        return 20.0F;
    }

    /** Its item, with what it carries kept inside. */
    public abstract ItemStack toItem();

    /** Fills a new cart with what its item carried (and its name), before it goes in the level. */
    public abstract void loadFromItem(ItemStack stack);

    /** Opens what it carries for {@code player}: sneak and right-click. Server only. */
    public abstract void open(Player player);

    /** Each tick on the server, once it has moved: {@code pusher} is who's pushing it, if anyone. */
    protected void serverTick(@Nullable Player pusher) {
    }

    /** Someone has just taken hold of it, or let go of it (on the server). */
    protected void pushedChanged() {
    }

    /** The way something heading {@code yaw} faces, flat. */
    public static Vec3 forward(float yaw) {
        return Vec3.directionFromRotation(0.0F, yaw);
    }

    /** Where a cart {@code reach} blocks long, heading {@code yaw}, pushed by a player standing at {@code pusherPos}, has its middle. */
    public static Vec3 poseFor(Vec3 pusherPos, float yaw, double reach) {
        return pusherPos.add(forward(yaw).scale(reach));
    }

    /** Where this cart, heading {@code yaw}, pushed by a player standing at {@code pusherPos}, has its middle. */
    public Vec3 placeFor(Vec3 pusherPos, float yaw) {
        return poseFor(pusherPos, yaw, reach());
    }

    /** The cart {@code player} is pushing, if they're pushing one. */
    @Nullable
    public static PushCartEntity pushedBy(Player player) {
        List<PushCartEntity> carts = player.level().getEntitiesOfClass(PushCartEntity.class, player.getBoundingBox().inflate(6.0),
                cart -> cart.isAlive() && cart.isPushedBy(player));
        return carts.isEmpty() ? null : carts.get(0);
    }

    /** The message key {@code suffix} under this cart's entity type, such as {@code entity.reikosfarming.wheelbarrow.let_go}. */
    protected String messageKey(String suffix) {
        return getType().getDescriptionId() + "." + suffix;
    }

    // ---- who's pushing it

    /** The player pushing it, if there is one (on the client: as far as this client knows). */
    @Nullable
    public Player pusher() {
        if (!level().isClientSide) {
            return pusher;
        }
        int id = entityData.get(DATA_PUSHER);
        return id >= 0 && level().getEntity(id) instanceof Player player ? player : null;
    }

    public boolean isPushed() {
        return level().isClientSide ? entityData.get(DATA_PUSHER) >= 0 : pusher != null;
    }

    public boolean isPushedBy(Player player) {
        return level().isClientSide ? entityData.get(DATA_PUSHER) == player.getId() : pusher == player;
    }

    /**
     * {@code player} takes hold of the handles (letting go of any other cart they were pushing): from now on it stays in
     * front of them. Server only.
     */
    public void takeHold(Player player) {
        PushCartEntity other = pushedBy(player);
        if (other != null && other != this) {
            other.letGo();
        }
        pusher = player;
        lastPusherPos = player.position();
        entityData.set(DATA_PUSHER, player.getId());
        setYRot(player.getYRot());
        yRotO = getYRot();
        follow(player);
        pushedChanged();
        playSound(SoundEvents.WOODEN_TRAPDOOR_OPEN, 0.6F, 0.8F);
    }

    /** Lets go of the handles: it stands where it is. */
    public void letGo() {
        if (pusher == null && entityData.get(DATA_PUSHER) < 0) {
            return;
        }
        pusher = null;
        lastPusherPos = null;
        entityData.set(DATA_PUSHER, -1);
        pushedChanged();
        playSound(SoundEvents.WOODEN_TRAPDOOR_CLOSE, 0.6F, 0.8F);
    }

    /** Whether {@code player} can still push it: still about, on foot, and hasn't been carried off somewhere else. */
    private boolean canKeepPushing(Player player) {
        if (!player.isAlive() || player.isRemoved() || player.level() != level() || player.isSpectator() || player.isPassenger()
                || player.isFallFlying() || player.isSleeping()) {
            return false;
        }
        Vec3 was = lastPusherPos;
        return was == null || player.position().distanceTo(was) <= LOST_STEP;
    }

    // ---- ticking

    @Override
    public void tick() {
        super.tick();
        Vec3 before = position();
        Player player = pusher();
        if (player != null && !level().isClientSide && !canKeepPushing(player)) {
            letGo();
            player.displayClientMessage(Component.translatable(messageKey("let_go"), getName()), true);
            player = null;
        }
        if (player != null) {
            follow(player);
            lastPusherPos = player.position();
        } else if (!level().isClientSide || !isPushed()) {
            parkedTick();
        }
        if (level().isClientSide) {
            turnWheels(before);
        } else {
            serverTick(player);
        }
    }

    /** Moves it along in front of {@code player}, swinging round to face the way they look. */
    private void follow(Player player) {
        float yaw = Mth.approachDegrees(getYRot(), player.getYRot(), maxTurn());
        Vec3 at = placeFor(player.position(), yaw);
        // It climbs and drops after the player rather than leaping with them, and stays down while they jump.
        double y = getY();
        double target = player.getY();
        if (Math.abs(target - y) > 3.0) {
            y = target;
        } else if (target < y) {
            y = Math.max(target, y - DROP);
        } else if (player.onGround() || player.isInWater()) {
            y = Math.min(target, y + CLIMB);
        }
        setPos(at.x, y, at.z);
        setYRot(yaw);
        setDeltaMovement(Vec3.ZERO);
        setOnGround(true);
    }

    /** Standing on its own: it settles onto the ground, and stays there. */
    private void parkedTick() {
        Vec3 motion = getDeltaMovement();
        if (!onGround() || motion.lengthSqr() > 1.0E-7) {
            motion = motion.add(0.0, -0.04, 0.0);
            move(MoverType.SELF, motion);
            setDeltaMovement(onGround() ? Vec3.ZERO : motion.multiply(0.6, 0.98, 0.6));
        }
    }

    /** On the client: turns the wheels by how far it rolled since {@code before}. */
    private void turnWheels(Vec3 before) {
        spinO = spin;
        Vec3 forward = forward(getYRot());
        double moved = (getX() - before.x) * forward.x + (getZ() - before.z) * forward.z;
        if (Math.abs(moved) < MAX_MOVE) {
            spin += (float) (moved / wheelRadius());
            if (Math.abs(spin) > SPIN_WRAP) {
                float wrap = Math.copySign(SPIN_WRAP, spin);
                spin -= wrap;
                spinO -= wrap;
            }
        }
    }

    /** How far its wheels have turned, in radians, for drawing it. */
    public float spin(float partialTick) {
        return Mth.lerp(partialTick, spinO, spin);
    }

    /** On the client, a cart someone's pushing places itself every tick in front of them; the server's updates would lag. */
    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        if (pusher() == null) {
            super.lerpTo(x, y, z, yRot, xRot, steps);
        }
    }

    // ---- players

    /** Right-click to take hold of the handles, or let go of them. Sneak and right-click to open it. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            open(player);
        } else if (isPushedBy(player)) {
            letGo();
            player.displayClientMessage(Component.translatable(messageKey("let_go"), getName()), true);
        } else if (isPushed()) {
            player.displayClientMessage(Component.translatable(messageKey("taken"), getName()), true);
        } else if (player.isPassenger()) {
            player.displayClientMessage(Component.translatable(messageKey("on_foot"), getName()), true);
        } else {
            takeHold(player);
            player.displayClientMessage(Component.translatable(messageKey("taken_hold"), getName()), true);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Picks it up as an item, with what it carries: into {@code player}'s inventory if there's one and there's room,
     * otherwise it drops where it is (except for a player in creative whose inventory's full: it's just gone).
     */
    public void pickUp(@Nullable Player player) {
        if (isRemoved()) {
            return;
        }
        ItemStack stack = toItem();
        if (player == null || !player.getInventory().add(stack) && !player.getAbilities().instabuild) {
            spawnAtLocation(stack);
        }
        playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
        discard();
    }

    /** A player's hit knocks it over into an item, with what it carries (in creative it's just gone). */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source)) {
            return false;
        }
        if (level().isClientSide || isRemoved()) {
            return true;
        }
        if (!(source.getEntity() instanceof Player player)) {
            return false; // explosions, mobs and the like leave it be
        }
        if (player.getAbilities().instabuild) {
            playSound(SoundEvents.WOOD_BREAK, 1.0F, 0.9F);
            discard();
        } else {
            pickUp(null);
        }
        return true;
    }

    // ---- the rest

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_PUSHER, -1);
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        pusher = null;
        super.remove(reason);
    }
}
