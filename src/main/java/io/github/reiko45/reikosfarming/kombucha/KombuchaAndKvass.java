package io.github.reiko45.reikosfarming.kombucha;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.List;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Kombucha and kvass: two light ferments from the Fermentation Crock, barely alcoholic, served cold from a Keg or by the Mug.
 *
 * <ul>
 *   <li>Kombucha: a cup of tea, sugar and a little vinegar make a Kombucha Mother, the rubbery culture that ferments tea. In a
 *       crock with up to eight cups of tea (any tea, HarvestCraft's too) the mother turns them into tart, fizzy Kombucha. It
 *       isn't used up: every batch grows another mother beside it, to keep or give away. Kombucha fermented again with berries
 *       or honey is Berry Kombucha or Honey Kombucha. Kombucha settles Hunger and Poison, and has no alcohol to speak of.</li>
 *   <li>Kvass: bread soaked in a crock of water with a little sugar (or Maple Sugar, Molasses, or HarvestCraft's raisins)
 *       ferments quickly into Kvass, a sweet-sour bread drink. It's one unit of alcohol, like ale, and fills you up.</li>
 * </ul>
 *
 * <p>Both cure a hangover, as they always have. Like wine, they come without a bottle: drink them from the Mug a Keg pours.
 */
public final class KombuchaAndKvass {
    /** The culture that ferments tea into kombucha: it grows another with every batch. */
    public static final DeferredItem<KombuchaMotherItem> KOMBUCHA_MOTHER = ModRegistries.ITEMS.register("kombucha_mother",
            () -> new KombuchaMotherItem(new Item.Properties().stacksTo(16)));

    /** Tart, fizzy fermented tea: half a minute of Haste, and it settles Hunger and Poison. */
    public static final DeferredItem<KombuchaItem> KOMBUCHA = kombucha("kombucha", null, 0);
    /** Kombucha fermented again with berries: Haste, and half a minute of Speed. */
    public static final DeferredItem<KombuchaItem> BERRY_KOMBUCHA = kombucha("berry_kombucha", MobEffects.MOVEMENT_SPEED, 600);
    /** Kombucha fermented again with honey: Haste, and a few seconds of Regeneration. */
    public static final DeferredItem<KombuchaItem> HONEY_KOMBUCHA = kombucha("honey_kombucha", MobEffects.REGENERATION, 100);
    /** Sweet-sour fermented bread drink: filling, with half a minute of Speed. */
    public static final DeferredItem<DrinkItem> KVASS = ModRegistries.ITEMS.register("kvass", () -> new DrinkItem(new Item.Properties()
            .stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0), 1.0F)
                    .build())));

    /** The kombuchas. */
    public static final List<DeferredItem<KombuchaItem>> KOMBUCHAS = List.of(KOMBUCHA, BERRY_KOMBUCHA, HONEY_KOMBUCHA);
    /** The mother and the drinks, in the order they go in the creative tab (right after the sake). */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(KOMBUCHA_MOTHER, KOMBUCHA, BERRY_KOMBUCHA, HONEY_KOMBUCHA, KVASS);

    // --- Tags

    /** The tea that ferments into kombucha: every tea, {@code reikosfarming:tea_drinks}. */
    public static final TagKey<Item> KOMBUCHA_TEAS = ItemTags.create(ReikosFarming.id("kombucha_teas"));
    /** What ferments Kombucha again into Berry Kombucha: sweet and glow berries, and {@code c:berries}. */
    public static final TagKey<Item> KOMBUCHA_BERRIES = ItemTags.create(ReikosFarming.id("kombucha_berries"));
    /** The bread that ferments into kvass: {@code c:foods/bread}. */
    public static final TagKey<Item> KVASS_BREADS = ItemTags.create(ReikosFarming.id("kvass_breads"));
    /** What sweetens kvass in the crock: sugar, anything in {@code c:sugar}, and HarvestCraft's raisins. */
    public static final TagKey<Item> KVASS_SWEETENERS = ItemTags.create(ReikosFarming.id("kvass_sweeteners"));
    /** The kombuchas, in {@code c:drinks/kombucha} too. */
    public static final TagKey<Item> KOMBUCHAS_TAG = ItemTags.create(ReikosFarming.id("kombuchas"));
    /** Kombucha and kvass: the drinks with little or no alcohol. */
    public static final TagKey<Item> LOW_ALCOHOL_DRINKS = ItemTags.create(ReikosFarming.id("low_alcohol_drinks"));
    public static final TagKey<Item> C_KOMBUCHA = common("drinks/kombucha");
    public static final TagKey<Item> C_KVASS = common("drinks/kvass");

    private KombuchaAndKvass() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Nothing but the registry entries above: the Fermentation Crock does the rest.
    }

    /** A kombucha: a little food, half a minute of Haste from its tea, and if given, {@code extra} for {@code extraTicks}. */
    private static DeferredItem<KombuchaItem> kombucha(String name, @Nullable Holder<MobEffect> extra, int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 600, 0), 1.0F);
            if (extra != null) {
                food.effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F);
            }
            return new KombuchaItem(new Item.Properties().stacksTo(16).food(food.build()));
        });
    }
}
