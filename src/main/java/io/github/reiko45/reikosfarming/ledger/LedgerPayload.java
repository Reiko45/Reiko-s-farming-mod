package io.github.reiko45.reikosfarming.ledger;

import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.client.LedgerBook;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Opens a player's Farm Ledger on their client: everything written in it, the day it is, how many days it keeps day by
 * day, and whether it's being kept at all.
 */
public record LedgerPayload(CompoundTag ledger, long today, int keepDays, boolean enabled) implements CustomPacketPayload {
    public static final Type<LedgerPayload> TYPE = new Type<>(ReikosFarming.id("farm_ledger"));

    public static final StreamCodec<RegistryFriendlyByteBuf, LedgerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.COMPOUND_TAG, LedgerPayload::ledger,
            ByteBufCodecs.VAR_LONG, LedgerPayload::today,
            ByteBufCodecs.VAR_INT, LedgerPayload::keepDays,
            ByteBufCodecs.BOOL, LedgerPayload::enabled,
            LedgerPayload::new);

    /** {@code player}'s ledger as it stands. */
    public static LedgerPayload of(Player player, ServerLevel level) {
        return new LedgerPayload(FarmLedger.of(player).toTag(), FarmLedger.today(level), Config.FARM_LEDGER_DAYS.get(), FarmLedger.enabled());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC, LedgerPayload::handle);
    }

    /** On the client: opens the book. Only ever runs there, so the client-only book class is never loaded on a server. */
    private static void handle(LedgerPayload payload, IPayloadContext context) {
        LedgerBook.open(LedgerData.fromTag(payload.ledger()), payload.today(), payload.keepDays(), payload.enabled());
    }
}
