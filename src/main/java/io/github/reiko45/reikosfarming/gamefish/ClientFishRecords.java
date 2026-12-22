package io.github.reiko45.reikosfarming.gamefish;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.world.item.Item;

/** The client's copy of the fishing records, sent by the server. Uses nothing only a client has, so it is safe to load on either side. */
public final class ClientFishRecords {
    private static volatile Map<Item, FishRecordsPayload.Row> rows = Map.of();

    private ClientFishRecords() {
    }

    public static void set(List<FishRecordsPayload.Row> records) {
        Map<Item, FishRecordsPayload.Row> all = new HashMap<>();
        records.forEach(row -> all.put(row.fish(), row));
        rows = Map.copyOf(all);
    }

    /** What's known of {@code fish}, or null if nobody has caught one. */
    @Nullable
    public static FishRecordsPayload.Row of(Item fish) {
        return rows.get(fish);
    }

    public static void clear() {
        rows = Map.of();
    }
}
