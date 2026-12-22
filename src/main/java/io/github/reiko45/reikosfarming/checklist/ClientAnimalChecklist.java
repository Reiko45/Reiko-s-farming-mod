package io.github.reiko45.reikosfarming.checklist;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

/**
 * The client's copy of the Animal Checklist, sent by the server: whether it's on, the animals on it, and those its player has
 * found. Uses nothing only a client has, so it is safe to load on either side.
 */
public final class ClientAnimalChecklist {
    private static volatile boolean enabled;
    private static volatile AnimalChecklist.Checklist checklist = AnimalChecklist.Checklist.EMPTY;
    private static volatile Set<ResourceLocation> found = Set.of();

    private ClientAnimalChecklist() {
    }

    public static void set(boolean on, List<AnimalChecklist.Entry> entries, Collection<ResourceLocation> animals) {
        enabled = on;
        checklist = AnimalChecklist.Checklist.of(entries);
        found = Set.copyOf(animals);
    }

    public static void add(Collection<ResourceLocation> animals) {
        Set<ResourceLocation> all = new HashSet<>(found);
        all.addAll(animals);
        found = Set.copyOf(all);
    }

    public static boolean enabled() {
        return enabled;
    }

    public static AnimalChecklist.Checklist checklist() {
        return checklist;
    }

    public static Set<ResourceLocation> found() {
        return found;
    }

    public static void clear() {
        set(false, List.of(), List.of());
    }
}
