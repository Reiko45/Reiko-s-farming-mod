package io.github.reiko45.reikosfarming.plow;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The driver's plow key (J unless they change it), sent from the client as a {@link TogglePlow} message. */
public final class PlowControls {
    /** The key's name in the Controls screen, and in messages that show which key it's bound to. */
    public static final String KEY_NAME = "key.reikosfarming.plow";
    public static final String KEY_CATEGORY = "key.categories.reikosfarming";

    private PlowControls() {
    }

    /** "Lower or raise the plow on the tractor I'm driving." */
    public record TogglePlow() implements CustomPacketPayload {
        public static final Type<TogglePlow> TYPE = new Type<>(ReikosFarming.id("toggle_plow"));
        public static final StreamCodec<FriendlyByteBuf, TogglePlow> STREAM_CODEC = StreamCodec.unit(new TogglePlow());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TogglePlow.TYPE, TogglePlow.STREAM_CODEC,
                (payload, context) -> PlowHitching.toggleFromSeat(context.player()));
    }
}
