package io.github.reiko45.reikosfarming.vault;

import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** The two packets behind the Seed Vault's screen. */
public final class SeedVaultPayloads {
    private SeedVaultPayloads() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(Contents.TYPE, Contents.STREAM_CODEC, Contents::handle)
                .playToServer(Action.TYPE, Action.STREAM_CODEC, Action::handle);
    }

    /** Server to client: the seeds in the vault a player has open. */
    public record Contents(int containerId, SeedVaultContents contents) implements CustomPacketPayload {
        public static final Type<Contents> TYPE = new Type<>(ReikosFarming.id("seed_vault_contents"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Contents> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Contents::containerId,
                SeedVaultContents.STREAM_CODEC, Contents::contents,
                Contents::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private static void handle(Contents payload, IPayloadContext context) {
            if (context.player().containerMenu instanceof SeedVaultMenu menu && menu.containerId == payload.containerId()) {
                menu.setClientContents(payload.contents());
            }
        }
    }

    /** Client to server: a click on the vault's seed list. */
    public record Action(int containerId, SeedVaultMenu.Action action, Item item) implements CustomPacketPayload {
        public static final Type<Action> TYPE = new Type<>(ReikosFarming.id("seed_vault_action"));

        private static final StreamCodec<io.netty.buffer.ByteBuf, SeedVaultMenu.Action> ACTION_CODEC =
                ByteBufCodecs.idMapper(id -> SeedVaultMenu.Action.values()[id], SeedVaultMenu.Action::ordinal);

        public static final StreamCodec<RegistryFriendlyByteBuf, Action> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Action::containerId,
                ACTION_CODEC, Action::action,
                ByteBufCodecs.registry(Registries.ITEM), Action::item,
                Action::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        private static void handle(Action payload, IPayloadContext context) {
            if (context.player().containerMenu instanceof SeedVaultMenu menu && menu.containerId == payload.containerId()) {
                menu.handleAction(payload.action(), payload.item());
            }
        }
    }
}
