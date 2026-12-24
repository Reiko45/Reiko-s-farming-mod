package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.care.AnimalCare;
import io.github.reiko45.reikosfarming.capybara.Capybaras;
import io.github.reiko45.reikosfarming.compost.Composting;
import io.github.reiko45.reikosfarming.dog.FarmDogs;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigHutchBlock;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigs;
import io.github.reiko45.reikosfarming.leather.Tanning;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.pigfarm.PigFarming;
import io.github.reiko45.reikosfarming.planter.KitchenHerbs;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Recipes, tags and models for guinea pigs (the Guinea Pig Hutch and Guinea Pig Manure) and capybaras. Kept apart from the
 * providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class GuineaPigCapybaraData extends RecipeProvider {
    private GuineaPigCapybaraData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Guinea Pig Hutch: a low plank house with straw in it, under a slab roof. (No legs: guinea pigs don't climb.)
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, GuineaPigs.HUTCH_ITEM.get())
                .pattern("SSS")
                .pattern("PWP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('W', Items.WHEAT)
                .unlockedBy("has_carrot", has(Items.CARROT))
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Guinea pigs eat carrots, dandelions, wheat, parsley and leafy greens: lettuce, cabbage, kale and spinach, and sweet
        // peppers (HarvestCraft's, when it's there).
        tag.apply(GuineaPigs.FOOD).add(Items.CARROT, Items.DANDELION, Items.WHEAT, KitchenHerbs.PARSLEY.herb().get())
                .addTag(Sandwiches.LETTUCE)
                .addOptionalTag(common("crops/cabbage"))
                .addOptionalTag(common("crops/kale"))
                .addOptionalTag(common("crops/spinach"))
                .addOptionalTag(common("crops/bellpepper"));
        // A hutch is bedded with whatever beds a Pigsty: wheat, and hay bales worth nine.
        tag.apply(GuineaPigs.BEDDING).addTag(PigFarming.BEDDING);
        // Capybaras eat sugar cane, melon, wheat and lily pads, and corn and rice.
        tag.apply(Capybaras.FOOD).add(Items.SUGAR_CANE, Items.MELON_SLICE, Items.WHEAT, Items.LILY_PAD)
                .addOptionalTag(common("crops/corn"))
                .addOptionalTag(common("crops/rice"));

        // Guinea Pig Manure is manure to a Turning Bin, as barn Manure is.
        tag.apply(Composting.MANURES).add(Composting.MANURE.get(), GuineaPigs.MANURE.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // What guinea pigs nibble down: grass, ferns and dandelions.
        tag.apply(GuineaPigs.NIBBLES).add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN, Blocks.DANDELION);
        // Capybaras spawn on grass, as other animals do, and on the mud and clay of swamp banks.
        tag.apply(Capybaras.SPAWNS_ON).addTag(BlockTags.ANIMALS_SPAWNABLE_ON)
                .add(Blocks.MUD, Blocks.MUDDY_MANGROVE_ROOTS, Blocks.CLAY, Blocks.PODZOL);
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(GuineaPigs.HUTCH.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        EntityType<?> guineaPig = GuineaPigs.ENTITY.get();
        EntityType<?> capybara = Capybaras.ENTITY.get();
        // Both are farm animals: fed at troughs and cared for.
        for (EntityType<?> animal : List.of(guineaPig, capybara)) {
            tag.apply(ModTags.EntityTypes.EATS_ANIMAL_FEED).add(animal);
            tag.apply(AnimalCare.CARED_FOR).add(animal);
        }
        // A guinea pig goes in a Wicker Carrier and a livestock trailer. Its droppings stay in its hutch's bedding, not as barn
        // Manure, and the dog leaves it be as it does rabbits.
        tag.apply(MiniAnimals.CARRIABLE).add(guineaPig);
        tag.apply(com.reiko.cars.trailer.Livestock.TAG).add(guineaPig);
        // A capybara is pasture stock: it grazes paddocks, leaves manure, is herded by the dog and gives a Raw Hide.
        tag.apply(RotationalGrazing.GRAZERS).add(capybara);
        tag.apply(Composting.MAKES_MANURE).add(capybara);
        tag.apply(FarmDogs.HERDS).add(capybara);
        tag.apply(Tanning.HIDE_ANIMALS).add(capybara);
        // The small animals that climb up and ride on a resting capybara.
        tag.apply(Capybaras.RIDERS).add(EntityType.CHICKEN, EntityType.RABBIT, EntityType.FROG, Ducks.ENTITY.get(), Quails.ENTITY.get(),
                guineaPig);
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
            hutch();
            var items = provider.itemModels();
            for (var egg : List.of(GuineaPigs.SPAWN_EGG, Capybaras.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            items.basicItem(GuineaPigs.MANURE.get());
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
         * The Guinea Pig Hutch, facing north: a low birch house right on the ground, an arched doorway in its front showing the
         * floor inside (bare boards, clean straw or soiled straw), wire windows in its sides, a red board roof that overhangs the
         * front, and a little hay rack beside the door. Turned to face the way it was placed.
         */
        private void hutch() {
            String[] litter = {"", "_bedded", "_soiled"};
            ModelFile[] models = new ModelFile[litter.length];
            for (int i = 0; i < litter.length; i++) {
                BlockModelBuilder model = provider.models().getBuilder("guinea_pig_hutch" + litter[i])
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.mcLoc("block/birch_planks"))
                        .texture("wood", provider.mcLoc("block/birch_planks"))
                        .texture("front", provider.modLoc("block/guinea_pig_hutch_front" + litter[i]))
                        .texture("side", provider.modLoc("block/guinea_pig_hutch_side" + litter[i]))
                        .texture("roof", provider.modLoc("block/guinea_pig_hutch_roof"))
                        .texture("rack", provider.modLoc("block/guinea_pig_hutch_rack"));
                model.element().from(0, 0, 2).to(16, 9, 16).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#front").uvs(0, 7, 16, 16);
                        case EAST, WEST -> face.texture("#side").uvs(2, 7, 16, 16);
                        case SOUTH -> face.texture("#wood").uvs(0, 7, 16, 16);
                        default -> face.texture("#wood").uvs(0, 2, 16, 16);
                    }
                }).end();
                box(model, 0, 9, 1, 16, 11, 16, "#roof");
                box(model, 9, 3, 0, 15, 7, 2, "#rack");
                models[i] = model;
            }
            provider.getVariantBuilder(GuineaPigs.HUTCH.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(GuineaPigHutchBlock.LITTER)])
                    .rotationY(yRotation(state.getValue(GuineaPigHutchBlock.FACING)))
                    .build());
            provider.simpleBlockItem(GuineaPigs.HUTCH.get(), models[1]);
        }

        private static int yRotation(Direction facing) {
            return ((int) facing.toYRot() + 180) % 360;
        }
    }
}
