package io.github.reiko45.reikosfarming.drinkware;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.drinks.Drinks;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.icehouse.ChilledDrinks;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.CropQuality;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.TeaAndCoffee;
import io.github.reiko45.reikosfarming.teahouse.TeaHouse;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Drinkware: Mugs, Wine Glasses and Shot Glasses to serve drinks in, and to set out on tables with the Cocktail Glass.
 *
 * <ul>
 *   <li>Pour a drink into its glass from a Keg or a Keg Tap, or from the bottle: right-click a glass standing on a table with the
 *       bottle, or put the bottle and the glass together on a crafting grid. The glass bottle comes back. A drink served in its
 *       own glass fills {@value #SERVED_NUTRITION} more hunger, and keeps its quality, its chill and its strength.</li>
 *   <li>Glasses go on any table, counter or block with a flat top, up to four to a block: right-click with an empty glass,
 *       or sneak and right-click with a full one or a cocktail. Right-click one with an empty hand to pick it back up.</li>
 * </ul>
 */
public final class Drinkware {
    /** How much more hunger a drink fills when it's served in its own glass. */
    public static final int SERVED_NUTRITION = 1;

    // --- The glasses

    /** A glass beer mug with a handle, for beer, cider and mead. */
    public static final DeferredItem<DrinkwareItem> MUG = ModRegistries.ITEMS.register("mug",
            () -> new DrinkwareItem(DrinkwareKind.MUG, new Item.Properties()));
    /** A wine glass on a tall stem, for wine. */
    public static final DeferredItem<DrinkwareItem> WINE_GLASS = ModRegistries.ITEMS.register("wine_glass",
            () -> new DrinkwareItem(DrinkwareKind.WINE_GLASS, new Item.Properties()));
    /** A little heavy-bottomed glass, for spirits, liqueurs and sake. */
    public static final DeferredItem<DrinkwareItem> SHOT_GLASS = ModRegistries.ITEMS.register("shot_glass",
            () -> new DrinkwareItem(DrinkwareKind.SHOT_GLASS, new Item.Properties()));

    /** A Mug with a drink in it ("Mug of Ale"). */
    public static final DeferredItem<FilledDrinkwareItem> FILLED_MUG = ModRegistries.ITEMS.register("filled_mug",
            () -> new FilledDrinkwareItem(DrinkwareKind.MUG, new Item.Properties().stacksTo(16)));
    /** A Wine Glass with wine in it ("Glass of Red Wine"). */
    public static final DeferredItem<FilledDrinkwareItem> FILLED_WINE_GLASS = ModRegistries.ITEMS.register("filled_wine_glass",
            () -> new FilledDrinkwareItem(DrinkwareKind.WINE_GLASS, new Item.Properties().stacksTo(16)));
    /** A Shot Glass with a spirit, liqueur or sake in it ("Shot of Whiskey"). */
    public static final DeferredItem<FilledDrinkwareItem> FILLED_SHOT_GLASS = ModRegistries.ITEMS.register("filled_shot_glass",
            () -> new FilledDrinkwareItem(DrinkwareKind.SHOT_GLASS, new Item.Properties().stacksTo(16)));

    /** The drink poured into a glass, for its name, its colour and its strength. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Item>> POURED =
            ModRegistries.DATA_COMPONENTS.registerComponentType("poured_drink",
                    builder -> builder.persistent(BuiltInRegistries.ITEM.byNameCodec()).networkSynchronized(ByteBufCodecs.registry(Registries.ITEM)));

    /** Pouring a drink into its glass on a crafting grid. */
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<PourDrinkRecipe>> POUR_DRINK =
            ModRegistries.RECIPE_SERIALIZERS.register("pour_drink", () -> new SimpleCraftingRecipeSerializer<>(PourDrinkRecipe::new));

    // --- Glasses set out on a table

    /** Up to four glasses standing on top of a block. It has no item: the glasses are placed straight from the hand. */
    public static final DeferredBlock<DrinkwareBlock> DRINKWARE = ModRegistries.BLOCKS.register("drinkware",
            () -> new DrinkwareBlock(BlockBehaviour.Properties.of()
                    .instabreak()
                    .sound(SoundType.GLASS)
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));

    @SuppressWarnings("DataFlowIssue") // The data fixer type is null for modded block entities.
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<DrinkwareBlockEntity>> DRINKWARE_BLOCK_ENTITY =
            ModRegistries.BLOCK_ENTITY_TYPES.register("drinkware",
                    () -> BlockEntityType.Builder.of(DrinkwareBlockEntity::new, DRINKWARE.get()).build(null));

    /** The empty glasses, in the creative tab after the Cocktail Glass. */
    public static final List<DeferredItem<? extends Item>> GLASSES = List.of(MUG, WINE_GLASS, SHOT_GLASS);
    /** The full glasses, after the empty ones; the tab shows each with a drink in it. */
    public static final List<DeferredItem<? extends Item>> FILLED = List.of(FILLED_MUG, FILLED_WINE_GLASS, FILLED_SHOT_GLASS);

    // --- Drink colours

    /** The colour of a drink in a glass: {@code {"color": "#7A1029"}}. */
    public record DrinkColor(int rgb) {
        private static final Codec<Integer> HEX = Codec.STRING.comapFlatMap(DrinkColor::parse,
                rgb -> String.format(Locale.ROOT, "#%06X", rgb & 0xFFFFFF));
        public static final Codec<DrinkColor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                HEX.fieldOf("color").forGetter(DrinkColor::rgb)
        ).apply(instance, DrinkColor::new));

        private static DataResult<Integer> parse(String hex) {
            String digits = hex.startsWith("#") ? hex.substring(1) : hex;
            if (digits.length() != 6) {
                return DataResult.error(() -> "Not a colour like #7A1029: " + hex);
            }
            try {
                return DataResult.success(Integer.parseInt(digits, 16));
            } catch (NumberFormatException e) {
                return DataResult.error(() -> "Not a colour like #7A1029: " + hex);
            }
        }
    }

    /**
     * What colour each drink is in a glass: data map {@code reikosfarming:drink_color}, in
     * {@code data/<namespace>/data_maps/item/drink_color.json}. A drink without an entry takes the colour of its kind: amber
     * beer, dark red wine, golden cider and mead, clear sake, amber spirits.
     */
    public static final DataMapType<Item, DrinkColor> DRINK_COLOR = DataMapType.builder(ReikosFarming.id("drink_color"),
            Registries.ITEM, DrinkColor.CODEC).synced(DrinkColor.CODEC, false).build();

    // --- Tags

    /** What's poured into a Mug: beer, ale, cider, perry and mead. */
    public static final TagKey<Item> MUG_DRINKS = ItemTags.create(ReikosFarming.id("mug_drinks"));
    /** What's poured into a Wine Glass: wine. */
    public static final TagKey<Item> WINE_GLASS_DRINKS = ItemTags.create(ReikosFarming.id("wine_glass_drinks"));
    /** What's poured into a Shot Glass: spirits, liqueurs and sake. */
    public static final TagKey<Item> SHOT_GLASS_DRINKS = ItemTags.create(ReikosFarming.id("shot_glass_drinks"));
    /** Every glass, empty or full, and the Cocktail Glass. */
    public static final TagKey<Item> DRINKWARE_TAG = ItemTags.create(ReikosFarming.id("drinkware"));
    /**
     * Blocks glasses can stand on that have no flat top of their own, such as other mods' tables. Anything with a full top face
     * (planks, slabs set high, a Bar Counter) takes glasses anyway.
     */
    public static final TagKey<Block> TABLES = BlockTags.create(ReikosFarming.id("drinkware_tables"));
    /** Stouts and porters, darker in the glass than other beer. */
    private static final TagKey<Item> DARK_BEERS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/stout"));
    private static final TagKey<Item> PORTERS = ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", "drinks/porter"));

    private static final Map<DrinkwareKind, Optional<ItemStack>> EMPTIES = new EnumMap<>(DrinkwareKind.class);

    private Drinkware() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(DRINK_COLOR));
        NeoForge.EVENT_BUS.addListener(DrinkwareBlock::onRightClickBlock);
    }

    // --- What a stack is

    /**
     * The kind of glass {@code stack} is or is in: an empty glass, a full one, or a drink that leaves a glass behind when it's
     * drunk (a cocktail leaves its Cocktail Glass). Null for anything else.
     */
    @Nullable
    public static DrinkwareKind kindOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.getItem() instanceof DrinkwareItem glass) {
            return glass.kind();
        }
        if (stack.getItem() instanceof FilledDrinkwareItem filled) {
            return filled.kind();
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food != null && food.usingConvertsTo().isPresent() && food.usingConvertsTo().get().getItem() instanceof DrinkwareItem glass) {
            return glass.kind();
        }
        return null;
    }

    /** Whether {@code stack} is an empty glass. */
    public static boolean isEmptyGlass(ItemStack stack) {
        return stack.getItem() instanceof DrinkwareItem;
    }

    /** The drink poured into {@code stack}, a full glass: null if it isn't one. */
    @Nullable
    public static Item poured(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(POURED.get());
    }

    /** The drink {@code stack} holds, to colour it: what's poured into a full glass, or a cocktail itself. Null for none. */
    @Nullable
    public static Item drinkIn(ItemStack stack) {
        if (stack.isEmpty() || isEmptyGlass(stack)) {
            return null;
        }
        Item poured = poured(stack);
        return poured != null ? poured : stack.getItem() instanceof FilledDrinkwareItem ? null : stack.getItem();
    }

    /**
     * The drink {@code stack} serves: what's poured into a full glass (a Cup of Chai serves Chai), or {@code stack} itself. For
     * what a drink does that its tags decide (perking you up, warming you, curing a hangover), which a full glass does too.
     */
    public static ItemStack servedDrink(ItemStack stack) {
        Item poured = poured(stack);
        return poured == null ? stack : new ItemStack(poured);
    }

    /** Whether {@code drink} can be poured into {@code kind} of glass. */
    public static boolean fits(DrinkwareKind kind, ItemStack drink) {
        return kind.isPouredInto() && !drink.isEmpty() && drink.is(kind.drinks()) && drink.has(DataComponents.FOOD);
    }

    /** The glass that {@code drink} is poured into, or null if none of them takes it. */
    @Nullable
    public static DrinkwareKind glassFor(ItemStack drink) {
        for (DrinkwareKind kind : DrinkwareKind.values()) {
            if (fits(kind, drink)) {
                return kind;
            }
        }
        return null;
    }

    /**
     * {@code drink} poured into a {@code kind} glass: the same drink to drink, with its quality and chill and the same
     * strength, filling {@value #SERVED_NUTRITION} more hunger, and leaving the glass when it's drunk. Empty if it doesn't fit.
     */
    public static ItemStack fill(DrinkwareKind kind, ItemStack drink) {
        Item filledItem = kind.filled();
        FoodProperties food = drink.get(DataComponents.FOOD);
        if (filledItem == null || food == null || !fits(kind, drink)) {
            return ItemStack.EMPTY;
        }
        ItemStack filled = new ItemStack(filledItem);
        filled.set(POURED.get(), drink.getItem());
        filled.set(DataComponents.FOOD, new FoodProperties(food.nutrition() + SERVED_NUTRITION, food.saturation(), food.canAlwaysEat(),
                food.eatSeconds(), emptyOf(kind), food.effects()));
        Quality quality = CropQuality.get(drink);
        if (quality != null) {
            filled.set(ModRegistries.QUALITY.get(), quality);
        }
        return ChilledDrinks.isChilled(drink) ? ChilledDrinks.chilled(filled) : filled;
    }

    /** The glass left when a {@code kind} drink is drunk, shared so full glasses stack. */
    private static Optional<ItemStack> emptyOf(DrinkwareKind kind) {
        return EMPTIES.computeIfAbsent(kind, k -> Optional.of(new ItemStack(k.empty())));
    }

    /** A full glass to show in the creative tab: a Mug of Ale, a Glass of Red Wine and a Shot of Whiskey. */
    public static ItemStack example(Item filled) {
        if (filled == FILLED_MUG.get()) {
            return fill(DrinkwareKind.MUG, new ItemStack(Brewing.ALE.get()));
        }
        if (filled == FILLED_WINE_GLASS.get()) {
            return fill(DrinkwareKind.WINE_GLASS, new ItemStack(Fermentation.RED_WINE.get()));
        }
        if (filled == FILLED_SHOT_GLASS.get()) {
            return fill(DrinkwareKind.SHOT_GLASS, new ItemStack(Distilling.WHISKEY.get()));
        }
        if (filled == TeaHouse.FILLED_TEACUP.get()) {
            return fill(DrinkwareKind.TEACUP, new ItemStack(TeaHouse.CHAI.get()));
        }
        return new ItemStack(filled);
    }

    // --- Colours

    /** The colour of {@code drink} in a glass, as 0xRRGGBB: its {@link #DRINK_COLOR} entry, or the colour of its kind. */
    public static int colorOf(Item drink) {
        @SuppressWarnings("deprecation")
        Holder<Item> holder = drink.builtInRegistryHolder();
        DrinkColor color = holder.getData(DRINK_COLOR);
        if (color != null) {
            return color.rgb();
        }
        if (holder.is(DARK_BEERS) || holder.is(PORTERS)) {
            return 0x3A1C0C;
        }
        if (holder.is(Fermentation.WINES)) {
            return 0x7A1029;
        }
        if (holder.is(Drinks.CIDERS) || holder.is(Brewing.MEADS)) {
            return 0xE0A030;
        }
        if (holder.is(Brewing.ALES) || holder.is(Drinks.BEERS)) {
            return 0xD08A2B;
        }
        if (holder.is(Drinks.SAKES)) {
            return 0xF0ECDC;
        }
        if (holder.is(Liqueurs.LIQUEURS) || holder.is(Distilling.SPIRITS)) {
            return 0xB8682A;
        }
        if (holder.is(Cocktails.COCKTAILS)) {
            return 0xE08850;
        }
        // Other mods' coffee and tea, in a teacup.
        if (holder.is(TeaAndCoffee.COFFEE_DRINKS)) {
            return 0x4A2814;
        }
        if (holder.is(TeaAndCoffee.TEA_DRINKS)) {
            return 0x9A5524;
        }
        return 0xD8A040;
    }
}
