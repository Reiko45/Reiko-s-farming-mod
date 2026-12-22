package io.github.reiko45.reikosfarming.checklist;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Tells a client whether the Animal Checklist is on, every animal on it, and which ones its player has found, for the
 * Farmer's Almanac. The list comes from the server because only the server knows which animals each biome spawns.
 */
public record AnimalChecklistPayload(boolean enabled, List<AnimalChecklist.Entry> entries, List<ResourceLocation> found)
        implements CustomPacketPayload {
    public static final Type<AnimalChecklistPayload> TYPE = new Type<>(ReikosFarming.id("animal_checklist"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalChecklistPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, AnimalChecklistPayload::enabled,
            AnimalChecklist.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), AnimalChecklistPayload::entries,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), AnimalChecklistPayload::found,
            AnimalChecklistPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Registers this payload and {@link AnimalsFoundPayload}. */
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(TYPE, STREAM_CODEC, (payload, context) -> ClientAnimalChecklist.set(payload.enabled(), payload.entries(), payload.found()))
                .playToClient(AnimalsFoundPayload.TYPE, AnimalsFoundPayload.STREAM_CODEC, (payload, context) -> ClientAnimalChecklist.add(payload.found()));
    }
}
