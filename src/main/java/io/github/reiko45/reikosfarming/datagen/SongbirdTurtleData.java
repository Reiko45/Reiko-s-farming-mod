package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.corn.CornDrying;
import io.github.reiko45.reikosfarming.ferret.Ferrets;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.pondturtle.BaskingLogBlock;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtleNestBlock;
import io.github.reiko45.reikosfarming.pondturtle.PondTurtles;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.songbird.BirdFeederBlock;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.swan.Swans;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.EntityTypeTags;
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
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for songbirds (the Bird Feeder and Bird Seed) and pond turtles (the Basking Log and their nests).
 * Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks},
 * {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class SongbirdTurtleData extends RecipeProvider {
    /** How much Bird Seed one recipe makes. */
    static final int SEED_PER_CRAFT = 3;
    /** How many Basking Logs one recipe makes. */
    static final int LOGS_PER_CRAFT = 2;

    private SongbirdTurtleData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Bird Feeder: a slab roof on two sticks over a plank tray.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Songbirds.BIRD_FEEDER_ITEM.get())
                .pattern("SSS")
                .pattern("T T")
                .pattern(" P ")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('T', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output);
        // Bird Seed: sunflower seeds mixed with wheat seeds and any other seed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Songbirds.BIRD_SEED.get(), SEED_PER_CRAFT)
                .requires(Sunflowers.SUNFLOWER_SEEDS.get())
                .requires(Items.WHEAT_SEEDS)
                .requires(Tags.Items.SEEDS)
                .unlockedBy("has_sunflower_seeds", has(Sunflowers.SUNFLOWER_SEEDS.get()))
                .unlockedBy("has_wheat_seeds", has(Items.WHEAT_SEEDS))
                .save(output);
        // A Basking Log: a log with moss on it.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, PondTurtles.BASKING_LOG_ITEM.get(), LOGS_PER_CRAFT)
                .pattern("M")
                .pattern("L")
                .define('M', Items.MOSS_CARPET)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_moss", has(Items.MOSS_CARPET))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Robins eat worms and fruit, never seed; cardinals seed, sunflower seeds above all; blue jays seed, peanuts, nuts and
        // corn. Bird Seed suits the cardinals and the jays.
        tag.apply(Songbirds.ROBIN_FOOD).add(Soils.EARTHWORM.get()).addTag(Tags.Items.FOODS_BERRY).addTag(Tags.Items.FOODS_FRUIT)
                .addOptionalTag(ModTags.Items.BERRIES.location()).addOptionalTag(ModTags.Items.FRUITS.location());
        tag.apply(Songbirds.CARDINAL_FOOD).add(Songbirds.BIRD_SEED.get(), Sunflowers.SUNFLOWER_SEEDS.get()).addTag(Tags.Items.SEEDS);
        tag.apply(Songbirds.BLUE_JAY_FOOD).add(Songbirds.BIRD_SEED.get(), Sunflowers.SUNFLOWER_SEEDS.get(), Peanuts.PEANUT.get(),
                CornDrying.CORN_KERNELS.get()).addOptionalTag(ModTags.Items.NUTS.location());
        tag.apply(Songbirds.FEEDER_FOOD).addTag(Songbirds.ROBIN_FOOD).addTag(Songbirds.CARDINAL_FOOD).addTag(Songbirds.BLUE_JAY_FOOD);
        // Pond turtles eat worms, water weed and fish.
        tag.apply(PondTurtles.FOOD).add(Soils.EARTHWORM.get(), Swans.POND_ALGAE_ITEM.get(), Items.SEAGRASS, Items.KELP, Items.COD,
                Items.SALMON);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Songbirds.BIRD_FEEDER.get(), PondTurtles.BASKING_LOG.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(PondTurtles.NEST.get());
        // What a turtle hauls out on to sun itself, by the water: fallen logs, rocks and mangrove roots.
        tag.apply(PondTurtles.BASKING_SPOTS).addTag(BlockTags.LOGS)
                .add(Blocks.STONE, Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE, Blocks.ANDESITE, Blocks.DIORITE, Blocks.GRANITE,
                        Blocks.TUFF, Blocks.MANGROVE_ROOTS, Blocks.MUDDY_MANGROVE_ROOTS);
        // Where a female digs her nest: loose sand, earth and mud.
        tag.apply(PondTurtles.NESTING_GROUND).addTag(BlockTags.SAND).addTag(BlockTags.DIRT);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // What a blue jay screams at and scatters the feeder for: cats, foxes, ferrets and phantoms.
        tag.apply(Songbirds.PREDATORS).add(EntityType.CAT, EntityType.OCELOT, EntityType.FOX, EntityType.PHANTOM, Ferrets.ENTITY.get());
        // A turtle holds its breath a long time underwater; it doesn't drown in its pond.
        tag.apply(EntityTypeTags.CAN_BREATHE_UNDER_WATER).add(PondTurtles.ENTITY.get());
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
            birdFeeder();
            baskingLog();
            nest();
            var items = provider.itemModels();
            for (var egg : List.of(Songbirds.ROBIN_SPAWN_EGG, Songbirds.CARDINAL_SPAWN_EGG, Songbirds.BLUE_JAY_SPAWN_EGG,
                    PondTurtles.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            items.basicItem(Songbirds.BIRD_SEED.get());
            items.basicItem(PondTurtles.BUCKET.get());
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
         * The Bird Feeder, its roof ridge running east to west: a plank tray with a low rim, a post at each corner and a pitched
         * shingle roof; seed heaped in the tray as it fills. Hung up, it's two sixteenths higher on a cord from the block above.
         */
        private void birdFeeder() {
            ModelFile[][] models = new ModelFile[2][4];
            for (int hanging = 0; hanging < 2; hanging++) {
                for (int food = 0; food < 4; food++) {
                    models[hanging][food] = feederModel(hanging == 1, food);
                }
            }
            provider.getVariantBuilder(Songbirds.BIRD_FEEDER.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(BirdFeederBlock.HANGING) ? 1 : 0][state.getValue(BirdFeederBlock.FOOD)])
                    .rotationY(state.getValue(BirdFeederBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                    .build());
            provider.simpleBlockItem(Songbirds.BIRD_FEEDER.get(), models[0][2]);
        }

        private ModelFile feederModel(boolean hanging, int food) {
            float y = hanging ? BirdFeederBlock.HANG_LIFT : 0;
            BlockModelBuilder model = provider.models().getBuilder("bird_feeder" + (hanging ? "_hanging" : "") + "_" + food)
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("wood", provider.mcLoc("block/spruce_planks"))
                    .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("roof", provider.modLoc("block/bird_feeder_roof"))
                    .texture("seed", provider.modLoc("block/bird_feeder_seed"))
                    .texture("cord", provider.modLoc("block/bird_feeder_cord"));
            // The tray and its rim.
            box(model, 2, y, 2, 14, y + 1, 14, "#wood");
            box(model, 2, y + 1, 2, 14, y + 2, 3, "#wood");
            box(model, 2, y + 1, 13, 14, y + 2, 14, "#wood");
            box(model, 2, y + 1, 3, 3, y + 2, 13, "#wood");
            box(model, 13, y + 1, 3, 14, y + 2, 13, "#wood");
            // The seed: a thin layer, the tray filled to the rim, then heaped up in the middle.
            if (food >= 1) {
                box(model, 3, y + 1, 3, 13, y + (food == 1 ? 1.5F : 2), 13, "#seed");
            }
            if (food == 3) {
                box(model, 5, y + 2, 5, 11, y + 3, 11, "#seed");
                box(model, 6.5F, y + 3, 6.5F, 9.5F, y + 3.5F, 9.5F, "#seed");
            }
            // The four corner posts.
            for (float[] corner : new float[][] {{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
                box(model, corner[0], y + 2, corner[1], corner[0] + 1, y + 9, corner[1] + 1, "#post");
            }
            // The roof: eaves overhanging all round, stepping up to the ridge.
            box(model, 1, y + 9, 1, 15, y + 10, 15, "#roof");
            box(model, 1, y + 10, 3, 15, y + 11, 13, "#roof");
            box(model, 1, y + 11, 5, 15, y + 12, 11, "#roof");
            box(model, 1, y + 12, 7, 15, y + 13, 9, "#roof");
            if (hanging) {
                // The cord it hangs by, from the ridge to the branch or beam above.
                box(model, 7.5F, y + 13, 7.5F, 8.5F, 16, 8.5F, "#cord");
            }
            return model;
        }

        /**
         * The Basking Log, lying east to west: a rounded mossy log half sunk, its top six sixteenths above the block's bottom
         * (on water, the rest of it is under the surface, so it seems to float).
         */
        private void baskingLog() {
            BlockModelBuilder model = provider.models().getBuilder("basking_log")
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/basking_log"))
                    .texture("bark", provider.modLoc("block/basking_log"))
                    .texture("moss", provider.modLoc("block/basking_log_top"))
                    .texture("end", provider.modLoc("block/basking_log_end"));
            int top = BaskingLogBlock.TOP;
            // Two overlapping boxes round the log off: one wide and low, one narrow and tall.
            log(model, 3, top - 9, 13, top - 1);
            log(model, 4, top - 10, 12, top);
            provider.getVariantBuilder(PondTurtles.BASKING_LOG.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(state.getValue(BaskingLogBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                    .build());
            provider.simpleBlockItem(PondTurtles.BASKING_LOG.get(), model);
        }

        private static void log(BlockModelBuilder model, float z1, float y1, float z2, float y2) {
            model.element().from(0, y1, z1).to(16, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#moss").uvs(0, z1, 16, z2);
                    case DOWN -> face.texture("#bark").uvs(0, z1, 16, z2);
                    // The bark runs along the log; its sides show it lengthwise.
                    case NORTH, SOUTH -> face.texture("#bark").uvs(0, 6 - y2 + 4, 16, 6 - y1 + 4);
                    // The cut ends, their rings centred on the log.
                    default -> face.texture("#end").uvs(z1, 16 - (y2 + 5), z2, 16 - (y1 + 5));
                }
            }).end();
        }

        /** A turtle's nest: a low mound of dug-over earth; when it's about to hatch, broken shell shows at the top. */
        private void nest() {
            ModelFile[] models = new ModelFile[2];
            for (int hatching = 0; hatching < 2; hatching++) {
                BlockModelBuilder model = provider.models().getBuilder("pond_turtle_nest" + (hatching == 1 ? "_hatching" : ""))
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/pond_turtle_nest"))
                        .texture("earth", provider.modLoc("block/pond_turtle_nest"))
                        .texture("shell", provider.modLoc("block/pond_turtle_nest_shell"));
                box(model, 3, 0, 3, 13, 1, 13, "#earth");
                box(model, 4.5F, 1, 4.5F, 11.5F, 2, 11.5F, "#earth");
                box(model, 6, 2, 6, 10, 2.5F, 10, "#earth");
                if (hatching == 1) {
                    // Bits of white shell pushed up through the earth.
                    box(model, 6.5F, 2.5F, 7, 8, 3, 8.5F, "#shell");
                    box(model, 8.5F, 2, 5.5F, 9.5F, 2.75F, 6.5F, "#shell");
                    box(model, 5, 2, 9, 6, 2.5F, 10, "#shell");
                }
                models[hatching] = model;
            }
            provider.getVariantBuilder(PondTurtles.NEST.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(PondTurtleNestBlock.HATCH) == 2 ? 1 : 0])
                    .build());
        }
    }
}
