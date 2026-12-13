package io.github.reiko45.reikosfarming.gametest;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewbook.BrewingBook;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.grainspirits.GrainSpirits;
import io.github.reiko45.reikosfarming.kombucha.KombuchaAndKvass;
import io.github.reiko45.reikosfarming.tavern.BarkeepTrades;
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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

/** Tests for the brewing chapter of the Farmer's Almanac: every drink, in its section, with how it's made. */
@GameTestHolder(ReikosFarming.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BrewingBookTests {
    private static final List<String> ORDER = List.of("beer", "mead", "wine", "cider", "sake", "spirits", "fortified", "liqueurs", "cocktails",
            "light", "soft");

    private BrewingBookTests() {
    }

    @GameTest(template = "empty")
    public static void chapterListsEveryDrinkThatCanBeMade(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<BrewingBook.Section> sections = BrewingBook.sections(level);
        Map<Item, String> sectionOf = new HashMap<>();
        int last = -1;
        for (BrewingBook.Section section : sections) {
            int at = ORDER.indexOf(section.key());
            helper.assertTrue(at > last, "the sections should be in order, got " + section.key() + " after " + (last < 0 ? "nothing" : ORDER.get(last)));
            last = at;
            helper.assertTrue(Language.getInstance().has("almanac.reikosfarming.brewing.section." + section.key())
                    && Language.getInstance().has("almanac.reikosfarming.brewing.section." + section.key() + ".intro"),
                    "the " + section.key() + " section should have a title and an intro");
            for (BrewingBook.Drink drink : section.drinks()) {
                helper.assertTrue(sectionOf.put(drink.item(), section.key()) == null, drink.item() + " should be listed once");
                helper.assertFalse(drink.ways().isEmpty(), drink.item() + " should say how it's made");
            }
        }
        helper.assertTrue(BrewingBook.count(sections) == sectionOf.size(), "the count should be the drinks listed");
        for (String key : List.of("beer", "mead", "wine", "cider", "sake", "spirits", "fortified", "liqueurs", "cocktails", "light")) {
            helper.assertTrue(sections.stream().anyMatch(section -> section.key().equals(key)), "there should be a " + key + " section");
        }

        // Every drink with alcohol that can be made in this world is in the book, and the light ones.
        List<String> missing = new ArrayList<>();
        for (Item item : BrewingBook.drinks()) {
            ItemStack stack = new ItemStack(item);
            if ((stack.is(Drinks.ALCOHOLIC_DRINKS) || stack.is(KombuchaAndKvass.LOW_ALCOHOL_DRINKS)) && BarkeepTrades.canBeMade(level, item)
                    && !sectionOf.containsKey(item)) {
                missing.add(BuiltInRegistries.ITEM.getKey(item).getPath());
            }
        }
        helper.assertTrue(missing.isEmpty(), "every drink should be in the book, missing " + missing);

        // The new drinks are where they belong.
        expect(helper, sectionOf, "spirits", GrainSpirits.SOJU, GrainSpirits.AGED_SOJU, GrainSpirits.BAIJIU, GrainSpirits.AGED_BAIJIU);
        expect(helper, sectionOf, "liqueurs", GrainSpirits.GREEN_GRAPE_SOJU, GrainSpirits.APPLE_SOJU, GrainSpirits.MELON_SOJU);
        expect(helper, sectionOf, "cocktails", Cocktails.SOMAEK);
        expect(helper, sectionOf, "light", KombuchaAndKvass.KOMBUCHA, KombuchaAndKvass.BERRY_KOMBUCHA, KombuchaAndKvass.HONEY_KOMBUCHA,
                KombuchaAndKvass.KVASS);

        String soju = ways(sections, GrainSpirits.SOJU.get());
        helper.assertTrue(soju.contains("Rice Wine") && soju.contains("Copper Still"), "Soju is distilled from rice wine, the book says " + soju);
        String aged = ways(sections, GrainSpirits.AGED_BAIJIU.get());
        helper.assertTrue(aged.contains("Baijiu") && aged.contains("Spirit Cask"), "Aged Baijiu ages in a cask, the book says " + aged);
        String kombucha = ways(sections, KombuchaAndKvass.KOMBUCHA.get());
        helper.assertTrue(kombucha.contains("Kombucha Mother") && kombucha.contains("isn't used up"), "the book says " + kombucha);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ingredientsAreNamedByWhatTheyAre(GameTestHelper helper) {
        // An ingredient that's several items is named by its tag ("Fruit", "Sugar or Raisins"), not one of them "or the like".
        List<String> unnamed = new ArrayList<>();
        for (BrewingBook.Section section : BrewingBook.sections(helper.getLevel())) {
            if (section.key().equals("soft")) {
                continue;
            }
            for (BrewingBook.Drink drink : section.drinks()) {
                for (Component way : drink.ways()) {
                    String text = way.getString();
                    if (text.contains(" or the like") || text.contains("?")) {
                        unnamed.add(BuiltInRegistries.ITEM.getKey(drink.item()).getPath() + ": " + text);
                    }
                }
            }
        }
        helper.assertTrue(unnamed.isEmpty(), "every ingredient should have a name, but:\n" + String.join("\n", unnamed));
        helper.succeed();
    }

    // --- Helpers

    private static void expect(GameTestHelper helper, Map<Item, String> sectionOf, String section, DeferredItem<?>... items) {
        for (DeferredItem<?> item : items) {
            helper.assertTrue(section.equals(sectionOf.get(item.get())), item.getId() + " should be with the " + section + ", is in "
                    + sectionOf.get(item.get()));
        }
    }

    private static String ways(List<BrewingBook.Section> sections, Item item) {
        return sections.stream().flatMap(section -> section.drinks().stream())
                .filter(drink -> drink.item() == item)
                .flatMap(drink -> drink.ways().stream())
                .map(Component::getString)
                .collect(Collectors.joining(" / "));
    }
}
