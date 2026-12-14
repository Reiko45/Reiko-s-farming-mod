package io.github.reiko45.reikosfarming.planter;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cooking.DrinkItem;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.village.WandererTradesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Kitchen herbs for the window box: basil, mint, parsley, rosemary and thyme.
 *
 * <ul>
 *   <li>Each grows from its own seeds ({@link HerbCropBlock}) on farmland, or twice as fast in a Window Box or Planter. Seeds turn
 *       up now and then in wild grass where the herb likes to grow ({@link WildHerbModifier}), and wandering traders sell them.</li>
 *   <li>Fresh herbs dry into Dried Herbs on a Drying Rack or Drying Hook, and cook: basil into Pesto and Pesto Pasta, mint into
 *       Mint Tea (which settles a hangover) and Mojitos and Mint Juleps at the Bar Counter, parsley and the rest into Herb
 *       Butter; rosemary and thyme roast a quail, and parsley devils its eggs.</li>
 * </ul>
 */
public final class KitchenHerbs {
    /** Emeralds a wandering trader asks for four herb seeds. */
    public static final int TRADER_PRICE = 1;

    /** One herb: its plant, its seeds and the herb itself. */
    public record Herb(HerbKind kind, DeferredBlock<HerbCropBlock> crop, DeferredItem<ItemNameBlockItem> seeds, DeferredItem<Item> herb) {
    }

    public static final Herb BASIL = herb(HerbKind.BASIL);
    public static final Herb MINT = herb(HerbKind.MINT);
    public static final Herb PARSLEY = herb(HerbKind.PARSLEY);
    public static final Herb ROSEMARY = herb(HerbKind.ROSEMARY);
    public static final Herb THYME = herb(HerbKind.THYME);
    /** The herbs, in the order of {@link HerbKind}. */
    public static final List<Herb> HERBS = List.of(BASIL, MINT, PARSLEY, ROSEMARY, THYME);

    /** Fresh mint steeped in hot water: a cool, clean cup that puts a spring in your step and settles a hangover. */
    public static final DeferredItem<DrinkItem> MINT_TEA = ModRegistries.ITEMS.register("mint_tea",
            () -> new DrinkItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.4F)
                    .alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0), 1.0F).build())));
    /** Basil pounded with cooking oil into a green sauce, for pasta. */
    public static final DeferredItem<Item> PESTO = ModRegistries.ITEMS.registerSimpleItem("pesto");
    /** Pasta tossed in pesto: a bowlful. */
    public static final DeferredItem<Item> PESTO_PASTA = ModRegistries.ITEMS.registerSimpleItem("pesto_pasta",
            new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F)
                    .usingConvertsTo(Items.BOWL).build()));
    /** Butter worked with chopped fresh herbs. It's butter, for anything that wants butter. */
    public static final DeferredItem<Item> HERB_BUTTER = ModRegistries.ITEMS.registerSimpleItem("herb_butter");

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildHerbModifier>> WILD_HERB_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_herbs", () -> WildHerbModifier.CODEC);

    // --- Tags

    /** Every fresh kitchen herb: each one's {@code c:crops} tag. Herb Butter takes any two. */
    public static final TagKey<Item> FRESH_HERBS = ItemTags.create(ReikosFarming.id("fresh_herbs"));

    /** The seeds and herbs, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS;
    /** What herbs make, at the end with the other food. */
    public static final List<DeferredItem<? extends Item>> GOODS = List.of(MINT_TEA, PESTO, PESTO_PASTA, HERB_BUTTER);

    static {
        List<DeferredItem<? extends Item>> crops = new ArrayList<>();
        for (Herb herb : HERBS) {
            crops.add(herb.seeds());
            crops.add(herb.herb());
        }
        CROPS = List.copyOf(crops);
    }

    private KitchenHerbs() {
    }

    private static Herb herb(HerbKind kind) {
        String name = kind.getSerializedName();
        @SuppressWarnings("unchecked")
        DeferredItem<ItemNameBlockItem>[] seeds = new DeferredItem[1];
        DeferredBlock<HerbCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop",
                () -> new HerbCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), kind, () -> seeds[0].get()));
        seeds[0] = ModRegistries.ITEMS.register(name + "_seeds", () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        DeferredItem<Item> herb = ModRegistries.ITEMS.registerSimpleItem(name);
        return new Herb(kind, crop, seeds[0], herb);
    }

    /** Called from {@link Planters#register}, so the entries above are added in time. */
    static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(KitchenHerbs::onWandererTrades);
    }

    /** The crop blocks, in the order of {@link HerbKind}. */
    public static List<HerbCropBlock> cropBlocks() {
        return HERBS.stream().map(herb -> herb.crop().get()).toList();
    }

    /** The herb of {@code kind}. */
    public static Herb of(HerbKind kind) {
        return HERBS.get(kind.ordinal());
    }

    /** The herbs that grow wild in {@code biome}'s grass. */
    public static List<HerbKind> wildIn(Holder<Biome> biome) {
        List<HerbKind> kinds = new ArrayList<>();
        for (HerbKind kind : HerbKind.values()) {
            if (biome.is(kind.wildBiomes())) {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    /** Wandering traders sell four seeds of a herb. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            HerbKind kind = HerbKind.values()[random.nextInt(HerbKind.values().length)];
            return new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(of(kind).seeds().get(), 4), 8, 1, 0.05F);
        });
    }
}
