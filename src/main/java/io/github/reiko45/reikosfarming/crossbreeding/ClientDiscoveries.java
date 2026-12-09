package io.github.reiko45.reikosfarming.crossbreeding;

import java.util.Collection;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The client's copy of its player's discovered crosses, sent by the server. Holds only IDs, so it
 * is safe to load on either side.
 */
public final class ClientDiscoveries {
    private static volatile Set<ResourceLocation> crosses = Set.of();

    private ClientDiscoveries() {
    }

    public static void set(Collection<ResourceLocation> discovered) {
        crosses = Set.copyOf(discovered);
    }

    public static boolean has(ResourceLocation cross) {
        return crosses.contains(cross);
    }

    public static void clear() {
        crosses = Set.of();
    }
}
