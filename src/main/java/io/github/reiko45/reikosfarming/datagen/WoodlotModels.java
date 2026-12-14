package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.woodlot.BrazierBlock;
import io.github.reiko45.reikosfarming.woodlot.CharcoalKilnBlock;
import io.github.reiko45.reikosfarming.woodlot.CoppiceStoolBlock;
import io.github.reiko45.reikosfarming.woodlot.CoppiceWood;
import io.github.reiko45.reikosfarming.woodlot.FirewoodPileBlock;
import io.github.reiko45.reikosfarming.woodlot.Woodlot;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * The woodlot's block models: coppice stools at each stage of regrowth, Firewood piles, the Charcoal Kiln and the Charcoal
 * Brazier. Kept apart from {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class WoodlotModels {
    private final BlockStateProvider provider;

    private WoodlotModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        WoodlotModels models = new WoodlotModels(provider);
        models.coppiceStools();
        models.firewoodPile();
        models.charcoalKiln();
        models.brazier();
    }

    private BlockModelBuilder model(String name) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
    }

    // --- Coppice stools

    /**
     * A stool is a low stump of its wood with old cut knuckles on top and roots flaring into the ground; from it rise sprouts,
     * then whips, then a crown of straight poles above your head, all in the wood's bark and leaves. Four templates (one a stage)
     * take the bark, rings and leaves of each wood; the leaves are tinted like the tree's own.
     */
    private void coppiceStools() {
        ModelFile[] templates = new ModelFile[CoppiceStoolBlock.GROWN + 1];
        for (int stage = 0; stage <= CoppiceStoolBlock.GROWN; stage++) {
            templates[stage] = stoolTemplate(stage);
        }
        for (CoppiceWood wood : CoppiceWood.values()) {
            ModelFile[] stages = new ModelFile[templates.length];
            for (int stage = 0; stage < templates.length; stage++) {
                stages[stage] = provider.models().getBuilder(wood.getSerializedName() + "_coppice_stool_stage" + stage)
                        .parent(templates[stage])
                        .texture("bark", wood.barkTexture())
                        .texture("rings", wood.ringsTexture())
                        .texture("leaves", wood.leavesTexture())
                        .texture("particle", wood.barkTexture());
            }
            provider.getVariantBuilder(wood.stool()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(stages[state.getValue(CoppiceStoolBlock.GROWTH)])
                    .build());
            // The item is the stool with whips, drawn bigger than a block's usual icon since it's small.
            provider.itemModels().getBuilder(net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(wood.stool()).getPath())
                    .parent(stages[2])
                    .transforms()
                    .transform(net.minecraft.world.item.ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -1, 0).scale(0.85F).end()
                    .transform(net.minecraft.world.item.ItemDisplayContext.FIXED).translation(0, -1, 0).scale(0.85F).end()
                    .transform(net.minecraft.world.item.ItemDisplayContext.GROUND).translation(0, 3, 0).scale(0.4F).end()
                    .end();
        }
    }

    private ModelFile stoolTemplate(int stage) {
        BlockModelBuilder model = model("coppice_stool_stage" + stage).ao(false).renderType("cutout_mipped");
        // The stool, its roots and two old cut knuckles.
        wood(model, 3, 0, 3, 13, 5, 13);
        wood(model, 1.5F, 0, 6, 3, 2, 10);
        wood(model, 13, 0, 6, 14.5F, 2, 10);
        wood(model, 6, 0, 1.5F, 10, 2, 3);
        wood(model, 6, 0, 13, 10, 2, 14.5F);
        wood(model, 4, 5, 4, 6, 6, 6);
        wood(model, 10, 5, 10, 12, 6.5F, 12);
        switch (stage) {
            case 1 -> {
                // Sprouts: a few red-brown shoots with a tuft of leaves each.
                shoot(model, 6, 7, 1, 8, 2);
                shoot(model, 9, 5.5F, 1, 9, 2);
                shoot(model, 8.5F, 10, 1, 7.5F, 2);
                shoot(model, 11, 7.5F, 1, 8.5F, 2);
            }
            case 2 -> {
                // Whips: knee-high wands, leafy along their tops.
                shoot(model, 5.5F, 6.5F, 1, 13, 3);
                shoot(model, 9, 5, 1, 15, 3);
                shoot(model, 8, 10.5F, 1, 14, 3);
                shoot(model, 11.5F, 8, 1, 12, 3);
                shoot(model, 7, 8.5F, 1, 15.5F, 3);
                leaves(model, 4, 9, 9, 7, 11, 12);
                leaves(model, 10, 9, 4, 13, 11, 7);
            }
            case 3 -> {
                // Poles: a crown of straight stems taller than the block, thick with leaves.
                pole(model, 5, 5, 26);
                pole(model, 9, 4.5F, 28);
                pole(model, 7.5F, 8, 30);
                pole(model, 10.5F, 9, 25);
                pole(model, 5.5F, 10.5F, 27);
                pole(model, 9, 11.5F, 24);
                leaves(model, 2, 22, 2, 9, 26, 9);
                leaves(model, 7, 25, 2, 13, 29, 8);
                leaves(model, 5, 27, 6, 11, 31, 12);
                leaves(model, 8, 21, 7, 15, 25, 14);
                leaves(model, 2, 23, 8, 8, 27, 14);
                leaves(model, 6, 19, 10, 12, 23, 15);
                leaves(model, 0, 17, 4, 5, 21, 10);
                leaves(model, 11, 17, 2, 16, 21, 8);
                leaves(model, 3, 12, 11, 8, 15, 15);
                leaves(model, 10, 11, 3, 14, 14, 7);
            }
            default -> {
            }
        }
        return model;
    }

    /** A shoot one pixel wide from the top of the stool up to {@code top}, with a tuft of {@code tuft} leaves on its end. */
    private static void shoot(BlockModelBuilder model, float x, float z, float width, float top, float tuft) {
        wood(model, x, 5, z, x + width, top, z + width);
        float half = tuft / 2;
        leaves(model, x + width / 2 - half, top - tuft / 2, z + width / 2 - half, x + width / 2 + half, top + tuft / 2, z + width / 2 + half);
    }

    /** A pole two pixels thick from the top of the stool up to {@code top}, split at the top of the block. */
    private static void pole(BlockModelBuilder model, float x, float z, float top) {
        wood(model, x, 5, z, x + 2, Math.min(top, 16), z + 2);
        if (top > 16) {
            wood(model, x, 16, z, x + 2, top, z + 2);
        }
    }

    /** Bark on the sides, rings on the ends, each face given its part of the texture even outside the block. */
    private static void wood(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        element(model, x1, y1, z1, x2, y2, z2, side -> side.getAxis().isVertical() ? "#rings" : "#bark", false);
    }

    /** A clump of leaves, tinted like the tree's. */
    private static void leaves(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        if (y1 < 16 && y2 > 16) {
            leaves(model, x1, y1, z1, x2, 16, z2);
            leaves(model, x1, 16, z1, x2, y2, z2);
            return;
        }
        element(model, x1, y1, z1, x2, y2, z2, side -> "#leaves", true);
    }

    private static void element(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            java.util.function.Function<Direction, String> texture, boolean tinted) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
            float[] uv = uvs(side, x1, y1, z1, x2, y2, z2);
            face.texture(texture.apply(side)).uvs(uv[0], uv[1], uv[2], uv[3]);
            if (tinted) {
                face.tintindex(0);
            }
        }).end();
    }

    /** The part of the texture a face would get inside the block, moved a block at a time to lie within it. */
    static float[] uvs(Direction side, float x1, float y1, float z1, float x2, float y2, float z2) {
        float[] uv = switch (side) {
            case DOWN -> new float[] {x1, 16 - z2, x2, 16 - z1};
            case UP -> new float[] {x1, z1, x2, z2};
            case NORTH -> new float[] {16 - x2, 16 - y2, 16 - x1, 16 - y1};
            case SOUTH -> new float[] {x1, 16 - y2, x2, 16 - y1};
            case WEST -> new float[] {z1, 16 - y2, z2, 16 - y1};
            case EAST -> new float[] {16 - z2, 16 - y2, 16 - z1, 16 - y1};
        };
        float[] u = inside(uv[0], uv[2]);
        float[] v = inside(uv[1], uv[3]);
        return new float[] {u[0], v[0], u[1], v[1]};
    }

    private static float[] inside(float from, float to) {
        if (to - from >= 16) {
            return new float[] {0, 16};
        }
        while (from < 0) {
            from += 16;
            to += 16;
        }
        while (to > 16) {
            from -= 16;
            to -= 16;
        }
        if (from < 0) {
            // Spans the edge of the texture: take the same width from its start.
            return new float[] {0, to - from};
        }
        return new float[] {from, to};
    }

    // --- Firewood piles

    /**
     * A pile of split Firewood: pieces four pixels square, lying along the pile with their ends out, four to a row and four rows
     * high. Each piece shows one of sixteen different ends (split halves and quarters, a round billet or two), so the pile
     * doesn't look stamped out.
     */
    private void firewoodPile() {
        ModelFile[] piles = new ModelFile[FirewoodPileBlock.MAX_PIECES + 1];
        for (int pieces = 1; pieces <= FirewoodPileBlock.MAX_PIECES; pieces++) {
            BlockModelBuilder model = model("firewood_pile_" + pieces)
                    .texture("particle", provider.modLoc("block/firewood_side"))
                    .texture("end", provider.modLoc("block/firewood_end"))
                    .texture("side", provider.modLoc("block/firewood_side"));
            for (int piece = 0; piece < pieces; piece++) {
                firewoodPiece(model, piece);
            }
            piles[pieces] = model;
        }
        provider.getVariantBuilder(Woodlot.FIREWOOD_PILE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(piles[state.getValue(FirewoodPileBlock.PIECES)])
                .rotationY(state.getValue(FirewoodPileBlock.AXIS) == Direction.Axis.X ? 90 : 0)
                .build());
    }

    /** Piece {@code piece} of a pile, lying north to south. */
    private static void firewoodPiece(BlockModelBuilder model, int piece) {
        int row = piece / FirewoodPileBlock.PER_ROW;
        int col = piece % FirewoodPileBlock.PER_ROW;
        // The pieces aren't cut to one length: each sits a little forward or back.
        float shift = new float[] {0, 0.5F, -0.5F, 1, -1, 0.5F, 0, -0.5F}[(piece * 5 + 3) % 8];
        float x1 = col * 4;
        float y1 = row * 4;
        float z1 = 1 + shift;
        float z2 = 15 + shift;
        int cell = (piece * 7 + row) % 16;
        float cu = (cell % 4) * 4;
        float cv = (cell / 4) * 4;
        int strip = (piece * 3 + col) % 4;
        model.element().from(x1, y1, z1).to(x1 + 4, y1 + 4, z2).allFaces((side, face) -> {
            switch (side) {
                case NORTH, SOUTH -> face.texture("#end").uvs(cu, cv, cu + 4, cv + 4);
                case EAST, WEST -> face.texture("#side").uvs(1, strip * 4, 15, strip * 4 + 4);
                default -> face.texture("#side").uvs(1, strip * 4, 15, strip * 4 + 4).rotation(ModelBuilder.FaceRotation.CLOCKWISE_90);
            }
        }).end();
    }

    // --- Charcoal Kiln

    /**
     * A steel ring kiln: a riveted drum banded top and bottom, a stepped conical lid with a handle, an air port at its foot in
     * front that glows while it burns, and two chimneys up its back corners. Faces north (port to the north).
     */
    private void charcoalKiln() {
        ModelFile cold = kilnModel("charcoal_kiln", false);
        ModelFile lit = kilnModel("charcoal_kiln_lit", true);
        provider.getVariantBuilder(Woodlot.CHARCOAL_KILN.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(CharcoalKilnBlock.LIT) ? lit : cold)
                .rotationY(((int) state.getValue(CharcoalKilnBlock.FACING).toYRot() + 180) % 360)
                .build());
        provider.simpleBlockItem(Woodlot.CHARCOAL_KILN.get(), cold);
    }

    private ModelFile kilnModel(String name, boolean lit) {
        BlockModelBuilder model = model(name)
                .texture("particle", provider.modLoc("block/charcoal_kiln_side"))
                .texture("side", provider.modLoc("block/charcoal_kiln_side"))
                .texture("lid", provider.modLoc("block/charcoal_kiln_lid"))
                .texture("band", provider.modLoc("block/charcoal_kiln_band"))
                .texture("pipe", provider.modLoc("block/charcoal_kiln_pipe"))
                .texture("port", provider.modLoc(lit ? "block/charcoal_kiln_port_lit" : "block/charcoal_kiln_port"));
        plain(model, 1, 0, 1, 15, 10.5F, 15, side -> side == Direction.UP ? "#lid" : "#side");
        plain(model, 0.5F, 0, 0.5F, 15.5F, 1.5F, 15.5F, side -> "#band");
        plain(model, 0.5F, 9.5F, 0.5F, 15.5F, 11, 15.5F, side -> "#band");
        plain(model, 2, 11, 2, 14, 12.5F, 14, side -> "#lid");
        plain(model, 4, 12.5F, 4, 12, 14, 12, side -> "#lid");
        plain(model, 7, 14, 7.5F, 9, 15, 8.5F, side -> "#band");
        // The air port, in the front band.
        model.element().from(5.5F, 1.5F, 0.5F).to(10.5F, 5, 1)
                .allFaces((side, face) -> {
                    float[] uv = uvs(side, 5.5F, 1.5F, 0.5F, 10.5F, 5, 1);
                    face.texture(side == Direction.NORTH ? "#port" : "#band").uvs(uv[0], uv[1], uv[2], uv[3]);
                })
                .end();
        // The chimneys up the back corners, split at the top of the block, with a cap.
        for (float x : new float[] {0.25F, 12.75F}) {
            plain(model, x, 1.5F, 12.75F, x + 3, 16, 15.75F, side -> "#pipe");
            plain(model, x, 16, 12.75F, x + 3, 19, 15.75F, side -> "#pipe");
            plain(model, x - 0.25F, 19, 12.5F, x + 3.25F, 20, 16, side -> "#band");
        }
        return model;
    }

    private static void plain(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2,
            java.util.function.Function<Direction, String> texture) {
        element(model, x1, y1, z1, x2, y2, z2, texture, false);
    }

    // --- Charcoal Brazier

    /**
     * An iron fire basket of bars on four legs. With charcoal in it the coals show through the bars; lit, they glow and
     * flames (vanilla's campfire fire) lick up out of the top.
     */
    private void brazier() {
        ModelFile empty = brazierModel("charcoal_brazier", false, false);
        ModelFile filled = brazierModel("charcoal_brazier_filled", true, false);
        ModelFile lit = brazierModel("charcoal_brazier_lit", true, true);
        provider.getVariantBuilder(Woodlot.CHARCOAL_BRAZIER.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(BrazierBlock.LIT) ? lit : state.getValue(BrazierBlock.FILLED) ? filled : empty)
                .build());
        provider.simpleBlockItem(Woodlot.CHARCOAL_BRAZIER.get(), filled);
    }

    private ModelFile brazierModel(String name, boolean coals, boolean lit) {
        BlockModelBuilder model = model(name).renderType("cutout")
                .texture("particle", provider.modLoc("block/charcoal_brazier_iron"))
                .texture("iron", provider.modLoc("block/charcoal_brazier_iron"))
                .texture("bars", provider.modLoc("block/charcoal_brazier_bars"))
                .texture("coals", provider.modLoc(lit ? "block/charcoal_brazier_coals_lit" : "block/charcoal_brazier_coals"))
                .texture("fire", provider.mcLoc("block/campfire_fire"));
        for (float x : new float[] {3, 11.5F}) {
            for (float z : new float[] {3, 11.5F}) {
                plain(model, x, 0, z, x + 1.5F, 7.5F, z + 1.5F, side -> "#iron");
            }
        }
        plain(model, 3.5F, 7, 3.5F, 12.5F, 8, 12.5F, side -> "#iron");
        // The basket's four walls of bars, thin enough to see through to the far side.
        plain(model, 3, 8, 3, 13, 12, 3.5F, side -> side.getAxis() == Direction.Axis.Z ? "#bars" : "#iron");
        plain(model, 3, 8, 12.5F, 13, 12, 13, side -> side.getAxis() == Direction.Axis.Z ? "#bars" : "#iron");
        plain(model, 3, 8, 3.5F, 3.5F, 12, 12.5F, side -> side.getAxis() == Direction.Axis.X ? "#bars" : "#iron");
        plain(model, 12.5F, 8, 3.5F, 13, 12, 12.5F, side -> side.getAxis() == Direction.Axis.X ? "#bars" : "#iron");
        // The rim.
        plain(model, 2.5F, 12, 2.5F, 13.5F, 12.75F, 3.5F, side -> "#iron");
        plain(model, 2.5F, 12, 12.5F, 13.5F, 12.75F, 13.5F, side -> "#iron");
        plain(model, 2.5F, 12, 3.5F, 3.5F, 12.75F, 12.5F, side -> "#iron");
        plain(model, 12.5F, 12, 3.5F, 13.5F, 12.75F, 12.5F, side -> "#iron");
        if (coals) {
            plain(model, 3.5F, 8, 3.5F, 12.5F, 10.5F, 12.5F, side -> "#coals");
        }
        if (lit) {
            // Flames: two crossed planes of the campfire's fire, drawn on both sides.
            model.element().from(4, 10, 8).to(12, 19, 8).shade(false)
                    .face(Direction.NORTH).texture("#fire").uvs(0, 0, 16, 16).end()
                    .face(Direction.SOUTH).texture("#fire").uvs(0, 0, 16, 16).end()
                    .end();
            model.element().from(8, 10, 4).to(8, 19, 12).shade(false)
                    .face(Direction.WEST).texture("#fire").uvs(0, 0, 16, 16).end()
                    .face(Direction.EAST).texture("#fire").uvs(0, 0, 16, 16).end()
                    .end();
        }
        return model;
    }
}
