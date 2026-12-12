package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Compostable;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;

/** Data maps: how well the hybrid crops and Black Truffles compost, in a composter or a Compost Bin. */
public final class ModDataMapProvider extends DataMapProvider {
    public ModDataMapProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        // The same as vanilla: seeds 30%, carrots, potatoes and berries 65%.
        var compostables = builder(NeoForgeDataMaps.COMPOSTABLES);
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            compostables.add(hybrid.seeds(), new Compostable(0.3F), false);
            compostables.add(hybrid.shinySeeds(), new Compostable(0.3F), false);
            compostables.add(hybrid.produce(), new Compostable(0.65F), false);
        }
        // Flax and cotton seeds like any seeds; the fiber like wheat.
        for (FiberKind kind : FiberKind.values()) {
            compostables.add(kind.seeds().builtInRegistryHolder(), new Compostable(0.3F), false);
            compostables.add(kind.fiber().builtInRegistryHolder(), new Compostable(0.65F), false);
        }
        // Like a vanilla mushroom.
        compostables.add(MushroomFarm.BLACK_TRUFFLE, new Compostable(0.65F), false);

        // A hen's egg hatches into a chick in an Incubator.
        builder(ChickenCoop.HATCHES_INTO).add(Items.EGG.builtInRegistryHolder(), new ChickenCoop.Hatching(EntityType.CHICKEN), false);
    }
}
