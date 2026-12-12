package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/**
 * The Seed Catalog's gifts: four of each soil fertilizer for each section filled, and the Cornucopia for the whole
 * catalog. Packs can change them by overriding these loot tables.
 */
public record ModGiftLootProvider(HolderLookup.Provider registries) implements LootTableSubProvider {
    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        LootTable.Builder section = LootTable.lootTable();
        Fertilizers.ALL.forEach(fertilizer -> section.withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(fertilizer.get()).apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0F))))));
        output.accept(SeedCatalog.SECTION_GIFT, section);
        output.accept(SeedCatalog.COMPLETE_GIFT, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(SeedCatalog.CORNUCOPIA.get()))));
    }
}
