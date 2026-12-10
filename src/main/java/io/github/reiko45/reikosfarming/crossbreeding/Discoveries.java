package io.github.reiko45.reikosfarming.crossbreeding;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The crosses each player has discovered, by recipe ID. Saved on the player (and kept when they
 * die), and sent to their client so the Farmer's Almanac can list them.
 */
public final class Discoveries {
    public static final Codec<Set<ResourceLocation>> CODEC =
            ResourceLocation.CODEC.listOf().xmap(list -> (Set<ResourceLocation>) new HashSet<>(list), List::copyOf);

    private Discoveries() {
    }

    public static Set<ResourceLocation> of(Player player) {
        return player.getData(ModRegistries.DISCOVERED_CROSSES);
    }

    public static boolean has(Player player, ResourceLocation cross) {
        return of(player).contains(cross);
    }

    /** Records a cross for a player. The first time, tells them and updates their almanac. */
    public static boolean discover(ServerPlayer player, RecipeHolder<CrossbreedingRecipe> cross) {
        Set<ResourceLocation> known = new HashSet<>(of(player));
        if (!known.add(cross.id())) {
            return false;
        }
        player.setData(ModRegistries.DISCOVERED_CROSSES, known);
        if (player instanceof FakePlayer) {
            return true; // a machine's stand-in player: nobody to tell
        }
        player.sendSystemMessage(Component.translatable("crossbreeding.reikosfarming.discovered",
                Crossbreeding.parentNames(cross.value()), Crossbreeding.cropName(cross.value().result()))
                .withStyle(ChatFormatting.GREEN));
        sync(player);
        return true;
    }

    public static void sync(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(DiscoveriesPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new DiscoveriesPayload(List.copyOf(of(player))));
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }
}
