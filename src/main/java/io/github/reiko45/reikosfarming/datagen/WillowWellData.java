package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.basketry.EggBasketBlock;
import io.github.reiko45.reikosfarming.basketry.WickerHamperBlock;
import io.github.reiko45.reikosfarming.basketry.WillowStoolBlock;
import io.github.reiko45.reikosfarming.coop.ChickenCoop;
import io.github.reiko45.reikosfarming.duck.Ducks;
import io.github.reiko45.reikosfarming.quail.Quails;
import io.github.reiko45.reikosfarming.well.HandPumpBlock;
import io.github.reiko45.reikosfarming.well.WaterTroughBlock;
import io.github.reiko45.reikosfarming.well.Wells;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for willow and basketry (willow stools, withies, the Wicker Basket, Wicker Hamper, Wicker Chair and
 * Egg Basket) and for wells (Well Pipe, the Hand Pump, the Windpump and its tower, and the Water Trough). Kept apart from the
 * providers so they stay readable; they call {@link #recipes}, {@link #blocks}, {@link #items} and {@link #models}. (It's a
 * recipe provider only to share its helpers; it's never run on its own.)
 */
final class WillowWellData extends RecipeProvider {
    private WillowWellData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        Item withy = Basketry.WILLOW_WITHY.get();
        // An open basket, a lidded hamper, a little egg basket lined with straw, and an armchair, all woven of withies.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Basketry.WICKER_BASKET_ITEM.get())
                .pattern("W W")
                .pattern("W W")
                .pattern("WWW")
                .define('W', withy)
                .unlockedBy("has_willow_withy", has(withy))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Basketry.WICKER_HAMPER_ITEM.get())
                .pattern("WWW")
                .pattern("W W")
                .pattern("WWW")
                .define('W', withy)
                .unlockedBy("has_willow_withy", has(withy))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Basketry.EGG_BASKET_ITEM.get())
                .pattern("W W")
                .pattern("WHW")
                .define('W', withy)
                .define('H', Items.WHEAT)
                .unlockedBy("has_willow_withy", has(withy))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Basketry.WICKER_CHAIR_ITEM.get())
                .pattern("W  ")
                .pattern("WWW")
                .pattern("W W")
                .define('W', withy)
                .unlockedBy("has_willow_withy", has(withy))
                .save(output);

        // Iron pipe by the dozen, a cast iron pump with a bucket of a barrel and a stick of a handle, a lattice of iron bars, a
        // wheel on a shaft for the windpump's head, and a stone trough.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wells.WELL_PIPE_ITEM.get(), 12)
                .pattern("I")
                .pattern("I")
                .pattern("I")
                .define('I', Tags.Items.INGOTS_IRON)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wells.HAND_PUMP_ITEM.get())
                .pattern("SII")
                .pattern(" B ")
                .pattern(" I ")
                .define('S', Tags.Items.RODS_WOODEN)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.BUCKET)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wells.WINDPUMP_TOWER_ITEM.get(), 4)
                .pattern("B B")
                .pattern(" B ")
                .pattern("B B")
                .define('B', Items.IRON_BARS)
                .unlockedBy("has_hand_pump", has(Wells.HAND_PUMP_ITEM.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wells.WINDPUMP_ITEM.get())
                .pattern(" I ")
                .pattern("ISI")
                .pattern(" I ")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_hand_pump", has(Wells.HAND_PUMP_ITEM.get()))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Wells.WATER_TROUGH_ITEM.get())
                .pattern("S S")
                .pattern("SSS")
                .define('S', Items.SMOOTH_STONE_SLAB)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Basketry.WILLOW_STOOL.get(), Basketry.WICKER_BASKET.get(),
                Basketry.WICKER_HAMPER.get(), Basketry.WICKER_CHAIR.get(), Basketry.EGG_BASKET.get());
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Wells.WELL_PIPE.get(), Wells.HAND_PUMP.get(), Wells.WINDPUMP_TOWER.get(),
                Wells.WINDPUMP.get(), Wells.WATER_TROUGH.get());
        // Where birds lay: an Egg Basket gathers from these in one go.
        tag.apply(Basketry.EGG_NESTS).add(ChickenCoop.NESTING_BOX.get(), Ducks.DUCK_HOUSE.get(), Quails.QUAIL_CAGE.get());
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Every egg goes off in time, and an Egg Basket holds and keeps any of them.
        tag.apply(Basketry.EGGS_GO_OFF).addTag(Tags.Items.EGGS);
        tag.apply(Basketry.EGGS_NEVER_GO_OFF);
        tag.apply(Basketry.EGG_BASKET_EGGS).addTag(Tags.Items.EGGS);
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
            for (Item item : List.of(Basketry.WILLOW_CUTTING.get(), Basketry.WILLOW_WITHY.get(), Basketry.ROTTEN_EGG.get())) {
                provider.itemModels().basicItem(item);
            }
            willowStool();
            wickerBasket();
            wickerHamper();
            wickerChair();
            eggBasket();
            wellPipe();
            handPump();
            windpumpTower();
            windpump();
            waterTrough();
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        }

        private BlockModelBuilder wicker(String name) {
            return model(name)
                    .texture("particle", provider.modLoc("block/wicker"))
                    .texture("wicker", provider.modLoc("block/wicker"))
                    .texture("rim", provider.modLoc("block/wicker_rim"));
        }

        /**
         * A willow stool: a low stump of bark with its cut top, and once it shoots again, a cross of withies growing out of it
         * (three stages, the last ready to cut).
         */
        private void willowStool() {
            ModelFile[] models = new ModelFile[WillowStoolBlock.GROWN + 1];
            for (int growth = 0; growth <= WillowStoolBlock.GROWN; growth++) {
                BlockModelBuilder stool = model("willow_stool_stage" + growth)
                        .renderType("cutout")
                        .ao(false)
                        .texture("particle", provider.modLoc("block/willow_bark"))
                        .texture("bark", provider.modLoc("block/willow_bark"))
                        .texture("top", provider.modLoc("block/willow_stump_top"));
                stool.element().from(4, 0, 4).to(12, 3, 12).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#top").uvs(4, 4, 12, 12);
                        case DOWN -> face.texture("#top").uvs(4, 4, 12, 12).cullface(Direction.DOWN);
                        default -> face.texture("#bark").uvs(4, 13, 12, 16);
                    }
                }).end();
                if (growth > 0) {
                    stool.texture("shoots", provider.modLoc("block/willow_shoots_stage" + growth));
                    stool.element().from(0.8F, 2, 8).to(15.2F, 18, 8)
                            .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).rescale(true).end()
                            .face(Direction.NORTH).texture("#shoots").uvs(0, 0, 16, 16).end()
                            .face(Direction.SOUTH).texture("#shoots").uvs(0, 0, 16, 16).end()
                            .end();
                    stool.element().from(8, 2, 0.8F).to(8, 18, 15.2F)
                            .rotation().origin(8, 8, 8).axis(Direction.Axis.Y).angle(45).rescale(true).end()
                            .face(Direction.WEST).texture("#shoots").uvs(0, 0, 16, 16).end()
                            .face(Direction.EAST).texture("#shoots").uvs(0, 0, 16, 16).end()
                            .end();
                }
                models[growth] = stool;
            }
            provider.getVariantBuilder(Basketry.WILLOW_STOOL.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(WillowStoolBlock.GROWTH)]).build());
        }

        /** An open wicker basket with a handle across it; what's in it is drawn by its renderer. Facing north. */
        private void wickerBasket() {
            BlockModelBuilder basket = wicker("wicker_basket");
            box(basket, 2, 0, 2, 14, 1, 14, "#wicker", "#wicker");
            walls(basket, 2, 2, 14, 14, 1, 8);
            handle(basket, 2, 14, 8, 14);
            provider.horizontalBlock(Basketry.WICKER_BASKET.get(), basket);
            provider.simpleBlockItem(Basketry.WICKER_BASKET.get(), basket);
        }

        /** A tall lidded hamper. Shut, the lid sits on top; open, it leans back on its hinge. Facing north. */
        private void wickerHamper() {
            ModelFile shut = hamperModel(false);
            ModelFile open = hamperModel(true);
            provider.horizontalBlock(Basketry.WICKER_HAMPER.get(), state -> state.getValue(WickerHamperBlock.OPEN) ? open : shut);
            provider.simpleBlockItem(Basketry.WICKER_HAMPER.get(), shut);
        }

        private ModelFile hamperModel(boolean open) {
            BlockModelBuilder hamper = wicker(open ? "wicker_hamper_open" : "wicker_hamper");
            box(hamper, 1, 0, 1, 15, 1, 15, "#wicker", "#wicker");
            walls(hamper, 1, 1, 15, 15, 1, 12);
            if (open) {
                // The lid stands up behind, tipped back a little on its hinge.
                hamper.element().from(0.5F, 12, 15).to(15.5F, 27, 17)
                        .rotation().origin(8, 12, 15).axis(Direction.Axis.X).angle(22.5F).end()
                        .allFaces((side, face) -> {
                            switch (side) {
                                case NORTH, SOUTH -> face.texture("#wicker").uvs(0.5F, 1, 15.5F, 16);
                                case EAST, WEST -> face.texture("#rim").uvs(0, 1, 2, 16);
                                default -> face.texture("#rim").uvs(0.5F, 0, 15.5F, 2);
                            }
                        }).end();
            } else {
                hamper.element().from(0.5F, 12, 0.5F).to(15.5F, 14, 15.5F).allFaces((side, face) -> {
                    switch (side) {
                        case UP, DOWN -> face.texture("#wicker").uvs(0.5F, 0.5F, 15.5F, 15.5F);
                        default -> face.texture("#rim").uvs(0.5F, 2, 15.5F, 4);
                    }
                }).end();
                // A peg to fasten it by, on the front.
                box(hamper, 7, 9, 0.5F, 9, 12, 1, "#rim", "#rim");
            }
            return hamper;
        }

        /** A wicker armchair: a woven box of a seat, arms each side and a tall back. Facing north. */
        private void wickerChair() {
            BlockModelBuilder chair = wicker("wicker_chair");
            box(chair, 2, 0, 2, 14, 7, 14, "#wicker", "#rim");
            box(chair, 2, 7, 12, 14, 16, 14, "#wicker", "#rim");
            box(chair, 2, 7, 2, 4, 10, 12, "#wicker", "#rim");
            box(chair, 12, 7, 2, 14, 10, 12, "#wicker", "#rim");
            provider.horizontalBlock(Basketry.WICKER_CHAIR.get(), chair);
            provider.simpleBlockItem(Basketry.WICKER_CHAIR.get(), chair);
        }

        /** A small round-handled basket on a bed of straw, with up to four eggs in it, white and brown. Facing north. */
        private void eggBasket() {
            float[][] spots = {{5, 5}, {8.5F, 5.5F}, {5.5F, 9}, {9, 8.5F}};
            ModelFile[] models = new ModelFile[EggBasketBlock.MAX_EGGS + 1];
            for (int eggs = 0; eggs <= EggBasketBlock.MAX_EGGS; eggs++) {
                BlockModelBuilder basket = wicker(eggs == 0 ? "egg_basket" : "egg_basket_eggs" + eggs)
                        .texture("straw", provider.modLoc("block/egg_basket_straw"))
                        .texture("white", provider.modLoc("block/egg_shell_white"))
                        .texture("brown", provider.modLoc("block/egg_shell_brown"));
                box(basket, 3, 0, 3, 13, 1, 13, "#wicker", "#wicker");
                box(basket, 4, 1, 4, 12, 2, 12, "#straw", "#straw");
                walls(basket, 3, 3, 13, 13, 1, 5);
                handle(basket, 3, 13, 5, 11);
                for (int egg = 0; egg < eggs; egg++) {
                    float x = spots[egg][0];
                    float z = spots[egg][1];
                    String shell = egg % 2 == 0 ? "#white" : "#brown";
                    box(basket, x, 2, z, x + 2.5F, 5, z + 2.5F, shell, shell);
                    box(basket, x + 0.5F, 5, z + 0.5F, x + 2, 5.5F, z + 2, shell, shell);
                }
                models[eggs] = basket;
            }
            provider.getVariantBuilder(Basketry.EGG_BASKET.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(EggBasketBlock.EGGS)])
                    .rotationY(((int) state.getValue(EggBasketBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(Basketry.EGG_BASKET.get(), models[0]);
        }

        /** Four woven walls of a basket from {@code (x1, z1)} to {@code (x2, z2)}, one pixel thick, wrapped round the top. */
        private static void walls(BlockModelBuilder model, float x1, float z1, float x2, float z2, float y1, float y2) {
            box(model, x1, y1, z1, x2, y2, z1 + 1, "#wicker", "#rim");
            box(model, x1, y1, z2 - 1, x2, y2, z2, "#wicker", "#rim");
            box(model, x1, y1, z1 + 1, x1 + 1, y2, z2 - 1, "#wicker", "#rim");
            box(model, x2 - 1, y1, z1 + 1, x2, y2, z2 - 1, "#wicker", "#rim");
        }

        /** A bent withy handle across the basket from west to east, up from {@code base} to {@code top}. */
        private static void handle(BlockModelBuilder model, float x1, float x2, float base, float top) {
            box(model, x1, base, 7.5F, x1 + 1, top, 8.5F, "#rim", "#rim");
            box(model, x2 - 1, base, 7.5F, x2, top, 8.5F, "#rim", "#rim");
            box(model, x1 + 1, top - 1, 7.5F, x2 - 1, top, 8.5F, "#rim", "#rim");
        }

        /** An iron pipe down the middle of the block, with a collar where one length screws into the next. */
        private void wellPipe() {
            BlockModelBuilder pipe = model("well_pipe")
                    .texture("particle", provider.modLoc("block/well_pipe"))
                    .texture("pipe", provider.modLoc("block/well_pipe"));
            box(pipe, 5, 0, 5, 11, 16, 11, "#pipe", "#pipe");
            box(pipe, 4, 13, 4, 12, 16, 12, "#pipe", "#pipe");
            provider.simpleBlock(Wells.WELL_PIPE.get(), pipe);
            provider.simpleBlockItem(Wells.WELL_PIPE.get(), pipe);
        }

        /**
         * A green cast iron pump on a foot plate, its spout to the front (north) and its long iron handle out the back: raised,
         * or pushed down mid-stroke.
         */
        private void handPump() {
            ModelFile up = pumpModel(false);
            ModelFile down = pumpModel(true);
            provider.horizontalBlock(Wells.HAND_PUMP.get(), state -> state.getValue(HandPumpBlock.PUMPING) ? down : up);
            provider.simpleBlockItem(Wells.HAND_PUMP.get(), up);
        }

        private ModelFile pumpModel(boolean pumping) {
            BlockModelBuilder pump = model(pumping ? "hand_pump_pumping" : "hand_pump")
                    .texture("particle", provider.modLoc("block/hand_pump"))
                    .texture("body", provider.modLoc("block/hand_pump"))
                    .texture("iron", provider.modLoc("block/well_pipe"));
            box(pump, 3, 0, 3, 13, 2, 13, "#body", "#body");
            box(pump, 5, 2, 5, 11, 14, 11, "#body", "#body");
            box(pump, 4.5F, 14, 4.5F, 11.5F, 15, 11.5F, "#body", "#body");
            // The spout, turned down at its mouth.
            box(pump, 7, 9, 1, 9, 11, 5, "#body", "#body");
            box(pump, 7, 7.5F, 1, 9, 9, 3, "#body", "#body");
            // The bracket the handle hangs from, and the handle.
            box(pump, 7.5F, 13, 11, 8.5F, 16, 12, "#iron", "#iron");
            pump.element().from(7.5F, 14.5F, 11).to(8.5F, 15.5F, 22)
                    .rotation().origin(8, 15, 11.5F).axis(Direction.Axis.X).angle(pumping ? 22.5F : -22.5F).end()
                    .allFaces((side, face) -> {
                        switch (side) {
                            case NORTH, SOUTH -> face.texture("#iron").uvs(7.5F, 0.5F, 8.5F, 1.5F);
                            default -> face.texture("#iron").uvs(2, 7, 13, 8);
                        }
                    }).end();
            return pump;
        }

        /**
         * A galvanized steel lattice: four corner legs, a cross brace on each face and the pump rod up the middle. Towers stack,
         * with the Windpump on top.
         */
        private void windpumpTower() {
            BlockModelBuilder tower = model("windpump_tower")
                    .texture("particle", provider.modLoc("block/windpump_steel"))
                    .texture("steel", provider.modLoc("block/windpump_steel"))
                    .texture("rod", provider.modLoc("block/well_pipe"));
            for (int[] corner : new int[][] {{1, 1}, {13, 1}, {1, 13}, {13, 13}}) {
                box(tower, corner[0], 0, corner[1], corner[0] + 2, 16, corner[1] + 2, "#steel", "#steel");
            }
            box(tower, 7.5F, 0, 7.5F, 8.5F, 16, 8.5F, "#rod", "#rod");
            for (Direction face : Direction.Plane.HORIZONTAL) {
                for (float angle : new float[] {45, -45}) {
                    brace(tower, face, angle);
                }
            }
            provider.simpleBlock(Wells.WINDPUMP_TOWER.get(), tower);
            provider.simpleBlockItem(Wells.WINDPUMP_TOWER.get(), tower);
        }

        /** One diagonal of the cross brace on the {@code face} side of the tower. */
        private static void brace(BlockModelBuilder tower, Direction face, float angle) {
            boolean alongX = face.getAxis() == Direction.Axis.Z;
            float depth = switch (face) {
                case NORTH, WEST -> 1.5F;
                default -> 13.5F;
            };
            var element = alongX
                    ? tower.element().from(-0.5F, 7.5F, depth).to(16.5F, 8.5F, depth + 1)
                    : tower.element().from(depth, 7.5F, -0.5F).to(depth + 1, 8.5F, 16.5F);
            element.rotation().origin(alongX ? 8 : depth + 0.5F, 8, alongX ? depth + 0.5F : 8)
                    .axis(alongX ? Direction.Axis.Z : Direction.Axis.X).angle(angle).end()
                    .allFaces((side, f) -> f.texture("#steel").uvs(0, 7.5F, 16, 8.5F));
        }

        /**
         * The windpump's head: a gearbox on a collar, the shaft out the front to the wheel's hub (the wheel is drawn and turned
         * by its renderer) and a tail vane out the back that keeps it in the wind. Facing north.
         */
        private void windpump() {
            BlockModelBuilder head = model("windpump")
                    .texture("particle", provider.modLoc("block/windpump_steel"))
                    .texture("steel", provider.modLoc("block/windpump_steel"))
                    .texture("iron", provider.modLoc("block/well_pipe"));
            box(head, 5, 0, 5, 11, 4, 11, "#steel", "#steel");
            box(head, 4, 4, 4, 12, 10, 12, "#iron", "#iron");
            // The shaft to the hub, which stands a pixel out in front of the block.
            head.element().from(7.5F, 6.5F, -1).to(8.5F, 7.5F, 4)
                    .allFaces((side, face) -> face.texture("#iron").uvs(0, 0, side.getAxis() == Direction.Axis.Z ? 1 : 5, 1)).end();
            // The tail: a boom out the back and the vane at its end.
            head.element().from(7.5F, 7, 12).to(8.5F, 8, 28)
                    .allFaces((side, face) -> face.texture("#steel").uvs(0, 0, side.getAxis() == Direction.Axis.Z ? 1 : 16, 1)).end();
            head.element().from(7.75F, 3, 20).to(8.25F, 13, 30).allFaces((side, face) -> {
                switch (side) {
                    case EAST, WEST -> face.texture("#steel").uvs(3, 3, 13, 13);
                    case NORTH, SOUTH -> face.texture("#steel").uvs(7.75F, 3, 8.25F, 13);
                    default -> face.texture("#steel").uvs(7.75F, 3, 8.25F, 13);
                }
            }).end();
            provider.horizontalBlock(Wells.WINDPUMP.get(), head);
            provider.simpleBlockItem(Wells.WINDPUMP.get(), head);
        }

        /**
         * A smooth stone trough, long along its axis, filled to its water level (tinted the biome's water colour, like a
         * cauldron). Drawn along x.
         */
        private void waterTrough() {
            ModelFile[] models = new ModelFile[WaterTroughBlock.MAX_LEVEL + 1];
            for (int level = 0; level <= WaterTroughBlock.MAX_LEVEL; level++) {
                BlockModelBuilder trough = model(level == 0 ? "water_trough" : "water_trough_level" + level)
                        .renderType("translucent")
                        .texture("particle", provider.mcLoc("block/smooth_stone"))
                        .texture("stone", provider.mcLoc("block/smooth_stone"))
                        .texture("water", provider.mcLoc("block/water_still"));
                box(trough, 0, 0, 1, 16, 1, 15, "#stone", "#stone");
                box(trough, 0, 1, 1, 16, 9, 2, "#stone", "#stone");
                box(trough, 0, 1, 14, 16, 9, 15, "#stone", "#stone");
                box(trough, 0, 1, 2, 1, 9, 14, "#stone", "#stone");
                box(trough, 15, 1, 2, 16, 9, 14, "#stone", "#stone");
                if (level > 0) {
                    float surface = 1 + level * 7 / (float) WaterTroughBlock.MAX_LEVEL;
                    trough.element().from(1, 1, 2).to(15, surface, 14)
                            .face(Direction.UP).texture("#water").uvs(1, 2, 15, 14).tintindex(0).end().end();
                }
                models[level] = trough;
            }
            provider.getVariantBuilder(Wells.WATER_TROUGH.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(WaterTroughBlock.LEVEL)])
                    .rotationY(state.getValue(WaterTroughBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                    .build());
            provider.simpleBlockItem(Wells.WATER_TROUGH.get(), models[0]);
        }

        /**
         * A box inside the block with each face cut from its texture where it lies, {@code sides} on the sides and {@code top} on
         * top and bottom.
         */
        private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String sides,
                String top) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                switch (side) {
                    case UP, DOWN -> face.texture(top).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(sides).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(sides).uvs(z1, 16 - y2, z2, 16 - y1);
                }
                if (side == Direction.DOWN && y1 == 0) {
                    face.cullface(Direction.DOWN);
                }
            }).end();
        }
    }
}
