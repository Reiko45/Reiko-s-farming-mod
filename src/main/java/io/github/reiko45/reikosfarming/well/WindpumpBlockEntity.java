package io.github.reiko45.reikosfarming.well;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.mill.WindmillBlockEntity;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
 * A Windpump's wheel. Once a second the server measures the wind on it and sends the speed to clients, which turn the wheel by
 * it; the Hand Pump at the foot of the tower asks it how fast it's going ({@link #speedAbove}).
 */
public class WindpumpBlockEntity extends BlockEntity {
    /** How far the blades reach from the hub, in blocks: they sweep a 3x3 square in front. */
    public static final int WHEEL_REACH = 1;
    /** The most tower sections between a pump and its windpump. */
    public static final int MAX_TOWER = 32;
    /** Degrees the wheel turns a tick at full speed: a windpump's many small blades spin quickly. */
    public static final float DEGREES_PER_TICK = 9.0F;
    private static final int INTERVAL = 20;

    private WindmillBlockEntity.Wind wind = WindmillBlockEntity.Wind.CALM;
    private int clock;
    // Client side: the wheel's turn, in degrees, this tick and last.
    private float angle;
    private float lastAngle;

    public WindpumpBlockEntity(BlockPos pos, BlockState state) {
        super(Wells.WINDPUMP_BLOCK_ENTITY.get(), pos, state);
    }

    public WindmillBlockEntity.Wind getWind() {
        return wind;
    }

    /** How fast the wheel works the pump, 0 when it's still. */
    public float getSpeed() {
        return wind.turning() ? wind.speed() : 0.0F;
    }

    public Direction getFacing() {
        BlockState state = getBlockState();
        return state.hasProperty(WindpumpBlock.FACING) ? state.getValue(WindpumpBlock.FACING) : Direction.NORTH;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WindpumpBlockEntity windpump) {
        if (++windpump.clock >= INTERVAL) {
            windpump.clock = 0;
            windpump.update();
        }
    }

    /** Measures the wind again, and tells clients if it changed enough to see. */
    public void update() {
        if (level == null) {
            return;
        }
        WindmillBlockEntity.Wind measured = measureWind(level, worldPosition, getFacing());
        boolean changed = measured.status() != wind.status() || Math.abs(measured.speed() - wind.speed()) >= 0.01F;
        wind = measured;
        if (changed && !level.isClientSide()) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * The wind on a windpump at {@code pos} whose wheel faces {@code facing}: none where the blades would hit something solid or
     * have a roof over them, or in the Nether or the End; otherwise as fast as a windmill's sails at that height and weather.
     */
    public static WindmillBlockEntity.Wind measureWind(Level level, BlockPos pos, Direction facing) {
        if (!level.dimensionType().hasSkyLight() || level.dimensionType().hasCeiling()) {
            return WindmillBlockEntity.Wind.CALM;
        }
        BlockPos hub = pos.relative(facing);
        Direction across = facing.getClockWise();
        for (int side = -WHEEL_REACH; side <= WHEEL_REACH; side++) {
            for (int up = -WHEEL_REACH; up <= WHEEL_REACH; up++) {
                BlockPos blade = hub.relative(across, side).above(up);
                if (!level.getBlockState(blade).getCollisionShape(level, blade).isEmpty()) {
                    return new WindmillBlockEntity.Wind(WindmillBlockEntity.Status.BLOCKED, 0.0F);
                }
            }
        }
        BlockPos top = hub.above(WHEEL_REACH);
        if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, top.getX(), top.getZ()) > top.getY() + 1
                || level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1) {
            return new WindmillBlockEntity.Wind(WindmillBlockEntity.Status.SHELTERED, 0.0F);
        }
        return new WindmillBlockEntity.Wind(WindmillBlockEntity.Status.TURNING, WindmillBlockEntity.speedAt(level, pos.getY()));
    }

    /**
     * How fast the windpump over the pump at {@code pump} works it: the speed of a Windpump at the top of an unbroken
     * Windpump Tower (at least one section, at most {@value #MAX_TOWER}) standing on the pump, or 0 if there's none.
     */
    public static float speedAbove(Level level, BlockPos pump) {
        WindpumpBlockEntity windpump = above(level, pump);
        return windpump == null ? 0.0F : windpump.getSpeed();
    }

    /** The Windpump at the top of the tower on the pump at {@code pump}, if there's one. */
    @Nullable
    public static WindpumpBlockEntity above(Level level, BlockPos pump) {
        BlockPos.MutableBlockPos cursor = pump.mutable().move(Direction.UP);
        int sections = 0;
        while (sections < MAX_TOWER && level.isLoaded(cursor) && level.getBlockState(cursor).getBlock() instanceof WindpumpTowerBlock) {
            sections++;
            cursor.move(Direction.UP);
        }
        if (sections == 0 || !level.isLoaded(cursor)) {
            return null;
        }
        return level.getBlockEntity(cursor) instanceof WindpumpBlockEntity windpump ? windpump : null;
    }

    /** The Hand Pump at the foot of the tower this windpump is on, if there's one. */
    @Nullable
    public HandPumpBlockEntity pumpBelow() {
        if (level == null) {
            return null;
        }
        BlockPos.MutableBlockPos cursor = worldPosition.mutable().move(Direction.DOWN);
        int sections = 0;
        while (sections < MAX_TOWER && level.getBlockState(cursor).getBlock() instanceof WindpumpTowerBlock) {
            sections++;
            cursor.move(Direction.DOWN);
        }
        return sections > 0 && level.getBlockEntity(cursor) instanceof HandPumpBlockEntity pump ? pump : null;
    }

    /** How it's doing, for a player who right-clicks it. */
    public Component describe() {
        HandPumpBlockEntity pump = pumpBelow();
        if (pump == null) {
            return Component.translatable("block.reikosfarming.windpump.no_pump");
        }
        return switch (wind.status()) {
            case BLOCKED -> Component.translatable("block.reikosfarming.windpump.blocked");
            case SHELTERED -> Component.translatable("block.reikosfarming.windpump.sheltered");
            case NO_WIND -> Component.translatable("block.reikosfarming.windpump.no_wind");
            case TURNING -> {
                Wells.Survey survey = pump.survey();
                yield survey.water()
                        ? Component.translatable("block.reikosfarming.windpump.turning", Math.round(wind.speed() * 100.0F),
                                Math.max(1, Math.round(Config.WINDPUMP_RATE.get() * wind.speed())))
                        : Component.translatable("block.reikosfarming.windpump.dry", HandPumpBlockEntity.dryMessage(survey));
            }
        };
    }

    // --- Client: turning the wheel

    public static void clientTick(Level level, BlockPos pos, BlockState state, WindpumpBlockEntity windpump) {
        windpump.lastAngle = windpump.angle;
        windpump.angle += windpump.getSpeed() * DEGREES_PER_TICK;
        if (windpump.angle >= 360.0F) {
            windpump.angle -= 360.0F;
            windpump.lastAngle -= 360.0F;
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
        tag.putString("Wind", wind.status().name());
        tag.putFloat("Speed", wind.speed());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        WindmillBlockEntity.Status status;
        try {
            status = WindmillBlockEntity.Status.valueOf(tag.getString("Wind"));
        } catch (IllegalArgumentException e) {
            status = WindmillBlockEntity.Status.NO_WIND;
        }
        wind = new WindmillBlockEntity.Wind(status, tag.getFloat("Speed"));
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
