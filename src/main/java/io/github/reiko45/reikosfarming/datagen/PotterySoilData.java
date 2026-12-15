package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.mill.MillingRecipe;
import io.github.reiko45.reikosfarming.planter.Planters;
import io.github.reiko45.reikosfarming.pottery.FiringRecipe;
import io.github.reiko45.reikosfarming.pottery.Pottery;
import io.github.reiko45.reikosfarming.pottery.PotteryKilnBlock;
import io.github.reiko45.reikosfarming.pottery.PotteryRecipe;
import io.github.reiko45.reikosfarming.soil.SoilAcidity;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for pottery (the Potter's Wheel, the Pottery Kiln, the Clay Jug and greenware) and for soil acidity (the
 * Soil Test Kit, Garden Lime and Garden Sulfur, and which crops like what). Kept apart from the providers so they stay readable;
 * they call {@link #recipes}, {@link #blocks} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run
 * on its own.)
 */
final class PotterySoilData extends RecipeProvider {
    /** HarvestCraft's crops that like acid soil: berries, sweet potatoes, tea and coffee. */
    private static final List<String> HARVESTCRAFT_ACID_LOVERS = List.of("blueberry", "cranberry", "raspberry", "blackberry",
            "strawberry", "huckleberry", "elderberry", "sweetpotato", "tealeaf", "coffeebean");
    /** HarvestCraft's crops that like limed soil: the cabbage family, onions and their kin, asparagus, spinach and some legumes. */
    private static final List<String> HARVESTCRAFT_LIME_LOVERS = List.of("asparagus", "cabbage", "cauliflower", "broccoli",
            "brusselsprout", "kale", "kohlrabi", "spinach", "celery", "leek", "onion", "garlic", "artichoke", "chickpea", "lentil",
            "alfalfa");

    private PotterySoilData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A stone flywheel and a stick of a shaft in a plank frame, under a smooth stone wheel head.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Pottery.POTTERS_WHEEL_ITEM.get())
                .pattern(" S ")
                .pattern("PRP")
                .pattern("PCP")
                .define('S', Items.SMOOTH_STONE_SLAB)
                .define('R', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('C', Tags.Items.COBBLESTONES)
                .unlockedBy("has_clay_ball", has(Items.CLAY_BALL))
                .save(output);
        // A brick kiln round a furnace's firebox.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Pottery.POTTERY_KILN_ITEM.get())
                .pattern(" B ")
                .pattern("BFB")
                .pattern("BBB")
                .define('B', Items.BRICK)
                .define('F', Items.FURNACE)
                .unlockedBy("has_clay_ball", has(Items.CLAY_BALL))
                .save(output);

        // What the wheel throws, and how much clay each takes.
        throwing(output, Pottery.UNFIRED_FLOWER_POT.get(), 1);
        throwing(output, Pottery.UNFIRED_JUG.get(), 2);
        throwing(output, Pottery.UNFIRED_VASE.get(), 2);
        throwing(output, Pottery.UNFIRED_CROCK.get(), 4);
        throwing(output, Pottery.UNFIRED_PLANTER.get(), 4);
        throwing(output, Pottery.UNFIRED_CITRUS_POT.get(), 4);

        // What the kiln fires them into, and clay into bricks and terracotta, and dyed terracotta into glazed.
        firing(output, Pottery.UNFIRED_FLOWER_POT.get(), Items.FLOWER_POT, FiringRecipe.GREENWARE_TIME);
        firing(output, Pottery.UNFIRED_JUG.get(), Pottery.CLAY_JUG.get(), FiringRecipe.GREENWARE_TIME);
        firing(output, Pottery.UNFIRED_VASE.get(), Floristry.FLOWER_VASE_ITEM.get(), FiringRecipe.GREENWARE_TIME);
        firing(output, Pottery.UNFIRED_CROCK.get(), Fermentation.CROCK_ITEM.get(), FiringRecipe.GREENWARE_TIME);
        firing(output, Pottery.UNFIRED_PLANTER.get(), Planters.TERRACOTTA_PLANTER_ITEM.get(), FiringRecipe.GREENWARE_TIME);
        firing(output, Pottery.UNFIRED_CITRUS_POT.get(), GreenhouseFruits.CITRUS_POT_ITEM.get(), FiringRecipe.GREENWARE_TIME);
        firing(output, Items.CLAY_BALL, Items.BRICK, FiringRecipe.CLAY_TIME);
        firing(output, Items.CLAY, Items.TERRACOTTA, FiringRecipe.CLAY_TIME);
        for (DyeColor color : DyeColor.values()) {
            Item terracotta = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getSerializedName() + "_terracotta"));
            Item glazed = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getSerializedName() + "_glazed_terracotta"));
            firing(output, terracotta, glazed, FiringRecipe.CLAY_TIME);
        }

        // A vial of litmus, from red and blue dye, and test papers.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, SoilAcidity.SOIL_TEST_KIT.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(Items.PAPER)
                .requires(Tags.Items.DYES_RED)
                .requires(Tags.Items.DYES_BLUE)
                .unlockedBy("has_farmland_seeds", has(Tags.Items.SEEDS))
                .save(output);
        // Limestone ground up: calcite or dripstone, crushed by hand or, for twice as much, in the Grain Mill.
        for (Item stone : List.of(Items.CALCITE, Items.DRIPSTONE_BLOCK)) {
            String name = BuiltInRegistries.ITEM.getKey(stone).getPath();
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SoilAcidity.GARDEN_LIME.get(), 2)
                    .requires(stone)
                    .unlockedBy("has_" + name, has(stone))
                    .save(output, ReikosFarming.id("garden_lime_from_" + name));
            output.accept(ReikosFarming.id("milling/garden_lime_from_" + name),
                    new MillingRecipe(Ingredient.of(stone), 1, new ItemStack(SoilAcidity.GARDEN_LIME.get(), 4)), null);
        }
        // Sulfur sifted out of gunpowder, or ground out of netherrack in the Grain Mill.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, SoilAcidity.GARDEN_SULFUR.get(), 2)
                .requires(Tags.Items.GUNPOWDERS)
                .unlockedBy("has_gunpowder", has(Tags.Items.GUNPOWDERS))
                .save(output, ReikosFarming.id("garden_sulfur_from_gunpowder"));
        output.accept(ReikosFarming.id("milling/garden_sulfur_from_netherrack"),
                new MillingRecipe(Ingredient.of(Tags.Items.NETHERRACKS), 1, new ItemStack(SoilAcidity.GARDEN_SULFUR.get())), null);
    }

    /** A Potter's Wheel shape, {@code pottery/<result>}: {@code clay} clay balls throw one {@code result}. */
    private static void throwing(RecipeOutput output, Item result, int clay) {
        output.accept(ReikosFarming.id("pottery/" + BuiltInRegistries.ITEM.getKey(result).getPath()),
                new PotteryRecipe(clay, new ItemStack(result)), null);
    }

    /** A Pottery Kiln recipe, {@code firing/<result>}: each {@code ingredient} fires into one {@code result} in {@code time}. */
    private static void firing(RecipeOutput output, Item ingredient, Item result, int time) {
        output.accept(ReikosFarming.id("firing/" + BuiltInRegistries.ITEM.getKey(result).getPath()),
                new FiringRecipe(Ingredient.of(ingredient), new ItemStack(result), time), null);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Pottery.POTTERS_WHEEL.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Pottery.POTTERY_KILN.get());

        // Soil with a pH: dirt, grass, mud and the like, and farmland.
        tag.apply(SoilAcidity.SOILS).addTag(BlockTags.DIRT).add(Blocks.FARMLAND, Fertilizers.FERTILIZED_FARMLAND.get());

        var acid = tag.apply(SoilAcidity.ACID_LOVING_CROPS)
                .add(Blocks.POTATOES, Blocks.SWEET_BERRY_BUSH)
                .add(TeaAndCoffee.TEA_BUSH.get(), TeaAndCoffee.COFFEE_BUSH.get(), GreenhouseFruits.STRAWBERRY_PLANT.get());
        HARVESTCRAFT_ACID_LOVERS.forEach(name -> acid.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS,
                "pam" + name + "crop")));
        var lime = tag.apply(SoilAcidity.LIME_LOVING_CROPS)
                .add(Blocks.BEETROOTS)
                .add(Spreads.GARLIC_CROP.get(), Spreads.CHICKPEA_CROP.get());
        HARVESTCRAFT_LIME_LOVERS.forEach(name -> lime.addOptional(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS,
                "pam" + name + "crop")));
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
            pottersWheel();
            potteryKiln();
            for (Item item : List.of(Pottery.CLAY_JUG.get(), Pottery.WATER_JUG.get(), Pottery.UNFIRED_JUG.get(),
                    Pottery.UNFIRED_FLOWER_POT.get(), SoilAcidity.SOIL_TEST_KIT.get(), SoilAcidity.GARDEN_LIME.get(),
                    SoilAcidity.GARDEN_SULFUR.get())) {
                provider.itemModels().basicItem(item);
            }
            // The bigger greenware looks like what it fires into, in grey unfired clay.
            greenware(Pottery.UNFIRED_VASE.get(), "block/flower_vase", "vase", "top", "particle");
            greenware(Pottery.UNFIRED_CROCK.get(), "block/fermentation_crock", "side", "shoulder", "bottom", "mouth", "particle");
            greenware(Pottery.UNFIRED_PLANTER.get(), "block/terracotta_planter", "frame", "panel", "soil", "particle");
            greenware(Pottery.UNFIRED_CITRUS_POT.get(), "block/citrus_pot", "side", "top", "particle");
        }

        private void greenware(Item item, String parent, String... textures) {
            // The parents are generated in this same run, so they are not "existing" files yet.
            var model = provider.itemModels().getBuilder(BuiltInRegistries.ITEM.getKey(item).getPath())
                    .parent(new ModelFile.UncheckedModelFile(provider.modLoc(parent)));
            for (String texture : textures) {
                model.texture(texture, provider.mcLoc("block/clay"));
            }
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /**
         * The wheel's frame (the model {@code potters_wheel}): four spruce legs under a plank splash tray, a stone flywheel at the
         * foot and the shaft up through the middle. The wheel head on top is its own model ({@code potters_wheel_head}), turned by
         * its renderer; the item shows both ({@code potters_wheel_full}).
         */
        private void pottersWheel() {
            BlockModelBuilder frame = wheelTextures(model("potters_wheel"));
            wheelFrame(frame);
            provider.simpleBlock(Pottery.POTTERS_WHEEL.get(), frame);
            BlockModelBuilder head = wheelTextures(model("potters_wheel_head"));
            wheelHead(head);
            BlockModelBuilder full = wheelTextures(model("potters_wheel_full"));
            wheelFrame(full);
            wheelHead(full);
            provider.simpleBlockItem(Pottery.POTTERS_WHEEL.get(), full);
        }

        private BlockModelBuilder wheelTextures(BlockModelBuilder model) {
            return model.texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("leg", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("plank", provider.mcLoc("block/spruce_planks"))
                    .texture("stone", provider.mcLoc("block/smooth_stone"))
                    .texture("shaft", provider.mcLoc("block/stripped_dark_oak_log"))
                    .texture("head", provider.modLoc("block/potters_wheel_head"));
        }

        private static void wheelFrame(BlockModelBuilder model) {
            // The legs.
            for (int[] corner : new int[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
                box(model, corner[0], 0, corner[1], corner[0] + 2, 10, corner[1] + 2, "#leg");
            }
            // The flywheel, the shaft and the tray's floor.
            box(model, 2, 0, 2, 14, 2, 14, "#stone");
            box(model, 7, 2, 7, 9, 11, 9, "#shaft");
            box(model, 2, 10, 2, 14, 10.5F, 14, "#plank");
            // The tray's rim.
            box(model, 0, 10, 0, 16, 12, 2, "#plank");
            box(model, 0, 10, 14, 16, 12, 16, "#plank");
            box(model, 0, 10, 2, 2, 12, 14, "#plank");
            box(model, 14, 10, 2, 16, 12, 14, "#plank");
        }

        private static void wheelHead(BlockModelBuilder model) {
            model.element().from(4, 11, 4).to(12, 13, 12).allFaces((side, face) -> {
                if (side == Direction.UP) {
                    face.texture("#head").uvs(0, 0, 16, 16);
                } else if (side == Direction.DOWN) {
                    face.texture("#stone").uvs(4, 4, 12, 12);
                } else {
                    face.texture("#stone").uvs(4, 3, 12, 5);
                }
            }).end();
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
                if (side == Direction.DOWN && y1 == 0) {
                    face.cullface(Direction.DOWN);
                }
            }).end();
        }

        /**
         * A little brick bottle kiln, facing north: its body with the firebox door at the front, a stepped shoulder, and a chimney.
         * Lit, fire shows through the door's grate.
         */
        private void potteryKiln() {
            ModelFile off = kilnModel("pottery_kiln", "block/pottery_kiln_front");
            ModelFile lit = kilnModel("pottery_kiln_lit", "block/pottery_kiln_front_lit");
            provider.horizontalBlock(Pottery.POTTERY_KILN.get(), state -> state.getValue(PotteryKilnBlock.LIT) ? lit : off);
            provider.simpleBlockItem(Pottery.POTTERY_KILN.get(), off);
        }

        private ModelFile kilnModel(String name, String front) {
            BlockModelBuilder kiln = model(name)
                    .texture("particle", provider.mcLoc("block/bricks"))
                    .texture("bricks", provider.mcLoc("block/bricks"))
                    .texture("front", provider.modLoc(front))
                    .texture("soot", provider.mcLoc("block/coal_block"));
            kiln.element().from(1, 0, 1).to(15, 13, 15).allFaces((side, face) -> {
                switch (side) {
                    case NORTH -> face.texture("#front").uvs(1, 3, 15, 16);
                    case UP, DOWN -> face.texture("#bricks").uvs(1, 1, 15, 15);
                    default -> face.texture("#bricks").uvs(1, 3, 15, 16);
                }
                if (side == Direction.DOWN) {
                    face.cullface(Direction.DOWN);
                }
            }).end();
            box(kiln, 3, 13, 3, 13, 15, 13, "#bricks");
            kiln.element().from(6, 15, 6).to(10, 19, 10).allFaces((side, face) -> {
                if (side == Direction.UP) {
                    face.texture("#soot").uvs(6, 6, 10, 10);
                } else if (side == Direction.DOWN) {
                    face.texture("#bricks").uvs(6, 6, 10, 10);
                } else {
                    face.texture("#bricks").uvs(6, 0, 10, 4);
                }
            }).end();
            return kiln;
        }
    }
}
