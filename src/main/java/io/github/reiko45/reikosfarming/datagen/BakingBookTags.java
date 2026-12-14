package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.bakebook.BakingBook;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.peanut.Peanuts;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.function.Function;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.Tags;

/**
 * The sections of the Almanac's baking chapter, as item tags {@code reikosfarming:baking_book/<section>} (see {@link BakingBook}).
 * Most take in the common tags, so other mods' and data packs' breads, pies and cookies sort themselves; a data pack can add to any
 * of them. Kept apart from {@link ModItemTagsProvider}, which calls {@link #items}.
 */
final class BakingBookTags {
    private BakingBookTags() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static ResourceLocation foodExtended(String name) {
        return ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.FOOD_EXTENDED, name);
    }

    static void items(Function<TagKey<Item>, IntrinsicHolderTagsProvider.IntrinsicTagAppender<Item>> tag) {
        // Loaves, then every other bread: rolls, flatbreads, bagels and the like.
        tag.apply(BakingBook.tag("loaves")).addTag(common("bread")).add(Items.BREAD);
        tag.apply(BakingBook.tag("breads")).addTag(Tags.Items.FOODS_BREAD).addOptional(foodExtended("garlicbreaditem"));
        // Pastries, then cakes (and their sponges), then cookies and biscuits.
        var pastries = tag.apply(BakingBook.tag("pastries"));
        Pastries.GOODS.stream().filter(item -> item != Pastries.PUFF_PASTRY).forEach(item -> pastries.add(item.get()));
        pastries.addOptional(foodExtended("croissantitem"))
                .addOptional(foodExtended("cheesedanishitem"))
                .addOptional(foodExtended("cinnamonrollitem"));
        var cakes = tag.apply(BakingBook.tag("cakes")).addTag(Cakes.CAKES);
        for (SpongeFlavor flavor : SpongeFlavor.values()) {
            cakes.add(flavor.sponge().get());
        }
        tag.apply(BakingBook.tag("cookies")).add(Items.COOKIE).addTag(Tags.Items.FOODS_COOKIE).add(Cookies.GINGERBREAD_HOUSE_ITEM.get());
        tag.apply(BakingBook.tag("pies")).addTag(Tags.Items.FOODS_PIE);
        tag.apply(BakingBook.tag("pizzas")).addTag(Hearth.PIZZAS);
        // Toast, what goes on it, and sandwiches.
        var toast = tag.apply(BakingBook.tag("toast"));
        toast.addTag(Toasting.C_TOAST);
        Toasting.GOODS.forEach(item -> toast.add(item.get()));
        toast.add(Spreads.HUMMUS_TOAST.get(), Spreads.TAPENADE_TOAST.get(), Sandwiches.SANDWICH.get(),
                Peanuts.PEANUT_BUTTER_AND_JELLY_SANDWICH.get()).addOptional(foodExtended("cinnamontoastitem"));
        // Spreads and dips, and what's to dip.
        tag.apply(BakingBook.tag("spreads")).addTag(Spreads.SPREADS).add(Spreads.HUMMUS_PLATE.get(), Peanuts.PEANUT_BUTTER.get());
        // What goes into the ovens: doughs, batter, puff pastry and pizzas ready to bake.
        var doughs = tag.apply(BakingBook.tag("doughs"));
        doughs.addTag(Proofing.PROOFABLE).add(Pastries.PUFF_PASTRY.get(), Bakery.BATTER.get()).addOptionalTag(common("batter"))
                .addTag(Cookies.COOKIE_DOUGHS);
        for (Hearth.Pizza pizza : Hearth.Pizza.values()) {
            doughs.add(pizza.raw().get());
        }
        // Stale bread and what's made of it, with the other bakes.
        var other = tag.apply(BakingBook.tag(BakingBook.OTHER));
        BreadBoxes.GOODS.forEach(item -> other.add(item.get()));
    }
}
