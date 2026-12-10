package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.block.AutoHarvesterBlock;
import io.github.reiko45.reikosfarming.block.CompostBinBlock;
import io.github.reiko45.reikosfarming.block.RainCollectorBlock;
import io.github.reiko45.reikosfarming.block.SeedMakerBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCropBlock;
import io.github.reiko45.reikosfarming.crossbreeding.HybridCrops;
import io.github.reiko45.reikosfarming.block.SprinklerBlock;
import io.github.reiko45.reikosfarming.irrigation.IrrigationPipeBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizedFarmlandBlock;
import io.github.reiko45.reikosfarming.fertilizer.FertilizerType;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.mushroom.MushroomCropBlock;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import net.minecraft.core.Direction;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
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
        // Same model in and out of water; the game draws the water around it. An Irrigation Pipe
        // beside it gets a short length of pipe running into the sprinkler's stem.
        var sprinkler = models().getExistingFile(modLoc("block/sprinkler"));
        var sprinklerInlet = models().getExistingFile(modLoc("block/sprinkler_inlet"));
        var sprinklerParts = getMultipartBuilder(ModRegistries.SPRINKLER.get()).part().modelFile(sprinkler).addModel().end();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            sprinklerParts.part().modelFile(sprinklerInlet).rotationY(yRotation(side)).addModel()
                    .condition(SprinklerBlock.INLETS.get(side), true).end();
        }
        simpleBlockItem(ModRegistries.SPRINKLER.get(), sprinkler);

        // Irrigation Pipe: a core, plus a length of pipe (with a joint ring at the block's edge) on
        // each side it connects. The side model points north and is turned to face the others.
        var pipeCore = models().getExistingFile(modLoc("block/irrigation_pipe_core"));
        var pipeSide = models().getExistingFile(modLoc("block/irrigation_pipe_side"));
        var pipeParts = getMultipartBuilder(ModRegistries.IRRIGATION_PIPE.get()).part().modelFile(pipeCore).addModel().end();
        for (Direction side : Direction.values()) {
            var part = pipeParts.part().modelFile(pipeSide);
            if (side == Direction.UP) {
                part.rotationX(270);
            } else if (side == Direction.DOWN) {
                part.rotationX(90);
            } else {
                part.rotationY(yRotation(side));
            }
            part.addModel().condition(IrrigationPipeBlock.CONNECTIONS.get(side), true).end();
        }
        simpleBlockItem(ModRegistries.IRRIGATION_PIPE.get(), models().getExistingFile(modLoc("block/irrigation_pipe_inventory")));

        // A box with a labelled front that turns to face the player who placed it.
        var crate = models().orientable("produce_crate",
                modLoc("block/produce_crate_side"), modLoc("block/produce_crate_front"), modLoc("block/produce_crate_top"));
        horizontalBlock(ModRegistries.PRODUCE_CRATE.get(), crate);
        simpleBlockItem(ModRegistries.PRODUCE_CRATE.get(), crate);

        // A cabinet of little labelled seed drawers that faces the player who placed it.
        var vault = models().orientableWithBottom("seed_vault", modLoc("block/seed_vault_side"),
                modLoc("block/seed_vault_front"), modLoc("block/seed_vault_top"), modLoc("block/seed_vault_top"));
        horizontalBlock(SeedVaults.BLOCK.get(), vault);
        simpleBlockItem(SeedVaults.BLOCK.get(), vault);

        // A wooden grinder with a hopper-like mouth; the front shows the grindstone turning while it works.
        var seedMaker = models().orientableWithBottom("seed_maker", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        var seedMakerOn = models().orientableWithBottom("seed_maker_on", modLoc("block/seed_maker_side"),
                modLoc("block/seed_maker_front_on"), mcLoc("block/oak_planks"), modLoc("block/seed_maker_top"));
        horizontalBlock(ModRegistries.SEED_MAKER.get(),
                state -> state.getValue(SeedMakerBlock.WORKING) ? seedMakerOn : seedMaker);
        simpleBlockItem(ModRegistries.SEED_MAKER.get(), seedMaker);

        // An iron box with a sickle on each side and a grate on top. The lamp on the sides is green
        // while it works and red while a redstone signal pauses it.
        var harvester = models().cubeBottomTop("auto_harvester", modLoc("block/auto_harvester_side"),
                modLoc("block/auto_harvester_bottom"), modLoc("block/auto_harvester_top"));
        var harvesterOff = models().cubeBottomTop("auto_harvester_off", modLoc("block/auto_harvester_side_off"),
                modLoc("block/auto_harvester_bottom"), modLoc("block/auto_harvester_top"));
        getVariantBuilder(ModRegistries.AUTO_HARVESTER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(AutoHarvesterBlock.POWERED) ? harvesterOff : harvester).build());
        simpleBlockItem(ModRegistries.AUTO_HARVESTER.get(), harvester);

        // The rain collector: a wooden tub shaped like the composter, with a tinted water surface
        // that rises in quarters. The water takes the biome's water colour (see ReikosFarmingClient).
        var collector = models().withExistingParent("rain_collector", mcLoc("block/composter"))
                .texture("particle", modLoc("block/rain_collector_side"))
                .texture("top", modLoc("block/rain_collector_top"))
                .texture("bottom", modLoc("block/rain_collector_bottom"))
                .texture("side", modLoc("block/rain_collector_side"))
                .texture("inside", modLoc("block/rain_collector_inside"));
        var collectorParts = getMultipartBuilder(ModRegistries.RAIN_COLLECTOR.get()).part().modelFile(collector).addModel().end();
        int[] waterHeights = {0, 5, 8, 11, 14};
        for (int level = 1; level <= RainCollectorBlock.MAX_LEVEL; level++) {
            var water = models().getBuilder("rain_collector_water" + level)
                    .texture("particle", mcLoc("block/water_still"))
                    .texture("water", mcLoc("block/water_still"))
                    .renderType("translucent")
                    .element().from(2, 2, 2).to(14, waterHeights[level], 14)
                    .face(Direction.UP).texture("#water").tintindex(0).end()
                    .end();
            collectorParts.part().modelFile(water).addModel().condition(RainCollectorBlock.LEVEL, level).end();
        }
        simpleBlockItem(ModRegistries.RAIN_COLLECTOR.get(), collector);

        // The compost bin reuses the shape of the vanilla composter's models with its own
        // textures: the bin, then a layer of compost that rises with the fill level.
        var bin = models().withExistingParent("compost_bin", mcLoc("block/composter"))
                .texture("particle", modLoc("block/compost_bin_side"))
                .texture("top", modLoc("block/compost_bin_top"))
                .texture("bottom", modLoc("block/compost_bin_bottom"))
                .texture("side", modLoc("block/compost_bin_side"))
                .texture("inside", modLoc("block/compost_bin_bottom"));
        var binParts = getMultipartBuilder(ModRegistries.COMPOST_BIN.get()).part().modelFile(bin).addModel().end();
        for (int level = 1; level <= CompostBinBlock.READY; level++) {
            String parent = level == CompostBinBlock.READY ? "block/composter_contents_ready" : "block/composter_contents" + level;
            String name = level == CompostBinBlock.READY ? "compost_bin_contents_ready" : "compost_bin_contents" + level;
            var contents = models().withExistingParent(name, mcLoc(parent))
                    .texture("particle", modLoc("block/compost_bin_compost"))
                    .texture("inside", modLoc(level == CompostBinBlock.READY ? "block/compost_bin_ready" : "block/compost_bin_compost"));
            binParts.part().modelFile(contents).addModel().condition(CompostBinBlock.LEVEL, level).end();
        }
        simpleBlockItem(ModRegistries.COMPOST_BIN.get(), bin);

        // Scarecrow: a hand-written model, turned to face the player who placed it.
        var scarecrow = models().getExistingFile(modLoc("block/scarecrow"));
        horizontalBlock(ModRegistries.SCARECROW.get(), scarecrow);
        simpleBlockItem(ModRegistries.SCARECROW.get(), scarecrow);

        // Crop Sticks: a hand-written frame of four posts and two rails.
        simpleBlock(ModRegistries.CROP_STICKS.get(), models().getExistingFile(modLoc("block/crop_sticks")));

        // Hybrid crops: four growth stages, drawn like vanilla crops (four crossed planes).
        for (HybridCrops.Hybrid hybrid : HybridCrops.ALL) {
            getVariantBuilder(hybrid.crop().get()).forAllStates(state -> {
                String stage = hybrid.name() + "_stage" + state.getValue(HybridCropBlock.AGE);
                return ConfiguredModel.builder()
                        .modelFile(models().crop(stage, modLoc("block/" + stage)).renderType("cutout"))
                        .build();
            });
        }

        // Apiary: a wooden hive box with a landing board under the entrance. Honey shows around the
        // entrance when it is full, like a vanilla beehive.
        var apiary = models().orientableWithBottom("apiary", modLoc("block/apiary_side"),
                modLoc("block/apiary_front"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        var apiaryHoney = models().orientableWithBottom("apiary_honey", modLoc("block/apiary_side"),
                modLoc("block/apiary_front_honey"), modLoc("block/apiary_bottom"), modLoc("block/apiary_top"));
        horizontalBlock(Bees.APIARY.get(),
                state -> state.getValue(BeehiveBlock.HONEY_LEVEL) == BeehiveBlock.MAX_HONEY_LEVELS ? apiaryHoney : apiary);
        simpleBlockItem(Bees.APIARY.get(), apiary);

        // Fertilized farmland: vanilla farmland (dry or wet) with coloured specks of fertilizer on
        // top, drawn by a hand-written template model with an extra layer just above the soil.
        ModelFile[] dry = new ModelFile[FertilizerType.values().length];
        ModelFile[] moist = new ModelFile[FertilizerType.values().length];
        for (FertilizerType type : FertilizerType.values()) {
            String name = "fertilized_farmland_" + type.getSerializedName();
            dry[type.ordinal()] = fertilizedFarmland(name, "block/farmland", name);
            moist[type.ordinal()] = fertilizedFarmland(name + "_moist", "block/farmland_moist", name);
        }
        getVariantBuilder(Fertilizers.FERTILIZED_FARMLAND.get()).forAllStates(state -> {
            int type = state.getValue(FertilizedFarmlandBlock.FERTILIZER).ordinal();
            boolean wet = state.getValue(FarmBlock.MOISTURE) == FarmBlock.MAX_MOISTURE;
            return ConfiguredModel.builder().modelFile(wet ? moist[type] : dry[type]).build();
        });

        // Greenhouse glass: see-through, drawn like vanilla glass.
        simpleBlockWithItem(ModRegistries.GREENHOUSE_GLASS.get(),
                models().cubeAll("greenhouse_glass", modLoc("block/greenhouse_glass")).renderType("translucent"));

        // Mushroom Bed: a box of dark boards full of compost. Mushrooms on it are crossed planes
        // drawn with vanilla's own mushroom textures (hand-written templates, from one button to a
        // cluster); truffles are dark lumps pushing up through white spawn threads.
        var mushroomBed = models().cubeBottomTop("mushroom_bed", modLoc("block/mushroom_bed_side"),
                modLoc("block/mushroom_bed_bottom"), modLoc("block/mushroom_bed_top"));
        simpleBlockWithItem(MushroomFarm.MUSHROOM_BED.get(), mushroomBed);
        mushroomCrop(MushroomFarm.BROWN_MUSHROOM_CROP.get(), "brown_mushroom");
        mushroomCrop(MushroomFarm.RED_MUSHROOM_CROP.get(), "red_mushroom");
        getVariantBuilder(MushroomFarm.BLACK_TRUFFLE_CROP.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models().getExistingFile(modLoc("block/black_truffle_crop_stage" + state.getValue(MushroomCropBlock.AGE))))
                .build());
    }

    /** A vanilla mushroom growing on a Mushroom Bed: the stage templates with {@code minecraft:block/<mushroom>}. */
    private void mushroomCrop(MushroomCropBlock crop, String mushroom) {
        getVariantBuilder(crop).forAllStates(state -> {
            int age = state.getValue(MushroomCropBlock.AGE);
            return ConfiguredModel.builder()
                    .modelFile(models().withExistingParent(mushroom + "_crop_stage" + age, modLoc("block/mushroom_crop_stage" + age))
                            .texture("mushroom", mcLoc("block/" + mushroom))
                            .renderType("cutout"))
                    .build();
        });
    }

    /** Blockstate turn for a model that faces north to face {@code side} instead. */
    private static int yRotation(Direction side) {
        return ((int) side.toYRot() + 180) % 360;
    }

    private ModelFile fertilizedFarmland(String name, String top, String specks) {
        return models().withExistingParent(name, modLoc("block/fertilized_farmland_template"))
                .texture("dirt", mcLoc("block/dirt"))
                .texture("top", mcLoc(top))
                .texture("specks", modLoc("block/" + specks))
                .renderType("cutout");
    }
}
