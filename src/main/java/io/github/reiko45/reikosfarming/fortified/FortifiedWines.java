package io.github.reiko45.reikosfarming.fortified;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.CuttingItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.BasicItemListing;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Wormwood, absinthe, vermouth and the fortified wines: port, sherry and Madeira.
 *
 * <ul>
 *   <li>Wormwood: a silvery herb that grows wild in plains, meadows and savannas, cut again and again like a Juniper Bush
 *       ({@link WormwoodBlock}). Hung on a Drying Hook it dries into Dried Wormwood.</li>
 *   <li>Absinthe: with Dried Wormwood in the Copper Still's basket, two Brandy (or two Vodka) run again into two bottles of
 *       Absinthe, the strongest drink on the farm.</li>
 *   <li>Fortified wines, from the Fermentation Crock with a Brandy in as the seasoning: red grape juice into Ruby Port, White
 *       Wine into Fino Sherry, green grape juice into Madeira. In a Spirit Cask they age into Tawny Port, Amontillado and
 *       Vintage Madeira, and take on the cask's wood. Madeira only ages somewhere warm.</li>
 *   <li>Vermouth: sherry steeped with Dried Wormwood in an Infusion Jar makes Dry Vermouth, and with a sugar too, Sweet
 *       Vermouth. Both go into cocktails at the Bar Counter: Manhattans, Martinis, Negronis and more.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 has none of these; its grapes press into the juice the port and Madeira start from.
 */
public final class FortifiedWines {
    // --- Wormwood

    public static final DeferredBlock<WormwoodBlock> WORMWOOD_PLANT = ModRegistries.BLOCKS.register("wormwood_plant",
            () -> new WormwoodBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredItem<CuttingItem> WORMWOOD_CUTTING = ModRegistries.ITEMS.register("wormwood_cutting",
            () -> new CuttingItem(WORMWOOD_PLANT.get(), new Item.Properties()));
    /** Silvery, bitter sprigs cut from a Wormwood plant in flower. */
    public static final DeferredItem<Item> WORMWOOD = ModRegistries.ITEMS.registerSimpleItem("wormwood");
    /** Wormwood dried on a Drying Hook: for absinthe in the still's basket, and vermouth in the Infusion Jar. */
    public static final DeferredItem<Item> DRIED_WORMWOOD = ModRegistries.ITEMS.registerSimpleItem("dried_wormwood");

    // --- Absinthe

    /** The green fairy: two minutes of Night Vision and fifteen seconds of Invisibility. Four units of alcohol. */
    public static final DeferredItem<DrinkItem> ABSINTHE = Distilling.spirit("absinthe", MobEffects.NIGHT_VISION, 2400,
            MobEffects.INVISIBILITY, 300);

    // --- Fortified wines, young from the crock and aged in a cask

    /** Red grape juice fortified with brandy as it ferments: deep red and sweet. A minute of Health Boost. */
    public static final DeferredItem<DrinkItem> RUBY_PORT = fortified("ruby_port", MobEffects.HEALTH_BOOST, 1200, MobEffects.REGENERATION, 100);
    /** Ruby Port aged in a cask: tawny, nutty and long. Two minutes of Health Boost and some Regeneration. */
    public static final DeferredItem<DrinkItem> TAWNY_PORT = fortified("tawny_port", MobEffects.HEALTH_BOOST, 2400, MobEffects.REGENERATION, 200);
    /** White Wine fortified with brandy: pale, dry and crisp. A minute of Haste. */
    public static final DeferredItem<DrinkItem> FINO_SHERRY = fortified("fino_sherry", MobEffects.DIG_SPEED, 1200, null, 0);
    /** Fino Sherry aged in a cask: amber and nutty. Two minutes of Haste, and a minute of Night Vision for the cellar. */
    public static final DeferredItem<DrinkItem> AMONTILLADO = fortified("amontillado", MobEffects.DIG_SPEED, 2400, MobEffects.NIGHT_VISION, 1200);
    /** Green grape juice fortified with brandy: golden and rich. A minute of Fire Resistance. */
    public static final DeferredItem<DrinkItem> MADEIRA = fortified("madeira", MobEffects.FIRE_RESISTANCE, 1200, null, 0);
    /** Madeira baked as it aged somewhere warm: dark and burnt-sugar sweet. Three minutes of Fire Resistance, one of Resistance. */
    public static final DeferredItem<DrinkItem> VINTAGE_MADEIRA = fortified("vintage_madeira", MobEffects.FIRE_RESISTANCE, 3600,
            MobEffects.DAMAGE_RESISTANCE, 1200);

    // --- Vermouth, from the Infusion Jar

    /** Sherry steeped with wormwood: pale, dry and bitter. A minute of Speed and half a minute of Resistance. */
    public static final DeferredItem<DrinkItem> DRY_VERMOUTH = fortified("dry_vermouth", MobEffects.MOVEMENT_SPEED, 1200,
            MobEffects.DAMAGE_RESISTANCE, 600);
    /** Sherry steeped with wormwood and sugar: dark red and bitter-sweet. A minute of Absorption and a moment of Regeneration. */
    public static final DeferredItem<DrinkItem> SWEET_VERMOUTH = fortified("sweet_vermouth", MobEffects.ABSORPTION, 1200,
            MobEffects.REGENERATION, 100);

    /** The cutting, the herb and the dried herb, in the creative tab at the end with the crops. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(WORMWOOD_CUTTING, WORMWOOD, DRIED_WORMWOOD);
    /** The fortified wines, the vermouths and absinthe, in the creative tab right after the tequila. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(ABSINTHE, RUBY_PORT, TAWNY_PORT, FINO_SHERRY, AMONTILLADO,
            MADEIRA, VINTAGE_MADEIRA, DRY_VERMOUTH, SWEET_VERMOUTH);

    // --- Tags

    /** Port, sherry and Madeira, young and aged: 3 units of alcohol, and they lie down in a Bottle Rack. Not wine: no Brandy. */
    public static final TagKey<Item> FORTIFIED_WINES = ItemTags.create(ReikosFarming.id("fortified_wines"));
    /** Dry and Sweet Vermouth: 2 units of alcohol. */
    public static final TagKey<Item> VERMOUTHS = ItemTags.create(ReikosFarming.id("vermouths"));
    /** What fortifies grape juice or White Wine in the crock, as its seasoning: Brandy ({@code c:drinks/brandy}). */
    public static final TagKey<Item> FORTIFYING_SPIRITS = ItemTags.create(ReikosFarming.id("fortifying_spirits"));
    /** What runs again over wormwood into Absinthe in the Copper Still: Brandy and Vodka. */
    public static final TagKey<Item> ABSINTHE_BASES = ItemTags.create(ReikosFarming.id("absinthe_bases"));
    /** What goes in the still's basket for Absinthe: Dried Wormwood. */
    public static final TagKey<Item> ABSINTHE_HERBS = ItemTags.create(ReikosFarming.id("absinthe_herbs"));
    /** What vermouth is steeped from in the Infusion Jar: sherry ({@code c:drinks/sherry}). */
    public static final TagKey<Item> VERMOUTH_BASES = ItemTags.create(ReikosFarming.id("vermouth_bases"));
    /** What flavours vermouth in the Infusion Jar: Dried Wormwood. */
    public static final TagKey<Item> VERMOUTH_HERBS = ItemTags.create(ReikosFarming.id("vermouth_herbs"));
    public static final TagKey<Item> C_PORT = common("drinks/port");
    public static final TagKey<Item> C_SHERRY = common("drinks/sherry");
    public static final TagKey<Item> C_MADEIRA = common("drinks/madeira");
    public static final TagKey<Item> C_FORTIFIED_WINE = common("drinks/fortified_wine");
    public static final TagKey<Item> C_VERMOUTH = common("drinks/vermouth");
    public static final TagKey<Item> C_ABSINTHE = common("drinks/absinthe");

    /** Biomes where Wormwood grows wild: plains, meadows and savannas. */
    public static final TagKey<Biome> HAS_WILD_WORMWOOD = TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_wormwood"));

    /** Emeralds a wandering trader asks for a Wormwood Cutting. */
    public static final int CUTTING_PRICE = 3;

    private FortifiedWines() {
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(FortifiedWines::onWandererTrades);
    }

    /** Wandering traders sell Wormwood Cuttings. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(WORMWOOD_CUTTING.get()), 8, 1));
    }

    /**
     * A bottle of fortified wine or vermouth: a little filling, always drinkable, the glass bottle back, with {@code effect} for
     * {@code ticks} and, if given, {@code extra} for {@code extraTicks}.
     */
    private static DeferredItem<DrinkItem> fortified(String name, Holder<MobEffect> effect, int ticks, @Nullable Holder<MobEffect> extra,
            int extraTicks) {
        return ModRegistries.ITEMS.register(name, () -> {
            FoodProperties.Builder food = new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).alwaysEdible()
                    .usingConvertsTo(Items.GLASS_BOTTLE)
                    .effect(() -> new MobEffectInstance(effect, ticks, 0), 1.0F);
            if (extra != null) {
                food.effect(() -> new MobEffectInstance(extra, extraTicks, 0), 1.0F);
            }
            return new DrinkItem(new Item.Properties().stacksTo(16).food(food.build()));
        });
    }
}
