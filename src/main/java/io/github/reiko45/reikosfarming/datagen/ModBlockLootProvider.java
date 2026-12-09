package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

/** What this mod's blocks drop when broken. */
public final class ModBlockLootProvider extends BlockLootSubProvider {
    public ModBlockLootProvider(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(ModRegistries.SPRINKLER.get());
        dropSelf(ModRegistries.SEED_MAKER.get());
        dropSelf(ModRegistries.AUTO_HARVESTER.get());
        dropSelf(ModRegistries.RAIN_COLLECTOR.get());
        dropSelf(ModRegistries.COMPOST_BIN.get());
        dropSelf(ModRegistries.SCARECROW.get());
        // Unlike vanilla glass, greenhouse glass drops itself, so a greenhouse can be moved.
        dropSelf(ModRegistries.GREENHOUSE_GLASS.get());

        // A broken crate keeps what was in it, like a shulker box.
        Block crate = ModRegistries.PRODUCE_CRATE.get();
        add(crate, LootTable.lootTable().withPool(applyExplosionCondition(crate, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(crate)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(ModRegistries.BULK_CONTENTS.get()))))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModRegistries.BLOCKS.getEntries().stream().map(Holder::value).map(Block.class::cast)::iterator;
    }
}
