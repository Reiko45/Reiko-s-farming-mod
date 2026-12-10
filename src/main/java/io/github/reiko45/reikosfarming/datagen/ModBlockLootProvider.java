package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.livestock.Livestock;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
        dropSelf(ModRegistries.IRRIGATION_PIPE.get());
        dropSelf(ModRegistries.COMPOST_BIN.get());
        dropSelf(ModRegistries.SCARECROW.get());
        // Unlike vanilla glass, greenhouse glass drops itself, so a greenhouse can be moved.
        dropSelf(ModRegistries.GREENHOUSE_GLASS.get());
        dropSelf(ModRegistries.CROP_STICKS.get());
        HybridCrops.ALL.forEach(this::hybridCrop);
        // Like a vanilla beehive: always drops itself, and with Silk Touch keeps its bees and honey.
        add(Bees.APIARY.get(), createBeeHiveDrop(Bees.APIARY.get()));
        // Like vanilla farmland: dirt. The fertilizer is lost.
        dropOther(Fertilizers.FERTILIZED_FARMLAND.get(), Blocks.DIRT);

        // A broken Seed Vault keeps its seeds too.
        Block vault = SeedVaults.BLOCK.get();
        add(vault, LootTable.lootTable().withPool(applyExplosionCondition(vault, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(vault)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(SeedVaults.CONTENTS.get()))))));

        // The trough drops itself; the feed in it spills out (see FeedingTroughBlock.onRemove).
        dropSelf(Livestock.FEEDING_TROUGH.get());
        // A broken silo block keeps its crops and feed.
        Block silo = Livestock.SILO.get();
        add(silo, LootTable.lootTable().withPool(applyExplosionCondition(silo, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(silo)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(Livestock.SILO_CONTENTS.get()))))));

        // A broken crate keeps what was in it, like a shulker box.
        Block crate = ModRegistries.PRODUCE_CRATE.get();
        add(crate, LootTable.lootTable().withPool(applyExplosionCondition(crate, LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(crate)
                        .apply(CopyComponentsFunction.copyComponents(CopyComponentsFunction.Source.BLOCK_ENTITY)
                                .include(ModRegistries.BULK_CONTENTS.get()))))));
    }

    /**
     * A hybrid crop: ripe, it gives 1 to 3 of its produce (more with Fortune) and 1 to 4 seeds, like
     * vanilla beetroot's seeds. Not ripe, it gives back its seed. Its shiny form gives one more of
     * its produce (2 to 4), and its seeds are shiny.
     */
    private void hybridCrop(HybridCrops.Hybrid hybrid) {
        hybridCrop(hybrid.crop().get(), hybrid.produce().get(), hybrid.seeds().get(), 1.0F, 3.0F);
        hybridCrop(hybrid.shinyCrop().get(), hybrid.produce().get(), hybrid.shinySeeds().get(), 2.0F, 4.0F);
    }

    private void hybridCrop(Block crop, Item produce, Item seeds, float minProduce, float maxProduce) {
        var fortune = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        LootItemCondition.Builder ripe = LootItemBlockStatePropertyCondition.hasBlockStateProperties(crop)
                .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(HybridCropBlock.AGE, HybridCropBlock.MAX_AGE));
        add(crop, applyExplosionDecay(crop, LootTable.lootTable()
                .withPool(LootPool.lootPool().add(LootItem.lootTableItem(produce)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(minProduce, maxProduce)))
                        .apply(ApplyBonusCount.addUniformBonusCount(fortune))
                        .when(ripe)
                        .otherwise(LootItem.lootTableItem(seeds))))
                .withPool(LootPool.lootPool().when(ripe).add(LootItem.lootTableItem(seeds)
                        .apply(ApplyBonusCount.addBonusBinomialDistributionCount(fortune, 0.5714286F, 3))))));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModRegistries.BLOCKS.getEntries().stream().map(Holder::value).map(Block.class::cast)::iterator;
    }
}
