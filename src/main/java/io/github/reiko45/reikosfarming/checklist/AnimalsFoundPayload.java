package io.github.reiko45.reikosfarming.checklist;

import io.github.reiko45.reikosfarming.ReikosFarming;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Tells a client which animals its player has just found, by entity type ID. */
public record AnimalsFoundPayload(List<ResourceLocation> found) implements CustomPacketPayload {
    public static final Type<AnimalsFoundPayload> TYPE = new Type<>(ReikosFarming.id("animals_found"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalsFoundPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), AnimalsFoundPayload::found,
            AnimalsFoundPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
