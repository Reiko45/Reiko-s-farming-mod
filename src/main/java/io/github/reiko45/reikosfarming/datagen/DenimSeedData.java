package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.denim.CottonGinBlock;
import io.github.reiko45.reikosfarming.denim.Denim;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.scythe.Scythes;
import io.github.reiko45.reikosfarming.seedgrade.SeedCleanerBlock;
import io.github.reiko45.reikosfarming.seedgrade.SeedGrading;
import io.github.reiko45.reikosfarming.sewing.Sewing;
import io.github.reiko45.reikosfarming.sewing.SewingRecipe;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for the Cotton Gin and what follows from it (Cotton Lint, Cotton Thread, Denim, Jeans and the Work
 * Jacket), and for the Seed Cleaner and its Seed Screenings. Kept apart from the providers so they stay readable. (It's a recipe
 * provider only to share its helpers; it's never run on its own.)
 */
final class DenimSeedData extends RecipeProvider {
    /** Throws of the shuttle Denim takes: a twill, so more than plain cloth. */
    static final int DENIM_PASSES = 6;

    private DenimSeedData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Cotton Gin: a plank cabinet with a crank on top of it, iron ribs (bars) across its throat and iron saws inside.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Denim.COTTON_GIN_ITEM.get())
                .pattern(" S ")
                .pattern("PBP")
                .pattern("PIP")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('B', Items.IRON_BARS)
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_cotton", has(Denim.SEED_COTTON))
                .save(output);
        // Ginned lint weaves into Cotton Cloth faster than raw bolls: two lint in two passes, against three bolls in four.
        output.accept(ReikosFarming.id("weaving/cotton_cloth_from_lint"),
                new WeavingRecipe(Ingredient.of(Denim.COTTON_LINT.get()), 2, 2, new ItemStack(Textiles.COTTON_CLOTH.get())), null);
        // One lint spins into two Cotton Thread.
        output.accept(ReikosFarming.id("spinning/cotton_thread"),
                new SpinningRecipe(Ingredient.of(Denim.COTTON_LINT.get()), 1, 3, new ItemStack(Denim.COTTON_THREAD.get(), 2)), null);
        // Three blue cotton thread (indigo-dyed in a Dye Vat) weave into a Denim, which stays Denim rather than "Blue Denim".
        output.accept(ReikosFarming.id("weaving/denim"), new WeavingRecipe(
                DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), DyeColor.BLUE, Denim.COTTON_THREAD.get()), 3, DENIM_PASSES,
                new ItemStack(Denim.DENIM.get()), false), null);
        // Jeans and the Work Jacket, sewn from Denim with thread.
        Ingredient denim = Ingredient.of(Denim.DENIM.get());
        Ingredient thread = Ingredient.of(Sewing.SEWING_THREAD);
        output.accept(ReikosFarming.id("sewing/jeans"), new SewingRecipe(denim, 4, 0, thread, 2, new ItemStack(Denim.JEANS.get())), null);
        output.accept(ReikosFarming.id("sewing/work_jacket"),
                new SewingRecipe(denim, 5, 0, thread, 3, new ItemStack(Denim.WORK_JACKET.get())), null);

        // A Seed Cleaner: a fanning mill, a plank case on stick legs with a hopper on top and iron screens (bars) inside.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, SeedGrading.SEED_CLEANER_ITEM.get())
                .pattern("P P")
                .pattern("PBP")
                .pattern("S S")
                .define('P', ItemTags.PLANKS)
                .define('B', Items.IRON_BARS)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_seeds", has(Tags.Items.SEEDS))
                .save(output);
        // Four Seed Screenings make an Animal Feed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModRegistries.ANIMAL_FEED.get())
                .requires(SeedGrading.SEED_SCREENINGS.get(), 4)
                .unlockedBy("has_seed_screenings", has(SeedGrading.SEED_SCREENINGS.get()))
                .save(output, ReikosFarming.id("animal_feed_from_seed_screenings"));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What a Cotton Gin cleans: raw cotton bolls, this mod's and HarvestCraft's.
        tag.apply(Denim.SEED_COTTON).addTag(Textiles.fiber("cotton"));
        // Lint is fiber (it twists into rope and string), but not raw cotton: the gin doesn't take it again.
        tag.apply(Textiles.FIBER).add(Denim.COTTON_LINT.get());
        // Cotton Thread sews, and dyes; Denim is cloth.
        tag.apply(Sewing.SEWING_THREAD).add(Denim.COTTON_THREAD.get());
        tag.apply(Dyeing.VAT_DYEABLE).add(Denim.COTTON_THREAD.get());
        tag.apply(Textiles.CLOTH_TAG).add(Denim.DENIM.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Denim.COTTON_LINT.get(), Denim.COTTON_THREAD.get(), SeedGrading.SEED_SCREENINGS.get());
        // The clothes dye like leather armour, and enchant like leggings and a chestplate.
        tag.apply(ItemTags.DYEABLE).add(Denim.JEANS.get(), Denim.WORK_JACKET.get());
        tag.apply(ItemTags.LEG_ARMOR).add(Denim.JEANS.get());
        tag.apply(ItemTags.CHEST_ARMOR).add(Denim.WORK_JACKET.get());
        // The farm tools work clothes spare: hoes, sickles, scythes and shears, and the knives for hides and meat.
        var tools = tag.apply(Denim.WORK_CLOTHES_TOOLS).addTag(ItemTags.HOES).addTag(Tags.Items.TOOLS_SHEAR)
                .add(ModRegistries.IRON_SICKLE.get(), ModRegistries.GOLDEN_SICKLE.get(), ModRegistries.DIAMOND_SICKLE.get(),
                        ModRegistries.NETHERITE_SICKLE.get(), Tanning.FLESHING_KNIFE.get(), Butchery.CLEAVER.get());
        Scythes.ALL.forEach(scythe -> tools.add(scythe.get()));

        // Seed a Seed Cleaner sorts: every seed, and HarvestCraft's seed items (whether or not it tags them).
        var gradable = tag.apply(SeedGrading.GRADABLE_SEEDS).addTag(Tags.Items.SEEDS);
        HarvestCraftTagsProviders.seedItems().forEach(gradable::addOptional);
        // Screenings feed chickens and ducks.
        tag.apply(ItemTags.CHICKEN_FOOD).add(SeedGrading.SEED_SCREENINGS.get());
        tag.apply(io.github.reiko45.reikosfarming.duck.Ducks.FOOD).add(SeedGrading.SEED_SCREENINGS.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Denim.COTTON_GIN.get(), SeedGrading.SEED_CLEANER.get());
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        cottonGin(provider);
        seedCleaner(provider);
        provider.itemModels().basicItem(Denim.COTTON_LINT.get());
        provider.itemModels().basicItem(SeedGrading.SEED_SCREENINGS.get());
        // Denim is tinted indigo (or its dye); the thread on its spool is tinted with its dye, the spool isn't.
        provider.itemModels().basicItem(Denim.DENIM.get());
        twoLayers(provider, "cotton_thread", "cotton_thread", "cotton_thread_spool");
        // The clothes are tinted their (faded) colour; rivets, buttons and stitching aren't.
        twoLayers(provider, "jeans", "jeans", "jeans_overlay");
        twoLayers(provider, "work_jacket", "work_jacket", "work_jacket_overlay");
    }

    private static void twoLayers(BlockStateProvider provider, String name, String layer0, String layer1) {
        provider.itemModels().getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/" + layer0))
                .texture("layer1", provider.modLoc("item/" + layer1));
    }

    /** A block model's Y rotation for a block whose model faces north and whose {@code FACING} points at the player. */
    private static int rotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    /**
     * The Cotton Gin, facing north: a spruce cabinet with the iron ribs and saw teeth showing in its throat, a hopper on top (full of
     * bolls when there's cotton in it), a crank wheel on its east side, and the lint box in front (heaped with lint when there's
     * some).
     */
    private static void cottonGin(BlockStateProvider provider) {
        ModelFile[][] models = new ModelFile[2][2];
        for (int cotton = 0; cotton < 2; cotton++) {
            for (int lint = 0; lint < 2; lint++) {
                String name = "cotton_gin" + (cotton == 1 ? "_cotton" : "") + (lint == 1 ? "_lint" : "");
                BlockModelBuilder model = provider.models().getBuilder(name)
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .renderType("cutout")
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("planks", provider.mcLoc("block/spruce_planks"))
                        .texture("front", provider.modLoc("block/cotton_gin_front"))
                        .texture("side", provider.modLoc("block/cotton_gin_side"))
                        .texture("wheel", provider.modLoc("block/crank_wheel"))
                        .texture("iron", provider.mcLoc("block/iron_block"));
                // The cabinet: its throat (the ribs and saws) faces the lint box.
                part(model, 2, 0, 4, 14, 11, 14, face -> face == Direction.NORTH ? "#front"
                        : face.getAxis() == Direction.Axis.Y ? "#planks" : "#side");
                // The hopper's four walls.
                part(model, 3, 11, 5, 13, 15, 6, face -> "#planks");
                part(model, 3, 11, 12, 13, 15, 13, face -> "#planks");
                part(model, 3, 11, 6, 4, 15, 12, face -> "#planks");
                part(model, 12, 11, 6, 13, 15, 12, face -> "#planks");
                if (cotton == 1) {
                    model.texture("bolls", provider.modLoc("block/cotton_gin_bolls"));
                    part(model, 4, 11, 6, 12, 14, 12, face -> "#bolls");
                }
                // The lint box: three low walls in front of the throat.
                part(model, 3, 0, 0, 13, 6, 1, face -> "#planks");
                part(model, 3, 0, 1, 4, 6, 4, face -> "#planks");
                part(model, 12, 0, 1, 13, 6, 4, face -> "#planks");
                if (lint == 1) {
                    model.texture("lint", provider.modLoc("block/cotton_gin_lint"));
                    part(model, 4, 0, 1, 12, 5, 4, face -> "#lint");
                }
                crank(model, 14);
                models[cotton][lint] = model;
            }
        }
        provider.getVariantBuilder(Denim.COTTON_GIN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(CottonGinBlock.COTTON) ? 1 : 0][state.getValue(CottonGinBlock.LINT) ? 1 : 0])
                .rotationY(rotation(state.getValue(CottonGinBlock.FACING)))
                .build());
        provider.simpleBlockItem(Denim.COTTON_GIN.get(), models[1][1]);
    }

    /**
     * The Seed Cleaner, facing north: a fanning mill, a spruce case on four legs with louvres in its sides, a hopper on top (full of
     * seed when there's some in it), the fan drum bulging out at the back, a crank wheel on its east side, and three spouts in front.
     */
    private static void seedCleaner(BlockStateProvider provider) {
        ModelFile[] models = new ModelFile[2];
        for (int filled = 0; filled < 2; filled++) {
            BlockModelBuilder model = provider.models().getBuilder("seed_cleaner" + (filled == 1 ? "_filled" : ""))
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("planks", provider.mcLoc("block/spruce_planks"))
                    .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("front", provider.modLoc("block/seed_cleaner_front"))
                    .texture("side", provider.modLoc("block/seed_cleaner_side"))
                    .texture("drum", provider.modLoc("block/seed_cleaner_drum"))
                    .texture("wheel", provider.modLoc("block/crank_wheel"))
                    .texture("iron", provider.mcLoc("block/iron_block"));
            // Four legs.
            for (float[] leg : new float[][] {{2, 2}, {12, 2}, {2, 12}, {12, 12}}) {
                part(model, leg[0], 0, leg[1], leg[0] + 2, 3, leg[1] + 2, face -> "#post");
            }
            // The case.
            part(model, 2, 3, 2, 14, 12, 14, face -> face == Direction.NORTH ? "#front"
                    : face.getAxis() == Direction.Axis.Y ? "#planks" : "#side");
            // The fan drum at the back.
            part(model, 3, 4, 14, 13, 11, 16, face -> "#drum");
            // The hopper's four walls.
            part(model, 4, 12, 4, 12, 16, 5, face -> "#planks");
            part(model, 4, 12, 11, 12, 16, 12, face -> "#planks");
            part(model, 4, 12, 5, 5, 16, 11, face -> "#planks");
            part(model, 11, 12, 5, 12, 16, 11, face -> "#planks");
            if (filled == 1) {
                model.texture("seeds", provider.modLoc("block/seed_cleaner_seeds"));
                part(model, 5, 12, 5, 11, 15, 11, face -> "#seeds");
            }
            // Three spouts in front: Select, plain and screenings.
            for (float x : new float[] {3, 6.5F, 10}) {
                part(model, x, 3.5F, 0, x + 3, 5.5F, 2, face -> "#planks");
            }
            crank(model, 14);
            models[filled] = model;
        }
        provider.getVariantBuilder(SeedGrading.SEED_CLEANER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(SeedCleanerBlock.FILLED) ? 1 : 0])
                .rotationY(rotation(state.getValue(SeedCleanerBlock.FACING)))
                .build());
        provider.simpleBlockItem(SeedGrading.SEED_CLEANER.get(), models[1]);
    }

    /** A crank wheel standing against the east side at {@code x}, with an iron handle sticking out of its rim. */
    private static void crank(BlockModelBuilder model, float x) {
        part(model, x, 3, 6, x + 1, 10, 13, face -> face.getAxis() == Direction.Axis.X ? "#wheel" : "#planks");
        part(model, x + 1, 6, 9, x + 1.5F, 7, 10, face -> "#iron");
        part(model, x + 1.5F, 8.5F, 11, x + 2.5F, 9.5F, 12, face -> "#iron");
        part(model, x + 1, 8.5F, 11, x + 1.5F, 9.5F, 12, face -> "#iron");
    }

    /** A box with every face textured by {@code texture}, its UVs following its place in the block. */
    private static void part(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            Function<Direction, String> texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((face, builder) -> {
                    float[] uv = switch (face) {
                        case UP, DOWN -> new float[] {x1, z1, x2, z2};
                        case NORTH, SOUTH -> new float[] {16 - x2, 16 - y2, 16 - x1, 16 - y1};
                        case EAST, WEST -> new float[] {16 - z2, 16 - y2, 16 - z1, 16 - y1};
                    };
                    for (int i = 0; i < 4; i++) {
                        uv[i] = Math.max(0, Math.min(16, uv[i]));
                    }
                    builder.texture(texture.apply(face)).uvs(uv[0], uv[1], uv[2], uv[3]);
                    boolean onEdge = switch (face) {
                        case DOWN -> y1 == 0;
                        case UP -> y2 == 16;
                        case NORTH -> z1 == 0;
                        case SOUTH -> z2 == 16;
                        case WEST -> x1 == 0;
                        case EAST -> x2 == 16;
                    };
                    if (onEdge) {
                        builder.cullface(face);
                    }
                })
                .end();
    }
}
