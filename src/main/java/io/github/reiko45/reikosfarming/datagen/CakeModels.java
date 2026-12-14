package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cake.BirthdayCakeBlock;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.LayerCakeBlock;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.cake.WeddingCakeBlock;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.CookieShape;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.cookie.GingerbreadHouseBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;

/**
 * Block and item models for the cakes, the Cake Stand, the cookies and the Gingerbread House. Kept apart from
 * {@link ModBlockStateProvider} so it stays readable; that calls {@link #generate}.
 */
final class CakeModels {
    /** The colours of a birthday cake's three candles, vanilla's candle textures. */
    private static final String[] CANDLE_COLORS = {"pink", "light_blue", "yellow"};

    private final BlockStateProvider provider;

    private CakeModels(BlockStateProvider provider) {
        this.provider = provider;
    }

    static void generate(BlockStateProvider provider) {
        CakeModels models = new CakeModels(provider);
        models.layerAndBirthdayCakes();
        models.weddingCake();
        models.cakeStand();
        models.gingerbreadHouse();
        models.items();
    }

    private BlockModelBuilder model(String name) {
        return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
    }

    // --- Layer and birthday cakes

    /**
     * A layer cake is vanilla's cake shape (and its slices as it's eaten), frosted all over in its frosting (tint 0), its sponge
     * (tint 1) showing underneath and where it's cut, with stripes of frosting between the layers. Its piping (tint 2) and its
     * sprinkles are drawn over it, as parts of the block state, so they show only when it has them. A birthday cake is a whole one
     * with its candles.
     */
    private void layerAndBirthdayCakes() {
        ModelFile[] bodies = new ModelFile[LayerCakeBlock.SLICES];
        ModelFile[] trims = new ModelFile[LayerCakeBlock.SLICES];
        ModelFile[] sprinkles = new ModelFile[LayerCakeBlock.SLICES];
        for (int bites = 0; bites < LayerCakeBlock.SLICES; bites++) {
            String suffix = bites == 0 ? "" : "_slice" + bites;
            bodies[bites] = cakeBody("layer_cake" + suffix, bites);
            trims[bites] = cakeTrim("layer_cake_trim" + suffix, bites);
            sprinkles[bites] = cakeSprinkles("layer_cake_sprinkles" + suffix, bites);
        }
        MultiPartBlockStateBuilder layer = provider.getMultipartBuilder(Cakes.LAYER_CAKE.get());
        for (int bites = 0; bites < LayerCakeBlock.SLICES; bites++) {
            layer.part().modelFile(bodies[bites]).addModel().condition(LayerCakeBlock.BITES, bites).end();
            layer.part().modelFile(trims[bites]).addModel().condition(LayerCakeBlock.BITES, bites).condition(LayerCakeBlock.TRIM, true).end();
            layer.part().modelFile(sprinkles[bites]).addModel().condition(LayerCakeBlock.BITES, bites)
                    .condition(LayerCakeBlock.SPRINKLES, true).end();
        }

        MultiPartBlockStateBuilder birthday = provider.getMultipartBuilder(Cakes.BIRTHDAY_CAKE.get());
        birthday.part().modelFile(bodies[0]).addModel().end();
        birthday.part().modelFile(trims[0]).addModel().condition(BirthdayCakeBlock.TRIM, true).end();
        birthday.part().modelFile(sprinkles[0]).addModel().condition(BirthdayCakeBlock.SPRINKLES, true).end();
        for (int candles = 1; candles <= BirthdayCakeBlock.MAX_CANDLES; candles++) {
            for (boolean lit : new boolean[] {false, true}) {
                birthday.part().modelFile(candles(candles, lit)).addModel()
                        .condition(BirthdayCakeBlock.CANDLES, candles).condition(BirthdayCakeBlock.LIT, lit).end();
            }
        }
    }

    private BlockModelBuilder cakeBody(String name, int bites) {
        float x1 = 1 + bites * 2;
        BlockModelBuilder model = model(name)
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/layer_cake_side"))
                .texture("top", provider.modLoc("block/layer_cake_top"))
                .texture("side", provider.modLoc("block/layer_cake_side"))
                .texture("bottom", provider.modLoc("block/layer_cake_bottom"))
                .texture("inside", provider.modLoc("block/layer_cake_inside"))
                .texture("layers", provider.modLoc("block/layer_cake_inside_frosting"));
        model.element().from(x1, 0, 1).to(15, 8, 15).allFaces((side, face) -> {
            switch (side) {
                case UP -> face.texture("#top").tintindex(0);
                case DOWN -> face.texture("#bottom").tintindex(1).cullface(Direction.DOWN);
                case WEST -> {
                    if (bites == 0) {
                        face.texture("#side").tintindex(0);
                    } else {
                        face.texture("#inside").tintindex(1);
                    }
                }
                default -> face.texture("#side").tintindex(0);
            }
        }).end();
        if (bites > 0) {
            // The frosting between the layers, where it's cut: a sheet just in front of the sponge.
            model.element().from(x1 - 0.01F, 0, 1).to(x1 - 0.01F, 8, 15)
                    .face(Direction.WEST).texture("#layers").tintindex(0).end()
                    .end();
        }
        return model;
    }

    private BlockModelBuilder cakeTrim(String name, int bites) {
        float x1 = 1 + bites * 2;
        BlockModelBuilder model = model(name)
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/layer_cake_side"))
                .texture("top", provider.modLoc("block/layer_cake_trim_top"))
                .texture("side", provider.modLoc("block/layer_cake_trim_side"));
        float u1 = Math.max(0, x1 - 0.06F);
        var element = model.element().from(x1 - 0.06F, 0, 0.94F).to(15.06F, 8.06F, 15.06F);
        element.face(Direction.UP).texture("#top").uvs(u1, 0.94F, 15.06F, 15.06F).tintindex(2).end();
        element.face(Direction.NORTH).texture("#side").uvs(u1, 7.94F, 15.06F, 16).tintindex(2).end();
        element.face(Direction.SOUTH).texture("#side").uvs(u1, 7.94F, 15.06F, 16).tintindex(2).end();
        element.face(Direction.EAST).texture("#side").uvs(0.94F, 7.94F, 15.06F, 16).tintindex(2).end();
        if (bites == 0) {
            element.face(Direction.WEST).texture("#side").uvs(0.94F, 7.94F, 15.06F, 16).tintindex(2).end();
        }
        element.end();
        return model;
    }

    private BlockModelBuilder cakeSprinkles(String name, int bites) {
        float x1 = 1 + bites * 2;
        BlockModelBuilder model = model(name)
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/layer_cake_side"))
                .texture("sprinkles", provider.modLoc("block/layer_cake_sprinkles"));
        model.element().from(x1, 8.02F, 1).to(15, 8.02F, 15)
                .face(Direction.UP).texture("#sprinkles").uvs(x1, 1, 15, 15).end()
                .end();
        return model;
    }

    /** {@code count} birthday candles, in pink, light blue and yellow, standing on the cake, lit or not. */
    private BlockModelBuilder candles(int count, boolean lit) {
        BlockModelBuilder model = model("birthday_cake_candles" + count + (lit ? "_lit" : ""))
                .renderType("cutout")
                .texture("particle", provider.mcLoc("block/candle"));
        float[][] spots = BirthdayCakeBlock.CANDLE_SPOTS[count - 1];
        float top = 8 + BirthdayCakeBlock.CANDLE_HEIGHT;
        for (int i = 0; i < spots.length; i++) {
            String texture = "#candle" + i;
            model.texture("candle" + i, provider.mcLoc("block/" + CANDLE_COLORS[i] + "_candle" + (lit ? "_lit" : "")));
            float x = spots[i][0];
            float z = spots[i][1];
            model.element().from(x - 1, 8, z - 1).to(x + 1, top, z + 1).allFaces((side, face) -> {
                switch (side) {
                    case UP -> face.texture(texture).uvs(0, 6, 2, 8);
                    case DOWN -> face.texture(texture).uvs(0, 14, 2, 16);
                    default -> face.texture(texture).uvs(0, 8, 2, 8 + BirthdayCakeBlock.CANDLE_HEIGHT);
                }
            }).end();
            for (float angle : new float[] {45, -45}) {
                model.element().from(x - 0.5F, top, z).to(x + 0.5F, top + 1, z)
                        .rotation().angle(angle).axis(Direction.Axis.Y).origin(x, top, z).end()
                        .face(Direction.NORTH).texture(texture).uvs(0, 5, 1, 6).end()
                        .face(Direction.SOUTH).texture(texture).uvs(0, 5, 1, 6).end()
                        .end();
            }
        }
        return model;
    }

    // --- The Wedding Cake

    /** Three white tiers, each piped round its edges, with a ring of sugar flowers on each top and a posy on the very top. */
    private void weddingCake() {
        ModelFile[] byTiers = new ModelFile[4];
        float[][] tiers = {{1, 0, 15, 6}, {3, 6, 13, 11}, {5, 11, 11, 15}};
        for (int count = 1; count <= 3; count++) {
            BlockModelBuilder model = model("wedding_cake_tiers" + count)
                    .renderType("cutout")
                    .texture("particle", provider.modLoc("block/wedding_cake_side"))
                    .texture("side", provider.modLoc("block/wedding_cake_side"))
                    .texture("top", provider.modLoc("block/wedding_cake_top"))
                    .texture("flowers", provider.modLoc("block/wedding_cake_flowers"))
                    .texture("posy", provider.modLoc("block/wedding_cake_posy"));
            for (int tier = 0; tier < count; tier++) {
                float[] t = tiers[tier];
                model.element().from(t[0], t[1], t[0]).to(t[2], t[3], t[2]).allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#top");
                        case DOWN -> face.texture("#top").cullface(Direction.DOWN);
                        default -> face.texture("#side");
                    }
                }).end();
                // The flowers ring the top of each tier, just over it.
                model.element().from(t[0], t[3] + 0.02F, t[0]).to(t[2], t[3] + 0.02F, t[2])
                        .face(Direction.UP).texture("#flowers").uvs(t[0], t[0], t[2], t[2]).end()
                        .end();
            }
            if (count == 3) {
                for (float angle : new float[] {45, -45}) {
                    model.element().from(6, 15, 8).to(10, 18, 8)
                            .rotation().angle(angle).axis(Direction.Axis.Y).origin(8, 15, 8).end()
                            .face(Direction.NORTH).texture("#posy").uvs(4, 9, 12, 15).end()
                            .face(Direction.SOUTH).texture("#posy").uvs(4, 9, 12, 15).end()
                            .end();
                }
            }
            byTiers[count] = model;
        }
        provider.getVariantBuilder(Cakes.WEDDING_CAKE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(byTiers[WeddingCakeBlock.tiers(state.getValue(WeddingCakeBlock.SERVED))])
                .build());
    }

    // --- The Cake Stand

    /** A porcelain plate on a stem and foot, under a glass dome with a knob. */
    private void cakeStand() {
        BlockModelBuilder stand = model("cake_stand")
                .renderType("translucent")
                .texture("particle", provider.modLoc("block/cake_stand"))
                .texture("porcelain", provider.modLoc("block/cake_stand"))
                .texture("glass", provider.modLoc("block/cake_stand_glass"));
        porcelain(stand, 5, 0, 5, 11, 1, 11);
        porcelain(stand, 7, 1, 7, 9, 4, 9);
        porcelain(stand, 2, 4, 2, 14, 5, 14);
        porcelain(stand, 7, 14, 7, 9, 15.5F, 9);
        stand.element().from(2.5F, 5, 2.5F).to(13.5F, 14, 13.5F).allFaces((side, face) -> {
            if (side != Direction.DOWN) {
                face.texture("#glass").uvs(2.5F, side == Direction.UP ? 2.5F : 2, 13.5F, side == Direction.UP ? 13.5F : 11);
            }
        }).end();
        provider.simpleBlock(Cakes.CAKE_STAND.get(), stand);
        provider.simpleBlockItem(Cakes.CAKE_STAND.get(), stand);
    }

    private static void porcelain(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
            face.texture("#porcelain");
            if (side == Direction.DOWN && y1 == 0) {
                face.cullface(Direction.DOWN);
            }
        }).end();
    }

    // --- The Gingerbread House

    /**
     * Gingerbread walls with a door and windows (lit up yellow when the candle inside is), a stepped gable under a roof of two
     * iced slopes, a chimney and two candy canes by the door. Pieces go as it's eaten: the chimney and canes, then the west slope,
     * then the roof and gables.
     */
    private void gingerbreadHouse() {
        ModelFile[][] models = new ModelFile[GingerbreadHouseBlock.PIECES][2];
        for (int bites = 0; bites < GingerbreadHouseBlock.PIECES; bites++) {
            for (int lit = 0; lit < 2; lit++) {
                models[bites][lit] = house(bites, lit == 1);
            }
        }
        provider.getVariantBuilder(Cookies.GINGERBREAD_HOUSE.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[state.getValue(GingerbreadHouseBlock.BITES)][state.getValue(GingerbreadHouseBlock.LIT) ? 1 : 0])
                .rotationY(((int) state.getValue(HorizontalDirectionalBlock.FACING).toYRot() + 180) % 360)
                .build());
    }

    private BlockModelBuilder house(int bites, boolean lit) {
        String suffix = (bites == 0 ? "" : "_bitten" + bites) + (lit ? "_lit" : "");
        String glow = lit ? "_lit" : "";
        BlockModelBuilder model = model("gingerbread_house" + suffix)
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/gingerbread"))
                .texture("gingerbread", provider.modLoc("block/gingerbread"))
                .texture("front", provider.modLoc("block/gingerbread_house_front" + glow))
                .texture("side", provider.modLoc("block/gingerbread_house_side" + glow))
                .texture("back", provider.modLoc("block/gingerbread_house_back"))
                .texture("roof", provider.modLoc("block/gingerbread_house_roof"))
                .texture("icing", provider.modLoc("block/gingerbread_icing"))
                .texture("candy", provider.modLoc("block/gingerbread_candy_cane"));
        // The walls.
        model.element().from(3, 0, 4).to(13, 7, 12).allFaces((side, face) -> {
            switch (side) {
                case NORTH -> face.texture("#front").uvs(3, 9, 13, 16);
                case SOUTH -> face.texture("#back").uvs(3, 9, 13, 16);
                case EAST, WEST -> face.texture("#side").uvs(4, 9, 12, 16);
                case UP -> face.texture("#gingerbread");
                case DOWN -> face.texture("#gingerbread").cullface(Direction.DOWN);
            }
        }).end();
        if (bites < 3) {
            // The gables, stepped in under the roof.
            gingerbreadBox(model, 4, 7, 4, 12, 9, 12);
            gingerbreadBox(model, 6, 9, 4, 10, 11, 12);
            gingerbreadBox(model, 7.5F, 11, 4, 8.5F, 12.5F, 12);
            // The roof: the east slope always, the west one until it's eaten.
            roofSlope(model, false);
            if (bites < 2) {
                roofSlope(model, true);
            }
        }
        if (bites == 0) {
            // The chimney, through the east slope, and the candy canes either side of the door.
            model.element().from(9.5F, 9, 8.5F).to(11.5F, 14.5F, 10.5F).allFaces((side, face) -> face.texture(
                    side == Direction.UP ? "#icing" : "#gingerbread").uvs(0, 0, 2, side.getAxis().isVertical() ? 2 : 5.5F)).end();
            model.element().from(9.25F, 14.5F, 8.25F).to(11.75F, 15, 10.75F).allFaces((side, face) -> face.texture("#icing")
                    .uvs(0, 0, 2.5F, side.getAxis().isVertical() ? 2.5F : 0.5F)).end();
            candyCane(model, 4.5F);
            candyCane(model, 10.75F);
        }
        return model;
    }

    private static void gingerbreadBox(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
        model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> face.texture("#gingerbread")).end();
    }

    /**
     * One slope of the roof, from the ridge (x 8, y 13) down to the eaves at x 2 (west) or 14 (east), with a sixteenth of overhang
     * front and back. It's a slab tipped 45 degrees about the ridge: the iced shingles on top, gingerbread underneath, and icing along
     * its edges.
     */
    private static void roofSlope(BlockModelBuilder model, boolean west) {
        float length = 8.75F;
        float from = west ? 8 - length : 8;
        float to = west ? 8 : 8 + length;
        model.element().from(from, 11.75F, 3).to(to, 13, 13)
                .rotation().angle(west ? 45 : -45).axis(Direction.Axis.Z).origin(8, 13, 8).end()
                .allFaces((side, face) -> {
                    switch (side) {
                        case UP -> face.texture("#roof").uvs(0, 0, 16, 16).rotation(west
                                ? net.neoforged.neoforge.client.model.generators.ModelBuilder.FaceRotation.CLOCKWISE_90
                                : net.neoforged.neoforge.client.model.generators.ModelBuilder.FaceRotation.COUNTERCLOCKWISE_90);
                        case DOWN -> face.texture("#gingerbread").uvs(0, 0, 16, 16);
                        default -> face.texture("#icing").uvs(0, 0, side.getAxis() == Direction.Axis.Z ? 16 : 10, 1.25F);
                    }
                }).end();
    }

    private static void candyCane(BlockModelBuilder model, float x) {
        model.element().from(x, 0, 2.75F).to(x + 0.75F, 4.5F, 3.5F)
                .allFaces((side, face) -> face.texture("#candy").uvs(0, 0, 0.75F, side.getAxis().isVertical() ? 0.75F : 4.5F)).end();
        model.element().from(x, 4.5F, 2.75F).to(x + 0.75F, 5.25F, 4.25F)
                .allFaces((side, face) -> face.texture("#candy").uvs(0, 0, 0.75F, 0.75F)).end();
    }

    // --- Items

    private void items() {
        var items = provider.itemModels();
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            items.basicItem(flavor.sponge().get());
        }
        items.basicItem(Cakes.SPRINKLES.get());
        layered(Cakes.FROSTING.get(), "frosting_bowl", "frosting");
        layered(Cakes.LAYER_CAKE_ITEM.get(), "layer_cake", "layer_cake_sponge", "layer_cake_trim", "layer_cake_sprinkles");
        layered(Cakes.BIRTHDAY_CAKE_ITEM.get(), "layer_cake", "layer_cake_sponge", "layer_cake_trim", "layer_cake_sprinkles",
                "birthday_cake_candles");
        items.basicItem(Cakes.WEDDING_CAKE_ITEM.get());
        layered(Cakes.CAKE_SLICE.get(), "cake_slice_sponge", "cake_slice_frosting", "cake_slice_sprinkles");
        for (CookieKind kind : CookieKind.values()) {
            items.basicItem(kind.dough().get());
            shaped(kind.unbaked().get(), "unbaked_" + kind.id());
            shaped(kind.baked().get(), kind.id());
        }
        shaped(Cookies.COOKIE_CUTTER.get(), "cookie_cutter");
        items.basicItem(Cookies.GINGERBREAD_HOUSE_ITEM.get());
    }

    /** A flat item picture of {@code layers}, bottom first; each layer is tinted by its number. */
    private void layered(Item item, String... layers) {
        ItemModelBuilder builder = provider.itemModels().getBuilder(BuiltInRegistries.ITEM.getKey(item).getPath())
                .parent(new ModelFile.UncheckedModelFile("item/generated"));
        for (int i = 0; i < layers.length; i++) {
            builder.texture("layer" + i, provider.modLoc("item/" + layers[i]));
        }
    }

    /** A cookie or cutter in each {@link CookieShape}: {@code <texture>} for a round one, {@code <texture>_<shape>} for the others. */
    private void shaped(Item item, String texture) {
        var items = provider.itemModels();
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        ItemModelBuilder base = items.getBuilder(name)
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.modLoc("item/" + texture));
        for (CookieShape shape : CookieShape.values()) {
            if (shape == CookieShape.ROUND) {
                continue;
            }
            ItemModelBuilder shaped = items.getBuilder(name + "_" + shape.id())
                    .parent(new ModelFile.UncheckedModelFile("item/generated"))
                    .texture("layer0", provider.modLoc("item/" + texture + "_" + shape.id()));
            base.override().predicate(ReikosFarming.id("shape"), shape.modelValue()).model(shaped).end();
        }
    }
}
