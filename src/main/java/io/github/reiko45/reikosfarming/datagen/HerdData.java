package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.herd.HerdBooks;
import io.github.reiko45.reikosfarming.ledger.FarmLedger;
import java.util.function.Function;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/**
 * Data for animal genetics and the Herd Book: the recipes for Ear Tags, Name Collars and the Herd Book, and the tag that lets
 * tags and collars be dyed in the crafting grid like leather.
 */
final class HerdData extends RecipeProvider {
    /** How many Ear Tags one batch makes. */
    private static final int EAR_TAGS = 4;

    private HerdData() {
        super(null, null);
    }

    // --- Recipes

    static void recipes(RecipeOutput output) {
        // Ear Tags: a nugget for the stud, leather for the tag, yellow dye (dye them other colours like leather).
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, HerdBooks.EAR_TAG.get(), EAR_TAGS)
                .requires(Tags.Items.NUGGETS_IRON)
                .requires(Tags.Items.LEATHERS)
                .requires(Tags.Items.DYES_YELLOW)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // A Name Collar: a leather strap, a string to tie the bell on, and a gold nugget for the bell.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, HerdBooks.NAME_COLLAR.get())
                .requires(Tags.Items.LEATHERS)
                .requires(Tags.Items.STRINGS)
                .requires(Tags.Items.NUGGETS_GOLD)
                .unlockedBy("has_leather", has(Tags.Items.LEATHERS))
                .save(output);
        // The Herd Book: a book to write in, bound in leather, with an ear tag on the cover.
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, HerdBooks.HERD_BOOK.get())
                .requires(Items.WRITABLE_BOOK)
                .requires(Tags.Items.LEATHERS)
                .requires(HerdBooks.EAR_TAG.get())
                .unlockedBy("has_ear_tag", has(HerdBooks.EAR_TAG.get()))
                .unlockedBy("has_farm_ledger", has(FarmLedger.ITEM.get()))
                .save(output);
    }

    // --- Tags

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Ear Tags and Name Collars dye in the crafting grid, like leather armour.
        tag.apply(ItemTags.DYEABLE).add(HerdBooks.EAR_TAG.get(), HerdBooks.NAME_COLLAR.get());
    }
}
