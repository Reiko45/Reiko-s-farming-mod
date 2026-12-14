package io.github.reiko45.reikosfarming.dairy;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Cultured dairy: buttermilk from the Butter Churn, and yogurt, kefir and sour cream cultured from bottles of milk in a
 * Fermentation Crock.
 *
 * <ul>
 *   <li>Buttermilk: what's left in the churn when butter comes. A glass bottle draws it off (see {@link ButterChurnBlockEntity}).
 *       It's a drink, and bakes into Buttermilk Biscuits.</li>
 *   <li>Yogurt: milk cultures into yogurt only somewhere warm (a lit campfire, furnace or Bakery Oven beside the crock, or a
 *       hot biome). Plain warm milk takes a while to turn; with a yogurt kept back from the last batch beside it, it turns
 *       four times as fast, and the yogurt kept back stays for the next. With HarvestCraft's Food Core, the crock makes its
 *       yogurt, for its fifty-odd fruit yogurts.</li>
 *   <li>Kefir: Kefir Grains culture milk into Kefir, a tangy drink that settles Hunger and Nausea and cures a hangover. The
 *       grains aren't used up, and grow with every batch. Wandering traders and farmers sell the first ones.</li>
 *   <li>Sour cream: a splash of buttermilk sours a crock of milk into Sour Cream, for Loaded Baked Potatoes, Smoked Salmon
 *       Bagels and (in {@code c:cream}) HarvestCraft's sour cream dishes.</li>
 * </ul>
 */
public final class CulturedDairy {
    /** Left in the Butter Churn when butter comes; drawn off with a glass bottle. Tangy, and the glass comes back. */
    public static final DeferredItem<DrinkItem> BUTTERMILK = ModRegistries.ITEMS.register("buttermilk", () -> new DrinkItem(bottled()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build())));

    /** The living culture that turns milk into kefir: it isn't used up, and grows with every batch. */
    public static final DeferredItem<Item> KEFIR_GRAINS = ModRegistries.ITEMS.register("kefir_grains",
            () -> new Item(new Item.Properties().stacksTo(16)));

    /** Milk cultured by Kefir Grains: a tangy, fizzy drink that settles Hunger and Nausea. */
    public static final DeferredItem<SettlingFoodItem> KEFIR = ModRegistries.ITEMS.register("kefir", () -> new SettlingFoodItem(bottled()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).alwaysEdible().usingConvertsTo(Items.GLASS_BOTTLE).build()),
            true, List.of(MobEffects.HUNGER, MobEffects.CONFUSION), "item.reikosfarming.kefir.hint"));

    /** Milk cultured somewhere warm. Settles Hunger. In {@code c:yogurt}, for HarvestCraft's fruit yogurts. */
    public static final DeferredItem<SettlingFoodItem> YOGURT = ModRegistries.ITEMS.register("yogurt", () -> new SettlingFoodItem(
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build()),
            false, List.of(MobEffects.HUNGER), "item.reikosfarming.yogurt.hint"));

    /** Yogurt stirred with honey. */
    public static final DeferredItem<SettlingFoodItem> HONEY_YOGURT = ModRegistries.ITEMS.register("honey_yogurt", () -> new SettlingFoodItem(
            new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build()),
            false, List.of(MobEffects.HUNGER), "item.reikosfarming.yogurt.hint"));

    /** Milk soured with a splash of buttermilk: thick and tangy. An ingredient, in {@code c:cream}. */
    public static final DeferredItem<Item> SOUR_CREAM = ModRegistries.ITEMS.registerSimpleItem("sour_cream");

    /** A baked potato with sour cream and melted cheese. */
    public static final DeferredItem<Item> LOADED_BAKED_POTATO = food("loaded_baked_potato", 10, 0.7F);
    /** Flaky biscuits baked with butter and buttermilk. */
    public static final DeferredItem<Item> BUTTERMILK_BISCUIT = food("buttermilk_biscuit", 4, 0.5F);

    /** In the creative tab right after the Goat Cheese, the last of the cheeses. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BUTTERMILK, KEFIR_GRAINS, KEFIR, YOGURT, HONEY_YOGURT, SOUR_CREAM,
            LOADED_BAKED_POTATO, BUTTERMILK_BISCUIT);

    // --- Tags

    /** The milk a crock cultures: bottles of milk and goat milk, and HarvestCraft's Fresh Milk. Not buckets: they don't stack. */
    public static final TagKey<Item> CULTURING_MILK = ItemTags.create(ReikosFarming.id("culturing_milk"));
    /** What a crock ferments only somewhere warm: yogurt, ours and HarvestCraft's. */
    public static final TagKey<Item> FERMENTS_WARM = ItemTags.create(ReikosFarming.id("ferments_warm"));
    /** The culture that turns milk into kefir: Kefir Grains. */
    public static final TagKey<Item> KEFIR_CULTURES = ItemTags.create(ReikosFarming.id("kefir_cultures"));
    public static final TagKey<Item> C_YOGURT = common("yogurt");
    public static final TagKey<Item> C_CREAM = common("cream");
    public static final TagKey<Item> C_BUTTERMILK = common("drinks/buttermilk");
    public static final TagKey<Item> C_KEFIR = common("drinks/kefir");

    /** What a wandering trader asks for Kefir Grains, in emeralds; a farmer asks one more. */
    private static final int KEFIR_GRAINS_PRICE = 3;

    private CulturedDairy() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static Item.Properties bottled() {
        return new Item.Properties().stacksTo(16).craftRemainder(Items.GLASS_BOTTLE);
    }

    private static DeferredItem<Item> food(String name, int nutrition, float saturation) {
        return ModRegistries.ITEMS.register(name,
                () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build())));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    /** Whether a finished crock batch is cultured milk, which shows creamy white in the open crock. */
    public static boolean isCreamy(ItemStack stack) {
        return stack.is(C_YOGURT) || stack.is(C_CREAM) || stack.is(C_KEFIR) || stack.is(C_BUTTERMILK);
    }

    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(CulturedDairy::onVillagerTrades);
        NeoForge.EVENT_BUS.addListener(CulturedDairy::onWandererTrades);
    }

    /** Apprentice farmers sell Kefir Grains. */
    private static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() == VillagerProfession.FARMER) {
            event.getTrades().get(2).add(new BasicItemListing(KEFIR_GRAINS_PRICE + 1, new ItemStack(KEFIR_GRAINS.get()), 6, 10));
        }
    }

    /** Wandering traders sell them too, from far away. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(KEFIR_GRAINS_PRICE, new ItemStack(KEFIR_GRAINS.get()), 4, 1));
    }
}
