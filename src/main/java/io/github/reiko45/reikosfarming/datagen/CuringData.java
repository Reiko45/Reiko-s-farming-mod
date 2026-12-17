package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.butchery.Butchery;
import io.github.reiko45.reikosfarming.butchery.ButcheringRecipe;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.curing.Curing;
import io.github.reiko45.reikosfarming.curing.CuringRackBlock;
import io.github.reiko45.reikosfarming.curing.CuringRecipe;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.pepper.HotPeppers;
import io.github.reiko45.reikosfarming.preserve.HerbPreserves;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.spice.SpiceGarden;
import io.github.reiko45.reikosfarming.spread.SpreadCrop;
import io.github.reiko45.reikosfarming.tags.ModTags;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.core.Direction;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;

/**
 * Recipes, tags and models for the curing cellar: the Curing Rack, hams and sausages, what they cure into and the slices they're
 * cut into. Kept apart from the providers so they stay readable; they call {@link #recipes}, {@link #items}, {@link #blocks} and
 * {@link #models}. (It's a recipe provider only to share its helpers; it's never run on its own.)
 */
final class CuringData extends RecipeProvider {
    /** How long each cures in the dark, in ticks: a ham two days, a salami one, a thinner pepperoni three quarters of one. */
    static final int PROSCIUTTO_TIME = 48000;
    static final int SALAMI_TIME = 24000;
    static final int PEPPERONI_TIME = 18000;

    private CuringData() {
        super(null, null);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // The Curing Rack: two wooden rails with iron hooks under them.
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Curing.CURING_RACK_ITEM.get())
                .pattern("SSS")
                .pattern("N N")
                .define('S', ItemTags.WOODEN_SLABS)
                .define('N', Tags.Items.NUGGETS_IRON)
                .unlockedBy("has_porkchop", has(Items.PORKCHOP))
                .unlockedBy("has_sausage_casing", has(Butchery.SAUSAGE_CASING.get()))
                .save(output);

        // A leg of pork: three porkchops tied up with string. Rubbed with two salt, it's ready to hang.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Curing.FRESH_HAM.get())
                .requires(Items.PORKCHOP, 3)
                .requires(Tags.Items.STRINGS)
                .unlockedBy("has_porkchop", has(Items.PORKCHOP))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Curing.SALTED_HAM.get())
                .requires(Curing.FRESH_HAM.get())
                .requires(HerbPreserves.C_SALT)
                .requires(HerbPreserves.C_SALT)
                .unlockedBy("has_fresh_ham", has(Curing.FRESH_HAM.get()))
                .save(output);
        // A casing stuffed with two ground meat, salt and a spice: garlic or black pepper for a salami, hot pepper for a pepperoni.
        Item casing = Butchery.SAUSAGE_CASING.get();
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Curing.RAW_SALAMI.get())
                .requires(casing)
                .requires(Butchery.SAUSAGE_MEATS)
                .requires(Butchery.SAUSAGE_MEATS)
                .requires(HerbPreserves.C_SALT)
                .requires(Curing.SALAMI_SPICES)
                .unlockedBy("has_sausage_casing", has(casing))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Curing.RAW_PEPPERONI.get())
                .requires(casing)
                .requires(Butchery.SAUSAGE_MEATS)
                .requires(Butchery.SAUSAGE_MEATS)
                .requires(HerbPreserves.C_SALT)
                .requires(Curing.PEPPERONI_SPICES)
                .unlockedBy("has_sausage_casing", has(casing))
                .save(output);

        // What cures on the rack, and how long it takes in the dark (a root cellar halves it).
        cure(output, "prosciutto", Curing.SALTED_HAM.get(), Curing.PROSCIUTTO.get(), PROSCIUTTO_TIME);
        cure(output, "salami", Curing.RAW_SALAMI.get(), Curing.SALAMI.get(), SALAMI_TIME);
        cure(output, "pepperoni", Curing.RAW_PEPPERONI.get(), Curing.PEPPERONI.get(), PEPPERONI_TIME);

        // Sliced on a Butchery Block: a prosciutto into eight slices, a salami or pepperoni into four. With HarvestCraft's food,
        // its pepperoni is what pepperoni slices into.
        butcher(output, "prosciutto", Curing.PROSCIUTTO.get(), 4, new ItemStack(Curing.PROSCIUTTO_SLICES.get(), 8));
        butcher(output, "salami", Curing.SALAMI.get(), 2, new ItemStack(Curing.SALAMI_SLICES.get(), 4));
        var foodExtended = new ModLoadedCondition(HarvestCraftCompat.FOOD_EXTENDED);
        butcher(output.withConditions(new NotCondition(foodExtended)), "pepperoni", Curing.PEPPERONI.get(), 2,
                new ItemStack(Curing.PEPPERONI_SLICES.get(), 4));
        butcher(output.withConditions(foodExtended), "pepperoni_harvestcraft", Curing.PEPPERONI.get(), 2,
                new ItemStack(harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "pepperoniitem"), 4));

        // A Charcuterie Board: prosciutto, salami, cheese and bread on a wooden slab.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.FOOD, Curing.CHARCUTERIE_BOARD.get())
                .requires(Curing.PROSCIUTTO_SLICES.get())
                .requires(Curing.SALAMI_SLICES.get())
                .requires(ModTags.Items.CHEESE)
                .requires(Tags.Items.FOODS_BREAD)
                .requires(ItemTags.WOODEN_SLABS)
                .unlockedBy("has_prosciutto_slices", has(Curing.PROSCIUTTO_SLICES.get()))
                .unlockedBy("has_salami_slices", has(Curing.SALAMI_SLICES.get()))
                .save(output);
    }

    /** A Curing Rack recipe, {@code curing/<name>}. Written straight out, with no recipe book advancement. */
    private static void cure(RecipeOutput output, String name, Item meat, Item cured, int ticks) {
        output.accept(ReikosFarming.id("curing/" + name),
                new CuringRecipe("", CookingBookCategory.FOOD, Ingredient.of(meat), new ItemStack(cured), 0.5F, ticks), null);
    }

    /** A Butchery Block recipe, {@code butchering/<name>}, giving all of {@code slices}. */
    private static void butcher(RecipeOutput output, String name, Item meat, int chops, ItemStack slices) {
        output.accept(ReikosFarming.id("butchering/" + name),
                new ButcheringRecipe(Ingredient.of(meat), chops, List.of(new ButcheringRecipe.Cut(slices, 1.0F))), null);
    }

    private static Item harvestCraftItem(String mod, String name) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(mod, name);
        Item item = BuiltInRegistries.ITEM.get(id);
        if (item == Items.AIR) {
            throw new IllegalStateException("HarvestCraft item " + id + " is missing");
        }
        return item;
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        tag.apply(Curing.CURED_MEATS).add(Curing.PROSCIUTTO.get(), Curing.SALAMI.get(), Curing.PEPPERONI.get());
        tag.apply(Curing.SALAMI_SPICES).addTag(SpreadCrop.GARLIC.cropTag()).addTag(SpiceGarden.SPICES_BLACK_PEPPER);
        tag.apply(Curing.PEPPERONI_SPICES).addTag(HotPeppers.HOT_PEPPERS);
        // The slices go in sandwiches and on pizzas; pepperoni slices are pepperoni to every recipe that asks for it (HarvestCraft's
        // pepperoni pizzas too).
        tag.apply(common("pepperoni")).add(Curing.PEPPERONI_SLICES.get());
        tag.apply(Sandwiches.MEATS).add(Curing.PROSCIUTTO_SLICES.get(), Curing.SALAMI_SLICES.get(), Curing.PEPPERONI_SLICES.get());
        tag.apply(Hearth.PIZZA_MEATS).add(Curing.SALAMI_SLICES.get(), Curing.PEPPERONI_SLICES.get());
        tag.apply(Tags.Items.FOODS).add(Curing.FRESH_HAM.get(), Curing.PROSCIUTTO_SLICES.get(), Curing.SALAMI.get(),
                Curing.SALAMI_SLICES.get(), Curing.PEPPERONI.get(), Curing.PEPPERONI_SLICES.get(), Curing.CHARCUTERIE_BOARD.get());
    }

    static void blocks(Function<TagKey<Block>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block>> tag) {
        tag.apply(BlockTags.MINEABLE_WITH_AXE).add(Curing.CURING_RACK.get());
    }

    /** What the meat is worth at market where it isn't by how filling it is: a whole prosciutto most of all. */
    static void marketValues(BiConsumer<Item, Integer> item) {
        item.accept(Curing.SALTED_HAM.get(), 20);
        item.accept(Curing.PROSCIUTTO.get(), 120);
        item.accept(Curing.RAW_SALAMI.get(), 10);
        item.accept(Curing.RAW_PEPPERONI.get(), 10);
        item.accept(Curing.SALAMI.get(), 45);
        item.accept(Curing.PEPPERONI.get(), 45);
        item.accept(Curing.CHARCUTERIE_BOARD.get(), 80);
        item.accept(Curing.CURING_RACK_ITEM.get(), 20);
    }

    // --- Models

    static void models(BlockStateProvider provider) {
        new Models(provider).generate();
    }

    private static final class Models {
        private final BlockStateProvider provider;

        Models(BlockStateProvider provider) {
            this.provider = provider;
        }

        void generate() {
            curingRack();
            ham("salted_ham", "ham_salted");
            ham("prosciutto", "ham_prosciutto");
            sausage("raw_salami", "salami_raw", 1.0F, 1.5F);
            sausage("salami", "salami_cured", 1.0F, 1.5F);
            sausage("raw_pepperoni", "pepperoni_raw", 0.75F, 2.0F);
            sausage("pepperoni", "pepperoni_cured", 0.75F, 2.0F);
            var items = provider.itemModels();
            Curing.GOODS.forEach(item -> items.basicItem(item.get()));
            items.basicItem(Curing.CURING_RACK_ITEM.get());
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
         * The Curing Rack, rails along x: two stripped spruce rails fixed under the ceiling, at z 3 to 5 and 11 to 13, and under each
         * an iron hook at x 4 and x 12, reaching down to y 12. What hangs on the hooks is drawn by {@code CuringRackRenderer}.
         */
        private void curingRack() {
            BlockModelBuilder rack = provider.models().getBuilder("curing_rack")
                    .ao(false)
                    .texture("particle", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("rail", provider.mcLoc("block/stripped_spruce_log"))
                    .texture("iron", provider.mcLoc("block/anvil"));
            for (float z : new float[] {3.0F, 11.0F}) {
                box(rack, 0.5F, 14.0F, z, 15.5F, 16.0F, z + 2.0F, "#rail");
                for (float x : new float[] {4.0F, 12.0F}) {
                    box(rack, x - 0.5F, 12.0F, z + 0.5F, x + 0.5F, 14.0F, z + 1.5F, "#iron");
                }
            }
            ModelFile model = rack;
            provider.getVariantBuilder(Curing.CURING_RACK.get()).forAllStates(state -> ConfiguredModel.builder()
                    .modelFile(model)
                    .rotationY(state.getValue(CuringRackBlock.AXIS) == Direction.Axis.X ? 0 : 90)
                    .build());
        }

        /**
         * A whole ham hanging hock up from its loop of twine, as it hangs on one of the rack's hooks: centred on x 8 and z 8, the
         * twine reaching up to y 12. The hock narrows to the twine, the leg swells to the rump, and the rump's underside and the
         * front of the leg are cut, showing the meat.
         */
        private void ham(String name, String texture) {
            BlockModelBuilder ham = provider.models().getBuilder("block/curing/" + name)
                    .texture("particle", provider.modLoc("block/" + texture))
                    .texture("skin", provider.modLoc("block/" + texture))
                    .texture("cut", provider.modLoc("block/" + texture + "_cut"))
                    .texture("twine", provider.modLoc("block/curing_twine"));
            box(ham, 7.75F, 10.5F, 7.75F, 8.25F, 12.0F, 8.25F, "#twine");
            box(ham, 7.0F, 8.5F, 7.0F, 9.0F, 10.5F, 9.0F, "#skin");
            box(ham, 6.5F, 6.5F, 6.5F, 9.5F, 8.5F, 9.5F, "#skin");
            cutBox(ham, 5.5F, 3.5F, 5.75F, 10.5F, 6.5F, 10.25F);
            cutBox(ham, 5.0F, 0.75F, 5.5F, 11.0F, 3.5F, 10.5F);
        }

        /** Part of a ham: skin all round but its front (north) and underside, which are cut. */
        private static void cutBox(BlockModelBuilder model, float x1, float y1, float z1, float x2, float y2, float z2) {
            model.element().from(x1, y1, z1).to(x2, y2, z2).allFaces((side, face) -> {
                String texture = side == Direction.NORTH || side == Direction.DOWN ? "#cut" : "#skin";
                switch (side) {
                    case UP, DOWN -> face.texture(texture).uvs(x1, z1, x2, z2);
                    case NORTH, SOUTH -> face.texture(texture).uvs(x1, 16 - y2, x2, 16 - y1);
                    default -> face.texture(texture).uvs(z1, 16 - y2, z2, 16 - y1);
                }
            }).end();
        }

        /**
         * A sausage hanging from its loop of twine: a tied knot, then the sausage, {@code half} thick each side of the middle,
         * reaching down to {@code bottom}, with a rounded tip. Its ends show the cut end of the texture (its top left corner).
         */
        private void sausage(String name, String texture, float half, float bottom) {
            BlockModelBuilder sausage = provider.models().getBuilder("block/curing/" + name)
                    .texture("particle", provider.modLoc("block/" + texture))
                    .texture("casing", provider.modLoc("block/" + texture))
                    .texture("twine", provider.modLoc("block/curing_twine"));
            box(sausage, 7.75F, 10.5F, 7.75F, 8.25F, 12.0F, 8.25F, "#twine");
            box(sausage, 7.5F, 10.0F, 7.5F, 8.5F, 10.5F, 8.5F, "#twine");
            sausage.element().from(8 - half, bottom + 0.5F, 8 - half).to(8 + half, 10.0F, 8 + half).allFaces((side, face) -> {
                if (side.getAxis() == Direction.Axis.Y) {
                    face.texture("#casing").uvs(0, 0, 2 * half, 2 * half);
                } else {
                    face.texture("#casing").uvs(4, 16 - 10.0F, 4 + 2 * half, 16 - bottom - 0.5F);
                }
            }).end();
            float tip = half - 0.25F;
            sausage.element().from(8 - tip, bottom, 8 - tip).to(8 + tip, bottom + 0.5F, 8 + tip).allFaces((side, face) ->
                    face.texture("#casing").uvs(4, 16 - bottom - 0.5F, 4 + 2 * tip, 16 - bottom)).end();
        }
    }
}
