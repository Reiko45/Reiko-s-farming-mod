package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Tag providers for the HarvestCraft tag-fixes data pack (see
 * {@link io.github.reiko45.reikosfarming.compat.HarvestCraftTagFixes}). They read HarvestCraft's
 * registered blocks and items, so re-running {@code ./gradlew runData} after updating HarvestCraft
 * picks up any new crops. Entries are written as optional so missing modules are skipped.
 */
public final class HarvestCraftTagsProviders {
    private HarvestCraftTagsProviders() {
    }

    /** Crop blocks from HarvestCraft 2 Crops (tomato, corn, ...). They all extend vanilla's CropBlock. */
    static List<ResourceLocation> cropBlocks() {
        return idsOf(BuiltInRegistries.BLOCK, HarvestCraftCompat.CROPS, block -> block instanceof CropBlock);
    }

    /**
     * Fruit blocks that hang from HarvestCraft 2 trees (cherries, bananas, ...). They also extend
     * CropBlock. Fruit that grows on logs (cinnamon, maple syrup, paperbark) is left out, since
     * bees pollinating those would make no sense.
     */
    static List<ResourceLocation> treeFruitBlocks() {
        return idsOf(BuiltInRegistries.BLOCK, HarvestCraftCompat.TREES,
                block -> block instanceof CropBlock && !block.getClass().getSimpleName().contains("LogFruit"));
    }

    /**
     * Seeds from HarvestCraft 2 Crops: items that plant a crop and are named {@code <crop>seeditem}.
     * (Crop items such as {@code tomatoitem} can also be planted, but farmers should keep them as food.)
     */
    static List<ResourceLocation> seedItems() {
        return idsOf(BuiltInRegistries.ITEM, HarvestCraftCompat.CROPS,
                item -> item instanceof BlockItem blockItem && blockItem.getBlock() instanceof CropBlock)
                .stream()
                .filter(id -> id.getPath().endsWith("seeditem"))
                .toList();
    }

    private static <T> List<ResourceLocation> idsOf(Registry<T> registry, String modId, Predicate<T> filter) {
        return registry.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(modId))
                .filter(entry -> filter.test(entry.getValue()))
                .map(entry -> entry.getKey().location())
                .sorted()
                .toList();
    }

    public static final class Blocks extends BlockTagsProvider {
        public Blocks(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup, ExistingFileHelper existingFiles) {
            super(output, lookup, ReikosFarming.MOD_ID, existingFiles);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            List<ResourceLocation> crops = cropBlocks();
            addOptional(BlockTags.CROPS, crops);
            addOptional(BlockTags.MAINTAINS_FARMLAND, crops);
            addOptional(BlockTags.BEE_GROWABLES, treeFruitBlocks());
        }

        private void addOptional(TagKey<Block> tag, List<ResourceLocation> ids) {
            var appender = tag(tag);
            ids.forEach(appender::addOptional);
        }
    }

    public static final class Items extends ItemTagsProvider {
        public Items(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                CompletableFuture<TagLookup<Block>> blockTags, ExistingFileHelper existingFiles) {
            super(output, lookup, blockTags, ReikosFarming.MOD_ID, existingFiles);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            List<ResourceLocation> seeds = seedItems();
            TagAppender<Item> villagerSeeds = tag(ItemTags.VILLAGER_PLANTABLE_SEEDS);
            seeds.forEach(villagerSeeds::addOptional);

            // Gaps in HarvestCraft's own tags (Crops 1.0.0, Trees 1.0.4): these items have their
            // own c:<group>/<name> tag, but it is missing from the c:<group> parent tag.
            // Bok choy seeds are missing from c:seeds, so every seed is added directly.
            TagAppender<Item> commonSeeds = tag(ModTags.Items.SEEDS);
            seeds.forEach(commonSeeds::addOptional);
            tag(ModTags.Items.FRUITS).addOptionalTag(ModTags.Items.fruit("avocado").location());
            tag(ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "salad_ingredients")))
                    .addOptionalTag(ResourceLocation.fromNamespaceAndPath("c", "salad_ingredients/cucumber"));
        }
    }
}
