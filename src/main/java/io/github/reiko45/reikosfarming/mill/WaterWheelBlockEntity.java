package io.github.reiko45.reikosfarming.mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

/**
 * A Water Wheel's paddles. Once a second the server looks at the water around the wheel ({@link #measureFlow}) and
 * sends how fast it turns, and which way, to clients, which turn the wheel by it.
 *
 * <p>The wheel is three blocks across, its hub in the middle of the square it turns in, upright, across its axle. Water
 * running under it, in the three blocks below the hub, pushes the bottom paddles the way it flows (an undershot wheel);
 * water falling past one side of it pushes that side down (an overshot wheel, under a waterfall). Only the part of a
 * stream's flow across the wheel's face turns it: a stream running along the axle slips past the paddles.
 */
public class WaterWheelBlockEntity extends BlockEntity {
    /** How far the paddles reach from the hub, in blocks: the wheel turns in a 3x3 square. */
    public static final int REACH = 1;
    /** Degrees the wheel turns a tick at full speed: a turn every six seconds. */
    public static final float DEGREES_PER_TICK = 3.0F;
    /** The fastest it turns, with a stream under it and a waterfall onto it working together. */
    public static final float MAX_SPEED = 1.5F;
    /** How hard a block of falling water pushes the side of the wheel it falls past, as against a block of stream under it. */
    public static final float FALL_PUSH = 1.0F;
    /** Slower than this, the push is too weak to turn it. */
    public static final float MIN_SPEED = 0.05F;
    private static final int INTERVAL = 20;

    /**
     * How the water is at a wheel, how fast it turns it (1 is full speed: a stream across the whole of its bottom), and
     * which way: 1 when the bottom paddles move the way the hub's clockwise side is, -1 the other way.
     */
    public record Flow(Status status, float speed, int direction) {
        public static final Flow DRY = new Flow(Status.DRY, 0.0F, 0);

        public boolean turning() {
            return status == Status.TURNING && speed > 0.0F;
        }
    }

    public enum Status {
        TURNING,
        /** Something solid is in the wheel's way. */
        BLOCKED,
        /** No running water reaches the paddles: still water, or none. */
        DRY,
        /** The stream under it runs along its axle, not across its face. */
        ALONG_AXLE
    }

    private Flow flow = Flow.DRY;
    private int clock;
    // Client side: the wheel's turn, in degrees, this tick and last.
    private float angle;
    private float lastAngle;

    public WaterWheelBlockEntity(BlockPos pos, BlockState state) {
        super(Milling.WATER_WHEEL_BLOCK_ENTITY.get(), pos, state);
    }

    /** The water as it was last looked at: what turns the machine on its axle. */
    public Flow getFlow() {
        return flow;
    }

    /** How fast it turns the machine on its axle, 0 when it's still. */
    public float getSpeed() {
        return flow.turning() ? flow.speed() : 0.0F;
    }

    /** Which way its axle points: towards the machine it turns. */
    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(WaterWheelBlock.FACING) ? state.getValue(WaterWheelBlock.FACING) : Direction.NORTH;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WaterWheelBlockEntity wheel) {
        if (++wheel.clock >= INTERVAL) {
            wheel.clock = 0;
            wheel.update();
        }
    }

    /** Looks at the water again, and tells clients if it changed enough to see. */
    public void update() {
        Flow measured = measureFlow();
        boolean changed = measured.status() != flow.status() || measured.direction() != flow.direction()
                || Math.abs(measured.speed() - flow.speed()) >= 0.01F;
        flow = measured;
        if (changed && level != null && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** How the water is right now. */
    public Flow measureFlow() {
        return level == null ? Flow.DRY : measureFlow(level, worldPosition, getFacing());
    }

    /**
     * The water at a wheel at {@code pos} whose axle points {@code facing}. It doesn't turn if anything solid is in the
     * 3x3 square it turns in. Each block of running water under it pushes by as much of its flow as goes across the
     * wheel's face, and each block of falling water beside the hub pushes {@link #FALL_PUSH} on that side; a full stream
     * of three blocks under it turns it at full speed, up to {@link #MAX_SPEED} with a waterfall helping. Pushes the
     * opposite way cancel out.
     */
    public static Flow measureFlow(Level level, BlockPos pos, Direction facing) {
        Direction across = facing.getClockWise();
        float push = 0.0F;
        boolean alongAxle = false;
        for (int side = -REACH; side <= REACH; side++) {
            for (int up = -REACH; up <= REACH; up++) {
                if (side == 0 && up == 0) {
                    continue; // the hub
                }
                BlockPos paddle = pos.relative(across, side).above(up);
                BlockState state = level.getBlockState(paddle);
                if (!state.getCollisionShape(level, paddle).isEmpty()) {
                    return new Flow(Status.BLOCKED, 0.0F, 0);
                }
                FluidState fluid = state.getFluidState();
                if (!fluid.is(FluidTags.WATER) || fluid.isSource()) {
                    continue; // still water and air don't push
                }
                if (side != 0 && fluid.hasProperty(FlowingFluid.FALLING) && fluid.getValue(FlowingFluid.FALLING)) {
                    // Falling past the clockwise side pushes it down, so the bottom paddles swing back the other way.
                    push -= side * FALL_PUSH;
                } else if (up == -REACH) {
                    Vec3 current = fluid.getFlow(level, paddle);
                    push += (float) (current.x * across.getStepX() + current.z * across.getStepZ());
                    if (Math.abs(current.x * facing.getStepX() + current.z * facing.getStepZ()) > 0.5) {
                        alongAxle = true;
                    }
                }
            }
        }
        float speed = Math.min(MAX_SPEED, Math.abs(push) / (2 * REACH + 1));
        if (speed < MIN_SPEED) {
            return new Flow(alongAxle ? Status.ALONG_AXLE : Status.DRY, 0.0F, 0);
        }
        return new Flow(Status.TURNING, speed, push > 0.0F ? 1 : -1);
    }

    // --- Client: turning the wheel, splashing and creaking

    public static void clientTick(Level level, BlockPos pos, BlockState state, WaterWheelBlockEntity wheel) {
        wheel.lastAngle = wheel.angle;
        float speed = wheel.getSpeed();
        if (speed <= 0.0F) {
            return;
        }
        // The angle grows as the bottom paddles move towards the hub's clockwise side (see WaterWheelRenderer).
        wheel.angle += wheel.flow.direction() * speed * DEGREES_PER_TICK;
        if (Math.abs(wheel.angle) >= 360.0F) {
            float wrap = Math.copySign(360.0F, wheel.angle);
            wheel.angle -= wrap;
            wheel.lastAngle -= wrap;
        }
        RandomSource random = level.getRandom();
        Direction across = wheel.getFacing().getClockWise();
        if (random.nextFloat() < 0.3F * speed) {
            // A splash where a paddle comes up out of the water, on the side the bottom paddles are moving towards.
            double out = wheel.flow.direction() * (0.6 + random.nextDouble() * 0.5);
            double sideways = (random.nextDouble() - 0.5) * 0.6;
            Direction facing = wheel.getFacing();
            level.addParticle(ParticleTypes.SPLASH,
                    pos.getX() + 0.5 + across.getStepX() * out + facing.getStepX() * sideways, pos.getY() - 0.35,
                    pos.getZ() + 0.5 + across.getStepZ() * out + facing.getStepZ() * sideways, 0.0, 0.1, 0.0);
        }
        if (random.nextInt(60) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, SoundEvents.BOAT_PADDLE_WATER, SoundSource.BLOCKS,
                    0.3F, 0.7F + random.nextFloat() * 0.2F, false);
        }
    }

    /** The wheel's turn in degrees, between ticks. */
    public float getAngle(float partialTick) {
        return Mth.lerp(partialTick, lastAngle, angle);
    }

    // --- Saving and sending

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Water", flow.status().name());
        tag.putFloat("Speed", flow.speed());
        tag.putByte("Direction", (byte) flow.direction());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Status status;
        try {
            status = Status.valueOf(tag.getString("Water"));
        } catch (IllegalArgumentException e) {
            status = Status.DRY;
        }
        flow = new Flow(status, tag.getFloat("Speed"), Mth.clamp(tag.getByte("Direction"), -1, 1));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
