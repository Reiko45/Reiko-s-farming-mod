package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.dairy.Dairy;
import io.github.reiko45.reikosfarming.fruit.GreenhouseFruits;
import io.github.reiko45.reikosfarming.hummingbird.Hummingbirds;
import io.github.reiko45.reikosfarming.hummingbird.NectarFeederBlock;
import io.github.reiko45.reikosfarming.mice.Mice;
import io.github.reiko45.reikosfarming.mole.Moles;
import io.github.reiko45.reikosfarming.peafowl.Peafowl;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.raptor.NestingPlatformBlock;
import io.github.reiko45.reikosfarming.raptor.Raptors;
import io.github.reiko45.reikosfarming.songbird.Songbirds;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.sunflower.Sunflowers;
import io.github.reiko45.reikosfarming.swallow.SwallowNestBlock.Brood;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.wildbee.WildBees;
import io.github.reiko45.reikosfarming.woodpecker.SuetFeederBlock;
import io.github.reiko45.reikosfarming.woodpecker.Woodpeckers;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for hawks and eagles (the Nesting Platform and their feathers), hummingbirds (the Nectar Feeder and
 * Nectar) and woodpeckers (the Suet Feeder and Suet Cakes). Kept apart from the providers so they stay readable; they call
 * {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities} and {@link #models}. (It's a recipe provider only to share
 * its helpers; it's never run on its own.)
 */
final class WildBirdData extends RecipeProvider {
    /** How much one recipe makes. */
    static final int NECTAR_PER_CRAFT = 4;
    static final int SUET_CAKES_PER_CRAFT = 2;
    static final int ARROWS_PER_RAPTOR_FEATHER = 8;

    /** HarvestCraft's crops with deep, trumpet or tube-shaped blossoms, made for a hummingbird's bill. */
    private static final String[] TRUMPET_CROPS = {"bean", "bellpepper", "cantaloupe", "chickpea", "chilipepper", "cucumber",
            "okra", "peas", "soybean", "sweetpotato", "wintersquash", "zucchini"};

    private WildBirdData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Nesting Platform: boards railed with sticks, on the top of a post.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Raptors.NESTING_PLATFORM_ITEM.get())
                .pattern("S S")
                .pattern("PPP")
                .pattern(" L ")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('P', ItemTags.PLANKS)
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output);
        // A hawk's or an eagle's feather is long and stiff: split, it fletches twice as many arrows as a chicken's.
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Items.ARROW, ARROWS_PER_RAPTOR_FEATHER)
                .pattern("F")
                .pattern("S")
                .pattern("R")
                .define('F', Items.FLINT)
                .define('S', Tags.Items.RODS_WOODEN)
                .define('R', Raptors.FEATHERS)
                .unlockedBy("has_raptor_feather", has(Raptors.FEATHERS))
                .save(output, "reikosfarming:arrow_from_raptor_feather");
        // A Nectar Feeder: a glass bottle on a red dish, hung from a string.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Hummingbirds.NECTAR_FEEDER_ITEM.get())
                .pattern(" S ")
                .pattern(" G ")
                .pattern("IRI")
                .define('S', Tags.Items.STRINGS)
                .define('G', Items.GLASS_BOTTLE)
                .define('I', Tags.Items.NUGGETS_IRON)
                .define('R', Tags.Items.DYES_RED)
                .unlockedBy("has_red_dye", has(Tags.Items.DYES_RED))
                .save(output);
        // Nectar: sugar stirred into water, bottled. (No dye in it: that's bad for them. The feeder is red enough.)
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Hummingbirds.NECTAR.get(), NECTAR_PER_CRAFT)
                .requires(Items.WATER_BUCKET)
                .requires(WildBees.BUMBLEBEE_FOOD)
                .requires(WildBees.BUMBLEBEE_FOOD)
                .requires(Items.GLASS_BOTTLE, NECTAR_PER_CRAFT)
                .unlockedBy("has_nectar_feeder", has(Hummingbirds.NECTAR_FEEDER_ITEM.get()))
                .unlockedBy("has_sugar", has(WildBees.BUMBLEBEE_FOOD))
                .save(output);
        // A Suet Feeder: a cage of iron bars on a board.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Woodpeckers.SUET_FEEDER_ITEM.get())
                .pattern("NBN")
                .pattern("NPN")
                .define('N', Tags.Items.NUGGETS_IRON)
                .define('B', Items.IRON_BARS)
                .define('P', ItemTags.PLANKS)
                .unlockedBy("has_iron_bars", has(Items.IRON_BARS))
                .save(output);
        // Suet Cakes: fat pressed round Bird Seed.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Woodpeckers.SUET_CAKE.get(), SUET_CAKES_PER_CRAFT)
                .requires(Woodpeckers.SUET_FAT)
                .requires(Songbirds.BIRD_SEED.get(), 2)
                .unlockedBy("has_bird_seed", has(Songbirds.BIRD_SEED.get()))
                .unlockedBy("has_suet_feeder", has(Woodpeckers.SUET_FEEDER_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Hawk and eagle feathers do for any feather, and look fine on a hat.
        tag.apply(Raptors.FEATHERS).add(Raptors.HAWK_FEATHER.get(), Raptors.EAGLE_FEATHER.get());
        tag.apply(Tags.Items.FEATHERS).addTag(Raptors.FEATHERS);
        tag.apply(Peafowl.PLUMES).addTag(Raptors.FEATHERS);
        // A hummingbird comes to look at anyone holding a flower or a bottle of nectar.
        tag.apply(Hummingbirds.LURES).add(Hummingbirds.NECTAR.get()).addTag(ItemTags.FLOWERS);
        // The fat in a Suet Cake: a fatty cut, butter or peanut butter.
        tag.apply(Woodpeckers.SUET_FAT).add(Items.BEEF, Items.MUTTON, Items.PORKCHOP, Dairy.BUTTER.get(), Peanuts.PEANUT_BUTTER.get())
                .addOptionalTag(ModTags.Items.BUTTER.location());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Raptors.NESTING_PLATFORM.get(), Woodpeckers.SUET_FEEDER.get());
        // The blossoms hummingbirds pollinate best: trumpets and tubes too deep for a bee (squash, melons, peppers and beans).
        var blossoms = tag.apply(Hummingbirds.BLOSSOMS);
        blossoms.add(Blocks.PUMPKIN_STEM, Blocks.MELON_STEM, SoyFoods.SOYBEAN_CROP.get(), Spreads.CHICKPEA_CROP.get());
        HotPeppers.cropBlocks().forEach(blossoms::add);
        for (String crop : TRUMPET_CROPS) {
            blossoms.addOptional(ResourceLocation.fromNamespaceAndPath("pamhc2crops", "pam" + crop + "crop"));
        }
        // What they sip at: any flower, crops in flower, and those blossoms.
        tag.apply(Hummingbirds.FLOWERS).addTag(BlockTags.FLOWERS).addTag(Hummingbirds.BLOSSOMS)
                .add(Sunflowers.SUNFLOWER_CROP.get(), Textiles.FLAX_CROP.get());
        // The fruit trees and bushes woodpeckers keep free of bugs.
        tag.apply(Woodpeckers.ORCHARD).addTag(WildBees.ORCHARD_BLOSSOMS).add(GreenhouseFruits.POTTED_BANANA_PLANT.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        tag.apply(Raptors.HAWK_PREY).add(Mice.ENTITY.get(), Moles.ENTITY.get());
        tag.apply(Raptors.EAGLE_PREY).addTag(Raptors.HAWK_PREY);
        // A blue jay screams at a hawk as it does at a cat.
        tag.apply(Songbirds.PREDATORS).add(Raptors.HAWK.get(), Raptors.EAGLE.get());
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
            nestingPlatform();
            nectarFeeder();
            suetFeeder();
            var items = provider.itemModels();
            for (var egg : List.of(Raptors.HAWK_SPAWN_EGG, Raptors.EAGLE_SPAWN_EGG, Hummingbirds.SPAWN_EGG, Woodpeckers.SPAWN_EGG)) {
                items.withExistingParent(egg.getId().getPath(), provider.modLoc("item/template_spawn_egg"));
            }
            for (var item : List.of(Raptors.HAWK_FEATHER, Raptors.EAGLE_FEATHER, Hummingbirds.NECTAR, Woodpeckers.SUET_CAKE)) {
                items.basicItem(item.get());
            }
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        /** A box with each face cut from its texture where it lies in the block. */
        private static ModelBuilder<BlockModelBuilder>.ElementBuilder box(BlockModelBuilder model, float x1, float y1, float z1, float x2,
                float y2, float z2, String texture) {
            return model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            });
        }

        // --- The Nesting Platform

        /**
         * A deck of four boards on two beams, and the nest on it: a bare deck, then a few sticks, then a low wall of them, then a
         * great deep bowl lined with grass and down. Eggs or chicks lie in the bowl.
         */
        private void nestingPlatform() {
            ModelFile[] bare = new ModelFile[4];
            for (int nest = 0; nest < 4; nest++) {
                bare[nest] = platformModel("nesting_platform_" + nest, nest, Brood.NONE);
            }
            ModelFile eggs = platformModel("nesting_platform_eggs", 3, Brood.EGGS);
            ModelFile chicks = platformModel("nesting_platform_chicks", 3, Brood.CHICKS);
            provider.getVariantBuilder(Raptors.NESTING_PLATFORM.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(switch (state.getValue(NestingPlatformBlock.BROOD)) {
                        case NONE -> bare[state.getValue(NestingPlatformBlock.NEST)];
                        case EGGS -> eggs;
                        case CHICKS -> chicks;
                    })
                    .build());
            provider.simpleBlockItem(Raptors.NESTING_PLATFORM.get(), bare[1]);
        }

        private ModelFile platformModel(String name, int nest, Brood brood) {
            BlockModelBuilder model = model(name)
                    .texture("particle", provider.mcLoc("block/spruce_planks"))
                    .texture("boards", provider.mcLoc("block/spruce_planks"))
                    .texture("beam", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("sticks", provider.modLoc("block/raptor_nest_sticks"))
                    .texture("lining", provider.modLoc("block/raptor_nest_lining"));
            int deck = NestingPlatformBlock.BOARDS;
            // Two beams under four boards, with gaps between them for the rain.
            box(model, 0, 0, 2, 16, deck - 1.5F, 4, "#beam").end();
            box(model, 0, 0, 12, 16, deck - 1.5F, 14, "#beam").end();
            for (int board = 0; board < 4; board++) {
                box(model, board * 4 + 0.25F, deck - 1.5F, 0, board * 4 + 3.75F, deck, 16, "#boards").end();
            }
            if (nest == 0) {
                return model;
            }
            float top = deck + nest * NestingPlatformBlock.NEST_STEP;
            // The wall of the nest: a ring of sticks, wider at the bottom, round a hollow that deepens as it's built.
            float floor = Math.max(deck + 0.5F, top - 2.5F);
            ring(model, 1.5F, deck, 3, Math.min(top, deck + 2), "#sticks");
            if (nest > 1) {
                ring(model, 1, deck + 1.5F, 2.75F, top - 1, "#sticks");
                ring(model, 1.75F, top - 1, 2, top, "#sticks");
            }
            box(model, 3, deck, 3, 13, floor, 13, nest == 1 ? "#sticks" : "#lining").end();
            // Loose ends poking out all round.
            float y = Math.min(top - 1, deck + 1.5F);
            stick(model, 0, y, 3, 9, Direction.Axis.Y, 22.5F);
            stick(model, 7, y + 0.4F, 12.5F, 9, Direction.Axis.Y, -22.5F);
            stick(model, 1, y + 0.6F, 11, 7, Direction.Axis.Z, 22.5F);
            if (nest > 1) {
                stick(model, 8, top - 1.4F, 2, 8, Direction.Axis.Z, 22.5F);
                stick(model, 0.5F, top - 0.8F, 13, 8, Direction.Axis.Y, 22.5F);
                stick(model, 7, top - 0.6F, 2.5F, 8.5F, Direction.Axis.Y, -22.5F);
            }
            switch (brood) {
                case EGGS -> {
                    egg(model, 6, floor, 6.5F);
                    egg(model, 8.75F, floor, 7.75F);
                }
                case CHICKS -> {
                    chick(model, 4.75F, floor, 6, Direction.NORTH);
                    chick(model, 8.5F, floor, 7.5F, Direction.SOUTH);
                }
                default -> {
                }
            }
            return model;
        }

        /** Four boxes round a square, its outside {@code inset} in from the block's edge and {@code thick} thick. */
        private static void ring(BlockModelBuilder model, float inset, float y1, float thick, float y2, String texture) {
            float far = 16 - inset;
            box(model, inset, y1, inset, far, y2, inset + thick, texture).end();
            box(model, inset, y1, far - thick, far, y2, far, texture).end();
            box(model, inset, y1, inset + thick, inset + thick, y2, far - thick, texture).end();
            box(model, far - thick, y1, inset + thick, far, y2, far - thick, texture).end();
        }

        private static void stick(BlockModelBuilder model, float x, float y, float z, float length, Direction.Axis axis, float angle) {
            model.element().from(x, y, z).to(x + length, y + 0.6F, z + 0.6F)
                    .rotation().origin(x + length / 2, y, z).axis(axis).angle(angle).end()
                    .allFaces((side, face) -> {
                        // One stick's worth of the texture, along its length.
                        if (side.getAxis() == Direction.Axis.X) {
                            face.texture("#sticks").uvs(0, 1, 1, 2);
                        } else {
                            face.texture("#sticks").uvs(0, 1, length, 2);
                        }
                    }).end();
        }

        private void egg(BlockModelBuilder model, float x, float y, float z) {
            model.texture("egg", provider.modLoc("block/raptor_egg"));
            box(model, x, y, z, x + 2, y + 1.75F, z + 1.75F, "#egg").end();
        }

        /** A ball of white down with a hooked little bill, looking {@code facing} (north or south). */
        private void chick(BlockModelBuilder model, float x, float y, float z, Direction facing) {
            boolean north = facing == Direction.NORTH;
            float head = north ? z + 0.25F : z + 0.75F;
            float bill = north ? head - 0.75F : head + 2.0F;
            model.texture("chick", provider.modLoc("block/raptor_chick"));
            model.element().from(x, y, z).to(x + 3, y + 2.5F, z + 3)
                    .allFaces((side, face) -> face.texture("#chick").uvs(0, 8, 6, 13)).end();
            model.element().from(x + 0.5F, y + 2.5F, head).to(x + 2.5F, y + 4.25F, head + 2)
                    .allFaces((side, face) -> face.texture("#chick").uvs(side == facing ? 0 : 4, 0, side == facing ? 4 : 8, 4)).end();
            model.element().from(x + 1.1F, y + 2.9F, bill).to(x + 1.9F, y + 3.6F, bill + 0.75F)
                    .allFaces((side, face) -> face.texture("#chick").uvs(8, 0, 10, 2)).end();
        }

        // --- The Nectar Feeder

        /**
         * A red dish with a yellow flower on each side for a bill to go in at, under an upended glass bottle, the nectar standing
         * in it a quarter higher for each bottle put in. Hung up, it's two sixteenths higher, on a wire from the block above.
         */
        private void nectarFeeder() {
            ModelFile[][] models = new ModelFile[2][5];
            for (int hanging = 0; hanging < 2; hanging++) {
                for (int nectar = 0; nectar < 5; nectar++) {
                    models[hanging][nectar] = nectarFeederModel(hanging == 1, nectar);
                }
            }
            provider.getVariantBuilder(Hummingbirds.NECTAR_FEEDER.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(NectarFeederBlock.HANGING) ? 1 : 0][state.getValue(NectarFeederBlock.NECTAR)])
                    .build());
            provider.simpleBlockItem(Hummingbirds.NECTAR_FEEDER.get(), models[0][3]);
        }

        private ModelFile nectarFeederModel(boolean hanging, int nectar) {
            float y = hanging ? NectarFeederBlock.HANG_LIFT : 0;
            BlockModelBuilder model = model("nectar_feeder" + (hanging ? "_hanging" : "") + "_" + nectar)
                    .renderType("minecraft:translucent")
                    .texture("particle", provider.modLoc("block/nectar_feeder_dish"))
                    .texture("dish", provider.modLoc("block/nectar_feeder_dish"))
                    .texture("flower", provider.modLoc("block/nectar_feeder_flower"))
                    .texture("glass", provider.modLoc("block/nectar_feeder_glass"))
                    .texture("nectar", provider.modLoc("block/nectar_feeder_nectar"))
                    .texture("wire", provider.modLoc("block/nectar_feeder_wire"));
            // The dish, rounded off at the corners, and its lid.
            box(model, 4, y, 4, 12, y + 1, 12, "#dish").end();
            box(model, 3, y + 1, 4, 13, y + 2.5F, 12, "#dish").end();
            box(model, 4, y + 1, 3, 12, y + 2.5F, 13, "#dish").end();
            box(model, 5, y + 2.5F, 5, 11, y + 3.25F, 11, "#dish").end();
            // A yellow flower on each side, its middle the hole they sip at.
            model.element().from(6, y + 0.5F, 2.75F).to(10, y + 2.75F, 3).allFaces((side, face) -> face.texture("#flower").uvs(0, 0, 8, 4.5F)).end();
            model.element().from(6, y + 0.5F, 13).to(10, y + 2.75F, 13.25F).allFaces((side, face) -> face.texture("#flower").uvs(0, 0, 8, 4.5F)).end();
            model.element().from(2.75F, y + 0.5F, 6).to(3, y + 2.75F, 10).allFaces((side, face) -> face.texture("#flower").uvs(0, 0, 8, 4.5F)).end();
            model.element().from(13, y + 0.5F, 6).to(13.25F, y + 2.75F, 10).allFaces((side, face) -> face.texture("#flower").uvs(0, 0, 8, 4.5F)).end();
            // The nectar, and the bottle round it (its glass clear but for the glints).
            if (nectar > 0) {
                box(model, 6, y + 3.25F, 6, 10, y + 3.25F + nectar * 1.75F, 10, "#nectar").end();
            }
            box(model, 5.5F, y + 3, 5.5F, 10.5F, y + 11, 10.5F, "#glass").end();
            box(model, 6.5F, y + 11, 6.5F, 9.5F, y + 12, 9.5F, "#dish").end();
            if (hanging) {
                // The wire it hangs by.
                box(model, 7.75F, y + 12, 7.75F, 8.25F, 16, 8.25F, "#wire").end();
            }
            return model;
        }

        // --- The Suet Feeder

        /** A wire cage on a board against a log or a post, facing north, with up to four cakes of suet in it, two over two. */
        private void suetFeeder() {
            ModelFile[] models = new ModelFile[5];
            for (int suet = 0; suet < 5; suet++) {
                BlockModelBuilder model = model("suet_feeder_" + suet)
                        .renderType("minecraft:cutout")
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("board", provider.mcLoc("block/spruce_planks"))
                        .texture("cage", provider.modLoc("block/suet_feeder_cage"))
                        .texture("suet", provider.modLoc("block/suet_cake"));
                float front = 16 - SuetFeederBlock.DEPTH;
                // The board it's fixed to, with a little roof and a sill.
                box(model, 3, 2, 15, 13, 13, 16, "#board").end();
                box(model, 3, 12, front, 13, 13, 15, "#board").end();
                box(model, 3, 2, front + 1, 13, 3, 15, "#board").end();
                // The cage: wire mesh in front and at the sides.
                model.element().from(3.5F, 3, front + 0.75F).to(12.5F, 12, front + 0.75F)
                        .face(Direction.NORTH).texture("#cage").uvs(0, 0, 9, 9).end()
                        .face(Direction.SOUTH).texture("#cage").uvs(0, 0, 9, 9).end().end();
                for (float x : new float[] {3.5F, 12.5F}) {
                    model.element().from(x, 3, front + 0.75F).to(x, 12, 15)
                            .face(Direction.WEST).texture("#cage").uvs(0, 0, 3.25F, 9).end()
                            .face(Direction.EAST).texture("#cage").uvs(0, 0, 3.25F, 9).end().end();
                }
                for (int cake = 0; cake < suet; cake++) {
                    float x = cake % 2 == 0 ? 4 : 8.25F;
                    float y = cake < 2 ? 3 : 7.5F;
                    box(model, x, y, front + 1.25F, x + 3.75F, y + 4, 14.5F, "#suet").end();
                }
                models[suet] = model;
            }
            provider.getVariantBuilder(Woodpeckers.SUET_FEEDER.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(SuetFeederBlock.SUET)])
                    .rotationY(((int) state.getValue(SuetFeederBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(Woodpeckers.SUET_FEEDER.get(), models[4]);
        }
    }
}
