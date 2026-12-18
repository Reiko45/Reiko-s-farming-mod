package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.basketry.Basketry;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.breed.Mohair;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.dairy.CulturedDairy;
import io.github.reiko45.reikosfarming.dyeing.Dyeing;
import io.github.reiko45.reikosfarming.harvestdecor.HarvestDecor;
import io.github.reiko45.reikosfarming.knitting.Knitting;
import io.github.reiko45.reikosfarming.knitting.SpinningRecipe;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.pigfarm.PigFarming;
import io.github.reiko45.reikosfarming.pigfarm.PigstyBlock;
import io.github.reiko45.reikosfarming.pigfarm.SwillTroughBlock;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.shearing.Shearing;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import io.github.reiko45.reikosfarming.textiles.WeavingRecipe;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentPredicate;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Recipes, tags and models for pig farming (the Swill Trough and the Pigsty) and for the Angora goat's mohair. Kept apart
 * from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities}
 * and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class PigFarmData extends RecipeProvider {
    private PigFarmData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A long, low box of planks with iron bands round it, for the slops.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, PigFarming.SWILL_TROUGH_ITEM.get())
                .pattern("PIP")
                .pattern("PPP")
                .define('P', ItemTags.PLANKS)
                .define('I', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_carrot", has(Items.CARROT))
                .save(output);
        // A shelter: a slab roof over plank walls, and a bale of hay for its first bedding.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, PigFarming.PIGSTY_ITEM.get())
                .pattern("SSS")
                .pattern("P P")
                .pattern("PHP")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('P', ItemTags.PLANKS)
                .define('H', Items.HAY_BLOCK)
                .unlockedBy("has_carrot", has(Items.CARROT))
                .save(output);

        Item mohair = Mohair.MOHAIR.get();
        // Two Mohair spin into two Mohair Yarn, in the fiber's colour.
        output.accept(ReikosFarming.id("spinning/mohair_yarn"), new SpinningRecipe(Ingredient.of(mohair), Mohair.MOHAIR_PER_SPIN,
                SpinningRecipe.DEFAULT_SPINS, new ItemStack(Knitting.MOHAIR_YARN.get(), Mohair.MOHAIR_PER_SPIN)), null);
        // Two weave into a Woolen Cloth of their colour on the Weaving Loom.
        output.accept(ReikosFarming.id("weaving/woolen_cloth_from_mohair"), new WeavingRecipe(Ingredient.of(mohair),
                Mohair.MOHAIR_PER_CLOTH, WeavingRecipe.DEFAULT_PASSES, new ItemStack(Textiles.WOOLEN_CLOTH.get())), null);
        // Four make a block of wool of their colour, like llama fiber: natural (undyed) mohair makes white wool.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_WOOL)
                .requires(DataComponentIngredient.of(true, DataComponentPredicate.EMPTY, mohair), Mohair.MOHAIR_PER_WOOL)
                .group("wool_from_mohair")
                .unlockedBy("has_mohair", has(mohair))
                .save(output, ReikosFarming.id("white_wool_from_mohair"));
        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, wool)
                    .requires(DataComponentIngredient.of(false, Dyeing.DYE_COLOR.get(), color, mohair), Mohair.MOHAIR_PER_WOOL)
                    .group("wool_from_mohair")
                    .unlockedBy("has_mohair", has(mohair))
                    .save(output, ReikosFarming.id(color.getName() + "_wool_from_" + color.getName() + "_mohair"));
        }
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Swill: kitchen and farm scraps a pig will eat from the trough. What pigs eat anyway, vegetables, fruit and bread,
        // and the leftovers of the mod's kitchens: stale bread, spent brewing grain, okara, oil cake, beet pulp, buttermilk
        // and the odd rotten egg.
        tag.apply(PigFarming.SWILL)
                .addTag(ItemTags.PIG_FOOD)
                .addTag(Tags.Items.FOODS_VEGETABLE)
                .addTag(Tags.Items.FOODS_FRUIT)
                .addTag(Tags.Items.FOODS_BREAD)
                .add(Items.APPLE, Items.MELON_SLICE, Items.PUMPKIN, Items.SWEET_BERRIES, Items.BREAD)
                .add(BreadBoxes.STALE_BREAD.get(), Brewing.SPENT_GRAIN.get(), SoyFoods.OKARA.get(), OilPressing.OIL_CAKE.get(),
                        SugarBeets.BEET_PULP.get(), CulturedDairy.BUTTERMILK.get(), Basketry.ROTTEN_EGG.get());
        // Bedding for the Pigsty: wheat straw, or a whole bale of hay or straw (worth nine).
        tag.apply(PigFarming.BEDDING).add(Items.WHEAT, Items.HAY_BLOCK, HarvestDecor.STRAW_BALE_ITEM.get());

        // Mohair takes dye in the Dye Vat and keeps in Produce Crates, like llama fiber.
        tag.apply(Dyeing.VAT_DYEABLE).add(Mohair.MOHAIR.get());
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Mohair.MOHAIR.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(PigFarming.SWILL_TROUGH.get(), PigFarming.PIGSTY.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Pigs live in a Pigsty; Angora goats go to the Shearing Station (only Angoras grow mohair: other goats aren't shorn).
        tag.apply(PigFarming.PIGS).add(EntityType.PIG);
        tag.apply(Shearing.SHEARS).add(EntityType.GOAT);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        /** How high the swill stands in the trough at each fill. */
        private static final float[] SWILL_TOPS = {0, 4.5F, 5.5F, 6.5F, 7.5F};

        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            swillTrough();
            pigsty();
            provider.itemModels().basicItem(Mohair.MOHAIR.get());
        }

        private BlockModelBuilder model(String name) {
            return provider.models().getBuilder(name).parent(provider.models().getExistingFile(provider.mcLoc("block/block")));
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
         * The Swill Trough: a low, weathered plank trough on two log feet, running east-west (turned for north-south), with two
         * iron bands round it. Swill rises inside it in quarters. It matches SwillTroughBlock's shape.
         */
        private void swillTrough() {
            ModelFile[] troughs = new ModelFile[SwillTroughBlock.MAX_FILL + 1];
            for (int fill = 0; fill <= SwillTroughBlock.MAX_FILL; fill++) {
                BlockModelBuilder trough = model(fill == 0 ? "swill_trough" : "swill_trough_fill" + fill)
                        .texture("particle", provider.modLoc("block/swill_trough"))
                        .texture("wood", provider.modLoc("block/swill_trough"))
                        .texture("feet", provider.mcLoc("block/stripped_dark_oak_log"))
                        .texture("band", provider.mcLoc("block/iron_block"))
                        .texture("swill", provider.modLoc("block/swill_trough_swill"));
                box(trough, 1, 0, 2, 3, 2, 14, "#feet");
                box(trough, 13, 0, 2, 15, 2, 14, "#feet");
                box(trough, 0, 2, 3, 16, 3, 13, "#wood");
                box(trough, 0, 3, 2, 16, 8, 4, "#wood");
                box(trough, 0, 3, 12, 16, 8, 14, "#wood");
                box(trough, 0, 3, 4, 1.5F, 8, 12, "#wood");
                box(trough, 14.5F, 3, 4, 16, 8, 12, "#wood");
                // The bands stand a hair proud of the boards, round the outside only.
                for (float x : new float[] {4, 11}) {
                    trough.element().from(x, 2.5F, 1.75F).to(x + 1, 7, 14.25F)
                            .face(Direction.NORTH).texture("#band").uvs(0, 0, 1, 4.5F).end()
                            .face(Direction.SOUTH).texture("#band").uvs(0, 0, 1, 4.5F).end()
                            .face(Direction.DOWN).texture("#band").uvs(0, 0, 1, 12.5F).end()
                            .end();
                }
                if (fill > 0) {
                    trough.element().from(1.5F, 3, 4).to(14.5F, SWILL_TOPS[fill], 12)
                            .face(Direction.UP).texture("#swill").uvs(1.5F, 4, 14.5F, 12).end()
                            .end();
                }
                troughs[fill] = trough;
            }
            provider.getVariantBuilder(PigFarming.SWILL_TROUGH.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(troughs[state.getValue(SwillTroughBlock.FILL)])
                    .rotationY(state.getValue(SwillTroughBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                    .build());
            provider.simpleBlockItem(PigFarming.SWILL_TROUGH.get(), troughs[2]);
        }

        /**
         * The Pigsty: a lean-to of planks on a packed mud floor, open at the front, under a sloping slab roof that's higher at
         * the front. Bedded, its floor is spread with straw. It matches PigstyBlock's shape; the open side faces FACING.
         */
        private void pigsty() {
            ModelFile[] sties = new ModelFile[2];
            for (int bedded = 0; bedded <= 1; bedded++) {
                BlockModelBuilder sty = model(bedded == 0 ? "pigsty" : "pigsty_bedded")
                        .texture("particle", provider.mcLoc("block/spruce_planks"))
                        .texture("planks", provider.mcLoc("block/spruce_planks"))
                        .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                        .texture("floor", provider.mcLoc("block/packed_mud"))
                        .texture("roof", provider.mcLoc("block/dark_oak_planks"))
                        .texture("straw", provider.modLoc("block/straw_bale_top"));
                box(sty, 0, 0, 0, 16, 2, 16, "#floor");
                if (bedded == 1) {
                    box(sty, 1, 2, 1, 15, 3, 14, "#straw");
                }
                // Back wall, side walls, and two posts at the open front holding the roof up.
                box(sty, 0, 2, 14, 16, 11, 16, "#planks");
                box(sty, 0, 2, 2, 1.5F, 9, 14, "#planks");
                box(sty, 14.5F, 2, 2, 16, 9, 14, "#planks");
                box(sty, 0, 2, 0, 2, 14, 2, "#post");
                box(sty, 14, 2, 0, 16, 14, 2, "#post");
                // The roof: one board tilted down towards the back (a positive turn about x lifts the north, open, end).
                sty.element().from(-0.5F, 12, -1).to(16.5F, 13.5F, 17)
                        .rotation().angle(22.5F).axis(Direction.Axis.X).origin(8, 12.5F, 8).end()
                        .allFaces((side, face) -> face.texture("#roof").uvs(0, 0, 16, side.getAxis() == Direction.Axis.Y ? 16 : 1.5F))
                        .end();
                sties[bedded] = sty;
            }
            provider.getVariantBuilder(PigFarming.PIGSTY.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(sties[state.getValue(PigstyBlock.BEDDED) ? 1 : 0])
                    .rotationY(((int) state.getValue(PigstyBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(PigFarming.PIGSTY.get(), sties[1]);
        }
    }
}
