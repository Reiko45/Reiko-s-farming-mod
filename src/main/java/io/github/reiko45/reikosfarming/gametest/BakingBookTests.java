package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakebook.BakingBook;
import io.github.reiko45.reikosfarming.bakery.OvenRecipes;
import io.github.reiko45.reikosfarming.breadbox.BreadBoxes;
import io.github.reiko45.reikosfarming.cake.Cakes;
import io.github.reiko45.reikosfarming.cake.SpongeFlavor;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cookie.CookieKind;
import io.github.reiko45.reikosfarming.cookie.Cookies;
import io.github.reiko45.reikosfarming.fryer.Frying;
import io.github.reiko45.reikosfarming.hearth.Hearth;
import io.github.reiko45.reikosfarming.holiday.HolidayBreads;
import io.github.reiko45.reikosfarming.pastry.Pastries;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sandwich.Sandwiches;
import io.github.reiko45.reikosfarming.sourdough.Sourdough;
import io.github.reiko45.reikosfarming.spread.Spreads;
import io.github.reiko45.reikosfarming.toast.Toasting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

/** Tests for the baking chapter of the Farmer's Almanac: every bread, pastry, pie and pizza, in its section, with how it's made. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BakingBookTests {
    private BakingBookTests() {
    }

    @GameTest(template = "empty")
    public static void chapterListsEveryBakeInItsSection(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<BakingBook.Section> sections = BakingBook.sections(level);
        Map<Item, String> sectionOf = new HashMap<>();
        int last = -1;
        for (BakingBook.Section section : sections) {
            int at = BakingBook.SECTIONS.indexOf(section.key());
            helper.assertTrue(at > last, "the sections should be in order, got " + section.key());
            last = at;
            helper.assertTrue(Language.getInstance().has("almanac.reikosfarming.baking.section." + section.key())
                    && Language.getInstance().has("almanac.reikosfarming.baking.section." + section.key() + ".intro"),
                    "the " + section.key() + " section should have a title and an intro");
            for (BakingBook.Bake bake : section.bakes()) {
                helper.assertTrue(sectionOf.put(bake.item(), section.key()) == null, bake.item() + " should be listed once");
                helper.assertFalse(bake.ways().isEmpty(), bake.item() + " should say how it's made");
            }
        }
        helper.assertTrue(BakingBook.count(sections) == sectionOf.size(), "the count should be the bakes listed");
        for (String key : BakingBook.SECTIONS) {
            helper.assertTrue(sectionOf.containsValue(key), "there should be a " + key + " section");
        }

        // What each oven and the Toaster Rack makes is in the book, whatever mod it's from, even with no tag for its section: so
        // new breads, pies and pizzas find their way in by themselves.
        List<String> missing = new ArrayList<>();
        for (OvenRecipes.Bake bake : OvenRecipes.all(level)) {
            if (!bake.bakeware() && !sectionOf.containsKey(bake.result().getItem())) {
                missing.add(bake.id().toString());
            }
        }
        for (var type : List.of(Hearth.HEARTH_BAKING_TYPE.get(), Toasting.TOASTING_TYPE.get())) {
            for (RecipeHolder<?> holder : level.getRecipeManager().getAllRecipesFor(type)) {
                if (!sectionOf.containsKey(holder.value().getResultItem(level.registryAccess()).getItem())) {
                    missing.add(holder.id().toString());
                }
            }
        }
        // And so is every bread, pie and cookie of this mod's that can be made here.
        for (DeferredItem<? extends Item> entry : ModRegistries.creativeTabItems()) {
            ItemStack stack = new ItemStack(entry.get());
            boolean made = level.getRecipeManager().getRecipes().stream()
                    .anyMatch(holder -> holder.value().getResultItem(level.registryAccess()).is(entry.get()));
            if (made && (stack.is(Tags.Items.FOODS_BREAD) || stack.is(Tags.Items.FOODS_PIE) || stack.is(Tags.Items.FOODS_COOKIE))
                    && !sectionOf.containsKey(entry.get())) {
                missing.add(entry.getId().toString());
            }
        }
        helper.assertTrue(missing.isEmpty(), "everything the ovens and rack make should be in the book, missing " + missing);

        // Things are where they belong.
        boolean foodCore = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_CORE);
        boolean foodExtended = HarvestCraftCompat.isLoaded(HarvestCraftCompat.FOOD_EXTENDED);
        expect(helper, sectionOf, "loaves", Sourdough.SOURDOUGH_LOAF.get(), Hearth.COUNTRY_LOAF.get(), Items.BREAD);
        expect(helper, sectionOf, "breads", foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "garlicbreaditem")
                : Spreads.GARLIC_BREAD.get());
        expect(helper, sectionOf, "pastries", Pastries.BANANA_BREAD.get());
        expect(helper, sectionOf, "cakes", Pastries.HONEY_CAKE_ITEM.get(), Items.CAKE, Cakes.LAYER_CAKE_ITEM.get(), Cakes.BIRTHDAY_CAKE_ITEM.get(),
                Cakes.WEDDING_CAKE_ITEM.get(), SpongeFlavor.CHOCOLATE.sponge().get());
        expect(helper, sectionOf, "cookies", CookieKind.SHORTBREAD.baked().get(), CookieKind.GINGERBREAD.baked().get(),
                Cookies.GINGERBREAD_HOUSE_ITEM.get());
        expect(helper, sectionOf, "pies", Items.PUMPKIN_PIE);
        expect(helper, sectionOf, "pizzas", Hearth.Pizza.values()[0].item().get().asItem());
        expect(helper, sectionOf, "toast", foodCore ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "toastitem") : Toasting.TOAST.get(),
                Spreads.HUMMUS_TOAST.get(), Spreads.TAPENADE_TOAST.get(), Sandwiches.SANDWICH.get());
        expect(helper, sectionOf, "spreads", foodExtended ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_EXTENDED, "hummusitem")
                : Spreads.HUMMUS.get(), Spreads.GARLIC_BUTTER.get(), Spreads.OLIVE_TAPENADE.get(), Spreads.HUMMUS_PLATE.get());
        expect(helper, sectionOf, "doughs", Sourdough.LEVAIN.get(), Pastries.PUFF_PASTRY.get(), Hearth.Pizza.values()[0].raw().get(),
                CookieKind.OAT.dough().get(), CookieKind.OAT.unbaked().get());
        expect(helper, sectionOf, "other", Items.BAKED_POTATO, BreadBoxes.STALE_BREAD.get());
        expect(helper, sectionOf, "holiday", HolidayBreads.HOT_CROSS_BUN.get(), HolidayBreads.STOLLEN.get(), HolidayBreads.KING_CAKE_ITEM.get());
        expect(helper, sectionOf, "fried", FryerTests.donut(), Frying.CHURROS.get(), Frying.GLAZED_DONUT.get());

        // How each is made comes from its recipes, and a few things are told about by hand.
        String pizza = ways(sections, Hearth.Pizza.values()[0].item().get().asItem());
        helper.assertTrue(pizza.contains("Stone Hearth Oven") && pizza.contains("Searing"), "a pizza bakes on a searing hearth, the book says " + pizza);
        String honeyCake = ways(sections, Pastries.HONEY_CAKE_ITEM.get());
        helper.assertTrue(honeyCake.contains("Bakery Oven") && honeyCake.contains("2 "), "Honey Cake takes two batter in the oven, the book says " + honeyCake);
        String toast = ways(sections, foodCore ? MillTests.harvestCraftItem(HarvestCraftCompat.FOOD_CORE, "toastitem") : Toasting.TOAST.get());
        helper.assertTrue(toast.contains("Toaster Rack") && toast.contains("makes 2"), "a loaf toasts into two slices, the book says " + toast);
        String stollen = ways(sections, HolidayBreads.STOLLEN.get());
        helper.assertTrue(stollen.contains("Christmas") && stollen.contains("Evergreen Garland"), "stollen bakes at Christmas, the book says " + stollen);
        String churros = ways(sections, Frying.CHURROS.get());
        helper.assertTrue(churros.contains("Fryer"), "churros fry in a Fryer, the book says " + churros);
        String levain = ways(sections, Sourdough.LEVAIN.get());
        helper.assertTrue(levain.contains("Sourdough Starter") && levain.contains("Proofing Basket"), "the book says " + levain);
        String sandwich = ways(sections, Sandwiches.SANDWICH.get());
        helper.assertTrue(sandwich.contains("Sandwich Board"), "the book says " + sandwich);
        String tapenade = ways(sections, Spreads.OLIVE_TAPENADE.get());
        helper.assertTrue(tapenade.contains("3 Olive") && tapenade.contains("makes 2"), "the book says " + tapenade);
        String gingerbread = ways(sections, CookieKind.GINGERBREAD.baked().get());
        helper.assertTrue(gingerbread.contains("Bakery Oven") && gingerbread.contains("Stone Hearth Oven"), "the book says " + gingerbread);
        String layerCake = ways(sections, Cakes.LAYER_CAKE_ITEM.get());
        helper.assertTrue(layerCake.contains("2 Chocolate Sponge") && layerCake.contains("Frosting"), "the book says " + layerCake);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bakingIngredientsAreNamedByWhatTheyAre(GameTestHelper helper) {
        // An ingredient that's several items is named by its tag ("Butter", "Flatbreads"), not one of them "or the like".
        List<String> unnamed = new ArrayList<>();
        for (BakingBook.Section section : BakingBook.sections(helper.getLevel())) {
            for (BakingBook.Bake bake : section.bakes()) {
                for (Component way : bake.ways()) {
                    String text = way.getString();
                    if (text.contains(" or the like") || text.contains("?")) {
                        unnamed.add(BuiltInRegistries.ITEM.getKey(bake.item()) + ": " + text);
                    }
                }
            }
        }
        helper.assertTrue(unnamed.isEmpty(), "every ingredient should have a name, but:\n" + String.join("\n", unnamed));
        helper.succeed();
    }

    // --- Helpers

    private static void expect(GameTestHelper helper, Map<Item, String> sectionOf, String section, Item... items) {
        for (Item item : items) {
            helper.assertTrue(section.equals(sectionOf.get(item)), BuiltInRegistries.ITEM.getKey(item) + " should be with the " + section
                    + ", is in " + sectionOf.get(item));
        }
    }

    private static String ways(List<BakingBook.Section> sections, Item item) {
        return sections.stream().flatMap(section -> section.bakes().stream())
                .filter(bake -> bake.item() == item)
                .flatMap(bake -> bake.ways().stream())
                .map(Component::getString)
                .collect(Collectors.joining(" / "));
    }
}
