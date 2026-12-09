package io.github.reiko45.reikosfarming.disease;

import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

/**
 * The client's copy of which crops near the player are sick, filled in by {@link CropHealthPayload}.
 * Only used on the client; it holds no client-only classes so the payload can refer to it safely.
 */
public final class ClientCropHealth {
    private static final Long2ObjectMap<Long2ByteMap> CHUNKS = new Long2ObjectOpenHashMap<>();

    private ClientCropHealth() {
    }

    static synchronized void accept(CropHealthPayload payload) {
        if (payload.positions().length == 0) {
            CHUNKS.remove(payload.chunk());
            return;
        }
        Long2ByteMap sick = new Long2ByteOpenHashMap(payload.positions().length);
        for (int i = 0; i < payload.positions().length; i++) {
            sick.put(payload.positions()[i], payload.afflictions()[i]);
        }
        CHUNKS.put(payload.chunk(), sick);
    }

    @Nullable
    public static synchronized Affliction get(BlockPos pos) {
        Long2ByteMap sick = CHUNKS.get(ChunkPos.asLong(pos));
        return sick == null ? null : Affliction.byId(sick.get(pos.asLong()));
    }

    /** Calls {@code action} for every sick crop the client knows about. */
    public static synchronized void forEach(SickCropConsumer action) {
        for (Long2ByteMap sick : CHUNKS.values()) {
            for (Long2ByteMap.Entry e : sick.long2ByteEntrySet()) {
                Affliction affliction = Affliction.byId(e.getByteValue());
                if (affliction != null) {
                    action.accept(e.getLongKey(), affliction);
                }
            }
        }
    }

    public static synchronized void forgetChunk(ChunkPos chunk) {
        CHUNKS.remove(chunk.toLong());
    }

    public static synchronized void clear() {
        CHUNKS.clear();
    }

    @FunctionalInterface
    public interface SickCropConsumer {
        void accept(long pos, Affliction affliction);
    }
}
