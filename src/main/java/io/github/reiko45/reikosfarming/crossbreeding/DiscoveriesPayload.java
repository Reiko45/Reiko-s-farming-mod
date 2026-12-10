package io.github.reiko45.reikosfarming.crossbreeding;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells a client every cross and shiny hybrid its player has discovered, for the Farmer's Almanac. */
public record DiscoveriesPayload(List<ResourceLocation> crosses, List<ResourceLocation> shinies) implements CustomPacketPayload {
    public static final Type<DiscoveriesPayload> TYPE = new Type<>(ReikosFarming.id("discovered_crosses"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DiscoveriesPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), DiscoveriesPayload::crosses,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), DiscoveriesPayload::shinies,
            DiscoveriesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("2").playToClient(TYPE, STREAM_CODEC, DiscoveriesPayload::handle);
    }

    private static void handle(DiscoveriesPayload payload, IPayloadContext context) {
        ClientDiscoveries.set(payload.crosses(), payload.shinies());
    }
}
