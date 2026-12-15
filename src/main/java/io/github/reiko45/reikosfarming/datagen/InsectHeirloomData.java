package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.florist.Floristry;
import io.github.reiko45.reikosfarming.heirloom.Heirlooms;
import io.github.reiko45.reikosfarming.heirloom.SeedSavingRecipe;
import io.github.reiko45.reikosfarming.insect.FireflyJarBlock;
import io.github.reiko45.reikosfarming.insect.GardenInsects;
import java.util.function.Function;
import net.minecraft.core.Direction;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for heirloom seeds (seed saving) and for butterflies and fireflies (the Bug Net and the Firefly
 * Jar). Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #blocks} and {@link #models}.
 * (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class InsectHeirloomData extends RecipeProvider {
    private InsectHeirloomData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Seeds (or a gold crop) with a sheet of Paper: heirloom seed.
        SpecialRecipeBuilder.special(SeedSavingRecipe::new).save(output, ReikosFarming.id("seed_saving"));
        // A hoop of string on a long stick.
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, GardenInsects.BUG_NET.get())
                .pattern(" SS")
                .pattern(" SS")
                .pattern("R  ")
                .define('S', Tags.Items.STRINGS)
                .define('R', Tags.Items.RODS_WOODEN)
                .unlockedBy("has_string", has(Tags.Items.STRINGS))
                .save(output);
        // Three fireflies in a glass bottle.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.DECORATIONS, GardenInsects.FIREFLY_JAR_ITEM.get())
                .requires(Items.GLASS_BOTTLE)
                .requires(GardenInsects.FIREFLY.get(), FireflyJarBlock.FIREFLIES)
                .unlockedBy("has_firefly", has(GardenInsects.FIREFLY.get()))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        // Crops whose seed can be saved as heirloom seed: every crop, and HarvestCraft's (not its tree fruit). The pitcher plant is
        // in minecraft:crops but isn't a crop block, so it never counts.
        var heirloomCrops = tag.apply(Heirlooms.HEIRLOOM_CROPS).addTag(BlockTags.CROPS);
        HarvestCraftTagsProviders.cropBlocks().forEach(heirloomCrops::addOptional);

        // Flowers butterflies come to and settle on: every flower (wildflowers and blossoming hedges among them) and the cut
        // flowers grown for the Florist's Bench.
        var butterflyFlowers = tag.apply(GardenInsects.BUTTERFLY_FLOWERS).addTag(BlockTags.FLOWERS)
                .remove(Blocks.CHORUS_FLOWER, Blocks.SPORE_BLOSSOM);
        Floristry.CUT_FLOWERS.forEach(flower -> butterflyFlowers.add(flower.crop().get()));
        // What fireflies come out over: the same flowers, and long grass and ferns.
        tag.apply(GardenInsects.FIREFLY_PLANTS).addTag(GardenInsects.BUTTERFLY_FLOWERS)
                .add(Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN, Blocks.LARGE_FERN);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        ModelFile standing = jar(provider, "firefly_jar", 0);
        ModelFile hanging = jar(provider, "firefly_jar_hanging", 2);
        provider.getVariantBuilder(GardenInsects.FIREFLY_JAR.get()).forAllStatesExcept(state -> ConfiguredModel.builder()
                .modelFile(state.getValue(FireflyJarBlock.HANGING) ? hanging : standing).build(), FireflyJarBlock.WATERLOGGED);
        provider.itemModels().basicItem(GardenInsects.FIREFLY_JAR_ITEM.get());
    }

    /**
     * A glass jar six pixels across and seven tall with a cork in its neck, {@code lift} pixels up from the floor of the block;
     * hanging, a loop of string runs from its cork to the ceiling. The glass and the fireflies inside it glow at full
     * brightness.
     */
    private static ModelFile jar(BlockStateProvider provider, String name, int lift) {
        BlockModelBuilder model = provider.models().getBuilder(name)
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .renderType("cutout")
                .texture("particle", provider.modLoc("block/firefly_jar"))
                .texture("jar", provider.modLoc("block/firefly_jar"));
        // The jar: its sides, and its bottom.
        model.element().from(5, lift, 5).to(11, lift + 7, 11).allFaces((side, face) -> {
            if (side.getAxis() == Direction.Axis.Y) {
                face.texture("#jar").uvs(0, 9, 6, 15);
            } else {
                face.texture("#jar").uvs(0, 0, 6, 7);
            }
            face.emissivity(15, 15).ao(false);
        });
        // The fireflies inside, seen through the glass: a smaller box drawn inside the jar.
        model.element().from(6, lift + 1, 6).to(10, lift + 6, 10).allFaces((side, face) -> {
            if (side.getAxis() != Direction.Axis.Y) {
                face.texture("#jar").uvs(7, 9, 11, 14).emissivity(15, 15).ao(false);
            }
        });
        // The cork.
        model.element().from(6, lift + 7, 6).to(10, lift + 9, 10).allFaces((side, face) -> {
            if (side.getAxis() == Direction.Axis.Y) {
                face.texture("#jar").uvs(8, 3, 12, 7);
            } else {
                face.texture("#jar").uvs(8, 0, 12, 2);
            }
        });
        if (lift > 0) {
            // The string it hangs by, two crossed strands.
            model.element().from(8, lift + 9, 6.5F).to(8, 16, 9.5F)
                    .face(Direction.EAST).texture("#jar").uvs(13, 0, 16, 16 - lift - 9).end()
                    .face(Direction.WEST).texture("#jar").uvs(13, 0, 16, 16 - lift - 9).end();
            model.element().from(6.5F, lift + 9, 8).to(9.5F, 16, 8)
                    .face(Direction.NORTH).texture("#jar").uvs(13, 0, 16, 16 - lift - 9).end()
                    .face(Direction.SOUTH).texture("#jar").uvs(13, 0, 16, 16 - lift - 9).end();
        }
        return model;
    }
}
