package io.github.reiko45.reikosfarming.disease;

import io.github.reiko45.reikosfarming.ReikosFarming;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Tells a client which crops in one chunk are sick, so it can show spores and bugs on them.
 * Always carries the whole chunk's list; an empty list means every crop there is healthy.
 */
public record CropHealthPayload(long chunk, long[] positions, byte[] afflictions) implements CustomPacketPayload {
    public static final Type<CropHealthPayload> TYPE = new Type<>(ReikosFarming.id("crop_health"));

    public static final StreamCodec<FriendlyByteBuf, CropHealthPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeLong(payload.chunk());
                buf.writeVarInt(payload.positions().length);
                for (int i = 0; i < payload.positions().length; i++) {
                    buf.writeLong(payload.positions()[i]);
                    buf.writeByte(payload.afflictions()[i]);
                }
            },
            buf -> {
                long chunk = buf.readLong();
                int size = buf.readVarInt();
                long[] positions = new long[size];
                byte[] afflictions = new byte[size];
                for (int i = 0; i < size; i++) {
                    positions[i] = buf.readLong();
                    afflictions[i] = buf.readByte();
                }
                return new CropHealthPayload(chunk, positions, afflictions);
            });

    public static CropHealthPayload of(ChunkPos chunk, Long2ObjectMap<Affliction> sick) {
        long[] positions = new long[sick.size()];
        byte[] afflictions = new byte[sick.size()];
        int i = 0;
        for (Long2ObjectMap.Entry<Affliction> e : sick.long2ObjectEntrySet()) {
            positions[i] = e.getLongKey();
            afflictions[i] = e.getValue().id();
            i++;
        }
        return new CropHealthPayload(chunk.toLong(), positions, afflictions);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, CropHealthPayload::handle);
    }

    private static void handle(CropHealthPayload payload, IPayloadContext context) {
        ClientCropHealth.accept(payload);
    }
}
