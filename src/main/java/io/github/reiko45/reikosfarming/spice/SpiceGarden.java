package io.github.reiko45.reikosfarming.spice;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tea.CuttingItem;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * The spice garden: Pepper Vines, Cinnamon Shrubs and Vanilla Orchids, planted from cuttings and picked again and again, and the
 * Grain Mill grinding what they give into Black Pepper, Ground Cinnamon and Ground Vanilla for cooking.
 *
 * <ul>
 *   <li>Pepper grows wild in jungles, cinnamon in savannas and sparse jungles, vanilla in jungles and bamboo jungles; wandering
 *       traders sell cuttings of all three. Shears snip cuttings off a grown plant.</li>
 *   <li>They come from the tropics, so where it snows they need Greenhouse Glass over them. A Vanilla Orchid's flowers have to be
 *       pollinated, by hand or by bees, before it sets pods.</li>
 *   <li>The Grain Mill grinds Peppercorns, Cinnamon Bark and Vanilla Pods into two of their spice each. Black Pepper seasons
 *       Peppered Steak, Ground Cinnamon bakes Cinnamon Apples, and Ground Vanilla goes into Vanilla Shortbread.</li>
 * </ul>
 *
 * <p>HarvestCraft 2 Trees grows peppercorns, cinnamon and vanilla beans on its trees. With it, the plants give its items, which
 * the mill grinds the same way. With Food Extended the mill grinds them into its Black Pepper, Ground Cinnamon and Vanilla, which
 * some sixty of its recipes ask for. This mod's spices are in the same {@code c:spices/...} tags, so they go into those recipes too.
 */
public final class SpiceGarden {
    // --- The plants, planted from cuttings

    public static final DeferredBlock<SpicePlantBlock> PEPPER_VINE = ModRegistries.BLOCKS.register("pepper_vine",
            () -> new SpicePlantBlock(SpiceKind.PEPPER, BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredBlock<SpicePlantBlock> CINNAMON_SHRUB = ModRegistries.BLOCKS.register("cinnamon_shrub",
            () -> new SpicePlantBlock(SpiceKind.CINNAMON, BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));
    public static final DeferredBlock<VanillaOrchidBlock> VANILLA_ORCHID = ModRegistries.BLOCKS.register("vanilla_orchid",
            () -> new VanillaOrchidBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SWEET_BERRY_BUSH)));

    public static final DeferredItem<CuttingItem> PEPPER_CUTTING = ModRegistries.ITEMS.register("pepper_cutting",
            () -> new CuttingItem(PEPPER_VINE.get(), new Item.Properties()));
    public static final DeferredItem<CuttingItem> CINNAMON_CUTTING = ModRegistries.ITEMS.register("cinnamon_cutting",
            () -> new CuttingItem(CINNAMON_SHRUB.get(), new Item.Properties()));
    public static final DeferredItem<CuttingItem> VANILLA_CUTTING = ModRegistries.ITEMS.register("vanilla_cutting",
            () -> new CuttingItem(VANILLA_ORCHID.get(), new Item.Properties()));

    // --- What's picked, and what the mill grinds it into

    /** Strings of dark peppercorns picked from a Pepper Vine. */
    public static final DeferredItem<Item> PEPPERCORNS = ModRegistries.ITEMS.registerSimpleItem("peppercorns");
    /** Curls of bark peeled from a Cinnamon Shrub. */
    public static final DeferredItem<Item> CINNAMON_BARK = ModRegistries.ITEMS.registerSimpleItem("cinnamon_bark");
    /** Long dark pods picked from a pollinated Vanilla Orchid. */
    public static final DeferredItem<Item> VANILLA_PODS = ModRegistries.ITEMS.registerSimpleItem("vanilla_pods");
    /** Peppercorns ground in a Grain Mill. */
    public static final DeferredItem<Item> BLACK_PEPPER = ModRegistries.ITEMS.registerSimpleItem("black_pepper");
    /** Cinnamon bark ground in a Grain Mill. */
    public static final DeferredItem<Item> GROUND_CINNAMON = ModRegistries.ITEMS.registerSimpleItem("ground_cinnamon");
    /** Vanilla pods ground in a Grain Mill. */
    public static final DeferredItem<Item> GROUND_VANILLA = ModRegistries.ITEMS.registerSimpleItem("ground_vanilla");

    // --- What the spices make

    /** A steak with a peppercorn crust: more filling than a plain one. */
    public static final DeferredItem<Item> PEPPERED_STEAK = ModRegistries.ITEMS.register("peppered_steak",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(10).saturationModifier(1.0F).build())));
    /** An apple baked soft with cinnamon and sugar. */
    public static final DeferredItem<Item> CINNAMON_APPLE = ModRegistries.ITEMS.register("cinnamon_apple",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).build())));
    /** A crumbly butter biscuit with vanilla, quick to eat. */
    public static final DeferredItem<Item> VANILLA_SHORTBREAD = ModRegistries.ITEMS.register("vanilla_shortbread",
            () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).fast().build())));

    /** The cuttings and what's picked, in the order they go in the creative tab. */
    public static final List<DeferredItem<? extends Item>> CROPS = List.of(PEPPER_CUTTING, PEPPERCORNS, CINNAMON_CUTTING, CINNAMON_BARK,
            VANILLA_CUTTING, VANILLA_PODS);
    /** The ground spices and what they make, after the crops in the creative tab. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(BLACK_PEPPER, GROUND_CINNAMON, GROUND_VANILLA, PEPPERED_STEAK,
            CINNAMON_APPLE, VANILLA_SHORTBREAD);

    // --- Tags

    /** HarvestCraft's tag for black pepper, which some thirty of its recipes ask for. This mod's Black Pepper joins it. */
    public static final TagKey<Item> SPICES_BLACK_PEPPER = common("spices/blackpepper");
    /** HarvestCraft's tag for ground cinnamon. This mod's Ground Cinnamon joins it. */
    public static final TagKey<Item> SPICES_GROUND_CINNAMON = common("spices/groundcinnamon");
    /** HarvestCraft's tag for vanilla. This mod's Ground Vanilla joins it. */
    public static final TagKey<Item> SPICES_VANILLA = common("spices/vanilla");
    /** Every ground spice. */
    public static final TagKey<Item> SPICES = common("spices");

    /** Emeralds a wandering trader asks for a cutting. */
    public static final int CUTTING_PRICE = 3;

    private SpiceGarden() {
    }

    /** The three plants, in {@link SpiceKind} order. */
    public static List<SpicePlantBlock> plants() {
        return List.of(PEPPER_VINE.get(), CINNAMON_SHRUB.get(), VANILLA_ORCHID.get());
    }

    /** The plant of {@code kind}. */
    public static SpicePlantBlock plant(SpiceKind kind) {
        return plants().get(kind.ordinal());
    }

    /** Biomes where {@code kind} grows wild: {@code reikosfarming:has_wild_<kind>}. */
    public static TagKey<Biome> wildBiomes(SpiceKind kind) {
        return TagKey.create(Registries.BIOME, ReikosFarming.id("has_wild_" + kind.getSerializedName()));
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(SpiceGarden::onWandererTrades);
    }

    /** Wandering traders sell spice cuttings, like the saplings they carry, for those far from a jungle. */
    private static void onWandererTrades(WandererTradesEvent event) {
        for (SpiceKind kind : SpiceKind.values()) {
            event.getGenericTrades().add(new BasicItemListing(CUTTING_PRICE, new ItemStack(kind.cutting()), 8, 1));
        }
    }
}
