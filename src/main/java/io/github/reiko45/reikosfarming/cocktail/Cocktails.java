package io.github.reiko45.reikosfarming.cocktail;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareItem;
import io.github.reiko45.reikosfarming.drinkware.DrinkwareKind;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Cocktails, mixed on a {@link BarCounterBlock Bar Counter} from spirits, wine, ale, mead, liqueurs, juice, milk, coffee, tea,
 * sugar, honey, eggs, spices and fruit ({@link CocktailRecipe}), shaken with ice from an Ice Box or served warm, garnished
 * with fruit if you like, and poured into Cocktail Glasses.
 *
 * <p>Twenty-seven are made from what the farm already brews, eleven of them from its vermouth, sherry, port and absinthe.
 * Thirteen more need rum, vodka, gin, tequila, stout, lager, sparkling wine, cider or sake ({@code c:drinks/rum} and so on), or
 * with HarvestCraft 2 Trees lemons or limes; their recipes only load once those tags have something in them.
 *
 * <p>Every cocktail is 3 units of alcohol and has two effects, longer for silver and gold ones.
 */
public final class Cocktails {
    // --- The glass and the counter

    /** What cocktails are poured into, and what's left when one is drunk. It stands on a table like the other drinkware. */
    public static final DeferredItem<DrinkwareItem> COCKTAIL_GLASS = ModRegistries.ITEMS.register("cocktail_glass",
            () -> new DrinkwareItem(DrinkwareKind.COCKTAIL_GLASS, new Item.Properties()));

    public static final DeferredBlock<BarCounterBlock> BAR_COUNTER = ModRegistries.BLOCKS.register("bar_counter",
            () -> new BarCounterBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN)
                    .instrument(NoteBlockInstrument.BASS)
                    .strength(2.5F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava()));
    public static final DeferredItem<BlockItem> BAR_COUNTER_ITEM = ModRegistries.ITEMS.registerSimpleBlockItem(BAR_COUNTER);

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BarCounterBlockEntity>> BAR_COUNTER_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("bar_counter",
                    () -> BlockEntityType.Builder.of(BarCounterBlockEntity::new, BAR_COUNTER.get()).build(null));

    public static final DeferredHolder<RecipeType<?>, RecipeType<CocktailRecipe>> COCKTAIL_TYPE =
            ModRegistries.RECIPE_TYPES.register("cocktail", () -> RecipeType.simple(ReikosFarming.id("cocktail")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CocktailRecipe>> COCKTAIL_SERIALIZER =
            ModRegistries.RECIPE_SERIALIZERS.register("cocktail", CocktailRecipe.Serializer::new);

    /** The fruit a cocktail was garnished with, for its tooltip. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> GARNISH =
            ModRegistries.DATA_COMPONENTS.registerComponentType("garnish",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.byNameCodec()).networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    // --- From what the farm brews already

    private static final List<DeferredItem<DrinkItem>> FARM = new ArrayList<>();
    private static final List<DeferredItem<DrinkItem>> WITH_OTHER_DRINKS = new ArrayList<>();

    /** Whiskey, sugar and bitters (dried herbs), on ice. */
    public static final DeferredItem<DrinkItem> OLD_FASHIONED = farm("old_fashioned", MobEffects.DAMAGE_BOOST, 2400, MobEffects.DAMAGE_RESISTANCE, 1200);
    /** Whiskey, honey and hot tea. */
    public static final DeferredItem<DrinkItem> HOT_TODDY = farm("hot_toddy", MobEffects.REGENERATION, 200, MobEffects.FIRE_RESISTANCE, 2400);
    /** Red wine with sugar, cinnamon and an apple, served warm. */
    public static final DeferredItem<DrinkItem> MULLED_WINE = farm("mulled_wine", MobEffects.FIRE_RESISTANCE, 3600, MobEffects.REGENERATION, 300);
    /** Red wine, brandy, fruit juice and an apple, on ice. */
    public static final DeferredItem<DrinkItem> SANGRIA = farm("sangria", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.REGENERATION, 160);
    /** Brandy, Chocolate Liqueur and milk, shaken with ice. */
    public static final DeferredItem<DrinkItem> ALEXANDER = farm("alexander", MobEffects.ABSORPTION, 2400, MobEffects.REGENERATION, 200);
    /** Brandy, milk, an egg and sugar. */
    public static final DeferredItem<DrinkItem> BRANDY_EGGNOG = farm("brandy_eggnog", MobEffects.HEALTH_BOOST, 2400, MobEffects.REGENERATION, 100);
    /** White wine and Berry Liqueur. */
    public static final DeferredItem<DrinkItem> KIR = farm("kir", MobEffects.JUMP, 2400, MobEffects.LUCK, 1200);
    /** Moonshine, Coffee Liqueur and coffee, shaken with ice. */
    public static final DeferredItem<DrinkItem> MOONSHINE_ESPRESSO = farm("moonshine_espresso", MobEffects.DIG_SPEED, 3600, MobEffects.NIGHT_VISION, 1200);
    /** Ale (or any beer) and fruit juice. */
    public static final DeferredItem<DrinkItem> SHANDY = farm("shandy", MobEffects.DIG_SPEED, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Schnapps, two handfuls of berries and sugar, on crushed ice. */
    public static final DeferredItem<DrinkItem> BERRY_COBBLER = farm("berry_cobbler", MobEffects.JUMP, 2400, MobEffects.MOVEMENT_SPEED, 2400);
    /** Cream, Chocolate and Coffee Liqueur, shaken with ice. */
    public static final DeferredItem<DrinkItem> MUDSLIDE = farm("mudslide", MobEffects.ABSORPTION, 2400, MobEffects.DIG_SPEED, 2400);
    /** Schnapps, Herb Liqueur and melon, on ice. */
    public static final DeferredItem<DrinkItem> GARDEN_COOLER = farm("garden_cooler", MobEffects.WATER_BREATHING, 3600, MobEffects.MOVEMENT_SPEED, 1200);
    /** Whiskey, hot coffee, sugar and milk. */
    public static final DeferredItem<DrinkItem> WHISKEY_COFFEE = farm("whiskey_coffee", MobEffects.DIG_SPEED, 3600, MobEffects.FIRE_RESISTANCE, 1200);
    /** Brandy, Vanilla Liqueur, an egg and sugar, shaken with ice. */
    public static final DeferredItem<DrinkItem> VANILLA_FLIP = farm("vanilla_flip", MobEffects.LUCK, 3600, MobEffects.ABSORPTION, 1200);
    /** Mead, Honey Liqueur and fruit juice, on ice: a bowl's worth. */
    public static final DeferredItem<DrinkItem> MEAD_PUNCH = farm("mead_punch", MobEffects.HEALTH_BOOST, 2400, MobEffects.REGENERATION, 160);
    /** Maple Liqueur, warm milk and cinnamon. */
    public static final DeferredItem<DrinkItem> MAPLE_NIGHTCAP = farm("maple_nightcap", MobEffects.REGENERATION, 200, MobEffects.DAMAGE_RESISTANCE, 1200);
    /** Whiskey, fresh mint and sugar, over crushed ice. */
    public static final DeferredItem<DrinkItem> MINT_JULEP = farm("mint_julep", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.FIRE_RESISTANCE, 2400);

    // --- From the farm's vermouth, sherry, port and absinthe

    /** Whiskey, Sweet Vermouth and bitters, stirred on ice. */
    public static final DeferredItem<DrinkItem> MANHATTAN = farm("manhattan", MobEffects.DAMAGE_BOOST, 2400, MobEffects.ABSORPTION, 1200);
    /** Gin and Dry Vermouth, stirred on ice. */
    public static final DeferredItem<DrinkItem> MARTINI = farm("martini", MobEffects.NIGHT_VISION, 3600, MobEffects.DAMAGE_RESISTANCE, 1200);
    /** Gin, Sweet Vermouth and Herb Liqueur, on ice. */
    public static final DeferredItem<DrinkItem> NEGRONI = farm("negroni", MobEffects.DIG_SPEED, 2400, MobEffects.NIGHT_VISION, 1200);
    /** Whiskey, Sweet Vermouth and Herb Liqueur, on ice. */
    public static final DeferredItem<DrinkItem> BOULEVARDIER = farm("boulevardier", MobEffects.DAMAGE_BOOST, 2400, MobEffects.FIRE_RESISTANCE, 2400);
    /** Sherry and Sweet Vermouth, stirred on ice. */
    public static final DeferredItem<DrinkItem> ADONIS = farm("adonis", MobEffects.DIG_SPEED, 2400, MobEffects.REGENERATION, 160);
    /** Sherry, Dry Vermouth and bitters, stirred on ice. */
    public static final DeferredItem<DrinkItem> BAMBOO = farm("bamboo", MobEffects.DIG_SPEED, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Sherry, sugar and berries, on crushed ice. */
    public static final DeferredItem<DrinkItem> SHERRY_COBBLER = farm("sherry_cobbler", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.JUMP, 1200);
    /** Port, an egg and sugar, shaken with ice. */
    public static final DeferredItem<DrinkItem> PORT_FLIP = farm("port_flip", MobEffects.HEALTH_BOOST, 2400, MobEffects.REGENERATION, 200);
    /** Whiskey, a rinse of Absinthe, sugar and bitters, stirred on ice. */
    public static final DeferredItem<DrinkItem> SAZERAC = farm("sazerac", MobEffects.DAMAGE_BOOST, 2400, MobEffects.NIGHT_VISION, 2400);
    /** Absinthe topped with sparkling wine. */
    public static final DeferredItem<DrinkItem> DEATH_IN_THE_AFTERNOON = farm("death_in_the_afternoon", MobEffects.NIGHT_VISION, 3600,
            MobEffects.MOVEMENT_SPEED, 1200);
    /** Absinthe with iced water dripped through a sugar cube: it clouds pale green. */
    public static final DeferredItem<DrinkItem> ABSINTHE_DRIP = farm("absinthe_drip", MobEffects.NIGHT_VISION, 3200, MobEffects.INVISIBILITY, 400);

    // --- From the farm's soju

    /** Soju poured into beer, as it's drunk with friends in Korea. */
    public static final DeferredItem<DrinkItem> SOMAEK = farm("somaek", MobEffects.HEALTH_BOOST, 2400, MobEffects.DIG_SPEED, 1200);

    // --- With rum, vodka, gin, tequila, stout, lager, sparkling wine, cider, sake or lemons

    /** Rum, two fruit juices and sugar, on ice: a bowl's worth. */
    public static final DeferredItem<DrinkItem> RUM_PUNCH = other("rum_punch", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.WATER_BREATHING, 2400);
    /** Rum, butter, sugar and cinnamon, served hot. */
    public static final DeferredItem<DrinkItem> HOT_BUTTERED_RUM = other("hot_buttered_rum", MobEffects.FIRE_RESISTANCE, 3600, MobEffects.REGENERATION, 200);
    /** Vodka, Coffee Liqueur and coffee, shaken with ice. */
    public static final DeferredItem<DrinkItem> ESPRESSO_MARTINI = other("espresso_martini", MobEffects.DIG_SPEED, 3600, MobEffects.NIGHT_VISION, 2400);
    /** Vodka, Coffee Liqueur and milk, on ice. */
    public static final DeferredItem<DrinkItem> WHITE_RUSSIAN = other("white_russian", MobEffects.ABSORPTION, 2400, MobEffects.DIG_SPEED, 2400);
    /** Gin, Berry Liqueur and sugar, on crushed ice. */
    public static final DeferredItem<DrinkItem> BRAMBLE = other("bramble", MobEffects.JUMP, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Gin, Herb Liqueur, fruit juice and sugar, on ice. */
    public static final DeferredItem<DrinkItem> GIN_SMASH = other("gin_smash", MobEffects.DAMAGE_RESISTANCE, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Tequila, fruit juice and Berry Liqueur sinking to the bottom, on ice. */
    public static final DeferredItem<DrinkItem> TEQUILA_SUNRISE = other("tequila_sunrise", MobEffects.FIRE_RESISTANCE, 2400, MobEffects.DAMAGE_BOOST, 1200);
    /** Stout topped with sparkling wine. */
    public static final DeferredItem<DrinkItem> BLACK_VELVET = other("black_velvet", MobEffects.ABSORPTION, 2400, MobEffects.HEALTH_BOOST, 2400);
    /** Sparkling wine and fruit juice. */
    public static final DeferredItem<DrinkItem> MIMOSA = other("mimosa", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.REGENERATION, 160);
    /** Lager and cider, half and half. */
    public static final DeferredItem<DrinkItem> SNAKEBITE = other("snakebite", MobEffects.DAMAGE_BOOST, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Cider warmed with cinnamon and honey. */
    public static final DeferredItem<DrinkItem> SPICED_CIDER = other("spiced_cider", MobEffects.FIRE_RESISTANCE, 3600, MobEffects.REGENERATION, 160);
    /** Sake, honey and hot tea. */
    public static final DeferredItem<DrinkItem> SAKE_TODDY = other("sake_toddy", MobEffects.REGENERATION, 200, MobEffects.DAMAGE_RESISTANCE, 2400);
    /** Whiskey, lemon or lime and sugar, shaken with ice. Needs HarvestCraft 2 Trees' citrus. */
    public static final DeferredItem<DrinkItem> WHISKEY_SOUR = other("whiskey_sour", MobEffects.DAMAGE_BOOST, 2400, MobEffects.MOVEMENT_SPEED, 1200);
    /** Rum muddled with fresh mint and sugar, on crushed ice. */
    public static final DeferredItem<DrinkItem> MOJITO = other("mojito", MobEffects.MOVEMENT_SPEED, 2400, MobEffects.WATER_BREATHING, 2400);

    /** The cocktails made from what this mod brews (and vanilla's and HarvestCraft's fruit). */
    public static final List<DeferredItem<DrinkItem>> FROM_THE_FARM = List.copyOf(FARM);
    /** The cocktails that need a drink from another part of the mod (rum, vodka, gin, ...) or HarvestCraft's citrus. */
    public static final List<DeferredItem<DrinkItem>> NEEDING_OTHER_DRINKS = List.copyOf(WITH_OTHER_DRINKS);
    /** Every cocktail. */
    public static final List<DeferredItem<DrinkItem>> ALL;

    static {
        List<DeferredItem<DrinkItem>> all = new ArrayList<>(FARM);
        all.addAll(WITH_OTHER_DRINKS);
        ALL = List.copyOf(all);
    }

    /** The counter, in the creative tab after the Infusion Jar. */
    public static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = List.of(BAR_COUNTER_ITEM);
    /** The glass and the cocktails, after the liqueurs. */
    public static final List<DeferredItem<? extends Item>> GOODS;

    static {
        List<DeferredItem<? extends Item>> goods = new ArrayList<>();
        goods.add(COCKTAIL_GLASS);
        goods.addAll(ALL);
        GOODS = List.copyOf(goods);
    }

    // --- Tags

    /** Every cocktail. */
    public static final TagKey<Item> COCKTAILS = ItemTags.create(ReikosFarming.id("cocktails"));
    /**
     * Fruit that garnishes a cocktail and lifts its quality a step: apples, sweet and glow berries, melon slices, grapes, and
     * HarvestCraft's fruit and berries ({@code c:fruits}, {@code c:berries}).
     */
    public static final TagKey<Item> GARNISHES = ItemTags.create(ReikosFarming.id("cocktail_garnishes"));
    /** Fruit juice for cocktails: Grape Juice, Green Grape Juice, and every juice in {@code c:drinks/juice}. */
    public static final TagKey<Item> JUICES = ItemTags.create(ReikosFarming.id("cocktail_juices"));
    /** What sweetens a cocktail: sugar, and anything in {@code c:sugar} (Maple Sugar, Molasses). */
    public static final TagKey<Item> SWEETENERS = ItemTags.create(ReikosFarming.id("cocktail_sweeteners"));
    /** Milk for cocktails: Milk Bottles and Goat Milk Bottles, and anything in {@code c:milk}. */
    public static final TagKey<Item> MILK = ItemTags.create(ReikosFarming.id("cocktail_milk"));
    /** Bitters for an Old Fashioned: Dried Herbs and Dried Chamomile. */
    public static final TagKey<Item> BITTERS = ItemTags.create(ReikosFarming.id("cocktail_bitters"));
    /** Lemons and limes for a Whiskey Sour: HarvestCraft 2 Trees' {@code c:crops/lemon} and {@code c:crops/lime}. */
    public static final TagKey<Item> CITRUS = ItemTags.create(ReikosFarming.id("cocktail_citrus"));

    private Cocktails() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        // Nothing but the registry entries above so far; the counter has no item handler, it's worked by hand.
    }

    private static DeferredItem<DrinkItem> farm(String name, Holder<MobEffect> effect, int ticks, Holder<MobEffect> extra, int extraTicks) {
        DeferredItem<DrinkItem> item = cocktail(name, effect, ticks, extra, extraTicks);
        FARM.add(item);
        return item;
    }

    private static DeferredItem<DrinkItem> other(String name, Holder<MobEffect> effect, int ticks, Holder<MobEffect> extra, int extraTicks) {
        DeferredItem<DrinkItem> item = cocktail(name, effect, ticks, extra, extraTicks);
        WITH_OTHER_DRINKS.add(item);
        return item;
    }

    /** A cocktail: filling for a drink, always drinkable, the Cocktail Glass back, with two effects. */
    private static DeferredItem<DrinkItem> cocktail(String name, Holder<MobEffect> effect, int ticks, Holder<MobEffect> extra, int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> new DrinkItem(new Item.Properties().stacksTo(16)
                .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).alwaysEdible()
                        .usingConvertsTo(COCKTAIL_GLASS.get())
                        .effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F)
                        .effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F)
                        .build())));
    }
}
