package io.github.reiko45.reikosfarming.crossbreeding;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The crosses each player has discovered, by recipe ID, and the shiny hybrids they have seen
 * sprout, by shiny crop block ID. Saved on the player (and kept when they die), and sent to their
 * client so the Farmer's Almanac can list them.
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

    /** The shiny hybrids a player has seen sprout, by shiny crop block ID. */
    public static Set<ResourceLocation> shiniesOf(Player player) {
        return player.getData(ModRegistries.DISCOVERED_SHINIES);
    }

    public static boolean hasShiny(Player player, Block shinyCrop) {
        return shiniesOf(player).contains(BuiltInRegistries.BLOCK.getKey(shinyCrop));
    }

    /**
     * Tells a player a shiny hybrid sprouted near them, and records it. Returns whether it was the
     * first one of its kind they have seen.
     */
    public static boolean discoverShiny(ServerPlayer player, Block shinyCrop) {
        Set<ResourceLocation> known = new HashSet<>(shiniesOf(player));
        boolean first = known.add(BuiltInRegistries.BLOCK.getKey(shinyCrop));
        if (first) {
            player.setData(ModRegistries.DISCOVERED_SHINIES, known);
        }
        if (player instanceof FakePlayer) {
            return first;
        }
        player.sendSystemMessage(Component.translatable(first ? "mutation.reikosfarming.first" : "mutation.reikosfarming.sprouted",
                Mutations.shinyName(shinyCrop)).withStyle(ChatFormatting.AQUA));
        if (first) {
            sync(player);
        }
        return first;
    }

    public static void sync(ServerPlayer player) {
        if (player.connection != null && player.connection.hasChannel(DiscoveriesPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, new DiscoveriesPayload(List.copyOf(of(player)), List.copyOf(shiniesOf(player))));
        }
    }

    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            sync(player);
        }
    }
}
