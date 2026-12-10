package io.github.reiko45.reikosfarming.vault;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What a Seed Vault holds: a count for each kind of seed, kept in order of item ID so hoppers and
 * saves always see the same order. Never changes once made; the "with" methods return a new one.
 *
 * <p>Used on the vault block, on the vault item when the block is broken, and in the packet that
 * shows the contents on a player's screen.
 */
public record SeedVaultContents(List<Entry> entries) {
    /** One kind of seed and how many of it there are. The count is always above zero. */
    public record Entry(Item item, int count) {
        /**
         * Saved by item ID. Seeds from a mod that was removed come back as air and are dropped,
         * instead of making the whole vault fail to load.
         */
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                        ResourceLocation.CODEC.fieldOf("id").forGetter(entry -> BuiltInRegistries.ITEM.getKey(entry.item())),
                        ExtraCodecs.POSITIVE_INT.fieldOf("count").forGetter(Entry::count))
                .apply(instance, (id, count) -> new Entry(BuiltInRegistries.ITEM.get(id), count)));

        static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.ITEM), Entry::item,
                ByteBufCodecs.VAR_INT, Entry::count,
                Entry::new);
    }

    public static final SeedVaultContents EMPTY = new SeedVaultContents(List.of());

    public static final Codec<SeedVaultContents> CODEC =
            Entry.CODEC.listOf().xmap(SeedVaultContents::of, SeedVaultContents::entries);

    public static final StreamCodec<RegistryFriendlyByteBuf, SeedVaultContents> STREAM_CODEC =
            Entry.STREAM_CODEC.apply(ByteBufCodecs.list()).map(SeedVaultContents::of, SeedVaultContents::entries);

    private static final Comparator<Entry> BY_ID =
            Comparator.comparing(entry -> BuiltInRegistries.ITEM.getKey(entry.item()));

    public SeedVaultContents {
        entries = List.copyOf(entries);
    }

    /** Sorts the entries and leaves out air and empty ones. */
    public static SeedVaultContents of(List<Entry> entries) {
        List<Entry> kept = new ArrayList<>(entries.size());
        for (Entry entry : entries) {
            if (entry.item() != Items.AIR && entry.count() > 0) {
                kept.add(entry);
            }
        }
        if (kept.isEmpty()) {
            return EMPTY;
        }
        kept.sort(BY_ID);
        return new SeedVaultContents(kept);
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    /** How many kinds of seed there are. */
    public int kinds() {
        return entries.size();
    }

    /** How many seeds there are in all. */
    public long total() {
        long total = 0;
        for (Entry entry : entries) {
            total += entry.count();
        }
        return total;
    }

    /** How many of {@code item} there are, or 0. */
    public int count(Item item) {
        for (Entry entry : entries) {
            if (entry.item() == item) {
                return entry.count();
            }
        }
        return 0;
    }

    /** A copy with {@code count} of {@code item}: added, changed, or taken out when 0. */
    public SeedVaultContents with(Item item, int count) {
        List<Entry> changed = new ArrayList<>(entries.size() + 1);
        for (Entry entry : entries) {
            if (entry.item() != item) {
                changed.add(entry);
            }
        }
        if (count > 0) {
            changed.add(new Entry(item, count));
        }
        return of(changed);
    }
}
