package io.github.reiko45.reikosfarming.reef;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What sets a Shell Wind Chime going, and how hard it's swinging, which only the client knows. */
public class ShellWindChimeBlockEntity extends BlockEntity {
    /** How long it is between one chime and the next on a fine day, on average, and just before rain, in ticks. */
    public static final int CALM = 1200;
    public static final int STIRRED = 60;

    private int wait = 200;
    private float swing;
    private float oldSwing;

    public ShellWindChimeBlockEntity(BlockPos pos, BlockState state) {
        super(ReefLife.CHIME_BLOCK_ENTITY.get(), pos, state);
    }

    static void tick(Level level, BlockPos pos, BlockState state, ShellWindChimeBlockEntity chime) {
        if (level.isClientSide()) {
            chime.oldSwing = chime.swing;
            chime.swing = Math.max(0.12F, chime.swing * 0.97F);
        } else if (--chime.wait <= 0 && level instanceof ServerLevel server) {
            float restless = ShellWindChimeBlock.restlessness(server);
            ShellWindChimeBlock.ring(level, pos, 0.25F + restless * 0.6F);
            chime.wait = nextIn(restless, level.getRandom().nextFloat());
        }
    }

    /** How long till it next chimes, with the wind this {@code restless}. */
    public static int nextIn(float restless, float luck) {
        return Math.round(Mth.lerp(Mth.sqrt(restless), CALM, STIRRED) * (0.5F + luck));
    }

    void swing(float strong) {
        swing = Math.max(swing, 0.3F + strong * 0.7F);
    }

    /** How hard it's swinging, from 0 to 1. Client side. */
    public float getSwing(float partialTick) {
        return Mth.lerp(partialTick, oldSwing, swing);
    }
}
