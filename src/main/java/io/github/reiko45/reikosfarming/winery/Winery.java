package io.github.reiko45.reikosfarming.winery;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The winery: more wines from the Fermentation Crock, and cider and perry.
 *
 * <ul>
 *   <li>Rosé: green grape juice with a red grape or two in the crock, whose skins blush it pink.</li>
 *   <li>Sparkling Wine and Sparkling Rosé: White Wine or Rosé with a sugar in the crock, which ferments again into bubbles.</li>
 *   <li>A fruit wine from every juice the Wine Press makes, with HarvestCraft 2 from all of its fruit ({@link FruitWine}).</li>
 *   <li>Hard Cider from apple juice (or HarvestCraft's sweet Apple Cider), and Perry from pear juice.</li>
 * </ul>
 *
 * <p>Red and White Wine are {@link io.github.reiko45.reikosfarming.ferment.Fermentation}'s. All of it is crock and Wine
 * Press recipes: where HarvestCraft 2 makes a juice the press makes HarvestCraft's, and these juices are the press's own
 * when it doesn't (apple, sweet berry, glow berry and melon without Food Core, pear without Food Extended).
 */
public final class Winery {
    // --- Grape wines

    /** Pink, from green grape juice steeped with red grape skins: Regeneration, and a minute of Luck. */
    public static final DeferredItem<DrinkItem> ROSE_WINE = drink("rose_wine", 2, 0.4F,
            effect(MobEffects.REGENERATION, 160), effect(MobEffects.LUCK, 1200));
    /** White Wine fermented again with sugar: Regeneration, and the bubbles put a spring in your step. */
    public static final DeferredItem<DrinkItem> SPARKLING_WINE = drink("sparkling_wine", 2, 0.4F,
            effect(MobEffects.REGENERATION, 160), effect(MobEffects.MOVEMENT_SPEED, 600));
    /** Rosé fermented again with sugar: both of theirs. */
    public static final DeferredItem<DrinkItem> SPARKLING_ROSE = drink("sparkling_rose", 2, 0.4F,
            effect(MobEffects.REGENERATION, 160), effect(MobEffects.MOVEMENT_SPEED, 600), effect(MobEffects.LUCK, 1200));

    // --- Cider and perry

    /** Fermented apple juice. "Hard" keeps it apart from HarvestCraft's Apple Cider, which is sweet, and ferments into this. */
    public static final DeferredItem<DrinkItem> CIDER = drink("cider", 3, 0.5F, effect(MobEffects.ABSORPTION, 1200));
    /** Fermented pear juice. Light, and you feel it in your legs. */
    public static final DeferredItem<DrinkItem> PERRY = drink("perry", 3, 0.5F, effect(MobEffects.JUMP, 1200));

    // --- Juices the press makes when HarvestCraft 2 doesn't

    public static final DeferredItem<DrinkItem> APPLE_JUICE = juice("apple_juice");
    public static final DeferredItem<DrinkItem> PEAR_JUICE = juice("pear_juice");
    public static final DeferredItem<DrinkItem> SWEET_BERRY_JUICE = juice("sweet_berry_juice");
    public static final DeferredItem<DrinkItem> GLOW_BERRY_JUICE = juice("glow_berry_juice");
    public static final DeferredItem<DrinkItem> MELON_JUICE = juice("melon_juice");

    // --- Fruit wines

    /**
     * A fruit wine for each juice the press makes, other than grapes (red and white wine), apples (cider) and pears (perry).
     * Sweet berries, glow berries and melon press without HarvestCraft 2; chorus fruit needs Food Core's juicer recipes and
     * the rest Food Extended's fruit.
     */
    public static final List<FruitWine> FRUIT_WINES = new ArrayList<>();

    static {
        // Vanilla's fruit. Glow berry wine helps you see in the dark, and chorus wine lets you down gently.
        fruitWine("sweet_berry", "sweetberry", null, 0x962436, 0xD0333F);
        fruitWine("glow_berry", "glowberry", null, 0xE39A2A, 0xFFD34A, effect(MobEffects.NIGHT_VISION, 600));
        fruitWine("melon", "melon", null, 0xE05A5E, 0x6FAA3C);
        fruitWine("chorus", "chorus", HarvestCraftCompat.FOOD_CORE, 0x9C6AA8, 0xD2A6DC, effect(MobEffects.SLOW_FALLING, 400));
        // HarvestCraft 2's fruit, by the name of its juice.
        String extended = HarvestCraftCompat.FOOD_EXTENDED;
        fruitWine("apricot", "apricot", extended, 0xEE9E46, 0xF8C060);
        fruitWine("banana", "banana", extended, 0xE6D27A, 0xF4DE52);
        fruitWine("blackberry", "blackberry", extended, 0x3E1634, 0x6A2E6A);
        fruitWine("blueberry", "blueberry", extended, 0x3C3C8A, 0x5C6ABE);
        fruitWine("breadfruit", "breadfruit", extended, 0xC8C47A, 0x92B252);
        fruitWine("cactus_fruit", "cactusfruit", extended, 0xC43C6C, 0x6EA046);
        fruitWine("candleberry", "candleberry", extended, 0xBEBA92, 0x7C8E5A);
        fruitWine("cantaloupe", "cantaloupe", extended, 0xF0A85A, 0xC6BC82);
        fruitWine("cherry", "cherry", extended, 0xA41428, 0xD42A36);
        fruitWine("cranberry", "cranberry", extended, 0xB01E34, 0xDC3C46);
        fruitWine("date", "date", extended, 0x8C552E, 0xB0703C);
        fruitWine("dragonfruit", "dragonfruit", extended, 0xDC3C8A, 0x8CBE46);
        fruitWine("durian", "durian", extended, 0xDCD282, 0x8CA03C);
        fruitWine("elderberry", "elderberry", extended, 0x461A46, 0x74347A);
        fruitWine("fig", "fig", extended, 0x7A3252, 0xA25E78);
        fruitWine("gooseberry", "gooseberry", extended, 0xA8C664, 0x88B04E);
        fruitWine("grapefruit", "grapefruit", extended, 0xEE846E, 0xF6AC5A);
        fruitWine("guava", "guava", extended, 0xEE828C, 0x92BC5A);
        fruitWine("huckleberry", "huckleberry", extended, 0x5A286E, 0x7E4898);
        fruitWine("jackfruit", "jackfruit", extended, 0xE4BC50, 0x9EA846);
        fruitWine("juniper_berry", "juniperberry", extended, 0x505A84, 0x7A98AC);
        fruitWine("kiwi", "kiwi", extended, 0x96BC3C, 0x7A5A32);
        fruitWine("lemon", "lemon", extended, 0xF2E678, 0xF6DC3A);
        fruitWine("lime", "lime", extended, 0xB4DA5A, 0x62B43C);
        fruitWine("lychee", "lychee", extended, 0xEADAD2, 0xD65A64);
        fruitWine("mango", "mango", extended, 0xF2A832, 0xE47A28);
        fruitWine("mulberry", "mulberry", extended, 0x50143C, 0x7A2A5C);
        fruitWine("orange", "orange", extended, 0xF29428, 0xF6821E);
        fruitWine("papaya", "papaya", extended, 0xF28C50, 0x64A046);
        fruitWine("passionfruit", "passionfruit", extended, 0xEEBC3C, 0x7A3C6E);
        fruitWine("pawpaw", "pawpaw", extended, 0xE0C66E, 0x82A046);
        fruitWine("peach", "peach", extended, 0xF6B282, 0xEE8A6E);
        fruitWine("persimmon", "persimmon", extended, 0xEA6E28, 0xDC5A1E);
        fruitWine("pineapple", "pineapple", extended, 0xF2D65A, 0x82AA3C);
        fruitWine("plum", "plum", extended, 0x6E285A, 0x964684);
        fruitWine("pomegranate", "pomegranate", extended, 0xB21832, 0xDC323C);
        fruitWine("rambutan", "rambutan", extended, 0xEADCD2, 0xD2323C);
        fruitWine("raspberry", "raspberry", extended, 0xD2325A, 0xE6506E);
        fruitWine("soursop", "soursop", extended, 0xEAEAD6, 0x649646);
        fruitWine("starfruit", "starfruit", extended, 0xF0DC50, 0xE6C828);
        fruitWine("strawberry", "strawberry", extended, 0xDC283C, 0xF04650);
        fruitWine("tamarind", "tamarind", extended, 0x966432, 0xB48246);
    }

    /** The grape wines, then the fruit wines, in the order they go in the creative tab (after White Wine). */
    public static final List<DeferredItem<? extends Item>> WINES = wines();
    /** Cider and perry, which go after the wines. */
    public static final List<DeferredItem<? extends Item>> CIDER_GOODS = List.of(CIDER, PERRY);
    /** The press's own juices, which go after the Green Grape Juice. */
    public static final List<DeferredItem<? extends Item>> JUICES = List.of(APPLE_JUICE, PEAR_JUICE, SWEET_BERRY_JUICE,
            GLOW_BERRY_JUICE, MELON_JUICE);

    // --- Tags

    /** Cider and perry, of any mod: they sour into vinegar like wine, and aren't wine, so they don't distil into Brandy. */
    public static final TagKey<Item> CIDERS = ItemTags.create(ReikosFarming.id("ciders"));
    /** What ferments into Hard Cider: apple juice ({@code c:juices/applejuice}) and HarvestCraft's sweet Apple Cider. */
    public static final TagKey<Item> CIDER_BASES = ItemTags.create(ReikosFarming.id("cider_bases"));
    /** The fruit wines (not the grape wines), all of which are in {@code reikosfarming:wines} too. */
    public static final TagKey<Item> FRUIT_WINE_TAG = ItemTags.create(ReikosFarming.id("fruit_wines"));
    /** What turns a wine into a sparkling one in the crock: sugar ({@code c:sugar} too). */
    public static final TagKey<Item> SPARKLING_SWEETENERS = ItemTags.create(ReikosFarming.id("sparkling_sweeteners"));

    private Winery() {
    }

    /** Called from {@link ModRegistries#register}, so the items above are registered in time. */
    public static void bootstrap() {
    }

    /**
     * Whether {@code item} stays out of the creative tab because what it's made from isn't in the game: a fruit wine of
     * HarvestCraft 2 fruit without that module, or perry and pear juice without HarvestCraft 2 Trees' pears.
     */
    public static boolean hiddenFromTab(Item item) {
        for (FruitWine wine : FRUIT_WINES) {
            if (wine.item().get() == item) {
                return !wine.available();
            }
        }
        return (item == PERRY.get() || item == PEAR_JUICE.get()) && !HarvestCraftCompat.isLoaded(HarvestCraftCompat.TREES);
    }

    /**
     * A fruit wine: {@code reikosfarming:<name>_wine}, fermented from {@code c:juices/<juice>juice}.
     *
     * @param name   the fruit, as it's spelled in the item id
     * @param juice  the fruit as HarvestCraft 2 spells its juice tag
     * @param mod    the HarvestCraft 2 module whose juice it's made from, or null if the press makes it without one
     * @param color  the wine, for its bottle
     * @param accent the fruit drawn on its label
     */
    public record FruitWine(String name, String juice, @Nullable String mod, int color, int accent, DeferredItem<DrinkItem> item) {
        /** The juice tag it ferments from. */
        public TagKey<Item> juiceTag() {
            return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "juices/" + juice + "juice"));
        }

        /** Whether its juice is in the game, so it can be made. */
        public boolean available() {
            return mod == null || HarvestCraftCompat.isLoaded(mod);
        }
    }

    @SafeVarargs
    private static void fruitWine(String name, String juice, @Nullable String mod, int color, int accent,
            Supplier<MobEffectInstance>... extra) {
        List<Supplier<MobEffectInstance>> effects = new ArrayList<>();
        effects.add(effect(MobEffects.REGENERATION, 160));
        effects.addAll(List.of(extra));
        @SuppressWarnings("unchecked")
        Supplier<MobEffectInstance>[] all = effects.toArray(new Supplier[0]);
        FRUIT_WINES.add(new FruitWine(name, juice, mod, color, accent, drink(name + "_wine", 2, 0.4F, all)));
    }

    private static List<DeferredItem<? extends Item>> wines() {
        List<DeferredItem<? extends Item>> wines = new ArrayList<>(List.of(ROSE_WINE, SPARKLING_WINE, SPARKLING_ROSE));
        FRUIT_WINES.forEach(wine -> wines.add(wine.item()));
        return List.copyOf(wines);
    }

    private static Supplier<MobEffectInstance> effect(Holder<MobEffect> effect, int ticks) {
        return () -> new MobEffectInstance(effect, ticks, 0);
    }

    /** A drink like the crock's wine: a little filling, with these effects, and no bottle back (wine gives none either). */
    @SafeVarargs
    private static DeferredItem<DrinkItem> drink(String name, int nutrition, float saturation, Supplier<MobEffectInstance>... effects) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).alwaysEdible();
            for (Supplier<MobEffectInstance> effect : effects) {
                food.effect(effect, 1.0F);
            }
            return new DrinkItem(new Item.Properties().food(food.build()));
        });
    }

    /** A juice: a filling drink, like the Wine Press's grape juice and HarvestCraft's. */
    private static DeferredItem<DrinkItem> juice(String name) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties()
                .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).build())));
    }
}
