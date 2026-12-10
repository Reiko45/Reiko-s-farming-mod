package io.github.reiko45.reikosfarming.tractor;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * The driver's key that lowers and raises what's on the tow ball (J unless they change it), sent from the client as a
 * {@link ToggleAttachment} message.
 */
public final class AttachmentControls {
    /**
     * The key's name in the Controls screen, and in messages that show which key it's bound to. It was the plow's key
     * before there were other attachments, and keeps its name so players' own bindings still work.
     */
    public static final String KEY_NAME = "key.reikosfarming.plow";
    public static final String KEY_CATEGORY = "key.categories.reikosfarming";

    private AttachmentControls() {
    }

    /** "Lower or raise what's hitched to the tractor I'm driving." */
    public record ToggleAttachment() implements CustomPacketPayload {
        public static final Type<ToggleAttachment> TYPE = new Type<>(ReikosFarming.id("toggle_attachment"));
        public static final StreamCodec<FriendlyByteBuf, ToggleAttachment> STREAM_CODEC = StreamCodec.unit(new ToggleAttachment());

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(ToggleAttachment.TYPE, ToggleAttachment.STREAM_CODEC,
                (payload, context) -> AttachmentHitching.toggleFromSeat(context.player()));
    }
}
