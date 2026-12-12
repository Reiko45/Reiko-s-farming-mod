package io.github.reiko45.reikosfarming.feature;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * Works out which seed a crop turns back into, for the Seed Maker.
 *
 * <p>It pairs the shared tags by name: an item in {@code c:crops/tomato} turns into the seed in
 * {@code c:seeds/tomato}. That covers every HarvestCraft crop, vanilla wheat, beetroot, melons and
 * pumpkins, and any other mod that follows the same naming, with no list to keep up to date.
 * Crops that are their own seed, like carrots and potatoes, have no {@code c:seeds} tag and are
 * left out.
 */
public final class SeedMaking {
    private static final String CROPS_PREFIX = "crops/";
    private static final Map<Item, Item> CACHE = new ConcurrentHashMap<>();

    private SeedMaking() {
    }

    /** The seed {@code crop} turns into, or {@link ItemStack#EMPTY} (as an empty item) if none. */
    public static Item seedFor(ItemStack crop) {
        if (crop.isEmpty()) {
            return Items.AIR;
        }
        return CACHE.computeIfAbsent(crop.getItem(), item -> findSeed(crop));
    }

    public static boolean hasSeed(ItemStack crop) {
        return seedFor(crop) != Items.AIR;
    }

    private static Item findSeed(ItemStack crop) {
        return crop.getTags()
                .filter(tag -> tag.location().getNamespace().equals("c") && tag.location().getPath().startsWith(CROPS_PREFIX))
                .map(tag -> seedInTag(crop.getItem(), tag.location().getPath().substring(CROPS_PREFIX.length())))
                .flatMap(Optional::stream)
                .findFirst()
                .orElse(Items.AIR);
    }

    /**
     * A plantable seed from {@code c:seeds/<name>} that is not the crop itself. A few HarvestCraft
     * seed tags also hold the crop item, so items that are themselves crops are only used as a
     * last resort.
     */
    private static Optional<Item> seedInTag(Item crop, String name) {
        TagKey<Item> seedTag = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "seeds/" + name));
        Optional<HolderSet.Named<Item>> seeds = BuiltInRegistries.ITEM.getTag(seedTag);
        if (seeds.isEmpty()) {
            return Optional.empty();
        }
        // Two mods can share a tag (this mod's flax seeds and HarvestCraft's are both in c:seeds/flax): the crop's own
        // mod's seed first.
        String mod = BuiltInRegistries.ITEM.getKey(crop).getNamespace();
        Item fallback = null;
        Item otherMod = null;
        for (Holder<Item> holder : seeds.get()) {
            Item seed = holder.value();
            if (seed == crop || !(seed instanceof BlockItem)) {
                continue;
            }
            if (!holder.is(Tags.Items.CROPS)) {
                if (BuiltInRegistries.ITEM.getKey(seed).getNamespace().equals(mod)) {
                    return Optional.of(seed);
                }
                if (otherMod == null) {
                    otherMod = seed;
                }
            } else if (fallback == null) {
                fallback = seed;
            }
        }
        return Optional.ofNullable(otherMod != null ? otherMod : fallback);
    }

    /** Tags can change on /reload, so forget what was worked out. */
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        CACHE.clear();
    }
}
