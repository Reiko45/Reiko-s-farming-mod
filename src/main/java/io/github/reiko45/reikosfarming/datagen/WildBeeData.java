package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.hedge.Hedgerows;
import io.github.reiko45.reikosfarming.meadow.Meadows;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.silk.Sericulture;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.wildbee.BumblebeeBoxBlock;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeHouseBlock;
import io.github.reiko45.reikosfarming.wildbee.MasonBeeHouseBlockEntity;
import io.github.reiko45.reikosfarming.wildbee.WildBees;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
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
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;

/**
 * Recipes, tags and models for bumblebees and mason bees: the Bumblebee Box, the Mason Bee House, Nesting Tubes, and the tags that
 * say which crops bumblebees buzz pollinate, which plants are orchard blossoms, which flowers spread, and what's mud. Kept apart
 * from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks} and {@link #models}. (It's
 * a recipe provider only to share its helpers; it's never run on its own.)
 */
final class WildBeeData extends RecipeProvider {
    /** HarvestCraft crops bumblebees buzz pollinate: the nightshades, the blueberry family, kiwis and strawberries. */
    private static final String[] BUZZ_CROPS = {"tomato", "tomatillo", "bellpepper", "chilipepper", "eggplant", "wolfberry", "blueberry",
            "cranberry", "huckleberry", "kiwi", "strawberry"};
    /** HarvestCraft fruit trees whose blossoms mason bees visit (the wind-pollinated nuts and the palms left out). */
    private static final String[] ORCHARD_TREES = {"almond", "apple", "apricot", "avocado", "breadfruit", "cashew", "cherry", "dragonfruit",
            "durian", "fig", "gooseberry", "grapefruit", "guava", "jackfruit", "lemon", "lime", "lychee", "mango", "olive", "orange",
            "papaya", "passionfruit", "pawpaw", "peach", "pear", "persimmon", "plum", "pomegranate", "rambutan", "soursop", "starfruit",
            "tamarind"};
    /** HarvestCraft berry and bramble crops mason bees visit too. */
    private static final String[] ORCHARD_BERRIES = {"blackberry", "raspberry", "blueberry", "elderberry", "huckleberry", "mulberry",
            "strawberry"};

    private WildBeeData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Bumblebee Box: a wooden box under a slab lid, lined with wool.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, WildBees.BUMBLEBEE_BOX_ITEM.get())
                .pattern("SSS")
                .pattern("PWP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('W', ItemTags.WOOL)
                .unlockedBy("has_bumblebee_queen", has(WildBees.BUMBLEBEE_QUEEN.get()))
                .unlockedBy("has_bumblebee", has(WildBees.BUMBLEBEE.get()))
                .save(output);
        // A Mason Bee House: a wooden frame under a roof, with a cane of bamboo to show it's for nesting tubes.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, WildBees.MASON_BEE_HOUSE_ITEM.get())
                .pattern("SSS")
                .pattern("PBP")
                .pattern("PPP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('B', Items.BAMBOO)
                .unlockedBy("has_mason_bee", has(WildBees.MASON_BEE.get()))
                .unlockedBy("has_mason_bee_cocoons", has(WildBees.MASON_BEE_COCOONS.get()))
                .save(output);
        // Nesting Tubes: paper rolled up, or reeds of sugar cane cut to length, six at a time.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, WildBees.NESTING_TUBE.get(), 6)
                .pattern("R")
                .pattern("R")
                .pattern("R")
                .define('R', WildBees.NESTING_TUBE_MATERIALS)
                .unlockedBy("has_paper", has(Items.PAPER))
                .unlockedBy("has_sugar_cane", has(Items.SUGAR_CANE))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Paper or sugar cane (bamboo would make a Bamboo Pole).
        tag.apply(WildBees.NESTING_TUBE_MATERIALS).add(Items.PAPER, Items.SUGAR_CANE);
        // A colony's sugar water is made from Sugar, or the mod's other sugars.
        tag.apply(WildBees.BUMBLEBEE_FOOD).add(Items.SUGAR).addOptionalTag(ModTags.Items.SUGAR);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(WildBees.BUMBLEBEE_BOX.get(), WildBees.MASON_BEE_HOUSE.get());

        var buzz = tag.apply(WildBees.BUZZ_POLLINATED);
        HotPeppers.cropBlocks().forEach(buzz::add);
        buzz.add(GreenhouseFruits.STRAWBERRY_PLANT.get());
        for (String crop : BUZZ_CROPS) {
            buzz.addOptional(harvestCraft("pamhc2crops", "pam" + crop + "crop"));
        }

        var orchard = tag.apply(WildBees.ORCHARD_BLOSSOMS);
        orchard.add(GreenhouseFruits.CITRUS_POT.get(), GreenhouseFruits.STRAWBERRY_PLANT.get(), Sericulture.MULBERRY_BUSH.get(),
                Blocks.SWEET_BERRY_BUSH);
        orchard.addTag(Hedgerows.HEDGES_TAG);
        for (String tree : ORCHARD_TREES) {
            orchard.addOptional(harvestCraft("pamhc2trees", "pam" + tree));
        }
        for (String berry : ORCHARD_BERRIES) {
            orchard.addOptional(harvestCraft("pamhc2crops", "pam" + berry + "crop"));
        }

        var flowers = tag.apply(WildBees.SPREADING_FLOWERS);
        flowers.add(Blocks.DANDELION, Blocks.POPPY, Blocks.BLUE_ORCHID, Blocks.ALLIUM, Blocks.AZURE_BLUET, Blocks.RED_TULIP,
                Blocks.ORANGE_TULIP, Blocks.WHITE_TULIP, Blocks.PINK_TULIP, Blocks.OXEYE_DAISY, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY);
        Meadows.FLOWERS.values().forEach(flower -> flowers.add(flower.get()));

        tag.apply(WildBees.MASON_BEE_MUD).add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.CLAY);
    }

    private static ResourceLocation harvestCraft(String mod, String path) {
        return ResourceLocation.fromNamespaceAndPath(mod, path);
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
            bumblebeeBox();
            masonBeeHouse();
            var items = provider.itemModels();
            items.withExistingParent(WildBees.BUMBLEBEE_SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            items.withExistingParent(WildBees.MASON_BEE_SPAWN_EGG.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            for (var item : new Item[] {WildBees.BUMBLEBEE.get(), WildBees.BUMBLEBEE_QUEEN.get(), WildBees.MASON_BEE.get(),
                    WildBees.NESTING_TUBE.get(), WildBees.SEALED_NESTING_TUBE.get(), WildBees.MASON_BEE_COCOONS.get()}) {
                items.basicItem(item);
            }
        }

        /** A box with each face cut from {@code texture} where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            box(model, x1, y1, z1, x2, y2, z2, texture, texture);
        }

        /** A box with each face cut from where it lies in the block, its front (north) face from {@code front}. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                String front) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH -> face.texture(front).uvs(x1, 16 - y2, x2, 16 - y1);
                    case SOUTH -> face.texture(texture).uvs(16 - x2, 16 - y2, 16 - x1, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * The Bumblebee Box, facing north: a wooden box with a round door in its front, a landing board under the door, and a
         * lid overhanging it. A bee looks out of the door while a colony lives in it.
         */
        private void bumblebeeBox() {
            BlockModelBuilder empty = bumblebeeBoxModel("bumblebee_box", "block/bumblebee_box_front");
            BlockModelBuilder occupied = bumblebeeBoxModel("bumblebee_box_occupied", "block/bumblebee_box_front_occupied");
            provider.horizontalBlock(WildBees.BUMBLEBEE_BOX.get(), state -> state.getValue(BumblebeeBoxBlock.OCCUPIED) ? occupied : empty);
            provider.simpleBlockItem(WildBees.BUMBLEBEE_BOX.get(), occupied);
        }

        private BlockModelBuilder bumblebeeBoxModel(String name, String front) {
            BlockModelBuilder model = model(name)
                    .texture("particle", provider.modLoc("block/bumblebee_box_side"))
                    .texture("side", provider.modLoc("block/bumblebee_box_side"))
                    .texture("front", provider.modLoc(front))
                    .texture("lid", provider.modLoc("block/bumblebee_box_lid"));
            box(model, 2, 0, 2, 14, 10, 14, "#side", "#front");
            box(model, 1, 10, 1, 15, 12, 15, "#lid");
            box(model, 5, 2, 0, 11, 3, 2, "#lid");
            return model;
        }

        /** The slot each tube sits in: three across, two high, top row first. */
        private static float[] slot(int i) {
            float x = 3.5F + (i % 3) * 3;
            float y = i < 3 ? 6 : 3;
            return new float[] {x, y};
        }

        /**
         * The Mason Bee House, facing north: a backboard, a frame on a little ledge with room for six tubes, and a stepped roof. Each
         * tube in it is its own part, shown open or walled up with mud.
         */
        private void masonBeeHouse() {
            BlockModelBuilder house = model("mason_bee_house")
                    .texture("particle", provider.modLoc("block/mason_bee_house_wood"))
                    .texture("wood", provider.modLoc("block/mason_bee_house_wood"))
                    .texture("roof", provider.modLoc("block/mason_bee_house_roof"))
                    .texture("inside", provider.modLoc("block/mason_bee_house_inside"));
            // The backboard, and the dark inside of the frame in front of it.
            box(house, 2, 1, 14, 14, 10, 16, "#wood");
            box(house, 3.5F, 3, 13.5F, 12.5F, 9, 14, "#inside");
            // The frame: a ledge floor, the sides and the top.
            box(house, 2, 1, 7, 14, 3, 14, "#wood");
            box(house, 2, 3, 8, 3.5F, 9, 14, "#wood");
            box(house, 12.5F, 3, 8, 14, 9, 14, "#wood");
            box(house, 2, 9, 8, 14, 10, 14, "#wood");
            // The roof, stepping up to its ridge.
            box(house, 1, 10, 7, 15, 11, 16, "#roof");
            box(house, 2.5F, 11, 7, 13.5F, 12, 16, "#roof");
            box(house, 4, 12, 7, 12, 13, 16, "#roof");
            box(house, 6, 13, 7, 10, 14, 16, "#roof");

            BlockModelBuilder[] open = new BlockModelBuilder[MasonBeeHouseBlockEntity.MAX_TUBES];
            BlockModelBuilder[] sealed = new BlockModelBuilder[MasonBeeHouseBlockEntity.MAX_TUBES];
            for (int i = 0; i < MasonBeeHouseBlockEntity.MAX_TUBES; i++) {
                open[i] = tube("mason_bee_house_tube_" + i, "block/mason_bee_house_tubes", i);
                sealed[i] = tube("mason_bee_house_sealed_" + i, "block/mason_bee_house_sealed", i);
            }
            MultiPartBlockStateBuilder states = provider.getMultipartBuilder(WildBees.MASON_BEE_HOUSE.get());
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                int rotation = (int) (facing.toYRot() + 180) % 360;
                states.part().modelFile(house).rotationY(rotation).addModel().condition(MasonBeeHouseBlock.FACING, facing).end();
                for (int i = 0; i < MasonBeeHouseBlockEntity.MAX_TUBES; i++) {
                    // Tube i shows open while there are more than i tubes but no more than i sealed, and walled up past that.
                    Integer[] moreTubes = IntStream.rangeClosed(i + 1, MasonBeeHouseBlockEntity.MAX_TUBES).boxed().toArray(Integer[]::new);
                    Integer[] fewSealed = IntStream.rangeClosed(0, i).boxed().toArray(Integer[]::new);
                    states.part().modelFile(open[i]).rotationY(rotation).addModel().condition(MasonBeeHouseBlock.FACING, facing)
                            .condition(MasonBeeHouseBlock.TUBES, moreTubes).condition(MasonBeeHouseBlock.SEALED, fewSealed).end();
                    states.part().modelFile(sealed[i]).rotationY(rotation).addModel().condition(MasonBeeHouseBlock.FACING, facing)
                            .condition(MasonBeeHouseBlock.SEALED, moreTubes).end();
                }
            }
            // In the hand: the house with all six tubes in, three of them walled up.
            BlockModelBuilder item = model("mason_bee_house_inventory").parent(house)
                    .texture("tubes", provider.modLoc("block/mason_bee_house_tubes"))
                    .texture("sealed", provider.modLoc("block/mason_bee_house_sealed"));
            for (int i = 0; i < MasonBeeHouseBlockEntity.MAX_TUBES; i++) {
                tubeBox(item, i, i < 3 ? "#sealed" : "#tubes");
            }
            provider.simpleBlockItem(WildBees.MASON_BEE_HOUSE.get(), item);
        }

        /** One tube in its slot, its end at the front of the frame. */
        private BlockModelBuilder tube(String name, String texture, int i) {
            BlockModelBuilder model = model(name)
                    .texture("particle", provider.modLoc(texture))
                    .texture("tube", provider.modLoc(texture));
            tubeBox(model, i, "#tube");
            return model;
        }

        /**
         * The tube in slot {@code i}: 3 x 3 and 5 long. Its faces aren't cut by position (the slots fall on half pixels) but from a
         * fixed layout of the tube texture: its end (0, 0)-(3, 3), its top and bottom (4, 0)-(7, 5) running back from the end, and
         * its sides (8, 0)-(13, 3).
         */
        private static void tubeBox(BlockModelBuilder model, int i, String texture) {
            float[] at = slot(i);
            model.element().from(at[0], at[1], 8.5F).to(at[0] + 3, at[1] + 3, 13.5F).allFaces((side, face) -> {
                switch (side) {
                    case NORTH, SOUTH -> face.texture(texture).uvs(0, 0, 3, 3);
                    case UP, DOWN -> face.texture(texture).uvs(4, 0, 7, 5);
                    default -> face.texture(texture).uvs(8, 0, 13, 3);
                }
            }).end();
        }
    }
}
