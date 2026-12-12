package io.github.reiko45.reikosfarming.mill;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A Windmill's sails. Once a second the server measures the wind ({@link #measureWind}) and sends
 * the speed to clients, which turn the sails by it.
 */
public class WindmillBlockEntity extends BlockEntity {
    /** How far the sails reach from the hub, in blocks: they sweep a 5x5 square. */
    public static final int SAIL_REACH = 2;
    /** Degrees the sails turn a tick at full speed: a turn every four and a half seconds. */
    public static final float DEGREES_PER_TICK = 4.0F;
    /** Least and most speed from height alone, and what rain and thunder multiply it by. */
    public static final float MIN_HEIGHT_SPEED = 0.25F;
    public static final float MAX_HEIGHT_SPEED = 1.5F;
    public static final float RAIN_BOOST = 1.25F;
    public static final float THUNDER_BOOST = 1.5F;
    private static final int INTERVAL = 20;

    /** How the wind is at a windmill, and how fast it turns the sails: 1 is full speed. */
    public record Wind(Status status, float speed) {
        public static final Wind CALM = new Wind(Status.NO_WIND, 0.0F);

        public boolean turning() {
            return status == Status.TURNING && speed > 0.0F;
        }
    }

    public enum Status {
        TURNING,
        /** Something solid is in the way of the sails. */
        BLOCKED,
        /** There's a roof or a tree over the sails. */
        SHELTERED,
        /** No wind blows in this dimension (the Nether, the End). */
        NO_WIND
    }

    private Wind wind = Wind.CALM;
    private int clock;
    // Client side: the sails' turn, in degrees, this tick and last.
    private float angle;
    private float lastAngle;

    public WindmillBlockEntity(BlockPos pos, BlockState state) {
        super(Milling.WINDMILL_BLOCK_ENTITY.get(), pos, state);
    }

    /** The wind as it was last measured: what turns the mill below. */
    public Wind getWind() {
        return wind;
    }

    /** How fast the sails turn the mill below, 0 when they're still. */
    public float getSpeed() {
        return wind.turning() ? wind.speed() : 0.0F;
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(WindmillBlock.FACING) ? state.getValue(WindmillBlock.FACING) : Direction.NORTH;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WindmillBlockEntity windmill) {
        if (++windmill.clock >= INTERVAL) {
            windmill.clock = 0;
            windmill.update();
        }
    }

    /** Measures the wind again, and tells clients if it changed enough to see. */
    public void update() {
        Wind measured = measureWind();
        boolean changed = measured.status() != wind.status() || Math.abs(measured.speed() - wind.speed()) >= 0.01F;
        wind = measured;
        if (changed && level != null && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** How the wind is right now. */
    public Wind measureWind() {
        return level == null ? Wind.CALM : measureWind(level, worldPosition, getFacing());
    }

    /**
     * The wind at a windmill at {@code pos} facing {@code facing}: none where the sails would hit
     * something solid or have a roof over them; otherwise half speed at sea level, rising to full 32
     * blocks above and one and a half times 64 above, a quarter more in rain and half more in a storm.
     */
    public static Wind measureWind(Level level, BlockPos pos, Direction facing) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return Wind.CALM;
        }
        BlockPos hub = pos.relative(facing);
        Direction across = facing.getClockWise();
        for (int side = -SAIL_REACH; side <= SAIL_REACH; side++) {
            for (int up = -SAIL_REACH; up <= SAIL_REACH; up++) {
                BlockPos sail = hub.relative(across, side).above(up);
                if (!level.getBlockState(sail).getCollisionShape(level, sail).isEmpty()) {
                    return new Wind(Status.BLOCKED, 0.0F);
                }
            }
        }
        BlockPos top = hub.above(SAIL_REACH);
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, top.getX(), top.getZ()) > top.getY() + 1) {
            return new Wind(Status.SHELTERED, 0.0F);
        }
        return new Wind(Status.TURNING, speedAt(level, pos.getY()));
    }

    /** The sails' speed at height {@code y}, with the weather as it is. */
    public static float speedAt(Level level, int y) {
        float speed = Mth.clamp(0.5F + (y - level.getSeaLevel()) / 64.0F, MIN_HEIGHT_SPEED, MAX_HEIGHT_SPEED);
        if (level.isThundering()) {
            speed *= THUNDER_BOOST;
        } else if (level.isRaining()) {
            speed *= RAIN_BOOST;
        }
        return speed;
    }

    // --- Client: turning the sails

    public static void clientTick(Level level, BlockPos pos, BlockState state, WindmillBlockEntity windmill) {
        windmill.lastAngle = windmill.angle;
        windmill.angle += windmill.getSpeed() * DEGREES_PER_TICK;
        if (windmill.angle >= 360.0F) {
            windmill.angle -= 360.0F;
            windmill.lastAngle -= 360.0F;
        }
    }

    /** The sails' turn in degrees, between ticks. */
    public float getAngle(float partialTick) {
        return Mth.lerp(partialTick, lastAngle, angle);
    }

    // --- Saving and sending

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Wind", wind.status().name());
        tag.putFloat("Speed", wind.speed());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Status status;
        try {
            status = Status.valueOf(tag.getString("Wind"));
        } catch (IllegalArgumentException e) {
            status = Status.NO_WIND;
        }
        wind = new Wind(status, tag.getFloat("Speed"));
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
