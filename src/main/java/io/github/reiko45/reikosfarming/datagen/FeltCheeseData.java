package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bison.Bison;
import io.github.reiko45.reikosfarming.breadstyle.BreadStyles;
import io.github.reiko45.reikosfarming.camel.Camels;
import io.github.reiko45.reikosfarming.canning.Canning;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.felt.FeltingRecipe;
import io.github.reiko45.reikosfarming.felt.FeltingTableBlock;
import io.github.reiko45.reikosfarming.felt.FeltworkRecipe;
import io.github.reiko45.reikosfarming.felt.Felting;
import io.github.reiko45.reikosfarming.hutch.RabbitHutches;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.llama.LlamaFleece;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import io.github.reiko45.reikosfarming.softcheese.CheeseShape;
import io.github.reiko45.reikosfarming.softcheese.MoldJarBlock;
import io.github.reiko45.reikosfarming.softcheese.RipeSoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeseBlock;
import io.github.reiko45.reikosfarming.softcheese.SoftCheeses;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for wool felting (the Felting Table, felt, felt clothes and Saddle Pads) and for blue and soft cheeses
 * (Cheese Curds, the Mold Jar and its molds, Brie, Camembert and Blue Cheese). Kept apart from the providers so they stay
 * readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe
 * provider only to share its helpers; it's never run on its own.)
 */
final class FeltCheeseData extends RecipeProvider {
    private FeltCheeseData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        felting(output);
        softCheeses(output);
    }

    private static void felting(RecipeOutput output) {
        // The Felting Table: a bamboo mat on a plank table top, on stick legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Felting.FELTING_TABLE_ITEM.get())
                .pattern("BBB")
                .pattern("PPP")
                .pattern("S S")
                .define('B', Items.BAMBOO)
                .define('P', ItemTags.PLANKS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_wool", has(ItemTags.WOOL))
                .save(output);
        // A block of wool felts into two Wool Felt; two rabbit fur, Llama Fiber, Yak Fiber, Bison Wool or Camel Hair into one of
        // its felt, in its colour.
        felt(output, "wool_felt", Ingredient.of(ItemTags.WOOL), 1, Felting.WOOL_FELT.get(), 2);
        felt(output, "wool_felt_from_rabbit_fur", Ingredient.of(RabbitHutches.RABBIT_FUR.get()), 2, Felting.WOOL_FELT.get(), 1);
        felt(output, "llama_felt", Ingredient.of(LlamaFleece.LLAMA_FIBER.get()), 2, Felting.LLAMA_FELT.get(), 1);
        felt(output, "yak_felt", Ingredient.of(Yaks.YAK_FIBER.get()), 2, Felting.YAK_FELT.get(), 1);
        felt(output, "bison_felt", Ingredient.of(Bison.BISON_WOOL.get()), 2, Felting.BISON_FELT.get(), 1);
        felt(output, "camel_felt", Ingredient.of(Camels.CAMEL_HAIR.get()), 2, Felting.CAMEL_FELT.get(), 1);
        // Felt goods, all of one felt, in its colour.
        feltwork(output, Felting.FELT_HAT.get(), " F ", "FFF");
        feltwork(output, Felting.FELT_SLIPPERS.get(), "F F");
        feltwork(output, Felting.FELT_BOOTS.get(), "F F", "F F");
        feltwork(output, Felting.SADDLE_PAD.get(), "FFF", "F F");
    }

    private static void felt(RecipeOutput output, String name, Ingredient fiber, int count, Item felt, int made) {
        output.accept(ReikosFarming.id("felting/" + name), new FeltingRecipe(fiber, count, new ItemStack(felt, made)), null);
    }

    /** A {@link FeltworkRecipe} for {@code piece}, unlocked in the recipe book by having felt. */
    private static void feltwork(RecipeOutput output, Item piece, String... pattern) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(piece);
        ShapedRecipePattern shape = ShapedRecipePattern.of(Map.of('F', Ingredient.of(Felting.FELT)), pattern);
        var advancement = output.advancement()
                .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                .addCriterion("has_felt", has(Felting.FELT))
                .rewards(AdvancementRewards.Builder.recipe(id))
                .requirements(AdvancementRequirements.Strategy.OR);
        output.accept(id, new FeltworkRecipe("", CraftingBookCategory.EQUIPMENT, shape, new ItemStack(piece)),
                advancement.build(id.withPrefix("recipes/" + RecipeCategory.COMBAT.getFolderName() + "/")));
    }

    private static void softCheeses(RecipeOutput output) {
        Item curds = SoftCheeses.CHEESE_CURDS.get();
        // The Mold Jar: a Glass Jar with a wooden lid.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SoftCheeses.MOLD_JAR_ITEM.get())
                .pattern("S")
                .pattern("J")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('J', Canning.GLASS_JAR.get())
                .unlockedBy("has_cheese_curds", has(curds))
                .save(output);
        // The Cheese Iron: a hollow iron blade on a stick.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, SoftCheeses.CHEESE_IRON.get())
                .pattern("N")
                .pattern("I")
                .pattern("S")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_cheese_curds", has(curds))
                .save(output);
        // Two Cheese Curds and White Mold side by side make a wide Brie, one above the other a deep Camembert; with Blue Mold, a
        // Blue Cheese. The bowls come back.
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, SoftCheeses.FRESH_BRIE_ITEM.get())
                .pattern("CMC")
                .define('C', curds)
                .define('M', SoftCheeses.WHITE_MOLD.get())
                .unlockedBy("has_white_mold", has(SoftCheeses.WHITE_MOLD.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, SoftCheeses.FRESH_CAMEMBERT_ITEM.get())
                .pattern("C")
                .pattern("M")
                .pattern("C")
                .define('C', curds)
                .define('M', SoftCheeses.WHITE_MOLD.get())
                .unlockedBy("has_white_mold", has(SoftCheeses.WHITE_MOLD.get()))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SoftCheeses.FRESH_BLUE_CHEESE_ITEM.get())
                .requires(curds, 2)
                .requires(SoftCheeses.BLUE_MOLD.get())
                .unlockedBy("has_blue_mold", has(SoftCheeses.BLUE_MOLD.get()))
                .save(output);
        // A whole Camembert bakes till it runs.
        Ingredient camembert = Ingredient.of(SoftCheeses.WHOLE_CAMEMBERT_ITEM.get());
        Item baked = SoftCheeses.BAKED_CAMEMBERT.get();
        String has = "has_whole_camembert";
        SimpleCookingRecipeBuilder.smelting(camembert, RecipeCategory.FOOD, baked, 0.35F, 200)
                .unlockedBy(has, has(SoftCheeses.WHOLE_CAMEMBERT_ITEM.get()))
                .save(output, ReikosFarming.id("baked_camembert"));
        SimpleCookingRecipeBuilder.smoking(camembert, RecipeCategory.FOOD, baked, 0.35F, 100)
                .unlockedBy(has, has(SoftCheeses.WHOLE_CAMEMBERT_ITEM.get()))
                .save(output, ReikosFarming.id("baked_camembert_from_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(camembert, RecipeCategory.FOOD, baked, 0.35F, 600)
                .unlockedBy(has, has(SoftCheeses.WHOLE_CAMEMBERT_ITEM.get()))
                .save(output, ReikosFarming.id("baked_camembert_from_campfire_cooking"));
        // A Cheese Board: a wedge of each on a board (any blue: Blue Cheese or Roquefort), with bread.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, SoftCheeses.CHEESE_BOARD.get())
                .requires(SoftCheeses.BRIE.get())
                .requires(SoftCheeses.CAMEMBERT.get())
                .requires(common("cheese/blue"))
                .requires(Tags.Items.FOODS_BREAD)
                .requires(ItemTags.WOODEN_SLABS)
                .unlockedBy("has_blue_cheese", has(SoftCheeses.BLUE_CHEESE.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Felt: dyed in the Dye Vat, kept in Produce Crates, and what felt goods are made of and mended with.
        Felting.FELTS.forEach(felt -> tag.apply(Felting.FELT).add(felt.get()));
        tag.apply(Dyeing.VAT_DYEABLE).addTag(Felting.FELT);
        tag.apply(ModTags.Items.CRATE_STORABLE).addTag(Felting.FELT);
        Felting.CLOTHES.forEach(piece -> tag.apply(Felting.FELT_GOODS).add(piece.get()));
        tag.apply(Felting.FELT_GOODS).add(Felting.SADDLE_PAD.get());
        // Felt clothes are worn like leather: dyed like it (and the Saddle Pad too), and keeping out powder snow's freeze.
        tag.apply(ItemTags.DYEABLE).addTag(Felting.FELT_GOODS);
        Felting.CLOTHES.forEach(piece -> tag.apply(ItemTags.FREEZE_IMMUNE_WEARABLES).add(piece.get()));
        tag.apply(ItemTags.HEAD_ARMOR).add(Felting.FELT_HAT.get());
        tag.apply(ItemTags.FOOT_ARMOR).add(Felting.FELT_SLIPPERS.get(), Felting.FELT_BOOTS.get());
        tag.apply(Felting.SHEDS_SNOW).add(Felting.FELT_HAT.get());
        tag.apply(Felting.QUIET_STEPS).add(Felting.FELT_SLIPPERS.get());

        // Soft cheeses: bread grows mold in the Mold Jar (rye fastest), and White Mold or a white-rinded wedge seeds it white.
        tag.apply(SoftCheeses.MOLD_BREADS).addTag(Tags.Items.FOODS_BREAD);
        tag.apply(SoftCheeses.QUICK_MOLDING_BREADS).add(BreadStyles.RYE_BREAD.get(), BreadStyles.PUMPERNICKEL.get());
        tag.apply(SoftCheeses.WHITE_MOLD_STARTERS).add(SoftCheeses.WHITE_MOLD.get(), SoftCheeses.BRIE.get(), SoftCheeses.CAMEMBERT.get());
        // The wedges are cheese to every recipe that asks for it by tag (HarvestCraft's too); the curds and dishes are food.
        for (var wedge : SoftCheeses.WEDGES) {
            tag.apply(ModTags.Items.CHEESE).add(wedge.get());
        }
        tag.apply(common("cheese/brie")).add(SoftCheeses.BRIE.get());
        tag.apply(common("cheese/camembert")).add(SoftCheeses.CAMEMBERT.get());
        tag.apply(common("cheese/blue")).add(SoftCheeses.BLUE_CHEESE.get());
        tag.apply(Tags.Items.FOODS).add(SoftCheeses.CHEESE_CURDS.get(), SoftCheeses.BRIE.get(), SoftCheeses.CAMEMBERT.get(),
                SoftCheeses.BLUE_CHEESE.get(), SoftCheeses.BAKED_CAMEMBERT.get(), SoftCheeses.CHEESE_BOARD.get());
        tag.apply(Knitting.WARMING_FOODS).add(SoftCheeses.BAKED_CAMEMBERT.get());
        // Whole cheeses keep on Pantry Shelves, where mice nibble them like the other cheese wheels.
        for (var cheese : SoftCheeses.FRESH) {
            tag.apply(Pantry.PANTRY_GOODS).add(cheese.get().asItem());
            tag.apply(Mice.MOUSE_FOOD).add(cheese.get().asItem());
        }
        for (var cheese : SoftCheeses.RIPE) {
            tag.apply(Pantry.PANTRY_GOODS).add(cheese.get().asItem());
            tag.apply(Mice.MOUSE_FOOD).add(cheese.get().asItem());
        }
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Felting.FELTING_TABLE.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(Felting.SADDLE_PAD_ANIMALS).add(EntityType.HORSE, EntityType.DONKEY, EntityType.MULE);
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
            feltingTable();
            moldJar();
            softCheeses();
            var items = provider.itemModels();
            Felting.FELTS.forEach(felt -> items.basicItem(felt.get()));
            for (Item piece : new Item[] {Felting.FELT_HAT.get(), Felting.FELT_SLIPPERS.get(), Felting.FELT_BOOTS.get(),
                    Felting.SADDLE_PAD.get()}) {
                String name = BuiltInRegistries.ITEM.getKey(piece).getPath();
                // The felt, tinted its colour, and its stitching (and a hat band, a sole), which keeps its own.
                items.withExistingParent(name, provider.mcLoc("item/generated"))
                        .texture("layer0", provider.modLoc("item/" + name))
                        .texture("layer1", provider.modLoc("item/" + name + "_overlay"));
            }
            for (var item : new Item[] {SoftCheeses.CHEESE_CURDS.get(), SoftCheeses.WHITE_MOLD.get(), SoftCheeses.BLUE_MOLD.get(),
                    SoftCheeses.BRIE.get(), SoftCheeses.CAMEMBERT.get(), SoftCheeses.BLUE_CHEESE.get(), SoftCheeses.BAKED_CAMEMBERT.get(),
                    SoftCheeses.CHEESE_BOARD.get()}) {
                items.basicItem(item);
            }
            items.handheldItem(SoftCheeses.CHEESE_IRON.get());
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static <T extends ModelBuilder<T>> void box(T model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /** The same, every face tinted (tint index 0). */
        private static <T extends ModelBuilder<T>> void tintedBox(T model, float x1, float y1, float z1, float x2, float y2, float z2,
                String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                face.tintindex(0);
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Felting Table: a spruce plank top on four stripped-log legs, joined by stretchers near the floor, with a ribbed bamboo
         * mat across it, dark and glistening when wet. What's on it is drawn by {@code FeltingTableRenderer}: the fiber laid out
         * ({@code felting_table_fiber}), the felt folded at one side ({@code felting_table_felt}), both tinted, and the rolling pin
         * ({@code felting_table_pin}) resting across the back, facing north. The item shows the pin too.
         */
        private void feltingTable() {
            ModelFile[] tables = new ModelFile[2];
            for (int wet = 0; wet < 2; wet++) {
                var table = provider.models().getBuilder(wet == 1 ? "felting_table_wet" : "felting_table")
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
                feltingTableFrame(table, wet == 1);
                tables[wet] = table;
            }
            var fiber = provider.models().getBuilder("felting_table_fiber")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/felting_table_fiber"))
                    .texture("fiber", provider.modLoc("block/felting_table_fiber"));
            // A soft batt of fiber laid out across the middle of the mat, a little thicker in the middle.
            tintedBox(fiber, 3.5F, 13.25F, 4.0F, 10.5F, 14.25F, 10.5F, "#fiber");
            tintedBox(fiber, 4.5F, 14.25F, 5.0F, 9.5F, 14.75F, 9.5F, "#fiber");
            var felt = provider.models().getBuilder("felting_table_felt")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/felting_table_felt"))
                    .texture("felt", provider.modLoc("block/felting_table_felt"));
            // Folded sheets of felt piled at the east end.
            tintedBox(felt, 11.0F, 13.25F, 4.0F, 14.0F, 13.75F, 9.0F, "#felt");
            tintedBox(felt, 11.25F, 13.75F, 4.25F, 13.75F, 14.25F, 8.5F, "#felt");
            var pin = provider.models().getBuilder("felting_table_pin")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/stripped_birch_log"));
            feltingTablePin(pin);
            var item = provider.itemModels().getBuilder("felting_table")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
            feltingTableFrame(item, false);
            feltingTablePin(item);
            provider.getVariantBuilder(Felting.FELTING_TABLE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(tables[state.getValue(FeltingTableBlock.WET) ? 1 : 0])
                    .rotationY(((int) state.getValue(FeltingTableBlock.FACING).toYRot() + 180) % 360)
                    .build());
        }

        private <T extends ModelBuilder<T>> void feltingTableFrame(T model, boolean wet) {
            model.texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("top", provider.mcLoc("block/spruce_planks"))
                    .texture("leg", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("mat", provider.modLoc(wet ? "block/felting_table_mat_wet" : "block/felting_table_mat"));
            box(model, 1, 11, 1, 15, 13, 15, "#top");
            for (float[] leg : new float[][] {{1.5F, 1.5F}, {12.5F, 1.5F}, {1.5F, 12.5F}, {12.5F, 12.5F}}) {
                box(model, leg[0], 0, leg[1], leg[0] + 2, 11, leg[1] + 2, "#leg");
            }
            // Stretchers between the legs, front to back on each side and across the back.
            box(model, 2, 2, 3.5F, 3, 3, 12.5F, "#leg");
            box(model, 13, 2, 3.5F, 14, 3, 12.5F, "#leg");
            box(model, 3.5F, 2, 13, 12.5F, 3, 14, "#leg");
            // The mat, a little smaller than the top.
            box(model, 2.5F, 13, 3, 13.5F, 13.25F, 13, "#mat");
        }

        /** The rolling pin across the back of the table, its axis along x at y 14.25 and z 12.5, with a handle at each end. */
        private <T extends ModelBuilder<T>> void feltingTablePin(T model) {
            model.texture("pin", provider.mcLoc("block/stripped_birch_log"));
            box(model, 2.5F, 13.25F, 11.5F, 13.5F, 15.25F, 13.5F, "#pin");
            box(model, 0.5F, 13.75F, 12.0F, 2.5F, 14.75F, 13.0F, "#pin");
            box(model, 13.5F, 13.75F, 12.0F, 15.5F, 14.75F, 13.0F, "#pin");
        }

        /**
         * The Mold Jar: a squat glass jar like the Sourdough Starter's, its mouth closed with a wooden lid, and inside it a slice of
         * bread, plain or grown over with blue or white mold. The item shows it empty.
         */
        private void moldJar() {
            Map<MoldJarBlock.Look, ModelFile> models = new EnumMap<>(MoldJarBlock.Look.class);
            for (MoldJarBlock.Look look : MoldJarBlock.Look.values()) {
                String name = "mold_jar" + (look == MoldJarBlock.Look.EMPTY ? "" : "_" + look.getSerializedName());
                var jar = provider.models().getBuilder(name)
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/infusion_jar_glass"))
                        .texture("glass", provider.modLoc("block/infusion_jar_glass"))
                        .texture("glass_top", provider.modLoc("block/infusion_jar_glass_top"))
                        .texture("lid", provider.mcLoc("block/stripped_oak_log"))
                        .renderType("translucent");
                if (look != MoldJarBlock.Look.EMPTY) {
                    String crumb = switch (look) {
                        case BLUE -> "block/mold_jar_blue_mold";
                        case WHITE -> "block/mold_jar_white_mold";
                        default -> "block/mold_jar_bread_top";
                    };
                    jar.texture("crust", provider.modLoc("block/mold_jar_bread_side")).texture("crumb", provider.modLoc(crumb));
                    // A slice of bread lying in the bottom of the jar, its crumb up.
                    jar.element().from(5, 0.5F, 5).to(11, 2.5F, 11)
                            .allFaces((dir, face) -> face.texture(dir == Direction.UP ? "#crumb" : "#crust"))
                            .end();
                    if (look != MoldJarBlock.Look.BREAD) {
                        // A fuzz of mold grown up over it.
                        jar.element().from(5.25F, 2.5F, 5.25F).to(10.75F, 3.5F, 10.75F)
                                .allFaces((dir, face) -> {
                                    face.texture("#crumb");
                                    if (dir.getAxis().isHorizontal()) {
                                        face.uvs(5.25F, 4, 10.75F, 5);
                                    }
                                })
                                .end();
                    }
                }
                // The jar's body, then its neck and the lid.
                jar.element().from(4, 0, 4).to(12, 12, 12)
                        .allFaces((dir, face) -> {
                            face.texture(dir.getAxis().isVertical() ? "#glass_top" : "#glass");
                            if (dir == Direction.DOWN) {
                                face.cullface(dir);
                            }
                        })
                        .end();
                jar.element().from(5.5F, 12, 5.5F).to(10.5F, 13, 10.5F)
                        .allFaces((dir, face) -> {
                            face.texture(dir.getAxis().isVertical() ? "#glass_top" : "#glass");
                            if (dir.getAxis().isHorizontal()) {
                                face.uvs(5.5F, 3, 10.5F, 4);
                            }
                        })
                        .end();
                box(jar, 5, 13, 5, 11, 14.5F, 11, "#lid");
                box(jar, 7, 14.5F, 7, 9, 15.5F, 9, "#lid");
                models.put(look, jar);
            }
            provider.getVariantBuilder(SoftCheeses.MOLD_JAR.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models.get(state.getValue(MoldJarBlock.LOOK)))
                    .build());
            provider.simpleBlockItem(SoftCheeses.MOLD_JAR.get(), models.get(MoldJarBlock.Look.EMPTY));
        }

        /**
         * Soft cheeses: built, like the cheese wheels, from the columns of their outline ({@link CheeseShape}). A fresh Brie or
         * Camembert is pale and damp, then grows a white bloom stage by stage ({@code soft_white_rind_<stage>}); a fresh Blue
         * Cheese is pale and turns blue-grey ({@code blue_cheese_<stage>}), its top dotted with holes once pierced. Ripe, each
         * shows its own rind and, once cut, its inside ({@code <ripe>_inner}).
         */
        private void softCheeses() {
            for (var holder : SoftCheeses.FRESH) {
                SoftCheeseBlock block = holder.get();
                String name = holder.getId().getPath();
                ModelFile[][] stages = new ModelFile[SoftCheeseBlock.MAX_AGE + 1][2];
                for (int age = 0; age <= SoftCheeseBlock.MAX_AGE; age++) {
                    for (int pierced = 0; pierced < (block.isBlue() ? 2 : 1); pierced++) {
                        String textures = (block.isBlue() ? "blue_cheese_" : "soft_white_rind_") + age;
                        String top = textures + "_top" + (pierced == 1 ? "_pierced" : "");
                        stages[age][pierced] = cheese(name + "_stage" + age + (pierced == 1 ? "_pierced" : ""), block.cheeseShape(),
                                top, textures + "_side", null, 0, 1);
                    }
                    if (!block.isBlue()) {
                        stages[age][1] = stages[age][0];
                    }
                }
                provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                        .modelFile(stages[state.getValue(SoftCheeseBlock.AGE)][state.getValue(SoftCheeseBlock.PIERCED) ? 1 : 0])
                        .build());
                provider.simpleBlockItem(block, stages[0][0]);
            }
            for (var holder : SoftCheeses.RIPE) {
                RipeSoftCheeseBlock block = holder.get();
                String name = holder.getId().getPath();
                ModelFile[] cuts = new ModelFile[RipeSoftCheeseBlock.SLICES];
                for (int cut = 0; cut < RipeSoftCheeseBlock.SLICES; cut++) {
                    cuts[cut] = cheese(cut == 0 ? name : name + "_cut" + cut, block.cheeseShape(), name + "_top", name + "_side",
                            name + "_inner", cut, RipeSoftCheeseBlock.SLICES);
                }
                provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                        .modelFile(cuts[state.getValue(RipeSoftCheeseBlock.CUT)])
                        .build());
                provider.simpleBlockItem(block, cuts[0]);
            }
        }

        /** A cheese of {@code shape} with {@code cut} of {@code slices} wedges cut off its west side. */
        private ModelFile cheese(String name, CheeseShape shape, String top, String side, String inner, int cut, int slices) {
            BlockModelBuilder cheese = provider.models().getBuilder(name)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/" + side))
                    .texture("top", provider.modLoc("block/" + top))
                    .texture("side", provider.modLoc("block/" + side));
            if (inner != null && cut > 0) {
                cheese.texture("inner", provider.modLoc("block/" + inner));
            }
            float cutX = shape.cutX(cut, slices);
            boolean first = true;
            for (float[] column : shape.columns()) {
                if (column[1] <= cutX) {
                    continue;
                }
                float x1 = Math.max(column[0], cutX);
                boolean cutFace = first && cut > 0;
                first = false;
                cheese.element().from(x1, 0, column[2]).to(column[1], shape.height(), column[3])
                        .allFaces((dir, face) -> {
                            face.texture(dir.getAxis().isVertical() ? "#top" : dir == Direction.WEST && cutFace ? "#inner" : "#side");
                            if (dir == Direction.DOWN) {
                                face.cullface(Direction.DOWN);
                            }
                        })
                        .end();
            }
            return cheese;
        }
    }
}
