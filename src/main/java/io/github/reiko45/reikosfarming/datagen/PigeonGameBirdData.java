package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.gamebird.GameBirds;
import io.github.reiko45.reikosfarming.gamebird.ReleasePenBlock;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.pigeon.DovecoteBlock;
import io.github.reiko45.reikosfarming.pigeon.Pigeons;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for pigeons (the Dovecote, Pigeon Eggs, squab and Pigeon Guano) and game birds (the Release Pen,
 * Pheasant and Partridge Eggs, their meat and the Pheasant Tail Feather). Kept apart from the providers so they stay readable;
 * they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider
 * only to share its helpers; it's never run on its own.)
 */
final class PigeonGameBirdData extends RecipeProvider {
    private PigeonGameBirdData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        roast(output, Pigeons.RAW_SQUAB.get(), Pigeons.ROAST_SQUAB.get(), "roast_squab");
        roast(output, GameBirds.RAW_PHEASANT.get(), GameBirds.ROAST_PHEASANT.get(), "roast_pheasant");
        roast(output, GameBirds.RAW_PARTRIDGE.get(), GameBirds.ROAST_PARTRIDGE.get(), "roast_partridge");
        cake(output, Pigeons.PIGEON_EGG.get(), "pigeon_egg");
        cake(output, GameBirds.PHEASANT_EGG.get(), "pheasant_egg");
        cake(output, GameBirds.PARTRIDGE_EGG.get(), "partridge_egg");

        // The Dovecote: a little plank house with a feather to say who it's for, under a slab roof, on its legs.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Pigeons.DOVECOTE_ITEM.get())
                .pattern("SSS")
                .pattern("PFP")
                .pattern("P P")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('F', Items.FEATHER)
                .unlockedBy("has_feather", has(Items.FEATHER))
                .save(output);
        // The Release Pen: netting on fence posts round a straw floor, on planks.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GameBirds.RELEASE_PEN_ITEM.get())
                .pattern("F F")
                .pattern("FWF")
                .pattern("PPP")
                .define('F', ItemTags.WOODEN_FENCES)
                .define('W', Items.WHEAT)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
    }

    /** {@code raw} roasts into {@code roast} in a furnace, a smoker or over a campfire. */
    private static void roast(RecipeOutput output, Item raw, Item roast, String name) {
        Ingredient ingredient = Ingredient.of(raw);
        var hasRaw = has(raw);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.FOOD, roast, 0.35F, 200)
                .unlockedBy("has_raw", hasRaw)
                .save(output, ReikosFarming.id("cooking/" + name));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.FOOD, roast, 0.35F, 100)
                .unlockedBy("has_raw", hasRaw)
                .save(output, ReikosFarming.id("cooking/" + name + "_smoking"));
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.FOOD, roast, 0.35F, 600)
                .unlockedBy("has_raw", hasRaw)
                .save(output, ReikosFarming.id("cooking/" + name + "_campfire_cooking"));
    }

    /** Vanilla's cake asks for a hen's egg by name, so {@code egg} gets a cake of its own, as the other birds' eggs do. */
    private static void cake(RecipeOutput output, Item egg, String name) {
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.CAKE)
                .pattern("MMM")
                .pattern("SES")
                .pattern("WWW")
                .define('M', Items.MILK_BUCKET)
                .define('S', Items.SUGAR)
                .define('E', egg)
                .define('W', Items.WHEAT)
                .unlockedBy("has_" + name, has(egg))
                .save(output, ReikosFarming.id("cake_from_" + name));
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Pigeons eat seeds and corn; game birds seeds, corn and berries.
        tag.apply(Pigeons.FOOD).addTag(ModTags.Items.SEEDS).add(CornDrying.CORN_KERNELS.get());
        tag.apply(GameBirds.FOOD).addTag(ModTags.Items.SEEDS).add(CornDrying.CORN_KERNELS.get(), Items.SWEET_BERRIES);
        tag.apply(GameBirds.PEN_EGGS).add(GameBirds.PHEASANT_EGG.get(), GameBirds.PARTRIDGE_EGG.get());

        // The eggs are eggs to every recipe and machine that takes one (HarvestCraft's too), and the meat is poultry.
        for (Item egg : List.of(Pigeons.PIGEON_EGG.get(), GameBirds.PHEASANT_EGG.get(), GameBirds.PARTRIDGE_EGG.get())) {
            tag.apply(Tags.Items.EGGS).add(egg);
            tag.apply(common("egg")).add(egg);
        }
        meat(tag, Pigeons.RAW_SQUAB.get(), Pigeons.ROAST_SQUAB.get(), "squab");
        meat(tag, GameBirds.RAW_PHEASANT.get(), GameBirds.ROAST_PHEASANT.get(), "pheasant");
        meat(tag, GameBirds.RAW_PARTRIDGE.get(), GameBirds.ROAST_PARTRIDGE.get(), "partridge");

        // A Pheasant Tail Feather is a feather, and goes in a hat band.
        tag.apply(Tags.Items.FEATHERS).add(GameBirds.PHEASANT_TAIL_FEATHER.get());
        tag.apply(Peafowl.PLUMES).add(GameBirds.PHEASANT_TAIL_FEATHER.get());
    }

    private static void meat(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag, Item raw, Item roast,
            String name) {
        tag.apply(ItemTags.MEAT).add(raw, roast);
        tag.apply(Tags.Items.FOODS_RAW_MEAT).add(raw);
        tag.apply(Tags.Items.FOODS_COOKED_MEAT).add(roast);
        tag.apply(common("rawmeats/raw" + name)).add(raw);
        tag.apply(common("rawmeats")).addTag(common("rawmeats/raw" + name));
        tag.apply(common("raw" + name)).add(raw);
        tag.apply(common("cooked" + name)).add(roast);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Wild pigeons spawn on grass, as other animals do, and on the bare rock and gravel of the cliffs they nest on.
        tag.apply(Pigeons.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON).addTag(BlockTags.BASE_STONE_OVERWORLD)
                .add(Blocks.GRAVEL, Blocks.COBBLESTONE, Blocks.CALCITE);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Pigeons.DOVECOTE.get(), GameBirds.RELEASE_PEN.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> pigeon = Pigeons.ENTITY.get();
        EntityType<?> pheasant = GameBirds.PHEASANT.get();
        EntityType<?> partridge = GameBirds.PARTRIDGE.get();
        // All three are farm birds: fed at troughs, cared for, and carried in a livestock trailer. Pigeons leave their guano in
        // the dovecote; the game birds leave manure like any other bird. (They fly off from a farm dog, so it doesn't herd them.)
        for (EntityType<?> bird : List.of(pigeon, pheasant, partridge)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(bird);
            tag.apply(AnimalCare.CARED_FOR).add(bird);
            tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(bird);
        }
        tag.apply(Composting.MAKES_MANURE).add(pheasant, partridge);
        // What puts game birds up as people do: dogs (a gun dog's job), wolves, foxes and cats.
        tag.apply(GameBirds.FLUSHES).add(FarmDogs.ENTITY.get(), EntityType.WOLF, EntityType.FOX, EntityType.CAT, EntityType.OCELOT);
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
            dovecote();
            releasePen();
            var items = provider.itemModels();
            for (var egg : List.of(Pigeons.SPAWN_EGG, GameBirds.PHEASANT_SPAWN_EGG, GameBirds.PARTRIDGE_SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            Pigeons.GOODS.forEach(item -> items.basicItem(item.get()));
            GameBirds.GOODS.forEach(item -> items.basicItem(item.get()));
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * The Dovecote: a whitewashed house with two arched holes on each side (dark, or with pigeons' heads in them when some are
         * roosting) over a plank landing ledge, under a stepped roof of grey shingles with a little wooden finial on top.
         */
        private void dovecote() {
            ModelFile[] models = new ModelFile[2];
            for (int occupied = 0; occupied < 2; occupied++) {
                BlockModelBuilder model = provider.models().getBuilder(occupied == 1 ? "dovecote_occupied" : "dovecote")
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/dovecote_side"))
                        .texture("side", provider.modLoc("block/dovecote_side" + (occupied == 1 ? "_pigeons" : "")))
                        .texture("roof", provider.modLoc("block/dovecote_roof"))
                        .texture("wood", provider.modLoc("block/dovecote_bottom"));
                model.element().from(3, 0, 3).to(13, 10, 13).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#roof").uvs(3, 3, 13, 13);
                        case DOWN -> face.texture("#wood").uvs(3, 3, 13, 13);
                        default -> face.texture("#side").uvs(3, 6, 13, 16);
                    }
                }).end();
                box(model, 2, 3, 2, 14, 4, 14, "#wood");
                box(model, 1, 10, 1, 15, 12, 15, "#roof");
                box(model, 3, 12, 3, 13, 14, 13, "#roof");
                box(model, 5, 14, 5, 11, 15, 11, "#roof");
                box(model, 7, 15, 7, 9, 16, 9, "#wood");
                models[occupied] = model;
            }
            provider.getVariantBuilder(Pigeons.DOVECOTE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(DovecoteBlock.OCCUPIED) ? 1 : 0])
                    .build());
            provider.simpleBlockItem(Pigeons.DOVECOTE.get(), models[0]);
        }

        /**
         * The Release Pen, facing north: a straw floor, wire netting on three sides between corner posts with a top rail, a plank
         * back wall under a board roof, a feeder trough at the front and a nest box in the back corner. Turned to face the way it
         * was placed.
         */
        private void releasePen() {
            BlockModelBuilder model = provider.models().getBuilder("release_pen")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .texture("particle", provider.modLoc("block/release_pen_wood"))
                    .texture("wood", provider.modLoc("block/release_pen_wood"))
                    .texture("netting", provider.modLoc("block/release_pen_netting"))
                    .texture("straw", provider.modLoc("block/release_pen_straw"));
            box(model, 0, 0, 0, 16, 1, 16, "#straw");
            // Corner posts, and two more holding up the front of the roof.
            for (float[] post : new float[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
                box(model, post[0], 0, post[1], post[0] + 2, 12, post[1] + 2, "#wood");
            }
            box(model, 0, 1, 8, 1, 12, 9, "#wood");
            box(model, 15, 1, 8, 16, 12, 9, "#wood");
            // Netting along the front and sides, a rail along the top of each.
            box(model, 2, 1, 0.5F, 14, 9, 1.5F, "#netting");
            box(model, 2, 9, 0.5F, 14, 10, 1.5F, "#wood");
            box(model, 0.5F, 1, 2, 1.5F, 9, 14, "#netting");
            box(model, 0.5F, 9, 2, 1.5F, 10, 14, "#wood");
            box(model, 14.5F, 1, 2, 15.5F, 9, 14, "#netting");
            box(model, 14.5F, 9, 2, 15.5F, 10, 14, "#wood");
            // The back wall and the roof board over the back half.
            box(model, 2, 1, 14.5F, 14, 12, 15.5F, "#wood");
            box(model, 0, 12, 8, 16, 13, 16, "#wood");
            // The feeder trough: a base and four low sides.
            box(model, 2, 1, 1.5F, 7, 2, 4, "#wood");
            box(model, 2, 2, 1.5F, 7, 3, 2, "#wood");
            box(model, 2, 2, 3.5F, 7, 3, 4, "#wood");
            box(model, 2, 2, 2, 2.5F, 3, 3.5F, "#wood");
            box(model, 6.5F, 2, 2, 7, 3, 3.5F, "#wood");
            // The nest box: straw in a low wooden rim.
            box(model, 9, 1, 10, 15, 2.5F, 15, "#straw");
            box(model, 9, 2.5F, 10, 15, 3.5F, 10.5F, "#wood");
            box(model, 9, 2.5F, 14.5F, 15, 3.5F, 15, "#wood");
            box(model, 9, 2.5F, 10.5F, 9.5F, 3.5F, 14.5F, "#wood");
            box(model, 14.5F, 2.5F, 10.5F, 15, 3.5F, 14.5F, "#wood");
            provider.getVariantBuilder(GameBirds.RELEASE_PEN.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(ReleasePenBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(GameBirds.RELEASE_PEN.get(), model);
        }
    }
}
