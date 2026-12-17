package io.github.reiko45.reikosfarming.datagen;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.drinkware.Drinkware;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.DataMapProvider;

/**
 * The colour of each of the mod's drinks poured into a glass (data map {@code reikosfarming:drink_color}): beers from pale gold
 * to black, wines by their fruit, clear and aged spirits, liqueurs as they look in the Infusion Jar, and each cocktail.
 */
public final class DrinkColorProvider extends DataMapProvider {
    private static final Map<String, Integer> COLORS = new LinkedHashMap<>();

    static {
        // Beer: pale ales and lagers to porters and stouts, a little deeper once aged.
        color("ale", 0xC8802A);
        color("aged_ale", 0xA8601E);
        color("lager", 0xE8C04A);
        color("aged_lager", 0xD8A838);
        color("wheat_beer", 0xF0C860);
        color("aged_wheat_beer", 0xE2B04E);
        color("porter", 0x5A2E14);
        color("aged_porter", 0x4A2410);
        color("stout", 0x2B1608);
        color("aged_stout", 0x221006);
        color("dark_lager", 0x7A4018);
        color("aged_dark_lager", 0x6A3414);
        color("black_lager", 0x2E1A0E);
        color("aged_black_lager", 0x26140A);
        // Mead, cider, perry and sake.
        color("mead", 0xE8B040);
        color("aged_mead", 0xD09028);
        color("cider", 0xE0A030);
        color("perry", 0xE8D890);
        color("rice_wine", 0xEDE6D0);
        color("sake", 0xF4F1E4);
        color("aged_sake", 0xEADFB8);
        // Grape wines.
        color("red_wine", 0x7A1029);
        color("white_wine", 0xE8DC8A);
        color("rose_wine", 0xF08A98);
        color("sparkling_wine", 0xF0E4A0);
        color("sparkling_rose", 0xF4A4B0);
        // Fruit wines, by their fruit.
        color("sweet_berry_wine", 0xB0203A);
        color("glow_berry_wine", 0xF0A030);
        color("melon_wine", 0xE86050);
        color("chorus_wine", 0x9A6AA8);
        color("apricot_wine", 0xF0A040);
        color("banana_wine", 0xF0E080);
        color("blackberry_wine", 0x3A1030);
        color("blueberry_wine", 0x3A3A90);
        color("breadfruit_wine", 0xD8D070);
        color("cactus_fruit_wine", 0xD03060);
        color("candleberry_wine", 0xC0D0A0);
        color("cantaloupe_wine", 0xF09850);
        color("cherry_wine", 0x9A1020);
        color("cranberry_wine", 0xB01828);
        color("date_wine", 0x8A4A20);
        color("dragonfruit_wine", 0xE0307A);
        color("durian_wine", 0xE8D880);
        color("elderberry_wine", 0x40183A);
        color("fig_wine", 0x7A3A50);
        color("gooseberry_wine", 0xA8C060);
        color("grapefruit_wine", 0xF08070);
        color("guava_wine", 0xF08890);
        color("huckleberry_wine", 0x4A2860);
        color("jackfruit_wine", 0xF0C840);
        color("juniper_berry_wine", 0x506080);
        color("kiwi_wine", 0x90B040);
        color("lemon_wine", 0xF0E060);
        color("lime_wine", 0xB0D050);
        color("lychee_wine", 0xF4E8E0);
        color("mango_wine", 0xF0A020);
        color("mulberry_wine", 0x4A1838);
        color("orange_wine", 0xF09020);
        color("papaya_wine", 0xF08040);
        color("passionfruit_wine", 0xE8B030);
        color("pawpaw_wine", 0xE8D070);
        color("peach_wine", 0xF0A878);
        color("persimmon_wine", 0xE87020);
        color("pineapple_wine", 0xF0D040);
        color("plum_wine", 0x6A2050);
        color("pomegranate_wine", 0xB01830);
        color("rambutan_wine", 0xE8E0D0);
        color("raspberry_wine", 0xD02050);
        color("soursop_wine", 0xF0F0E0);
        color("starfruit_wine", 0xF0D850);
        color("strawberry_wine", 0xE02840);
        color("tamarind_wine", 0x8A5A30);
        // Spirits: clear straight from the still, amber once aged in wood.
        color("brandy", 0xB8682A);
        color("aged_brandy", 0x9A4E1E);
        color("schnapps", 0xE8EEF0);
        color("aged_schnapps", 0xE0C070);
        color("moonshine", 0xE8F0F0);
        color("whiskey", 0xB86A1E);
        color("white_rum", 0xEEF2F2);
        color("dark_rum", 0x6A3410);
        color("spiced_rum", 0xA0581E);
        color("vodka", 0xF0F4F6);
        color("gin", 0xE8F2F0);
        color("tequila_blanco", 0xF0F2EC);
        color("tequila_reposado", 0xE0B860);
        color("tequila_anejo", 0xC08030);
        color("absinthe", 0x6AB84A);
        color("soju", 0xF2F6F6);
        color("aged_soju", 0xEEDDA8);
        color("baijiu", 0xF4F2EA);
        color("aged_baijiu", 0xE6D08A);
        // Fortified wines and vermouths.
        color("ruby_port", 0x701228);
        color("tawny_port", 0x964824);
        color("fino_sherry", 0xE8D480);
        color("amontillado", 0xC48232);
        color("madeira", 0xC07A2A);
        color("vintage_madeira", 0x702E14);
        color("dry_vermouth", 0xE2E2A8);
        color("sweet_vermouth", 0x8E1E1E);
        // Liqueurs, as they look steeping in the Infusion Jar.
        color("coffee_liqueur", 0x3A2016);
        color("chocolate_liqueur", 0x7A4522);
        color("honey_liqueur", 0xE0A526);
        color("herb_liqueur", 0x5E8F33);
        color("berry_liqueur", 0xA3203A);
        color("vanilla_liqueur", 0xB8682A);
        color("maple_liqueur", 0xB8682A);
        color("cream_liqueur", 0xE6D2AA);
        // The fruit sojus, pale with their fruit.
        color("green_grape_soju", 0xD6EE9E);
        color("apple_soju", 0xF2E2A4);
        color("melon_soju", 0xB6E8A6);
        // Sloe gin, deep plum from its sloes.
        color("sloe_gin", 0x6A1E48);
        // Kombucha and kvass.
        color("kombucha", 0xC8902E);
        color("berry_kombucha", 0xC0405A);
        color("honey_kombucha", 0xE0AA3A);
        color("kvass", 0x5A2E16);
        // Cocktails.
        color("old_fashioned", 0xB8682A);
        color("hot_toddy", 0xD09040);
        color("mulled_wine", 0x6A1020);
        color("sangria", 0xA02030);
        color("alexander", 0xD8C0A0);
        color("brandy_eggnog", 0xF0E0B0);
        color("kir", 0xC03050);
        color("moonshine_espresso", 0x3A2010);
        color("shandy", 0xF0D060);
        color("berry_cobbler", 0xB82040);
        color("mudslide", 0x8A6040);
        color("garden_cooler", 0xA0D080);
        color("whiskey_coffee", 0x6A4020);
        color("vanilla_flip", 0xF0D8A0);
        color("mead_punch", 0xE8A040);
        color("maple_nightcap", 0xE0C8A0);
        color("rum_punch", 0xF07030);
        color("hot_buttered_rum", 0xC08840);
        color("espresso_martini", 0x3A2414);
        color("white_russian", 0xE8DCC8);
        color("bramble", 0x902040);
        color("gin_smash", 0xC0E0A0);
        color("tequila_sunrise", 0xF08030);
        color("black_velvet", 0x2A1810);
        color("mimosa", 0xF0B040);
        color("snakebite", 0xE0B840);
        color("spiced_cider", 0xC07828);
        color("sake_toddy", 0xE8D8A0);
        color("whiskey_sour", 0xF0D070);
        color("manhattan", 0xB03A22);
        color("martini", 0xE2E6CE);
        color("negroni", 0xD62E22);
        color("boulevardier", 0x962C1A);
        color("adonis", 0xB8562C);
        color("bamboo", 0xE4BE62);
        color("sherry_cobbler", 0xDCA046);
        color("port_flip", 0xB46C5C);
        color("sazerac", 0xB04228);
        color("death_in_the_afternoon", 0xC4E29C);
        color("absinthe_drip", 0xC6E2AA);
        color("somaek", 0xF0D47A);
        color("mint_julep", 0xD8D49A);
        color("mojito", 0xD6EDC0);
        // Tea, coffee and cocoa, poured in a Teacup.
        color("tea", 0x9A5524);
        color("green_tea", 0xB8C870);
        color("earl_grey", 0x8A4A22);
        color("chai", 0xB8845A);
        color("butter_tea", 0xC9A27C);
        color("garden_tea", 0xA8C888);
        color("bedtime_tea", 0xE8D070);
        color("stewed_tea", 0x4A2412);
        color("chamomile_tea", 0xF0D468);
        color("mint_tea", 0x9CC86A);
        color("herbal_tea", 0xB0B060);
        color("coffee", 0x4A2814);
        color("hot_cocoa", 0x6A3A20);
    }

    public DrinkColorProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    private static void color(String drink, int rgb) {
        COLORS.put(drink, rgb);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        var colors = builder(Drinkware.DRINK_COLOR);
        COLORS.forEach((drink, rgb) -> {
            var id = ReikosFarming.id(drink);
            if (!BuiltInRegistries.ITEM.containsKey(id)) {
                throw new IllegalStateException("There's no drink " + id + " to colour");
            }
            colors.add(id, new Drinkware.DrinkColor(rgb), false);
        });
    }

    @Override
    public String getName() {
        return "Drink colours";
    }
}
