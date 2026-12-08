package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.block.SeedMakerBlock;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/**
 * Block states and block item models. Block models with custom shapes are written by hand in
 * src/main/resources/assets/reikosfarming/models/block.
 */
public final class ModBlockStateProvider extends BlockStateProvider {
    public ModBlockStateProvider(PackOutput output, ExistingFileHelper existingFiles) {
        super(output, ReikosFarming.MOD_ID, existingFiles);
    }

    @Override
    protected void registerStatesAndModels() {
        // Same model in and out of water; the game draws the water around it.
        simpleBlockWithItem(ModRegistries.SPRINKLER.get(), models().getExistingFile(modLoc("block/sprinkler")));

        // A box with a labelled front that turns to face the player who placed it.
        var crate = models().orientable("produce_crate",
                modLoc("block/produce_crate_side"), modLoc("block/produce_crate_front"), modLoc("block/produce_crate_top"));
        horizontalBlock(ModRegistries.PRODUCE_CRATE.get(), crate);
        simpleBlockItem(ModRegistries.PRODUCE_CRATE.get(), crate);

        // A wooden grinder with a hopper-like mouth; the front shows the grindstone turning while it works.
        var seedMaker = models().orientableWithBottom("seed_maker", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        var seedMakerOn = models().orientableWithBottom("seed_maker_on", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front_on"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        horizontalBlock(ModRegistries.SEED_MAKER.get(),
                state -> state.getValue(SeedMakerBlock.WORKING) ? seedMakerOn : seedMaker);
        simpleBlockItem(ModRegistries.SEED_MAKER.get(), seedMaker);
    }
}
