package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.pie.PieBlock;
import io.github.reiko45.reikosfarming.pie.PieKind;
import io.github.reiko45.reikosfarming.pie.Pies;
import io.github.reiko45.reikosfarming.worldbread.SteamerBlock;
import io.github.reiko45.reikosfarming.worldbread.WorldBreads;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Block and item models for the Griddle, the Bamboo Steamer, the breads from around the world, and the pies and quiches. Kept apart
 * from {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class WorldBreadModels {
    private final BlockStateProvider provider;

    private WorldBreadModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        WorldBreadModels models = new WorldBreadModels(provider);
        models.griddle();
        models.steamer();
        models.pies();
        models.items();
    }

    private BlockModelBuilder model(String name) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
    }

    private static void box(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String texture) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture(texture)).end();
    }

    // --- The Griddle

    /** A square plate of seasoned cast iron with a low rim, and a loop of a handle on the east side. */
    private void griddle() {
        BlockModelBuilder griddle = model("griddle")
                .texture("particle", provider.modLoc("block/griddle"))
                .texture("top", provider.modLoc("block/griddle"))
                .texture("side", provider.modLoc("block/griddle_side"));
        griddle.element().from(1, 0, 1).to(15, 1.5F, 15).allFaces((side, face) -> {
            switch (side) {
                case UP -> face.texture("#top").uvs(1, 1, 15, 15);
                case DOWN -> face.texture("#top").uvs(1, 1, 15, 15).cullface(Direction.DOWN);
                default -> face.texture("#side").uvs(1, 0, 15, 1.5F);
            }
        }).end();
        // The rim, a half pixel proud of the plate all round.
        rim(griddle, 1, 1, 15, 1.75F);
        rim(griddle, 1, 14.25F, 15, 15);
        rim(griddle, 1, 1.75F, 1.75F, 14.25F);
        rim(griddle, 14.25F, 1.75F, 15, 14.25F);
        // The handle.
        griddle.element().from(15, 0.5F, 6.5F).to(16, 1.5F, 9.5F)
                .allFaces((side, face) -> face.texture("#side").uvs(0, 0, side.getAxis() == Direction.Axis.Z ? 1 : 3, 1)).end();
        provider.simpleBlock(WorldBreads.GRIDDLE.get(), griddle);
        provider.simpleBlockItem(WorldBreads.GRIDDLE.get(), griddle);
    }

    private static void rim(BlockModelBuilder model, float x1, float z1, float x2, float z2) {
        model.element().from(x1, 1.5F, z1).to(x2, 2, z2)
                .allFaces((side, face) -> face.texture("#side").uvs(0, 0, side.getAxis().isVertical() ? Math.min(16, x2 - x1) : 4, 0.5F))
                .end();
    }

    // --- The Bamboo Steamer

    /**
     * Two round woven tiers, one on the other, each made round of three boxes; the top steamer of a stack has its tiers a little
     * lower and wears a domed lid with a knob.
     */
    private void steamer() {
        ModelFile open = steamerModel(false);
        ModelFile lidded = steamerModel(true);
        provider.getVariantBuilder(WorldBreads.BAMBOO_STEAMER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(SteamerBlock.LID) ? lidded : open)
                .build());
        provider.simpleBlockItem(WorldBreads.BAMBOO_STEAMER.get(), lidded);
    }

    private ModelFile steamerModel(boolean lid) {
        BlockModelBuilder steamer = model(lid ? "bamboo_steamer_lid" : "bamboo_steamer")
                .texture("particle", provider.modLoc("block/bamboo_steamer_side"))
                .texture("side", provider.modLoc("block/bamboo_steamer_side"))
                .texture("top", provider.modLoc("block/bamboo_steamer_top"))
                .texture("bottom", provider.modLoc("block/bamboo_steamer_bottom"));
        float[][] tiers = lid ? new float[][] {{0, 7}, {7, 13}} : new float[][] {{0, 8}, {8, 16}};
        for (float[] tier : tiers) {
            round(steamer, tier[0], tier[1], 1, false);
        }
        if (lid) {
            // The lid, domed in two steps, and its knob.
            round(steamer, 13, 14.5F, 1.5F, true);
            round(steamer, 14.5F, 15.25F, 3.5F, true);
            box(steamer, 7, 15.25F, 7, 9, 16, 9, "#side");
        }
        return steamer;
    }

    /**
     * A round of woven bamboo from {@code y1} to {@code y2}, {@code inset} in from the block's edge: three overlapping boxes. A
     * tier's sides take the woven band at the top of the side texture and its slatted floor top and bottom; a lid's take the band
     * at the bottom of it, and its top the lid's slats.
     */
    private static void round(BlockModelBuilder model, float y1, float y2, float inset, boolean lid) {
        float a = inset;
        float b = inset + 1.5F;
        float c = inset + 3.5F;
        float[][] boxes = {{b, b, 16 - b, 16 - b}, {a, c, 16 - a, 16 - c}, {c, a, 16 - c, 16 - a}};
        for (float[] part : boxes) {
            model.element().from(part[0], y1, part[1]).to(part[2], y2, part[3]).allFaces((side, face) -> {
                if (side.getAxis().isVertical()) {
                    face.texture(lid ? "#top" : "#bottom");
                } else {
                    float width = side.getAxis() == Direction.Axis.X ? part[3] - part[1] : part[2] - part[0];
                    float v1 = lid ? 8 : 0;
                    face.texture("#side").uvs((16 - width) / 2, v1, (16 + width) / 2, lid ? v1 + (y2 - y1) : 8);
                }
            }).end();
        }
    }

    // --- Pies

    /** One quarter of a pie, the north-west one: three steps, stepping round to make it round. {x1, z1, x2, z2}. */
    private static final float[][] QUARTER = {{1, 4, 8, 8}, {2, 2, 8, 4}, {4, 1, 8, 2}};
    private static final float BASE_TOP = 1;
    private static final float FILLING_TOP = 3.5F;

    /**
     * A pie sits flat like a pizza, round from three steps a quarter, in four slices that go one by one: north-west, north-east,
     * south-east, then south-west. Each step is a tin dish at the bottom, the pie on it with crust round the outside, its filling
     * where it's been cut, and over the top a crust (a lattice, a lid with vents) or, on a quiche, what's set in its custard. The
     * filling is tint 0, in the colour of what the pie is filled with.
     */
    private void pies() {
        for (PieKind kind : PieKind.values()) {
            String id = kind.id();
            ModelFile[] models = new ModelFile[PieBlock.SLICES];
            for (int bites = 0; bites < PieBlock.SLICES; bites++) {
                BlockModelBuilder pie = model(id + "_slices" + (PieBlock.SLICES - bites))
                        .renderType("cutout")
                        .texture("particle", provider.modLoc("block/pie_crust"))
                        .texture("dish", provider.modLoc("block/pie_dish"))
                        .texture("crust", provider.modLoc("block/pie_crust"))
                        .texture("filling", provider.modLoc("block/" + id + "_filling"))
                        .texture("inside", provider.modLoc("block/" + id + "_inside"))
                        .texture("over", provider.modLoc("block/" + id + "_top"));
                for (int quarter = bites; quarter < PieBlock.SLICES; quarter++) {
                    for (float[] step : QUARTER) {
                        pieStep(pie, kind, turnQuarter(step, quarter));
                    }
                }
                models[bites] = pie;
            }
            provider.getVariantBuilder(kind.block().get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(models[state.getValue(PieBlock.BITES)])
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

    /** Whether {@code side} of a step from {x1, z1, x2, z2} is on a middle line, where a slice was cut away. */
    private static boolean cut(Direction side, float[] step) {
        return switch (side) {
            case EAST -> step[2] == 8;
            case WEST -> step[0] == 8;
            case SOUTH -> step[3] == 8;
            default -> step[1] == 8;
        };
    }

    private static void pieStep(BlockModelBuilder model, PieKind kind, float[] step) {
        float x1 = step[0];
        float z1 = step[1];
        float x2 = step[2];
        float z2 = step[3];
        boolean tintedFilling = kind != PieKind.QUICHE;
        // The tin dish.
        model.element().from(x1, 0, z1).to(x2, BASE_TOP, z2).allFaces((side, face) -> {
            if (side == Direction.DOWN) {
                face.texture("#dish").cullface(Direction.DOWN);
            } else if (side != Direction.UP) {
                face.texture("#dish").uvs(0, 15, Math.abs(side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1), 16);
            }
        }).end();
        // The pie: crust round the outside, filling where it's cut, and the filling's top.
        model.element().from(x1, BASE_TOP, z1).to(x2, FILLING_TOP, z2).allFaces((side, face) -> {
            if (side == Direction.UP) {
                face.texture("#filling");
                if (tintedFilling) {
                    face.tintindex(0);
                }
            } else if (side != Direction.DOWN) {
                float width = Math.abs(side.getAxis() == Direction.Axis.X ? z2 - z1 : x2 - x1);
                if (cut(side, step)) {
                    face.texture("#inside").uvs(0, 16 - (FILLING_TOP - BASE_TOP) * 2, width, 16);
                    if (tintedFilling) {
                        face.tintindex(0);
                    }
                } else {
                    face.texture("#crust").uvs(0, 0, width, FILLING_TOP - BASE_TOP);
                }
            }
        }).end();
        // Over the top: the lattice, the lid, or what's set in the custard (tinted).
        model.element().from(x1, FILLING_TOP + 0.02F, z1).to(x2, FILLING_TOP + 0.02F, z2)
                .face(Direction.UP).texture("#over").tintindex(kind == PieKind.QUICHE ? 0 : -1).end()
                .end();
    }

    // --- Items

    private void items() {
        WorldBreads.GOODS.forEach(item -> provider.itemModels().basicItem(item.get()));
        provider.itemModels().basicItem(Pies.SHORTCRUST_PASTRY.get());
        for (PieKind kind : PieKind.values()) {
            pieItem(kind.raw().get(), "raw_" + kind.id());
            pieItem(kind.item().get(), kind.id());
        }
    }

    /**
     * A pie's item: the dish and crust (layer 0), the filling in its colour (layer 1, tinted), and what's over the top (layer 2):
     * the lattice or lid, or on a quiche, nothing.
     */
    private void pieItem(Item item, String texture) {
        var builder = provider.itemModels().getBuilder(BuiltInRegistries.ITEM.getKey(item).getPath())
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/" + texture))
                .texture("layer1", provider.modLoc("item/" + texture + "_filling"));
        if (!texture.endsWith("quiche")) {
            builder.texture("layer2", provider.modLoc("item/" + texture + "_top"));
        }
    }
}
