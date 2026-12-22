package io.github.reiko45.reikosfarming.gamefish;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Tells a client the fishing records, with its own player's best, for the Fishing Record Boards. */
public record FishRecordsPayload(List<Row> rows) implements CustomPacketPayload {
    public static final Type<FishRecordsPayload> TYPE = new Type<>(ReikosFarming.id("fish_records"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FishRecordsPayload> STREAM_CODEC =
            StreamCodec.composite(Row.STREAM_CODEC.apply(ByteBufCodecs.list()), FishRecordsPayload::rows, FishRecordsPayload::new);

    /** One kind of fish: the biggest there has been, the player's own biggest, and how many they've caught. */
    public record Row(Item fish, FishCatch record, Optional<FishCatch> own, int count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Row> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.ITEM), Row::fish,
                FishCatch.STREAM_CODEC, Row::record,
                ByteBufCodecs.optional(FishCatch.STREAM_CODEC), Row::own,
                ByteBufCodecs.VAR_INT, Row::count,
                Row::new);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, (payload, context) -> ClientFishRecords.set(payload.rows()));
    }
}
