package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.grazing.RotationalGrazing;
import io.github.reiko45.reikosfarming.mill.Milling;
import io.github.reiko45.reikosfarming.pack.MillSweeps;
import io.github.reiko45.reikosfarming.pack.PackAnimals;
import io.github.reiko45.reikosfarming.textiles.Textiles;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;

/**
 * Recipes, tags and models for pack animals (Saddlebags and the Mill Sweep) and rotational grazing (the Pasture Gate and the
 * Grazing Plan). Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #blocks},
 * {@link #items}, {@link #entities} and {@link #models}. (It's a recipe provider only to share its helpers; it's never run on
 * its own.)
 */
final class PackGrazingData extends RecipeProvider {
    private PackGrazingData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Two leather bags joined by a rope strap.
        ShapedRecipeBuilder.shaped(RecipeCategory.TRANSPORTATION, PackAnimals.SADDLEBAGS_ITEM.get())
                .pattern("LRL")
                .pattern("L L")
                .define('L', Tags.Items.LEATHERS)
                .define('R', Textiles.ROPE_ITEM.get())
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // A plank crown wheel on a Mill Shaft, with a log for the arm out each side.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, MillSweeps.MILL_SWEEP_ITEM.get())
                .pattern(" P ")
                .pattern("LML")
                .pattern(" M ")
                .define('P', ItemTags.PLANKS)
                .define('L', ItemTags.LOGS)
                .define('M', Milling.MILL_SHAFT_ITEM.get())
                .unlockedBy("has_mill_shaft", has(Milling.MILL_SHAFT_ITEM.get()))
                .save(output);
        // Any wooden fence gate, painted white.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, RotationalGrazing.PASTURE_GATE_ITEM.get())
                .requires(ItemTags.FENCE_GATES)
                .requires(Tags.Items.DYES_WHITE)
                .unlockedBy("has_fence_gate", has(ItemTags.FENCE_GATES))
                .save(output);
        // A sketch of the paddocks in ink on paper, pinned to a board.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, RotationalGrazing.GRAZING_PLAN.get())
                .requires(Items.PAPER)
                .requires(ItemTags.WOODEN_SLABS)
                .requires(Tags.Items.DYES_BLACK)
                .unlockedBy("has_pasture_gate", has(RotationalGrazing.PASTURE_GATE_ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(MillSweeps.MILL_SWEEP.get(), RotationalGrazing.PASTURE_GATE.get());
        // A gate fences join and Farm Dogs open, and that closes a pen in.
        tag.apply(BlockTags.FENCE_GATES).add(RotationalGrazing.PASTURE_GATE.get());
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // What a led donkey or mule in Saddlebags picks up as it walks: the harvest, and what the animals give.
        tag.apply(PackAnimals.PICKUP)
                .addTag(Tags.Items.CROPS)
                .addTag(Tags.Items.SEEDS)
                .addTag(Tags.Items.FOODS_FRUIT)
                .addTag(Tags.Items.FOODS_VEGETABLE)
                .addTag(Tags.Items.FOODS_BERRY)
                .addTag(Tags.Items.MUSHROOMS)
                .addTag(Tags.Items.EGGS)
                .addTag(Tags.Items.FEATHERS)
                .addTag(Tags.Items.LEATHERS)
                .addTag(ItemTags.WOOL)
                .add(Items.APPLE, Items.SWEET_BERRIES, Items.GLOW_BERRIES, Items.SUGAR_CANE, Items.BAMBOO, Items.CACTUS, Items.PUMPKIN,
                        Items.MELON, Items.MELON_SLICE, Items.COCOA_BEANS, Items.HONEYCOMB, Items.RABBIT_HIDE);
    }

    static void entities(Function<TagKey<EntityType<?>>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<EntityType<?>>> tag) {
        // The animals that carry Saddlebags and go in pack strings.
        tag.apply(PackAnimals.PACK_ANIMALS).add(EntityType.DONKEY, EntityType.MULE);
        // The animals that walk a Mill Sweep round.
        tag.apply(MillSweeps.MILL_WALKERS).add(EntityType.DONKEY, EntityType.MULE, EntityType.HORSE);
        // The animals that graze a paddock's grass.
        tag.apply(RotationalGrazing.GRAZERS).add(EntityType.COW, EntityType.MOOSHROOM, EntityType.SHEEP, EntityType.GOAT,
                EntityType.HORSE, EntityType.DONKEY, EntityType.MULE, EntityType.LLAMA, EntityType.CAMEL);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        // The Pasture Gate: vanilla's gate, in whitewashed timber.
        provider.fenceGateBlock(RotationalGrazing.PASTURE_GATE.get(), provider.modLoc("block/pasture_gate"));
        provider.itemModels().getBuilder("pasture_gate").parent(new ModelFile.UncheckedModelFile(provider.modLoc("block/pasture_gate")));
        millSweep(provider);
        provider.itemModels().basicItem(PackAnimals.SADDLEBAGS_ITEM.get());
        provider.itemModels().basicItem(RotationalGrazing.GRAZING_PLAN.get());
    }

    /**
     * The Mill Sweep's post: an upright stripped log banded with iron where the arm's collar turns, under a plank crown wheel
     * with a cap. The arm itself is drawn turning by its renderer; in the inventory it shows as a flat picture of the whole sweep.
     */
    private static void millSweep(BlockStateProvider provider) {
        BlockModelBuilder model = provider.models().getBuilder("mill_sweep")
                .parent(provider.models().getExistingFile(provider.mcLoc("block/block")))
                .texture("particle", provider.mcLoc("block/stripped_spruce_log"))
                .texture("post", provider.mcLoc("block/stripped_spruce_log"))
                .texture("post_end", provider.mcLoc("block/stripped_spruce_log_top"))
                .texture("crown", provider.mcLoc("block/spruce_planks"))
                .texture("band", provider.mcLoc("block/iron_block"));
        element(model, 6, 0, 6, 10, 12, 10, "#post", "#post_end");
        element(model, 5.75F, 9, 5.75F, 10.25F, 10, 10.25F, "#band", "#band");
        element(model, 3, 12, 3, 13, 14, 13, "#crown", "#crown");
        element(model, 5, 14, 5, 11, 16, 11, "#crown", "#post_end");
        provider.simpleBlock(MillSweeps.MILL_SWEEP.get(), model);
        provider.itemModels().basicItem(MillSweeps.MILL_SWEEP_ITEM.get());
    }

    /** A box with {@code side} round it and {@code end} on its top and bottom, its faces on the block's edge culled. */
    private static void element(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2, String side,
            String end) {
        model.element().from(x1, y1, z1).to(x2, y2, z2)
                .allFaces((direction, face) -> {
                    face.texture(direction.getAxis() == net.minecraft.core.Direction.Axis.Y ? end : side);
                    if (direction == net.minecraft.core.Direction.DOWN && y1 == 0) {
                        face.cullface(direction);
                    }
                })
                .end();
    }
}
