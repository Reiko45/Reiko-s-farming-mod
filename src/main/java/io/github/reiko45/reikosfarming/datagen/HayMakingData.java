package io.github.reiko45.reikosfarming.datagen;

import com.reiko.cars.registry.ModItems;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.HayMaking;
import io.github.reiko45.reikosfarming.tractor.HayRowBlock;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for haymaking with the tractor: the Mower, the Tedder and the rows of hay they leave. Kept apart
 * from the providers so they stay readable. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class HayMakingData extends RecipeProvider {
    private HayMakingData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // A Mower: an iron hood over a cutter bar of shears, with a grindstone for the gearbox that spins the discs.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HayMaking.MOWER.get())
                .pattern("III")
                .pattern("SGS")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('S', Items.SHEARS)
                .define('G', Items.GRINDSTONE)
                .unlockedBy("has_baler", has(HayBaling.BALER.get()))
                .unlockedBy("has_hay_block", has(Items.HAY_BLOCK))
                .save(output);
        // A Tedder: an iron toolbar with iron-bar tines on its rotors, which run on one of Reiko's Car Mod's tires.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, HayMaking.TEDDER.get())
                .pattern("III")
                .pattern("BTB")
                .define('I', Tags.Items.INGOTS_IRON)
                .define('B', Items.IRON_BARS)
                .define('T', ModItems.TIRE.get())
                .unlockedBy("has_mower", has(HayMaking.MOWER.get()))
                .unlockedBy("has_baler", has(HayBaling.BALER.get()))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // The Mower cuts what the Hay Baler cuts: grass and ferns.
        tag.apply(HayMaking.MOWER_CUTS).addTag(HayBaling.BALER_CUTS);
    }

    // --- Models

    /**
     * Rows of hay: a layer as wide as the block, heaped up in a stepped mound once it's thicker than two pixels, in the colour of
     * how far it's dried. A row the Tedder has turned is drawn loose, with gaps between the strands.
     */
    static void models(BlockStateProvider provider) {
        int heights = HayRowBlock.height(HayRowBlock.MAX_CUTTINGS);
        ModelFile[][][] models = new ModelFile[HayRowBlock.STAGES.length][heights][2];
        for (int stage = 0; stage < HayRowBlock.STAGES.length; stage++) {
            for (int height = 1; height <= heights; height++) {
                for (int tedded = 0; tedded < 2; tedded++) {
                    models[stage][height - 1][tedded] = row(provider, HayRowBlock.STAGES[stage], height, tedded == 1);
                }
            }
        }
        provider.getVariantBuilder(HayMaking.HAY_ROW.get()).forAllStates(state -> ConfiguredModel.builder()
                .modelFile(models[HayRowBlock.stage(state.getValue(HayRowBlock.DRYNESS))][HayRowBlock.height(state.getValue(HayRowBlock.CUTTINGS)) - 1]
                        [state.getValue(HayRowBlock.TEDDED) ? 1 : 0])
                .build());

        provider.itemModels().basicItem(HayMaking.MOWER.get());
        provider.itemModels().basicItem(HayMaking.TEDDER.get());
    }

    private static ModelFile row(BlockStateProvider provider, String stage, int height, boolean tedded) {
        String texture = "block/hay_row_" + stage + (tedded ? "_tedded" : "");
        BlockModelBuilder model = provider.models().getBuilder("hay_row_" + stage + "_" + height + (tedded ? "_tedded" : ""))
                .renderType("cutout")
                .ao(false)
                .texture("particle", ReikosFarming.id(texture))
                .texture("hay", ReikosFarming.id(texture));
        layer(model, 0, 0, Math.min(height, 2));
        if (height > 2) {
            layer(model, 2, 2, Math.min(height, 5));
        }
        if (height > 5) {
            layer(model, 4, 5, height);
        }
        return model;
    }

    /** A layer of hay from {@code inset} pixels in from each side, from {@code y1} up to {@code y2}. */
    private static void layer(BlockModelBuilder model, int inset, int y1, int y2) {
        model.element().from(inset, y1, inset).to(16 - inset, y2, 16 - inset)
                .allFaces((face, builder) -> {
                    builder.texture("#hay");
                    if (face == net.minecraft.core.Direction.DOWN && y1 == 0) {
                        builder.cullface(face);
                    }
                })
                .end();
    }
}
