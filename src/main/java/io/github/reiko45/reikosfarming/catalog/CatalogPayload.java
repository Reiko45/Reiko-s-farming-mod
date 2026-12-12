package io.github.reiko45.reikosfarming.catalog;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells a client whether the Seed Catalog is on, and every crop its player has found, for the Farmer's Almanac. */
public record CatalogPayload(boolean enabled, List<ResourceLocation> found) implements CustomPacketPayload {
    public static final Type<CatalogPayload> TYPE = new Type<>(ReikosFarming.id("seed_catalog"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CatalogPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, CatalogPayload::enabled,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), CatalogPayload::found,
            CatalogPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, CatalogPayload::handle);
    }

    private static void handle(CatalogPayload payload, IPayloadContext context) {
        ClientCatalog.set(payload.enabled(), payload.found());
    }
}
