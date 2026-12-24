package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.alpaca.Alpacas;
import io.github.reiko45.reikosfarming.bat.BatHouseBlock;
import io.github.reiko45.reikosfarming.bat.BatHouses;
import io.github.reiko45.reikosfarming.guinea.Ticks;
import io.github.reiko45.reikosfarming.mini.MiniAnimals;
import io.github.reiko45.reikosfarming.muskox.MuskOxen;
import io.github.reiko45.reikosfarming.ox.Oxen;
import io.github.reiko45.reikosfarming.swallow.BarnSwallows;
import io.github.reiko45.reikosfarming.swallow.Flies;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Recipes, tags and models for bat houses (the Bat House and Bat Guano) and barn swallows (the Swallow Nest, and the flies they
 * keep down on livestock). Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items},
 * {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on
 * its own.)
 */
final class BatSwallowData extends RecipeProvider {
    /** How many Swallow Nests one recipe makes. */
    static final int NESTS_PER_CRAFT = 2;

    private BatSwallowData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Bat House: a slab roof over plank sides, open at the bottom, its inside darkened with charcoal as bats like it.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, BatHouses.BAT_HOUSE_ITEM.get())
                .pattern("SSS")
                .pattern("PCP")
                .pattern("P P")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('C', Items.CHARCOAL)
                .unlockedBy("has_charcoal", has(Items.CHARCOAL))
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output);
        // A Swallow Nest: mud pellets bound with straw, as the swallows build their own.
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, BarnSwallows.SWALLOW_NEST_ITEM.get(), NESTS_PER_CRAFT)
                .pattern("M M")
                .pattern("MWM")
                .define('M', Items.MUD)
                .define('W', Items.WHEAT)
                .unlockedBy("has_mud", has(Items.MUD))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Nothing reads the guano or the nest by a tag: the guano is a fertilizer by its own item, as the pigeons' is.
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(BatHouses.BAT_HOUSE.get());
        tag.apply(BlockTags.MINEABLE_WITH_SHOVEL).add(BarnSwallows.SWALLOW_NEST.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Flies plague the big grazing stock that ticks do, and the oxen, musk oxen, alpacas and the mini cows, goats and pigs
        // too. (Musk oxen live where it's cold, and no fly comes there.)
        tag.apply(Flies.GETS_FLIES).addTag(Ticks.GETS_TICKS).add(Oxen.ENTITY.get(), MuskOxen.ENTITY.get(), Alpacas.ENTITY.get(),
                MiniAnimals.MINI_COW.get(), MiniAnimals.MINI_GOAT.get(), MiniAnimals.MINI_PIG.get());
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
            batHouse();
            swallowNest();
            var items = provider.itemModels();
            for (var egg : List.of(BatHouses.SPAWN_EGG, BarnSwallows.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            items.basicItem(BatHouses.BAT_GUANO.get());
            // The nest is too small to make out as a block in a slot: it has its own picture.
            items.basicItem(BarnSwallows.SWALLOW_NEST_ITEM.get());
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

        /** A small box painted all over from one patch of a texture (u1, v1 to u2, v2). */
        private static void patch(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture,
                float u1, float v1, float u2, float v2) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture).uvs(u1, v1, u2, v2)).end();
        }

        /**
         * The Bat House, facing north: its back board (the side it hangs by) running down below the box as a grooved landing
         * plate, the tall shallow box with a bat cut in its front, open at the bottom, and its slanted roof. With bats at home,
         * a few small brown bodies hang in the slot at the bottom.
         */
        private void batHouse() {
            ModelFile[] models = new ModelFile[2];
            for (int bats = 0; bats < 2; bats++) {
                BlockModelBuilder model = provider.models().getBuilder(bats == 1 ? "bat_house_bats" : "bat_house")
                        .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                        .texture("particle", provider.modLoc("block/bat_house_side"))
                        .texture("side", provider.modLoc("block/bat_house_side"))
                        .texture("front", provider.modLoc("block/bat_house_front"))
                        .texture("plate", provider.modLoc("block/bat_house_plate"))
                        .texture("bottom", provider.modLoc("block/bat_house_bottom" + (bats == 1 ? "_bats" : "")))
                        .texture("top", provider.modLoc("block/bat_house_top"));
                // The back board: grooved where it shows below the box, so the bats can grip it as they land.
                model.element().from(2, 0, 14).to(14, 15, 16).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#plate").uvs(2, 1, 14, 16);
                        case UP, DOWN -> face.texture("#side").uvs(2, 14, 14, 16);
                        case SOUTH -> face.texture("#side").uvs(2, 1, 14, 16).cullface(side);
                        default -> face.texture("#side").uvs(14, 1, 16, 16);
                    }
                }).end();
                // The box, open at the bottom.
                model.element().from(2, 4, 10).to(14, 15, 14).allFaces((side, face) -> {
                    switch (side) {
                        case NORTH -> face.texture("#front").uvs(2, 1, 14, 12);
                        case DOWN -> face.texture("#bottom").uvs(2, 10, 14, 14);
                        case UP -> face.texture("#top").uvs(2, 10, 14, 14);
                        case SOUTH -> face.texture("#side").uvs(2, 1, 14, 12);
                        default -> face.texture("#side").uvs(10, 1, 14, 12);
                    }
                }).end();
                // The roof, overhanging the front and sides.
                box(model, 1, 14, 9, 15, 16, 16, "#top");
                if (bats == 1) {
                    // Three bats hanging head down in the slot, their folded wings brown against the dark.
                    patch(model, 4, 2.5F, 11.5F, 5.5F, 4, 12.5F, "#bottom", 0, 0, 2, 2);
                    patch(model, 7.25F, 2, 11.75F, 8.75F, 4, 12.75F, "#bottom", 0, 0, 2, 2);
                    patch(model, 10.5F, 2.75F, 11.25F, 12, 4, 12.25F, "#bottom", 0, 0, 2, 2);
                }
                models[bats] = model;
            }
            provider.getVariantBuilder(BatHouses.BAT_HOUSE.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(BatHouseBlock.BATS) ? 1 : 0])
                    .rotationY(((int) state.getValue(BatHouseBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(BatHouses.BAT_HOUSE.get(), models[0]);
        }

        /**
         * The Swallow Nest, facing north: a half cup of mud pellets stuck to the wall behind it, open at the top and lined with
         * straw and feathers. It shows its eggs or the chicks' gaping heads over the rim, or a swallow sitting in it.
         */
        private void swallowNest() {
            // Each model is built once: asking the builder for a model by name again would add its elements a second time.
            Map<String, BlockModelBuilder> models = new HashMap<>();
            provider.getVariantBuilder(BarnSwallows.SWALLOW_NEST.get()).forAllStates(state -> {
                boolean birds = state.getValue(SwallowNestBlock.BIRDS);
                SwallowNestBlock.Brood brood = state.getValue(SwallowNestBlock.BROOD);
                // Chicks fill the cup, parents or not; otherwise a sitting swallow hides the eggs under her.
                String shown = brood == SwallowNestBlock.Brood.CHICKS ? "chicks" : birds ? "bird" : brood == SwallowNestBlock.Brood.EGGS
                        ? "eggs" : "";
                BlockModelBuilder model = models.computeIfAbsent(shown, this::nestModel);
                return ConfiguredModel.builder()
                        .modelFile(model)
                        .rotationY(((int) state.getValue(SwallowNestBlock.FACING).toYRot() + 180) % 360)
                        .build();
            });
        }

        private BlockModelBuilder nestModel(String shown) {
            BlockModelBuilder model = provider.models().getBuilder("swallow_nest" + (shown.isEmpty() ? "" : "_" + shown))
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .texture("particle", provider.modLoc("block/swallow_nest"))
                    .texture("mud", provider.modLoc("block/swallow_nest"))
                    .texture("lining", provider.modLoc("block/swallow_nest_lining"))
                    .texture("birds", provider.modLoc("block/swallow_nest_birds"));
            // The cup, narrow at its foot and widening to the rim, its floor lined.
            box(model, 6, 7, 13, 10, 8, 16, "#mud");
            box(model, 5, 8, 11.5F, 11, 9, 16, "#mud");
            model.element().from(4.5F, 9, 10.5F).to(11.5F, 10.75F, 16).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture("#lining").uvs(4.5F, 10.5F, 11.5F, 16);
                    case DOWN -> face.texture("#mud").uvs(4.5F, 10.5F, 11.5F, 16);
                    case NORTH, SOUTH -> face.texture("#mud").uvs(4.5F, 5.25F, 11.5F, 7);
                    default -> face.texture("#mud").uvs(10.5F, 5.25F, 16, 7);
                }
            }).end();
            // Its rim: two side walls, and a lower wall at the front, so the eggs show over it from above.
            box(model, 4, 10, 10, 12, 12, 11.5F, "#mud");
            box(model, 4, 10, 11.5F, 5.5F, 13, 16, "#mud");
            box(model, 10.5F, 10, 11.5F, 12, 13, 16, "#mud");
            switch (shown) {
                case "eggs" -> {
                    // Four white eggs speckled red-brown, nestled in the lining.
                    patch(model, 5.9F, 10.5F, 12.2F, 7.4F, 11.6F, 14, "#birds", 0, 0, 4, 4);
                    patch(model, 8.3F, 10.5F, 11.9F, 9.8F, 11.6F, 13.7F, "#birds", 0, 0, 4, 4);
                    patch(model, 6.9F, 10.5F, 14.2F, 8.4F, 11.6F, 16, "#birds", 0, 0, 4, 4);
                    patch(model, 8.9F, 10.5F, 14.1F, 10.4F, 11.6F, 15.9F, "#birds", 0, 0, 4, 4);
                }
                case "chicks" -> {
                    // Three downy grey heads stretched up over the rim, their yellow gapes wide.
                    chick(model, 6.4F, 13);
                    chick(model, 8, 12.6F);
                    chick(model, 9.6F, 13.4F);
                }
                case "bird" -> {
                    // A swallow sitting low in the cup: her glossy blue back and crown, rusty face to the front, and the forks
                    // of her tail crossing up over the back of the rim.
                    patch(model, 6, 10, 12, 10, 12.5F, 15.5F, "#birds", 8, 0, 12, 4);
                    patch(model, 6.75F, 12, 11, 9.25F, 14, 12.75F, "#birds", 8, 0, 12, 4);
                    patch(model, 7, 12, 10.75F, 9, 13.25F, 11, "#birds", 12, 0, 16, 4);
                    patch(model, 7.75F, 12.5F, 10.25F, 8.25F, 13, 10.75F, "#birds", 12, 4, 16, 8);
                    patch(model, 6.75F, 12.5F, 15.5F, 7.5F, 13, 16, "#birds", 8, 0, 12, 4);
                    patch(model, 8.5F, 12.5F, 15.5F, 9.25F, 13, 16, "#birds", 8, 0, 12, 4);
                }
                default -> {
                }
            }
            return model;
        }

        private static void chick(BlockModelBuilder model, float x, float z) {
            patch(model, x - 0.8F, 10, z - 0.8F, x + 0.8F, 14, z + 0.8F, "#birds", 0, 4, 4, 8);
            patch(model, x - 0.6F, 13, z - 1.5F, x + 0.6F, 13.75F, z - 0.8F, "#birds", 4, 4, 8, 8);
        }
    }
}
