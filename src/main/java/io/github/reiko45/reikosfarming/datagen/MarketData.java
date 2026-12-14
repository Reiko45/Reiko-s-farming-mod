package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.market.Market;
import io.github.reiko45.reikosfarming.market.MarketStallBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelBuilder;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Models, recipes and tags for the Market Stall. Kept apart from the providers so they stay readable; they call {@link #models},
 * {@link #recipes}, {@link #items} and {@link #blocks}.
 */
final class MarketData extends RecipeProvider {
    /** The canopy slopes this steeply, down to the front. */
    private static final float CANOPY_ANGLE = -22.5F;
    /** The canopy turns about its back edge, here (in the upper half). */
    private static final float CANOPY_PIVOT_Y = 15.5F;
    private static final float CANOPY_PIVOT_Z = 16.0F;
    /** How far the canopy reaches out past the front (and back) of the stall, in sixteenths. */
    private static final float CANOPY_OVERHANG = 1.5F;

    private MarketData() {
        super(null, null);
    }

    /**
     * One box of a model: where it is, its texture, whether it's a coloured stripe (tint 0), and the height it turns about with the
     * canopy (NaN for a box that isn't part of the canopy).
     */
    private record Box(float x1, float y1, float z1, float x2, float y2, float z2, String texture, boolean tinted, float pivotY) {
        Box(float x1, float y1, float z1, float x2, float y2, float z2, String texture, boolean tinted) {
            this(x1, y1, z1, x2, y2, z2, texture, tinted, Float.NaN);
        }

        Box shifted(float dy) {
            return new Box(x1, y1 + dy, z1, x2, y2 + dy, z2, texture, tinted, pivotY + dy);
        }
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        List<Box> lower = lowerBoxes();
        List<Box> upper = upperBoxes();
        ModelFile lowerModel = blockModel(provider, "market_stall_lower", lower);
        ModelFile upperModel = blockModel(provider, "market_stall_upper", upper);
        var upperOpenModel = blockModel(provider, "market_stall_upper_open", upper);
        // The bunting: a flat strip of pennants on a string between the front posts, both sides showing.
        upperOpenModel.texture("bunting", provider.modLoc("block/market_bunting"))
                .element().from(2, 4.0F, 0.9F).to(14, 8.5F, 0.9F)
                .face(Direction.NORTH).texture("#bunting").uvs(0, 0, 16, 6).end()
                .face(Direction.SOUTH).texture("#bunting").uvs(16, 0, 0, 6).end()
                .end();
        provider.getVariantBuilder(Market.MARKET_STALL.get()).forAllStatesExcept(state -> {
            boolean isLower = state.getValue(MarketStallBlock.HALF) == DoubleBlockHalf.LOWER;
            ModelFile model = isLower ? lowerModel : state.getValue(MarketStallBlock.OPEN) ? upperOpenModel : upperModel;
            return ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(((int) state.getValue(MarketStallBlock.FACING).toYRot() + 180) % 360)
                    .build();
        }, MarketStallBlock.CANOPY);

        // The item: both halves in one model, small enough to fit a slot.
        var item = provider.itemModels().getBuilder("market_stall");
        textures(provider, item);
        for (Box box : lower) {
            add(item, box);
        }
        for (Box box : upper) {
            add(item, box.shifted(16));
        }
        item.transforms()
                .transform(ItemDisplayContext.GUI).rotation(30, 225, 0).translation(0, -3.5F, 0).scale(0.36F).end()
                .transform(ItemDisplayContext.GROUND).rotation(0, 0, 0).translation(0, 1, 0).scale(0.18F).end()
                .transform(ItemDisplayContext.FIXED).rotation(0, 0, 0).translation(0, -4, 0).scale(0.36F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_RIGHT_HAND).rotation(75, 45, 0).translation(0, 1.5F, 0).scale(0.25F).end()
                .transform(ItemDisplayContext.THIRD_PERSON_LEFT_HAND).rotation(75, 45, 0).translation(0, 1.5F, 0).scale(0.25F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_RIGHT_HAND).rotation(0, 45, 0).translation(0, -1, 0).scale(0.25F).end()
                .transform(ItemDisplayContext.FIRST_PERSON_LEFT_HAND).rotation(0, 225, 0).translation(0, -1, 0).scale(0.25F).end()
                .end();
    }

    private static <T extends ModelBuilder<T>> void textures(BlockStateProvider provider, T model) {
        model.texture("post", provider.mcLoc("block/stripped_spruce_log"))
                .texture("planks", provider.mcLoc("block/spruce_planks"))
                .texture("top", provider.mcLoc("block/birch_planks"))
                .texture("canvas", provider.mcLoc("block/white_wool"))
                .texture("particle", provider.mcLoc("block/spruce_planks"))
                .renderType("cutout");
    }

    private static net.neoforged.neoforge.client.model.generators.BlockModelBuilder blockModel(BlockStateProvider provider, String name,
            List<Box> boxes) {
        var model = provider.models().getBuilder(name);
        textures(provider, model);
        for (Box box : boxes) {
            add(model, box);
        }
        return model;
    }

    private static void add(ModelBuilder<?> model, Box box) {
        var element = model.element().from(box.x1(), box.y1(), box.z1()).to(box.x2(), box.y2(), box.z2());
        if (!Float.isNaN(box.pivotY())) {
            element.rotation().angle(CANOPY_ANGLE).axis(Direction.Axis.X).origin(8, box.pivotY(), CANOPY_PIVOT_Z).end();
        }
        element.allFaces((side, face) -> {
            face.texture(box.texture());
            if (box.tinted()) {
                face.tintindex(0);
            }
        });
    }

    /**
     * The counter, facing north: four corner posts, a plank cabinet with a rail across the top of its front, and three steps of
     * pale boards rising to the back, the front row's top 11 sixteenths up, the middle row's 12.5 and the back row's 14.
     */
    private static List<Box> lowerBoxes() {
        List<Box> boxes = new ArrayList<>();
        for (float[] corner : new float[][] {{0, 0}, {14, 0}, {0, 14}, {14, 14}}) {
            boxes.add(new Box(corner[0], 0, corner[1], corner[0] + 2, 16, corner[1] + 2, "#post", false));
        }
        boxes.add(new Box(1, 0, 1, 15, 10, 15, "#planks", false));
        boxes.add(new Box(2, 8.75F, 0.5F, 14, 10, 1, "#post", false));
        boxes.add(new Box(2, 1, 0.5F, 14, 2, 1, "#post", false));
        boxes.add(new Box(1, 10, 1, 15, 11, 6, "#top", false));
        boxes.add(new Box(1, 10, 6, 15, 12.5F, 11, "#top", false));
        boxes.add(new Box(1, 10, 11, 15, 14, 15, "#top", false));
        return boxes;
    }

    /**
     * The canopy, facing north: the corner posts going on up, the front ones to just under it, and the canvas, stripes of
     * colour (tint 0) and white across it, sloping down to the front at 22.5 degrees from its back edge, with a short valance
     * hanging along the front.
     */
    private static List<Box> upperBoxes() {
        List<Box> boxes = new ArrayList<>();
        boxes.add(new Box(0, 0, 0, 2, 9.25F, 2, "#post", false));
        boxes.add(new Box(14, 0, 0, 16, 9.25F, 2, "#post", false));
        boxes.add(new Box(0, 0, 14, 2, 14.5F, 16, "#post", false));
        boxes.add(new Box(14, 0, 14, 16, 14.5F, 16, "#post", false));
        // Where the canopy's front edge ends up once it's turned.
        double angle = Math.toRadians(-CANOPY_ANGLE);
        double reach = CANOPY_PIVOT_Z + CANOPY_OVERHANG;
        float frontY = (float) (CANOPY_PIVOT_Y - reach * Math.sin(angle));
        float frontZ = (float) (CANOPY_PIVOT_Z - reach * Math.cos(angle));
        for (int stripe = 0; stripe < 9; stripe++) {
            float x1 = -1 + stripe * 2;
            boolean coloured = stripe % 2 == 0;
            boxes.add(new Box(x1, CANOPY_PIVOT_Y - 0.25F, -CANOPY_OVERHANG, x1 + 2, CANOPY_PIVOT_Y + 0.25F, CANOPY_PIVOT_Z + 0.5F,
                    "#canvas", coloured, CANOPY_PIVOT_Y));
            boxes.add(new Box(x1, frontY - 2.0F, frontZ - 0.5F, x1 + 2, frontY + 0.1F, frontZ, "#canvas", coloured));
        }
        return boxes;
    }

    // --- Recipes

    /** A Market Stall from three wool (its canopy takes their colour), two sticks for posts, two planks and a barrel. */
    static void recipes(RecipeOutput output) {
        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ItemStack stall = MarketStallBlock.withCanopy(new ItemStack(Market.MARKET_STALL_ITEM.get()), color);
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, stall)
                    .pattern("WWW")
                    .pattern("R R")
                    .pattern("PBP")
                    .define('W', wool)
                    .define('R', Tags.Items.RODS_WOODEN)
                    .define('P', ItemTags.PLANKS)
                    .define('B', Items.BARREL)
                    .group("market_stall")
                    .unlockedBy("has_barrel", has(Items.BARREL))
                    .unlockedBy("has_wool", has(wool))
                    .save(output, io.github.reiko45.reikosfarming.ReikosFarming.id("market_stall/" + color.getName().toLowerCase(Locale.ROOT)));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Food villagers won't buy.
        tag.apply(Market.NOT_MARKET_GOODS).add(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH);
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Market.MARKET_STALL.get());
    }
}
