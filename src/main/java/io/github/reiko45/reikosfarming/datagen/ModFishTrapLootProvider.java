package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.fishfarm.FishFarming;
import io.github.reiko45.reikosfarming.traps.FishTraps;
import java.util.function.BiConsumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/**
 * What a Fish Trap catches in each kind of water, one roll at a time: salmon, crayfish and trout in rivers, crayfish, carp and
 * catfish in swamps, cod in the sea, tropical fish and pufferfish in warm seas, and a mix of crayfish, carp, cod and salmon in ponds.
 * Packs can change them by overriding these loot tables ({@code reikosfarming:gameplay/fish_trap/<kind>}).
 */
public record ModFishTrapLootProvider(HolderLookup.Provider registries) implements LootTableSubProvider {
    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        Item crayfish = FishTraps.RAW_CRAYFISH.get();
        Item carp = FishFarming.RAW_CARP.get();
        Item trout = FishFarming.RAW_TROUT.get();
        output.accept(FishTraps.WaterKind.POND.lootTable(), catches(crayfish, 40, carp, 20, Items.COD, 20, Items.SALMON, 20));
        output.accept(FishTraps.WaterKind.RIVER.lootTable(), catches(Items.SALMON, 35, crayfish, 30, trout, 20, Items.COD, 15));
        output.accept(FishTraps.WaterKind.SWAMP.lootTable(), catches(crayfish, 50, carp, 20, io.github.reiko45.reikosfarming.warmfish.WarmWaterFish.RAW_CATFISH.get(), 15,
                Items.SALMON, 15, Items.COD, 15));
        // Mussels crawl into traps in the open sea, oysters in warm water, and krill drift in by the handful.
        output.accept(FishTraps.WaterKind.OCEAN.lootTable(), catches(Items.COD, 60, Items.SALMON, 25,
                io.github.reiko45.reikosfarming.shellfish.Shellfish.MUSSEL.get(), 15, Items.PUFFERFISH, 10, Items.TROPICAL_FISH, 5,
                io.github.reiko45.reikosfarming.sealife.SeaLife.KRILL.get(), 25));
        output.accept(FishTraps.WaterKind.WARM_OCEAN.lootTable(), catches(Items.TROPICAL_FISH, 45, Items.PUFFERFISH, 25, Items.COD, 20,
                io.github.reiko45.reikosfarming.shellfish.Shellfish.OYSTER.get(), 15, Items.SALMON, 10,
                io.github.reiko45.reikosfarming.sealife.SeaLife.KRILL.get(), 20));
    }

    /** One roll, picking one of the items by weight: {@code item, weight, item, weight, ...}. */
    private static LootTable.Builder catches(Object... itemsAndWeights) {
        LootPool.Builder pool = LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F));
        for (int i = 0; i < itemsAndWeights.length; i += 2) {
            pool.add(LootItem.lootTableItem((ItemLike) itemsAndWeights[i]).setWeight((Integer) itemsAndWeights[i + 1]));
        }
        return LootTable.lootTable().withPool(pool);
    }
}
