package io.github.reiko45.reikosfarming.herd;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.client.HerdBookPages;
import io.github.reiko45.reikosfarming.genetics.Genetics;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.Optional;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Opens a player's Herd Book on their client: their herd, the day it is, the animal to turn to (if any), a page looking over an
 * animal that isn't in the book (empty if none), and whether genes count at all.
 */
public record HerdBookPayload(CompoundTag herd, long today, Optional<UUID> focus, CompoundTag lookedOver, boolean genetics)
        implements CustomPacketPayload {
    public static final Type<HerdBookPayload> TYPE = new Type<>(ReikosFarming.id("herd_book"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HerdBookPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, HerdBookPayload::herd,
            ByteBufCodecs.VAR_LONG, HerdBookPayload::today,
            UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs::optional), HerdBookPayload::focus,
            ByteBufCodecs.COMPOUND_TAG, HerdBookPayload::lookedOver,
            ByteBufCodecs.BOOL, HerdBookPayload::genetics,
            HerdBookPayload::new);

    /**
     * {@code player}'s Herd Book as it stands, opened at {@code focus}: its page, if it's in the book (brought up to date
     * first), or else a page looking it over.
     */
    public static HerdBookPayload of(ServerLevel level, Player player, @Nullable Animal focus) {
        Herd herd = HerdBooks.data(level).existing(player.getUUID());
        Optional<UUID> focusId = Optional.empty();
        CompoundTag lookedOver = new CompoundTag();
        if (focus != null) {
            HerdTag tag = HerdBooks.tagOf(focus);
            HerdEntry entry = herd == null ? null : herd.get(focus.getUUID());
            if (entry != null && entry.inHerd() && tag.owner().filter(player.getUUID()::equals).isPresent()) {
                HerdBooks.refresh(level, focus);
                focusId = Optional.of(focus.getUUID());
            } else {
                HerdEntry look = new HerdEntry(focus.getUUID());
                HerdBooks.snapshot(focus, look);
                look.taggedDay = -1L;
                lookedOver = look.toTag();
            }
        }
        CompoundTag herdTag = herd == null ? new Herd().toTag() : herd.toTag();
        return new HerdBookPayload(herdTag, FarmLedger.today(level), focusId, lookedOver, Genetics.enabled());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, HerdBookPayload::handle);
    }

    /** On the client: opens the book. Only ever runs there, so the client-only book class is never loaded on a server. */
    private static void handle(HerdBookPayload payload, IPayloadContext context) {
        HerdBookPages.open(Herd.fromTag(payload.herd()), payload.today(), payload.focus().orElse(null),
                payload.lookedOver().isEmpty() ? null : HerdEntry.fromTag(payload.lookedOver()), payload.genetics());
    }
}
