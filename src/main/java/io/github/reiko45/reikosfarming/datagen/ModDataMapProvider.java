package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.textiles.FiberKind;
import io.github.reiko45.reikosfarming.dyeing.DyePlant;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.dyeing.VatDye;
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

/** Data maps: how well the crops compost, what hatches in an Incubator, and what colours a Dye Vat. */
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
        // Dye plants' seeds like any seeds; their leaves, roots and flowers like wheat.
        for (DyePlant plant : DyePlant.values()) {
            compostables.add(plant.seeds().builtInRegistryHolder(), new Compostable(0.3F), false);
            compostables.add(plant.produce().builtInRegistryHolder(), new Compostable(0.65F), false);
        }
        // Like a vanilla mushroom.
        compostables.add(MushroomFarm.BLACK_TRUFFLE, new Compostable(0.65F), false);

        // Indigo Leaves, Madder Root and Weld Flowers go straight into a Dye Vat, each worth the two dyes it crafts into.
        var vatDyes = builder(Dyeing.VAT_DYES);
        for (DyePlant plant : DyePlant.values()) {
            vatDyes.add(plant.produce().builtInRegistryHolder(), new VatDye(plant.color(), 2), false);
        }

        // A hen's egg hatches into a chick in an Incubator.
        builder(ChickenCoop.HATCHES_INTO).add(Items.EGG.builtInRegistryHolder(), new ChickenCoop.Hatching(EntityType.CHICKEN), false);
    }
}
