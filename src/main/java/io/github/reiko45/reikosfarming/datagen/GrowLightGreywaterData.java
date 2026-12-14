package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.greywater.CompostToiletBlock;
import io.github.reiko45.reikosfarming.greywater.Greywater;
import io.github.reiko45.reikosfarming.greywater.MulchBasinBlock;
import io.github.reiko45.reikosfarming.greywater.WashTubBlock;
import io.github.reiko45.reikosfarming.growlight.GrowLightBlock;
import io.github.reiko45.reikosfarming.growlight.GrowLights;
import io.github.reiko45.reikosfarming.hedge.HedgeKind;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for the Grow Light, and for the greywater blocks (the Kitchen Sink, the Wash Tub, the Mulch Basin), the
 * Compost Toilet and Humus. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items},
 * {@link #blocks} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class GrowLightGreywaterData extends RecipeProvider {
    /** HarvestCraft's crops grown for fibre, wax or paper rather than food, which greywater and Humus may feed. */
    private static final List<String> HARVESTCRAFT_NON_FOOD_CROPS = List.of("pamcottoncrop", "pamflaxcrop", "pamjutecrop",
            "pamkenafcrop", "pamsisalcrop", "pampapyruscrop", "pamcandleberrycrop");

    private GrowLightGreywaterData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Copper over amethyst and glowstone: two lamps of pink-violet light.
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, GrowLights.GROW_LIGHT_ITEM.get(), 2)
                .pattern("CCC")
                .pattern("AGA")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('A', Items.AMETHYST_SHARD)
                .define('G', Items.GLOWSTONE_DUST)
                .unlockedBy("has_glowstone_dust", has(Items.GLOWSTONE_DUST))
                .save(output);
        // A copper tap over a stone basin on a wooden cupboard.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Greywater.KITCHEN_SINK_ITEM.get())
                .pattern(" C ")
                .pattern("S S")
                .pattern("PPP")
                .define('C', Tags.Items.INGOTS_COPPER)
                .define('S', Items.SMOOTH_STONE)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_smooth_stone", has(Items.SMOOTH_STONE))
                .save(output);
        // Iron round a bucket.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Greywater.WASH_TUB_ITEM.get())
                .pattern("I I")
                .pattern("IBI")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);
        // A log chipped into coarse dirt.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Greywater.MULCH_BASIN_ITEM.get(), 2)
                .requires(Items.COARSE_DIRT)
                .requires(Items.COARSE_DIRT)
                .requires(ItemTags.LOGS)
                .unlockedBy("has_kitchen_sink", has(Greywater.KITCHEN_SINK_ITEM.get()))
                .unlockedBy("has_wash_tub", has(Greywater.WASH_TUB_ITEM.get()))
                .unlockedBy("has_coarse_dirt", has(Items.COARSE_DIRT))
                .save(output);
        // A trapdoor lid on a box of planks over a composter.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Greywater.COMPOST_TOILET_ITEM.get())
                .pattern(" T ")
                .pattern("PCP")
                .pattern("PPP")
                .define('T', ItemTags.WOODEN_TRAPDOORS)
                .define('C', Items.COMPOSTER)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_composter", has(Items.COMPOSTER))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // A scoop of cover for a Compost Toilet: ash from the fire, leaves, grass clippings or moss.
        tag.apply(Greywater.TOILET_COVERS).add(Woodlot.WOOD_ASH.get(), Items.SHORT_GRASS, Items.FERN, Items.MOSS_CARPET)
                .addTag(ItemTags.LEAVES);
        tag.apply(Tags.Items.BUCKETS).add(Greywater.BUCKET.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(GrowLights.GROW_LIGHT.get(), Greywater.KITCHEN_SINK.get(), Greywater.WASH_TUB.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(Greywater.MULCH_BASIN.get());
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Greywater.COMPOST_TOILET.get());

        // Crops that want the sun: every crop, and HarvestCraft's but its mushrooms and truffles, which like the dark.
        var sunlight = tag.apply(GrowLights.NEEDS_SUNLIGHT).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().stream()
                .filter(id -> !id.getPath().contains("mushroom") && !id.getPath().contains("truffle"))
                .forEach(sunlight::addOptional);

        // What greywater and Humus may feed: trees and shrubs, hedges, flowers, and crops grown for fibre or dye.
        var nonFood = tag.apply(Greywater.NON_FOOD_PLANTS)
                .addTag(BlockTags.SAPLINGS)
                .addTag(BlockTags.FLOWERS)
                .addTag(Hedgerows.HEDGES_TAG)
                .addTag(Woodlot.COPPICE_STOOLS)
                .add(Blocks.TORCHFLOWER_CROP, Blocks.PITCHER_CROP, Blocks.BAMBOO, Blocks.BAMBOO_SAPLING)
                .add(Textiles.FLAX_CROP.get(), Textiles.COTTON_CROP.get(), Papermaking.HEMP_CROP.get())
                .add(Dyeing.INDIGO_CROP.get(), Dyeing.MADDER_CROP.get(), Dyeing.WELD_CROP.get())
                .add(Meadows.WILDFLOWER_SPROUT.get());
        for (HedgeKind kind : HedgeKind.values()) {
            nonFood.add(BuiltInRegistries.BLOCK.get(ReikosFarming.id(kind.getSerializedName() + "_whip")));
        }
        Floristry.CUT_FLOWERS.forEach(flower -> nonFood.add(flower.crop().get()));
        HARVESTCRAFT_NON_FOOD_CROPS.forEach(name -> nonFood.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, name)));
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            growLight();
            kitchenSink();
            washTub();
            mulchBasin();
            compostToilet();
            provider.simpleBlock(Greywater.BLOCK.get(), provider.models().getBuilder("greywater")
                    .texture("particle", provider.mcLoc("block/water_still")));
            provider.itemModels().basicItem(Greywater.BUCKET.get());
            provider.itemModels().basicItem(Greywater.HUMUS.get());
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * A flat copper lamp, two pixels deep, its face a grid of little lights in a copper frame, drawn facing up and turned to
         * face the way it shines. Lit, the lights glow pink and violet; the item shows it lit.
         */
        private void growLight() {
            ModelFile off = growLightModel("grow_light", "block/grow_light_panel", false);
            ModelFile lit = growLightModel("grow_light_lit", "block/grow_light_panel_lit", true);
            provider.directionalBlock(GrowLights.GROW_LIGHT.get(), state -> state.getValue(GrowLightBlock.LIT) ? lit : off);
            provider.simpleBlockItem(GrowLights.GROW_LIGHT.get(), lit);
        }

        /**
         * The lamp is drawn unshaded, or its face would be dimmed like the underside of any block when it hangs from a ceiling;
         * lit, its face glows at full brightness whatever the light round it.
         */
        private ModelFile growLightModel(String name, String panel, boolean lit) {
            BlockModelBuilder model = model(name)
                    .texture("particle", provider.modLoc("block/grow_light_side"))
                    .texture("side", provider.modLoc("block/grow_light_side"))
                    .texture("back", provider.modLoc("block/grow_light_back"))
                    .texture("panel", provider.modLoc(panel));
            model.element().from(1, 0, 1).to(15, 3, 15).shade(false).allFaces((side, face) -> {
                switch (side) {
                    case UP -> {
                        face.texture("#panel").uvs(1, 1, 15, 15);
                        if (lit) {
                            face.emissivity(15, 15).ao(false);
                        }
                    }
                    case DOWN -> face.texture("#back").uvs(1, 1, 15, 15).cullface(Direction.DOWN);
                    default -> face.texture("#side").uvs(1, 13, 15, 16);
                }
            }).end();
            return model;
        }

        /**
         * A wooden cupboard with two doors, under a stone worktop with a white basin sunk into it, and a copper tap standing at the
         * back. Drawn facing north.
         */
        private void kitchenSink() {
            BlockModelBuilder sink = model("kitchen_sink")
                    .texture("particle", provider.modLoc("block/kitchen_sink_side"))
                    .texture("front", provider.modLoc("block/kitchen_sink_front"))
                    .texture("side", provider.modLoc("block/kitchen_sink_side"))
                    .texture("bottom", provider.mcLoc("block/spruce_planks"))
                    .texture("counter", provider.modLoc("block/kitchen_sink_counter"))
                    .texture("basin", provider.modLoc("block/kitchen_sink_basin"))
                    .texture("tap", provider.modLoc("block/kitchen_sink_tap"));
            // The cupboard; its top is the bottom of the basin.
            sink.element().from(0, 0, 0).to(16, 12, 16).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#basin").uvs(0, 0, 16, 16);
                    case DOWN -> face.texture("#bottom").uvs(0, 0, 16, 16).cullface(Direction.DOWN);
                    case NORTH -> face.texture("#front").uvs(0, 4, 16, 16).cullface(Direction.NORTH);
                    default -> face.texture("#side").uvs(0, 4, 16, 16).cullface(side);
                }
            }).end();
            // The worktop round the basin: front, back, left and right.
            counter(sink, 0, 0, 16, 3);
            counter(sink, 0, 12, 16, 16);
            counter(sink, 0, 3, 3, 12);
            counter(sink, 13, 3, 16, 12);
            // The tap: a post at the back and a spout reaching over the basin.
            sink.element().from(7, 16, 13).to(9, 19, 15)
                    .allFaces((side, face) -> face.texture("#tap").uvs(0, 0, 2, side.getAxis().isVertical() ? 2 : 3)).end();
            sink.element().from(7, 18, 9).to(9, 19.5F, 13)
                    .allFaces((side, face) -> face.texture("#tap").uvs(4, 0, side.getAxis() == Direction.Axis.X ? 8 : 6,
                            side.getAxis().isVertical() ? 4 : 1.5F)).end();
            sink.element().from(7.5F, 17, 9).to(8.5F, 18, 10)
                    .allFaces((side, face) -> face.texture("#tap").uvs(8, 0, 9, 1)).end();
            provider.horizontalBlock(Greywater.KITCHEN_SINK.get(), sink);
            provider.simpleBlockItem(Greywater.KITCHEN_SINK.get(), sink);
        }

        /** One piece of the worktop, from {@code x1, z1} to {@code x2, z2}, four pixels thick, the basin's white inside facing in. */
        private static void counter(BlockModelBuilder model, float x1, float z1, float x2, float z2) {
            model.element().from(x1, 12, z1).to(x2, 16, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#counter").uvs(x1, z1, x2, z2).cullface(Direction.UP);
                    case DOWN -> face.texture("#counter").uvs(x1, z1, x2, z2);
                    default -> {
                        boolean outside = switch (side) {
                            case NORTH -> z1 == 0;
                            case SOUTH -> z2 == 16;
                            case WEST -> x1 == 0;
                            default -> x2 == 16;
                        };
                        float u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
                        float u2 = side.getAxis() == Direction.Axis.X ? z2 : x2;
                        face.texture(outside ? "#counter" : "#basin").uvs(u1, 0, u2, 4);
                        if (outside) {
                            face.cullface(side);
                        }
                    }
                }
            }).end();
        }

        /**
         * A galvanized tin tub with a handle each side, filled to its water level (tinted the biome's water colour, like a
         * cauldron). Drawn facing north, so the handles stand east and west.
         */
        private void washTub() {
            ModelFile[] models = new ModelFile[WashTubBlock.MAX_LEVEL + 1];
            for (int level = 0; level <= WashTubBlock.MAX_LEVEL; level++) {
                BlockModelBuilder tub = model(level == 0 ? "wash_tub" : "wash_tub_level" + level)
                        .renderType("translucent")
                        .texture("particle", provider.modLoc("block/wash_tub_side"))
                        .texture("side", provider.modLoc("block/wash_tub_side"))
                        .texture("inside", provider.modLoc("block/wash_tub_inside"))
                        .texture("rim", provider.modLoc("block/wash_tub_rim"))
                        .texture("water", provider.mcLoc("block/water_still"));
                float top = 9;
                tub.element().from(1, 0, 1).to(15, 1, 15).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#inside").uvs(1, 1, 15, 15);
                        case DOWN -> face.texture("#side").uvs(1, 1, 15, 15).cullface(Direction.DOWN);
                        default -> face.texture("#side").uvs(1, 15, 15, 16);
                    }
                }).end();
                tubWall(tub, 1, 1, 15, 2, top);
                tubWall(tub, 1, 14, 15, 15, top);
                tubWall(tub, 1, 2, 2, 14, top);
                tubWall(tub, 14, 2, 15, 14, top);
                tub.element().from(0, 6, 6).to(1, 7.5F, 10).allFaces((side, face) -> face.texture("#rim").uvs(0, 0, 2, 2)).end();
                tub.element().from(15, 6, 6).to(16, 7.5F, 10).allFaces((side, face) -> face.texture("#rim").uvs(0, 0, 2, 2)).end();
                if (level > 0) {
                    float surface = 1 + level * 1.9F;
                    tub.element().from(2, 1, 2).to(14, surface, 14)
                            .face(Direction.UP).texture("#water").uvs(2, 2, 14, 14).tintindex(0).end().end();
                }
                models[level] = tub;
            }
            provider.getVariantBuilder(Greywater.WASH_TUB.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(WashTubBlock.LEVEL)])
                    .rotationY(((int) state.getValue(WashTubBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(Greywater.WASH_TUB.get(), models[0]);
        }

        /** One wall of the tub: ribbed tin outside, plain tin inside, and the rolled rim on top. */
        private static void tubWall(BlockModelBuilder model, float x1, float z1, float x2, float z2, float top) {
            model.element().from(x1, 1, z1).to(x2, top, z2).allFaces((side, face) -> {
                if (side == Direction.UP) {
                    face.texture("#rim").uvs(x1, z1, x2, z2);
                } else if (side == Direction.DOWN) {
                    face.texture("#side").uvs(x1, z1, x2, z2);
                } else {
                    boolean inward = switch (side) {
                        case NORTH -> z1 > 8;
                        case SOUTH -> z2 < 8;
                        case WEST -> x1 > 8;
                        default -> x2 < 8;
                    };
                    float width = side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1;
                    float u1 = side.getAxis() == Direction.Axis.X ? z1 : x1;
                    face.texture(inward ? "#inside" : "#side").uvs(u1, 16 - top, u1 + width, 15);
                }
            }).end();
        }

        /** A block of dirt topped with wood chips, darker and glistening when greywater soaks into it. */
        private void mulchBasin() {
            ModelFile dry = provider.models().cubeBottomTop("mulch_basin", provider.modLoc("block/mulch_basin_side"),
                    provider.mcLoc("block/dirt"), provider.modLoc("block/mulch_basin_top"));
            ModelFile wet = provider.models().cubeBottomTop("mulch_basin_wet", provider.modLoc("block/mulch_basin_side_wet"),
                    provider.mcLoc("block/dirt"), provider.modLoc("block/mulch_basin_top_wet"));
            provider.getVariantBuilder(Greywater.MULCH_BASIN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(MulchBasinBlock.WET) ? wet : dry).build());
            provider.simpleBlockItem(Greywater.MULCH_BASIN.get(), dry);
        }

        /**
         * A wooden box seat with a lid, and behind it a little bin of cover with a scoop. With the lid shut it lies on the seat;
         * open, it stands up against the bin. Drawn facing north.
         */
        private void compostToilet() {
            ModelFile shut = toiletModel(false);
            ModelFile open = toiletModel(true);
            provider.horizontalBlock(Greywater.COMPOST_TOILET.get(), state -> state.getValue(CompostToiletBlock.LID) ? open : shut);
            provider.simpleBlockItem(Greywater.COMPOST_TOILET.get(), shut);
        }

        private ModelFile toiletModel(boolean lidOpen) {
            BlockModelBuilder toilet = model(lidOpen ? "compost_toilet_open" : "compost_toilet")
                    .texture("particle", provider.modLoc("block/compost_toilet_side"))
                    .texture("front", provider.modLoc("block/compost_toilet_front"))
                    .texture("side", provider.modLoc("block/compost_toilet_side"))
                    .texture("seat", provider.modLoc("block/compost_toilet_seat"))
                    .texture("lid", provider.modLoc("block/compost_toilet_lid"))
                    .texture("cover", provider.modLoc("block/compost_toilet_cover"))
                    .texture("bottom", provider.mcLoc("block/spruce_planks"));
            // The box.
            toilet.element().from(1, 0, 1).to(15, 10, 15).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#seat").uvs(1, 1, 15, 15);
                    case DOWN -> face.texture("#bottom").uvs(1, 1, 15, 15).cullface(Direction.DOWN);
                    case NORTH -> face.texture("#front").uvs(1, 6, 15, 16);
                    default -> face.texture("#side").uvs(1, 6, 15, 16);
                }
            }).end();
            // The bin of cover at the back.
            toilet.element().from(1, 10, 11).to(15, 16, 15).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#cover").uvs(1, 11, 15, 15);
                    case DOWN -> face.texture("#side").uvs(1, 11, 15, 15);
                    case NORTH, SOUTH -> face.texture("#side").uvs(1, 0, 15, 6);
                    default -> face.texture("#side").uvs(11, 0, 15, 6);
                }
            }).end();
            // The scoop's handle, sticking out of the bin.
            toilet.element().from(11, 14, 12.5F).to(12, 18, 13.5F)
                    .allFaces((side, face) -> face.texture("#lid").uvs(0, 0, 1, side.getAxis().isVertical() ? 1 : 4)).end();
            if (lidOpen) {
                toilet.element().from(2, 10, 10).to(14, 20, 11).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#lid").uvs(2, 2, 14, 12);
                        case SOUTH -> face.texture("#lid").uvs(14, 2, 2, 12);
                        default -> face.texture("#lid").uvs(2, 2, 3, side.getAxis().isVertical() ? 3 : 12);
                    }
                }).end();
            } else {
                toilet.element().from(2, 10, 1.5F).to(14, 11, 11).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#lid").uvs(2, 2, 14, 11.5F);
                        case DOWN -> face.texture("#lid").uvs(2, 2, 14, 11.5F);
                        default -> face.texture("#lid").uvs(2, 2, side.getAxis() == Direction.Axis.X ? 11.5F : 14, 3);
                    }
                }).end();
            }
            return toilet;
        }
    }
}
