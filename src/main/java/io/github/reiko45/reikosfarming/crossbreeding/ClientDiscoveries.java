package io.github.reiko45.reikosfarming.crossbreeding;

import java.util.Collection;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The client's copy of its player's discovered crosses and shiny hybrids, sent by the server. Holds only IDs, so it
 * is safe to load on either side.
 */
public final class ClientDiscoveries {
    private static volatile Set<ResourceLocation> crosses = Set.of();
    private static volatile Set<ResourceLocation> shinies = Set.of();

    private ClientDiscoveries() {
    }

    public static void set(Collection<ResourceLocation> discovered, Collection<ResourceLocation> shiniesSeen) {
        crosses = Set.copyOf(discovered);
        shinies = Set.copyOf(shiniesSeen);
    }

    public static boolean has(ResourceLocation cross) {
        return crosses.contains(cross);
    }

    /** Whether the player has seen a shiny hybrid sprout, by its shiny crop block ID. */
    public static boolean hasShiny(ResourceLocation shinyCrop) {
        return shinies.contains(shinyCrop);
    }

    public static void clear() {
        crosses = Set.of();
        shinies = Set.of();
    }
}
