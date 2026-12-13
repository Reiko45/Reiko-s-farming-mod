package io.github.reiko45.reikosfarming.bell;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Farm Bell's swing after it's rung. Only the client keeps it: the server sends each ring as a block event. */
public class FarmBellBlockEntity extends BlockEntity {
    /** Block event for a ring; its parameter is the {@link BellCall} rung. */
    public static final int RING_EVENT = 1;
    /** Ticks the bell swings for after a ring, like a vanilla bell. */
    public static final int SWING_TICKS = 50;

    private int ticks;
    private boolean swinging;

    public FarmBellBlockEntity(BlockPos pos, BlockState state) {
        super(FarmBells.FARM_BELL_BLOCK_ENTITY.get(), pos, state);
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FarmBellBlockEntity bell) {
        if (bell.swinging && ++bell.ticks >= SWING_TICKS) {
            bell.swinging = false;
            bell.ticks = 0;
        }
    }

    /** How far the bell has swung out on its yoke, in radians: a swing that dies away over {@value #SWING_TICKS} ticks. */
    public float getSwing(float partialTick) {
        if (!swinging) {
            return 0.0F;
        }
        float time = ticks + partialTick;
        return Mth.sin(time / (float) Math.PI) / (2.5F + time / 3.0F);
    }

    @Override
    public boolean triggerEvent(int id, int type) {
        if (id == RING_EVENT) {
            ticks = 0;
            swinging = true;
            return true;
        }
        return super.triggerEvent(id, type);
    }
}
