package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.beef.BeefGrade;
import io.github.reiko45.reikosfarming.beef.BeefGrades;
import io.github.reiko45.reikosfarming.beef.FeedBunkBlock;
import io.github.reiko45.reikosfarming.beef.Feedlots;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.buffalo.WaterBuffaloes;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.cane.CanePressing;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.oil.OilPressing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.rootcrop.SugarBeets;
import io.github.reiko45.reikosfarming.soy.SoyFoods;
import io.github.reiko45.reikosfarming.tags.ModTags;
import io.github.reiko45.reikosfarming.yak.Yaks;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;

/**
 * Recipes, tags and models for beef cattle: the Feed Bunk, Finishing Ration and graded beef. Kept apart from the providers so they
 * stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks}, {@link #entities}, {@link #models} and
 * {@link #itemModels}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class BeefData extends RecipeProvider {
    private BeefData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A trough of smooth stone under a neck rail of iron bars.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Feedlots.FEED_BUNK_ITEM.get())
                .pattern("BBB")
                .pattern("S S")
                .pattern("SSS")
                .define('B', Items.IRON_BARS)
                .define('S', Items.SMOOTH_STONE)
                .unlockedBy("has_beef", has(Items.BEEF))
                .save(output);
        // Two grain, rolled with feed, hay or a pressing's leftovers, make three rations.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Feedlots.FINISHING_RATION.get(), Feedlots.RATIONS_PER_CRAFT)
                .requires(Feedlots.RATION_GRAINS)
                .requires(Feedlots.RATION_GRAINS)
                .requires(Feedlots.RATION_MIXERS)
                .unlockedBy("has_wheat", has(Items.WHEAT))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(Feedlots.RATIONS).add(Feedlots.FINISHING_RATION.get());
        tag.apply(Feedlots.RATION_GRAINS).addTag(Distilling.MASH_GRAINS).addTag(ModTags.Items.GRAIN);
        tag.apply(Feedlots.RATION_MIXERS).add(ModRegistries.ANIMAL_FEED.get(), Items.HAY_BLOCK, OilPressing.OIL_CAKE.get(),
                SoyFoods.OKARA.get(), SugarBeets.BEET_PULP.get(), Brewing.SPENT_GRAIN.get(), CanePressing.MOLASSES.get());
        // What beef cattle drop that's graded.
        tag.apply(BeefGrades.GRADED_DROPS).add(Items.BEEF, Items.COOKED_BEEF);
        tag.apply(ModTags.Items.CRATE_STORABLE).add(Feedlots.FINISHING_RATION.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_PICKAXE).add(Feedlots.FEED_BUNK.get());
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // Beef cattle: cows, water buffalo and yaks, which give beef.
        tag.apply(Feedlots.BEEF_CATTLE).add(EntityType.COW, WaterBuffaloes.ENTITY.get(), Yaks.ENTITY.get());
    }

    // --- Models

    /** The Feed Bunk's block and item models. */
    static void models(BlockStateProvider provider) {
        new Models(provider).feedBunk();
    }

    /**
     * Finishing Ration, and raw beef and raw ribeye looking more marbled the better they grade: vanilla's raw beef model (and the
     * mod's ribeye's) with an override for each grade. The ribeye's own model is made first, in {@code ModItemModelProvider}.
     */
    static void itemModels(ItemModelProvider provider) {
        provider.basicItem(Feedlots.FINISHING_RATION.get());
        ItemModelBuilder beef = provider.getBuilder("minecraft:item/beef")
                .parent(new ModelFile.UncheckedModelFile("item/generated"))
                .texture("layer0", provider.mcLoc("item/beef"));
        ItemModelBuilder ribeye = provider.getBuilder(Butchery.RAW_RIBEYE.getId().getPath());
        for (BeefGrade grade : BeefGrade.values()) {
            String beefName = "graded_beef_" + grade.getSerializedName();
            String ribeyeName = "graded_ribeye_" + grade.getSerializedName();
            ModelFile gradedBeef = provider.withExistingParent(beefName, provider.mcLoc("item/generated"))
                    .texture("layer0", provider.modLoc("item/" + beefName));
            ModelFile gradedRibeye = provider.withExistingParent(ribeyeName, provider.mcLoc("item/generated"))
                    .texture("layer0", provider.modLoc("item/" + ribeyeName));
            beef.override().predicate(BeefGrades.MODEL_PROPERTY, grade.modelValue()).model(gradedBeef).end();
            ribeye.override().predicate(BeefGrades.MODEL_PROPERTY, grade.modelValue()).model(gradedRibeye).end();
        }
    }

    private static final class Models {
        /** How high the ration stands in the trough at each fill. */
        private static final float[] RATION_TOPS = {0, 2.75F, 3.5F, 4.25F, 4.75F};

        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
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
         * The Feed Bunk, facing north: a concrete trough at the north (a high outer wall, a low lip on the pen's side), and at the
         * south a galvanized steel neck rail on two posts, with a top rail, a neck rail at a cow's neck and two uprights between
         * them. Ration rises in the trough in quarters. It matches FeedBunkBlock's shape.
         */
        void feedBunk() {
            ModelFile[] bunks = new ModelFile[FeedBunkBlock.MAX_FILL + 1];
            for (int fill = 0; fill <= FeedBunkBlock.MAX_FILL; fill++) {
                BlockModelBuilder bunk = model(fill == 0 ? "feed_bunk" : "feed_bunk_fill" + fill)
                        .texture("particle", provider.modLoc("block/feed_bunk"))
                        .texture("concrete", provider.modLoc("block/feed_bunk"))
                        .texture("rail", provider.modLoc("block/feed_bunk_rail"))
                        .texture("ration", provider.modLoc("block/feed_bunk_ration"));
                // The trough: its floor, the high outer wall, the low lip on the pen's side, and its two ends.
                box(bunk, 0, 0, 1, 16, 2, 12, "#concrete");
                box(bunk, 0, 2, 1, 16, 7, 2.5F, "#concrete");
                box(bunk, 0, 2, 10.5F, 16, 5, 12, "#concrete");
                box(bunk, 0, 2, 2.5F, 1.5F, 6, 10.5F, "#concrete");
                box(bunk, 14.5F, 2, 2.5F, 16, 6, 10.5F, "#concrete");
                // The rail: two posts, the top rail, the neck rail, and two uprights between them.
                box(bunk, 0, 0, 13, 2, 16, 15, "#rail");
                box(bunk, 14, 0, 13, 16, 16, 15, "#rail");
                box(bunk, 2, 14, 13.25F, 14, 15.5F, 14.75F, "#rail");
                box(bunk, 2, 8, 13.25F, 14, 9.5F, 14.75F, "#rail");
                box(bunk, 5.25F, 9.5F, 13.5F, 6.25F, 14, 14.5F, "#rail");
                box(bunk, 9.75F, 9.5F, 13.5F, 10.75F, 14, 14.5F, "#rail");
                if (fill > 0) {
                    bunk.element().from(1.5F, 2, 2.5F).to(14.5F, RATION_TOPS[fill], 10.5F)
                            .face(Direction.UP).texture("#ration").uvs(1.5F, 2.5F, 14.5F, 10.5F).end()
                            .end();
                }
                bunks[fill] = bunk;
            }
            provider.getVariantBuilder(Feedlots.FEED_BUNK.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(bunks[state.getValue(FeedBunkBlock.FILL)])
                    .rotationY(((int) state.getValue(FeedBunkBlock.FACING).toYRot() + 180) % 360)
                    .build());
            provider.simpleBlockItem(Feedlots.FEED_BUNK.get(), bunks[3]);
        }
    }
}
