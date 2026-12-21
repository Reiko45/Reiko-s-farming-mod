package io.github.reiko45.reikosfarming.pie;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a pie is filled with: what it's called, and what comes out of the oven.
 *
 * <p>A pie is named for its filling, "Cherry Pie" from the cherry's own name. Fillings whose names don't read well before "Pie"
 * ("Sweet Berries", "Raw Porkchop") have short names of their own here, under {@code pie_filling.reikosfarming.<name>}.
 *
 * <p>Where there's already a pie of the filling, the oven bakes that instead: HarvestCraft's own (its Cherry Pie, Beef Pot Pie or
 * Asparagus Quiche, found by name from the filling's id and its {@code c:} tags), or the oven's Apple Pie and Sweet Berry Pie.
 */
public final class PieFillings {
    /** Short names for fillings whose own names don't read well in a pie's name, by item id. */
    private static final Map<ResourceLocation, String> SHORT_NAMES = Map.ofEntries(
            vanilla("sweet_berries", "sweet_berry"), vanilla("glow_berries", "glow_berry"), vanilla("melon_slice", "melon"),
            vanilla("chorus_fruit", "chorus"), vanilla("beef", "beef"), vanilla("cooked_beef", "beef"), vanilla("porkchop", "pork"),
            vanilla("cooked_porkchop", "pork"), vanilla("chicken", "chicken"), vanilla("cooked_chicken", "chicken"),
            vanilla("mutton", "mutton"), vanilla("cooked_mutton", "mutton"), vanilla("rabbit", "rabbit"), vanilla("cooked_rabbit", "rabbit"),
            vanilla("cod", "cod"), vanilla("cooked_cod", "cod"), vanilla("salmon", "salmon"), vanilla("cooked_salmon", "salmon"),
            vanilla("tropical_fish", "tropical_fish"), vanilla("brown_mushroom", "mushroom"), vanilla("red_mushroom", "mushroom"),
            own("grapes", "grape"), own("green_grapes", "green_grape"), own("haws", "haw"), own("sloes", "sloe"),
            own("elderberries", "elderberry"), own("mulberries", "mulberry"), own("grilled_mushrooms", "mushroom"),
            own("raw_duck", "duck"), own("roast_duck", "duck"), own("raw_turkey", "turkey"), own("roast_turkey", "turkey"),
            own("raw_quail", "quail"), own("roast_quail", "quail"), own("raw_goose", "goose"), own("roast_goose", "goose"),
            own("raw_bacon", "bacon"), own("cooked_bacon", "bacon"), own("smoked_bacon", "bacon"), own("raw_ribs", "rib"),
            own("roast_ribs", "rib"), own("smoked_ribs", "rib"), own("raw_ribeye", "steak"), own("ribeye_steak", "steak"),
            own("raw_lamb_chop", "lamb"), own("cooked_lamb_chop", "lamb"), own("ground_meat", "mince"), own("raw_sausage", "sausage"),
            own("cooked_sausage", "sausage"), own("smoked_sausage", "sausage"), own("smoked_ham", "ham"), own("smoked_brisket", "brisket"),
            own("smoked_chicken", "chicken"), own("smoked_mutton", "mutton"), own("smoked_rabbit", "rabbit"),
            own("raw_ostrich", "ostrich"), own("ostrich_steak", "ostrich"), own("raw_emu", "emu"), own("emu_steak", "emu"),
            own("raw_venison", "venison"), own("venison_steak", "venison"), own("smoked_venison", "venison"),
            own("raw_bison", "bison"), own("bison_steak", "bison"), own("raw_rhea", "rhea"), own("rhea_steak", "rhea"),
            own("raw_alligator", "alligator"), own("alligator_steak", "alligator"));

    /** HarvestCraft's mods with pies in them, Food Extended first. */
    private static final List<String> PIE_MODS = List.of(HarvestCraftCompat.FOOD_EXTENDED, HarvestCraftCompat.FOOD_CORE);

    private PieFillings() {
    }

    private static Map.Entry<ResourceLocation, String> vanilla(String path, String name) {
        return Map.entry(ResourceLocation.withDefaultNamespace(path), name);
    }

    private static Map.Entry<ResourceLocation, String> own(String path, String name) {
        return Map.entry(ReikosFarming.id(path), name);
    }

    /** Every short name, for the language file. */
    public static Set<String> shortNames() {
        return Set.copyOf(SHORT_NAMES.values());
    }

    /** What {@code filling} is called in a pie's name: its short name if it has one, otherwise its own name. */
    public static Component fillingName(Item filling) {
        String shortName = SHORT_NAMES.get(BuiltInRegistries.ITEM.getKey(filling));
        return shortName != null ? Component.translatable("pie_filling.reikosfarming." + shortName) : filling.getDescription();
    }

    /**
     * The name of a {@code kind} of pie with {@code filling}, raw or baked: "Cherry Pie", "Raw Beef Pie", "Mushroom Quiche", or a
     * Quiche Lorraine for bacon. Nothing if there's no filling.
     */
    @Nullable
    public static Component pieName(PieKind kind, boolean raw, @Nullable Item filling) {
        if (filling == null || filling == Items.AIR) {
            return null;
        }
        String key = (raw ? "item.reikosfarming.raw_" : "block.reikosfarming.") + kind.id();
        if (kind == PieKind.QUICHE && filling.builtInRegistryHolder().is(Pies.QUICHE_LORRAINE)) {
            return Component.translatable(key + ".lorraine");
        }
        return Component.translatable(key + ".filled", fillingName(filling));
    }

    /** What {@code stack} is filled with, or nothing. */
    @Nullable
    public static Item fillingOf(ItemStack stack) {
        return stack.get(Pies.FILLING.get());
    }

    /**
     * What an oven bakes from {@code ingredients} when its recipe says {@code result}: if that's one of these pies, the same pie
     * filled with what the raw pie going in was filled with, or the pie that's already of that filling (see {@link #takeover}).
     * Anything else comes out as it is.
     */
    public static ItemStack baked(ItemStack result, List<ItemStack> ingredients) {
        if (!(result.getItem() instanceof PieItem pie)) {
            return result;
        }
        Item filling = null;
        for (ItemStack ingredient : ingredients) {
            filling = fillingOf(ingredient);
            if (filling != null) {
                break;
            }
        }
        if (filling == null) {
            return result;
        }
        Optional<Item> other = takeover(pie.kind(), filling);
        if (other.isPresent()) {
            return new ItemStack(other.get(), result.getCount());
        }
        ItemStack filled = result.copy();
        filled.set(Pies.FILLING.get(), filling);
        return filled;
    }

    /**
     * The pie of {@code filling} that's baked in place of this mod's: HarvestCraft's (looked for by name in Food Extended, then
     * Food Core: {@code <name>pieitem}, {@code <name>potpieitem}, {@code <name>quicheitem}), or the oven's own Apple Pie or Sweet
     * Berry Pie. Nothing if there's none.
     */
    public static Optional<Item> takeover(PieKind kind, Item filling) {
        for (String mod : PIE_MODS) {
            if (!HarvestCraftCompat.isLoaded(mod)) {
                continue;
            }
            for (String name : baseNames(kind, filling)) {
                Item item = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(mod, name + kind.harvestCraftSuffix()));
                if (item != Items.AIR) {
                    return Optional.of(item);
                }
            }
        }
        if (kind == PieKind.FRUIT) {
            Supplier<? extends Item> own = filling == Items.APPLE ? Bakery.APPLE_PIE : filling == Items.SWEET_BERRIES ? Bakery.SWEET_BERRY_PIE : null;
            if (own != null) {
                return Optional.of(own.get());
            }
        }
        return Optional.empty();
    }

    /**
     * The names HarvestCraft might give {@code filling} in a pie's id: from its own id ({@code pamhc2trees:cherryitem} is
     * "cherry"), then from its {@code c:} tags ({@code c:fruits/cherry}, {@code c:rawpork}, {@code c:rawmeats/rawbeef}), each with
     * a plural or a "fruit" on the end taken off too.
     */
    static List<String> baseNames(PieKind kind, Item filling) {
        Set<String> names = new LinkedHashSet<>();
        addVariants(names, BuiltInRegistries.ITEM.getKey(filling).getPath());
        List<String> fromTags = new ArrayList<>();
        filling.builtInRegistryHolder().tags().map(TagKey::location).filter(tag -> tag.getNamespace().equals("c")).forEach(tag -> {
            String path = tag.getPath();
            int slash = path.indexOf('/');
            String first = slash < 0 ? path : path.substring(0, slash);
            String rest = slash < 0 ? "" : path.substring(slash + 1);
            if (kind == PieKind.MEAT) {
                // c:rawpork, c:rawbeef/rawbeef, c:rawmeats/rawbeef, c:cookedchicken
                String meat = first.equals("rawmeats") || first.equals("cookedmeats") ? rest : first;
                if (meat.startsWith("raw") || meat.startsWith("cooked")) {
                    fromTags.add(meat.substring(meat.startsWith("raw") ? 3 : 6));
                }
            } else if (!rest.isEmpty() && (first.equals("fruits") || first.equals("crops") || first.equals("berries")
                    || first.equals("vegetables"))) {
                fromTags.add(rest);
            }
        });
        fromTags.sort(null);
        fromTags.forEach(name -> addVariants(names, name));
        names.remove("");
        return List.copyOf(names);
    }

    private static void addVariants(Set<String> names, String path) {
        String name = path;
        if (name.endsWith("item")) {
            name = name.substring(0, name.length() - 4);
        }
        for (String prefix : List.of("raw_", "cooked_", "roast_", "smoked_")) {
            if (name.startsWith(prefix)) {
                name = name.substring(prefix.length());
            }
        }
        name = name.replace("_slice", "").replace("_", "");
        names.add(name);
        if (name.endsWith("ies")) {
            names.add(name.substring(0, name.length() - 3) + "y");
        } else if (name.endsWith("s")) {
            names.add(name.substring(0, name.length() - 1));
        }
        if (name.endsWith("fruit") && name.length() > 5) {
            names.add(name.substring(0, name.length() - 5));
        }
    }
}
