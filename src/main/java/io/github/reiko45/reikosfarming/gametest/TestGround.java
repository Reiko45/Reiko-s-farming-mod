package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * Has the ground ready before the tests on it start. A test only starts once the chunks it stands on are there, and the test server
 * doesn't wait for them: it ticks as fast as it can meanwhile, thousands of ticks on a slow machine. A batch that sets the time of
 * day or the weather for its tests then finds the morning over, or the rain come and gone, before the first of them has begun.
 */
@EventBusSubscriber(modid = ReikosFarming.MOD_ID)
public final class TestGround {
    /** A chunk's animals only move once the chunks this far round it are there too. */
    private static final int ROUND_IT = 2;

    private TestGround() {
    }

    /** Loads what the tests about to start stand on (the chunks they keep loaded), here and now rather than in the background. */
    @SubscribeEvent
    static void beforeEachTick(ServerTickEvent.Pre event) {
        if (!(event.getServer() instanceof GameTestServer server)) {
            return;
        }
        ServerLevel level = server.overworld();
        for (long kept : level.getForcedChunks().toLongArray()) {
            ChunkPos chunk = new ChunkPos(kept);
            if (!level.isPositionEntityTicking(chunk.getWorldPosition())) {
                ChunkPos.rangeClosed(chunk, ROUND_IT).forEach(near -> level.getChunk(near.x, near.z));
            }
        }
    }
}
