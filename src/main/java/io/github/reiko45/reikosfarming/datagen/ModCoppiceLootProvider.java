package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.woodlot.CoppiceWood;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/**
 * What an axe cuts from a grown coppice stool: 3 to 5 Firewood, a log of its wood and up to two sticks. Packs can change them by
 * overriding these loot tables ({@code reikosfarming:gameplay/coppice/<wood>}). Breaking a grown stool gives the same, besides the
 * stool itself (see {@link ModBlockLootProvider}).
 */
public record ModCoppiceLootProvider(HolderLookup.Provider registries) implements LootTableSubProvider {
    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        for (CoppiceWood wood : CoppiceWood.values()) {
            LootTable.Builder table = LootTable.lootTable();
            harvestPools(wood).forEach(table::withPool);
            output.accept(wood.harvestLootTable(), table);
        }
    }

    /** The poles of a grown stool of {@code wood}: Firewood, a log and sticks. */
    static List<LootPool.Builder> harvestPools(CoppiceWood wood) {
        return List.of(
                LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(Woodlot.FIREWOOD.get())
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 5.0F)))),
                LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(wood.log())),
                LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(Items.STICK)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.0F, 2.0F)))));
    }
}
