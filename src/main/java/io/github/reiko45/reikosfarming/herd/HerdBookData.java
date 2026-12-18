package io.github.reiko45.reikosfarming.herd;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Every farmer's Herd Book, kept with the world (in the overworld's saved data) so an animal's page is written in even when
 * its farmer is away, and so pages stay after the animal is gone.
 */
public final class HerdBookData extends SavedData {
    private static final String NAME = "reikosfarming_herd_book";

    private final Map<UUID, Herd> herds = new HashMap<>();

    public static HerdBookData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(HerdBookData::new, HerdBookData::load, null), NAME);
    }

    /** {@code owner}'s herd, started if they have none yet. */
    public Herd herd(UUID owner) {
        return herds.computeIfAbsent(owner, id -> new Herd());
    }

    /** {@code owner}'s herd, or null if they've never tagged an animal. */
    @Nullable
    public Herd existing(UUID owner) {
        return herds.get(owner);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        herds.forEach((owner, herd) -> {
            CompoundTag entry = herd.toTag();
            entry.putUUID("owner", owner);
            list.add(entry);
        });
        tag.put("herds", list);
        return tag;
    }

    private static HerdBookData load(CompoundTag tag, HolderLookup.Provider registries) {
        HerdBookData data = new HerdBookData();
        for (Tag herd : tag.getList("herds", Tag.TAG_COMPOUND)) {
            CompoundTag compound = (CompoundTag) herd;
            if (compound.hasUUID("owner")) {
                data.herds.put(compound.getUUID("owner"), Herd.fromTag(compound));
            }
        }
        return data;
    }
}
