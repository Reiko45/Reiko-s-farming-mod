package io.github.reiko45.reikosfarming.cooking;

import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Dishes cooked from the hybrid crops, in the style of Pam's HarvestCraft 2: crafted with HarvestCraft's cookware (a pot,
 * skillet, mixing bowl or bakeware, which stay in the grid) and its pantry items, like stock and butter. Without
 * HarvestCraft's Food Core each dish has a plain recipe of vanilla ingredients instead. Baked Butterspud is cooked in a
 * furnace, smoker or campfire either way. The recipes are made in ModRecipeProvider.
 */
public final class HybridDishes {
    /** How a dish is grouped in NeoForge's shared food tags. */
    public enum Kind {
        /** {@code c:foods/soup}: soups, stews and chili. */
        SOUP,
        /** {@code c:foods/pie}. */
        PIE,
        /** {@code c:drinks}: drunk, not eaten. */
        DRINK,
        /** Only {@code c:foods}. */
        MEAL
    }

    public record Dish(String name, Kind kind, DeferredItem<? extends Item> item) {
    }

    /** Night vision from a cup of Glowroot Tea, in ticks: three minutes (a raw Glowroot gives 30 seconds). */
    public static final int GLOWROOT_TEA_NIGHT_VISION = 3600;
    /** Fire resistance from a bowl of Emberroot Chili, in ticks: 30 seconds. */
    public static final int EMBERROOT_CHILI_FIRE_RESISTANCE = 600;

    public static final Dish BAKED_BUTTERSPUD = dish("baked_butterspud", Kind.MEAL, food(6, 0.6F));
    public static final Dish BUTTERSPUD_MASH = dish("butterspud_mash", Kind.MEAL, food(8, 0.7F));
    public static final Dish SUNROOT_SOUP = dish("sunroot_soup", Kind.SOUP, food(8, 0.6F));
    public static final Dish ROSY_HASH_BROWNS = dish("rosy_hash_browns", Kind.MEAL, food(7, 0.7F));
    public static final Dish EMBERROOT_CHILI = dish("emberroot_chili", Kind.SOUP, food(10, 0.8F)
            .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, EMBERROOT_CHILI_FIRE_RESISTANCE), 1.0F));
    public static final Dish GLOWROOT_TEA = dish("glowroot_tea", Kind.DRINK, food(2, 0.4F).alwaysEdible()
            .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, GLOWROOT_TEA_NIGHT_VISION), 1.0F));
    public static final Dish MOONBERRY_PIE = dish("moonberry_pie", Kind.PIE, food(8, 0.3F));
    public static final Dish HYBRID_HARVEST_STEW = dish("hybrid_harvest_stew", Kind.SOUP, food(12, 0.9F));

    public static final List<Dish> ALL = List.of(BAKED_BUTTERSPUD, BUTTERSPUD_MASH, SUNROOT_SOUP, ROSY_HASH_BROWNS,
            EMBERROOT_CHILI, GLOWROOT_TEA, MOONBERRY_PIE, HYBRID_HARVEST_STEW);

    private HybridDishes() {
    }

    /** Called while the mod loads, so the dishes are registered with everything else. */
    public static void bootstrap() {
    }

    private static FoodProperties.Builder food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
    }

    private static Dish dish(String name, Kind kind, FoodProperties.Builder food) {
        UnaryOperator<Item.Properties> properties = props -> props.food(food.build());
        DeferredItem<? extends Item> item = kind == Kind.DRINK
                ? ModRegistries.ITEMS.register(name, () -> new DrinkItem(properties.apply(new Item.Properties())))
                : ModRegistries.ITEMS.register(name, () -> new Item(properties.apply(new Item.Properties())));
        return new Dish(name, kind, item);
    }
}
