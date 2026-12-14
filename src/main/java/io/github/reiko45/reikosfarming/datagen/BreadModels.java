package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.breadbox.BreadBoxBlock;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.hearth.HearthOvenBlock;
import io.github.reiko45.reikosfarming.hearth.HeatLevel;
import io.github.reiko45.reikosfarming.hearth.PizzaBlock;
import io.github.reiko45.reikosfarming.pantry.Pantry;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;

/**
 * Block and item models for the Stone Hearth Oven, its pizzas and loaves, and the Bread Boxes. Kept apart from
 * {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class BreadModels {
    private final BlockStateProvider provider;

    private BreadModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        BreadModels models = new BreadModels(provider);
        models.hearthOven();
        models.pizzas();
        models.breadBoxes();
        models.items();
    }

    private BlockModelBuilder model(String name) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
    }

    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture)).end();
    }

    private static int yRotation(Direction facing) {
        return ((int) facing.toYRot() + 180) % 360;
    }

    // --- The Stone Hearth Oven

    /**
     * A dome of mud brick on a cobblestone base, facing north: a smooth stone hearth floor that runs out in front as a landing, a
     * stone-brick arch round the mouth, a brick hood and flue over it, and a hollow inside where the fire burns at the back and
     * the bread lies on the floor (drawn by HearthOvenRenderer). The fuel stacked at the back, the fire and the glowing coals are
     * parts of their own, shown by the block's state.
     */
    private void hearthOven() {
        BlockModelBuilder oven = model("stone_hearth_oven")
                .texture("particle", provider.mcLoc("block/mud_bricks"))
                .texture("base", provider.mcLoc("block/cobblestone"))
                .texture("floor", provider.mcLoc("block/smooth_stone"))
                .texture("floor_side", provider.mcLoc("block/smooth_stone_slab_side"))
                .texture("dome", provider.mcLoc("block/mud_bricks"))
                .texture("arch", provider.mcLoc("block/stone_bricks"))
                .texture("flue", provider.mcLoc("block/bricks"));
        oven.element().from(0, 0, 0).to(16, 4, 16).allFaces((side, face) -> {
            face.texture("#base");
            if (side != Direction.UP) {
                face.cullface(side);
            }
        }).end();
        oven.element().from(0, 4, 0).to(16, 5, 16).allFaces((side, face) -> {
            face.texture(side.getAxis().isVertical() ? "#floor" : "#floor_side");
            if (side.getAxis().isHorizontal()) {
                face.cullface(side);
            }
        }).end();
        // The walls round the hearth: the sides and the back.
        box(oven, 1, 5, 3, 2.5F, 11, 15, "#dome");
        box(oven, 13.5F, 5, 3, 15, 11, 15, "#dome");
        box(oven, 2.5F, 5, 13.5F, 13.5F, 11, 15, "#dome");
        // The stone arch round the mouth.
        box(oven, 2.5F, 5, 3, 4, 11, 5, "#arch");
        box(oven, 12, 5, 3, 13.5F, 11, 5, "#arch");
        box(oven, 4, 9.5F, 3, 12, 11, 5, "#arch");
        box(oven, 4, 8.5F, 3, 5, 9.5F, 5, "#arch");
        box(oven, 11, 8.5F, 3, 12, 9.5F, 5, "#arch");
        // The dome, stepping in as it rises.
        box(oven, 1.5F, 11, 3, 14.5F, 12, 14.5F, "#dome");
        box(oven, 2.5F, 12, 4, 13.5F, 13, 14, "#dome");
        box(oven, 4, 13, 5.5F, 12, 14, 13, "#dome");
        box(oven, 6, 14, 7.5F, 10, 15, 11, "#dome");
        // A brick hood over the mouth, and the flue rising from it above the block, its faces given their part of the texture.
        box(oven, 5, 10.5F, 1.5F, 11, 11.5F, 4.5F, "#flue");
        oven.element().from(6.5F, 11.5F, 2).to(9.5F, 17.5F, 4.5F)
                .allFaces((side, face) -> face.texture("#flue").uvs(4, side.getAxis().isVertical() ? 4 : 2, 7,
                        side.getAxis().isVertical() ? 6.5F : 8))
                .end();
        provider.simpleBlockItem(Hearth.HEARTH_OVEN.get(), oven);

        // Spare logs stacked at the back right.
        BlockModelBuilder fuel = model("stone_hearth_oven_fuel").texture("particle", provider.mcLoc("block/oak_log"))
                .texture("log", provider.mcLoc("block/oak_log"));
        box(fuel, 9, 5, 12, 13, 6.25F, 13.25F, "#log");
        box(fuel, 9.5F, 6.25F, 12.1F, 12.5F, 7.5F, 13.35F, "#log");
        // The fire at the back left: burning logs and two crossed sheets of flame.
        BlockModelBuilder fire = model("stone_hearth_oven_fire").renderType("cutout")
                .texture("particle", provider.mcLoc("block/campfire_log_lit"))
                .texture("log", provider.mcLoc("block/campfire_log_lit"))
                .texture("fire", provider.mcLoc("block/fire_0"));
        box(fire, 3.5F, 5, 12, 8, 6.25F, 13.25F, "#log");
        box(fire, 4.5F, 5, 10.25F, 5.75F, 6.25F, 13.25F, "#log");
        fire.element().from(3.75F, 5.5F, 12).to(7.75F, 10, 12)
                .rotation().angle(45).axis(Direction.Axis.Y).origin(5.75F, 5.5F, 12).end()
                .face(Direction.NORTH).texture("#fire").end()
                .face(Direction.SOUTH).texture("#fire").end()
                .end();
        fire.element().from(5.75F, 5.5F, 10).to(5.75F, 10, 14)
                .rotation().angle(45).axis(Direction.Axis.Y).origin(5.75F, 5.5F, 12).end()
                .face(Direction.WEST).texture("#fire").end()
                .face(Direction.EAST).texture("#fire").end()
                .end();
        // A bed of glowing coals, once the oven is hot.
        BlockModelBuilder coals = model("stone_hearth_oven_coals").texture("particle", provider.mcLoc("block/magma"))
                .texture("coals", provider.mcLoc("block/magma"));
        coals.element().from(3, 5, 10.75F).to(9, 5.15F, 13.4F).face(Direction.UP).texture("#coals").end().end();

        MultiPartBlockStateBuilder states = provider.getMultipartBuilder(Hearth.HEARTH_OVEN.get());
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            int rotation = yRotation(facing);
            states.part().modelFile(oven).rotationY(rotation).addModel().condition(HearthOvenBlock.FACING, facing).end();
            states.part().modelFile(fuel).rotationY(rotation).addModel().condition(HearthOvenBlock.FACING, facing)
                    .condition(HearthOvenBlock.FUELED, true).end();
            states.part().modelFile(fire).rotationY(rotation).addModel().condition(HearthOvenBlock.FACING, facing)
                    .condition(HearthOvenBlock.LIT, true).end();
            states.part().modelFile(coals).rotationY(rotation).addModel().condition(HearthOvenBlock.FACING, facing)
                    .condition(HearthOvenBlock.HEAT, HeatLevel.HOT.ordinal(), HeatLevel.SEARING.ordinal()).end();
        }
    }

    // --- Pizzas

    /** One quarter of a pizza, the north-west one: three boxes, two pixels thick, stepping round to make it round. */
    private static final float[][] QUARTER = {{1, 4, 8, 8}, {2, 2, 8, 4}, {4, 1, 8, 2}};

    /**
     * A pizza sits flat like a cake, round from three steps a quarter, in four slices that go one by one: north-west, north-east,
     * south-east, then south-west. Four templates (one for each number eaten) take each pizza's top, with its crust round the side
     * and its cheese and dough where it's been cut.
     */
    private void pizzas() {
        ModelFile[] templates = new ModelFile[PizzaBlock.SLICES];
        for (int bites = 0; bites < PizzaBlock.SLICES; bites++) {
            BlockModelBuilder template = provider.models().getBuilder("pizza_slices" + (PizzaBlock.SLICES - bites))
                    .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                    .renderType("cutout")
                    .texture("particle", "#top");
            for (int quarter = bites; quarter < PizzaBlock.SLICES; quarter++) {
                for (float[] step : QUARTER) {
                    float[] turned = turnQuarter(step, quarter);
                    pizzaBox(template, turned[0], turned[1], turned[2], turned[3]);
                }
            }
            templates[bites] = template;
        }
        for (Hearth.Pizza pizza : Hearth.Pizza.values()) {
            ModelFile[] models = new ModelFile[templates.length];
            for (int bites = 0; bites < templates.length; bites++) {
                models[bites] = provider.models().getBuilder(pizza.id() + "_pizza_slices" + (PizzaBlock.SLICES - bites))
                        .parent(templates[bites])
                        .texture("top", provider.modLoc("block/" + pizza.id() + "_pizza_top"))
                        .texture("side", provider.modLoc("block/pizza_crust"))
                        .texture("bottom", provider.modLoc("block/pizza_bottom"))
                        .texture("inside", provider.modLoc("block/pizza_inside"));
            }
            provider.getVariantBuilder(pizza.block().get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(PizzaBlock.BITES)])
                    .build());
        }
    }

    /** {@code step} of the north-west quarter ({x1, z1, x2, z2}), turned round to {@code quarter} (0 to 3, clockwise from north-west). */
    private static float[] turnQuarter(float[] step, int quarter) {
        float x1 = step[0];
        float z1 = step[1];
        float x2 = step[2];
        float z2 = step[3];
        return switch (quarter) {
            case 1 -> new float[] {16 - x2, z1, 16 - x1, z2};
            case 2 -> new float[] {16 - x2, 16 - z2, 16 - x1, 16 - z1};
            case 3 -> new float[] {x1, 16 - z2, x2, 16 - z1};
            default -> new float[] {x1, z1, x2, z2};
        };
    }

    /** A box of pizza two pixels thick: the top and bottom from the pizza, crust round the outside, and cut faces at the middle. */
    private static void pizzaBox(BlockModelBuilder model, float x1, float z1, float x2, float z2) {
        model.element().from(x1, 0, z1).to(x2, 2, z2).allFaces((side, face) -> {
            switch (side) {
                case UP -> face.texture("#top");
                case DOWN -> face.texture("#bottom").cullface(Direction.DOWN);
                default -> {
                    // Faces on the middle lines are where a slice was cut away; the rest is crust.
                    boolean cut = switch (side) {
                        case EAST -> x2 == 8;
                        case WEST -> x1 == 8;
                        case SOUTH -> z2 == 8;
                        default -> z1 == 8;
                    };
                    face.texture(cut ? "#inside" : "#side").uvs(0, 0, Math.abs(side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1), 2);
                }
            }
        }).end();
    }

    // --- Bread Boxes

    /**
     * A Bread Box of each wood: a plank box with a stripped-log base and a curved roll-top lid of log slats that slides back into
     * it, with a little knob at the front. Opened, the lid is rolled up at the back and the inside shows.
     */
    private void breadBoxes() {
        ModelFile closed = breadBoxTemplate(false);
        ModelFile open = breadBoxTemplate(true);
        for (Pantry.Wood wood : Pantry.Wood.values()) {
            Block block = BreadBoxes.BOXES.get(wood.ordinal()).get();
            String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
            ModelFile closedModel = provider.models().getBuilder(name).parent(closed)
                    .texture("planks", wood.planks().withPrefix("block/"))
                    .texture("frame", wood.frameTexture())
                    .texture("particle", wood.planks().withPrefix("block/"));
            ModelFile openModel = provider.models().getBuilder(name + "_open").parent(open)
                    .texture("planks", wood.planks().withPrefix("block/"))
                    .texture("frame", wood.frameTexture())
                    .texture("particle", wood.planks().withPrefix("block/"));
            provider.getVariantBuilder(block).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(state.getValue(BreadBoxBlock.OPEN) ? openModel : closedModel)
                    .rotationY(yRotation(state.getValue(BreadBoxBlock.FACING)))
                    .build());
            provider.simpleBlockItem(block, closedModel);
        }
    }

    private ModelFile breadBoxTemplate(boolean open) {
        BlockModelBuilder box = provider.models().getBuilder(open ? "bread_box_open_template" : "bread_box_template")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
        // The base, the floor inside, the front panel and the back.
        box(box, 1, 0, 3, 15, 1, 13, "#frame");
        box(box, 2, 1, 3, 14, 4, 4, "#planks");
        box(box, 2, 1, 12, 14, 10, 13, "#planks");
        // The sides, curving down to the front with the lid.
        float[][] sideSteps = {{1, 6, 3}, {6, 7.5F, 4}, {7.5F, 8.75F, 5}, {8.75F, 9.5F, 7}, {9.5F, 10, 9}};
        for (float[] step : sideSteps) {
            box(box, 1, step[0], step[2], 2, step[1], 13, "#planks");
            box(box, 14, step[0], step[2], 15, step[1], 13, "#planks");
        }
        if (open) {
            // The lid rolled up into the back, and the bread board inside.
            box(box, 2, 8.75F, 8.5F, 14, 10, 12, "#frame");
            box(box, 2, 7.5F, 10.5F, 14, 8.75F, 12, "#frame");
        } else {
            // The lid's slats, curving from the front panel up and back to the top.
            box(box, 2, 4, 3.5F, 14, 6, 4.5F, "#frame");
            box(box, 2, 6, 4, 14, 7.5F, 6, "#frame");
            box(box, 2, 7.5F, 5, 14, 8.75F, 8, "#frame");
            box(box, 2, 8.75F, 7, 14, 9.5F, 12, "#frame");
            box(box, 2, 9.5F, 9, 14, 10, 12, "#frame");
            // The knob.
            box(box, 7, 5, 2.75F, 9, 6, 3.5F, "#frame");
        }
        return box;
    }

    // --- Items

    private void items() {
        provider.itemModels().getBuilder("bread_peel")
                .parent(new ModelFile.UncheckedModelFile("item/handheld"))
                .texture("layer0", provider.modLoc("item/bread_peel"));
        for (var item : java.util.List.of(Hearth.HERB_DOUGH, Hearth.BOULE_DOUGH, Hearth.COUNTRY_LOAF, Hearth.SOURDOUGH_BOULE, Hearth.HERB_FOUGASSE)) {
            provider.itemModels().basicItem(item.get());
        }
        for (Hearth.Pizza pizza : Hearth.Pizza.values()) {
            provider.itemModels().basicItem(pizza.raw().get());
            provider.itemModels().basicItem((Item) pizza.item().get());
        }
        BreadBoxes.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
    }
}
