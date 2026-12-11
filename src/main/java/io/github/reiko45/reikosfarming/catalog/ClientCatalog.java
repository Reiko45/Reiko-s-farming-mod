package io.github.reiko45.reikosfarming.catalog;

import java.util.Collection;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The client's copy of its player's Seed Catalog, sent by the server: whether it's on, and the crops found. Holds only
 * IDs, so it is safe to load on either side.
 */
public final class ClientCatalog {
    private static volatile boolean enabled;
    private static volatile Set<ResourceLocation> found = Set.of();

    private ClientCatalog() {
    }

    public static void set(boolean on, Collection<ResourceLocation> crops) {
        enabled = on;
        found = Set.copyOf(crops);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static Set<ResourceLocation> found() {
        return found;
    }

    public static void clear() {
        enabled = false;
        found = Set.of();
    }
}
