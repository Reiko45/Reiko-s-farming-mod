package io.github.reiko45.reikosfarming.grain;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikosfarming.Config;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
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
 * Rye, barley, oats and spelt, and the flours the Grain Mill grinds from them.
 *
 * <ul>
 *   <li>Each grows like wheat from a grain of itself ({@link GrainCropBlock}). They turn up now and then in wild grass where they
 *       like to grow ({@link WildGrainModifier}), and wandering traders sell them. HarvestCraft 2 Crops has its own rye, barley and
 *       oats, which take the place of this mod's when it's installed; everything here takes either, through
 *       {@code c:crops/<grain>}.</li>
 *   <li>The Grain Mill (or a windmill or water wheel turning it) grinds each into its own flour: Rye Flour, Barley Flour, Oat Flour
 *       and Spelt Flour, in {@code c:flour/<grain>}. They have too little gluten to stand in for wheat flour, so they stay out of
 *       {@code c:flour} and go into breads of their own in the Bakery Oven (see
 *       {@link io.github.reiko45.reikosfarming.breadstyle.BreadStyles}).</li>
 *   <li>The grains are grain to everything else as well: they malt for beer, mash for whiskey, feed fish and chickens, and fill
 *       a scythe's sweep.</li>
 * </ul>
 */
public final class Grains {
    /** Emeralds a wandering trader asks for four grains of one kind. */
    public static final int TRADER_PRICE = 1;

    /** One grain: its crop, the grain (which is planted, like rice), and its flour. */
    public record Grain(GrainKind kind, DeferredBlock<GrainCropBlock> crop, DeferredItem<ItemNameBlockItem> grain, DeferredItem<Item> flour) {
    }

    public static final Grain RYE = grain(GrainKind.RYE);
    public static final Grain BARLEY = grain(GrainKind.BARLEY);
    public static final Grain OATS = grain(GrainKind.OATS);
    public static final Grain SPELT = grain(GrainKind.SPELT);
    /** The grains, in the order of {@link GrainKind}. */
    public static final List<Grain> GRAINS = List.of(RYE, BARLEY, OATS, SPELT);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<WildGrainModifier>> WILD_GRAIN_MODIFIER =
            ModRegistries.LOOT_MODIFIERS.register("wild_grains", () -> WildGrainModifier.CODEC);

    // --- Tags

    /**
     * The grains the Grain Mill grinds into flours of their own: rye, barley, oats and spelt, this mod's and HarvestCraft's. With
     * HarvestCraft's Food Core, its Flour comes from everything else its grinder takes.
     */
    public static final TagKey<Item> OWN_FLOUR_GRAINS = ItemTags.create(ReikosFarming.id("own_flour_grains"));
    /** Rye, Barley, Oat and Spelt Flour: each grain's {@code c:flour/<grain>} tag. */
    public static final TagKey<Item> GRAIN_FLOURS = ItemTags.create(ReikosFarming.id("grain_flours"));

    /** The grains, at the end of the creative tab with the other crops. */
    public static final List<DeferredItem<? extends Item>> CROPS;
    /** The flours, right after the mill's own Flour. */
    public static final List<DeferredItem<? extends Item>> FLOURS;

    static {
        List<DeferredItem<? extends Item>> crops = new ArrayList<>();
        List<DeferredItem<? extends Item>> flours = new ArrayList<>();
        for (Grain grain : GRAINS) {
            crops.add(grain.grain());
            flours.add(grain.flour());
        }
        CROPS = List.copyOf(crops);
        FLOURS = List.copyOf(flours);
    }

    private Grains() {
    }

    private static Grain grain(GrainKind kind) {
        String name = kind.getSerializedName();
        @SuppressWarnings("unchecked")
        DeferredItem<ItemNameBlockItem>[] grain = new DeferredItem[1];
        DeferredBlock<GrainCropBlock> crop = ModRegistries.BLOCKS.register(name + "_crop",
                () -> new GrainCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT), kind, () -> grain[0].get()));
        grain[0] = ModRegistries.ITEMS.register(name, () -> new ItemNameBlockItem(crop.get(), new Item.Properties()));
        DeferredItem<Item> flour = ModRegistries.ITEMS.registerSimpleItem(kind.flourId());
        return new Grain(kind, crop, grain[0], flour);
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(Grains::onWandererTrades);
    }

    /** The grain of {@code kind}. */
    public static Grain of(GrainKind kind) {
        return GRAINS.get(kind.ordinal());
    }

    /** The crop blocks, in the order of {@link GrainKind}. */
    public static List<GrainCropBlock> cropBlocks() {
        return GRAINS.stream().map(grain -> grain.crop().get()).toList();
    }

    /** Whether HarvestCraft 2 Crops' own grain of this kind takes the place of this mod's. Never for spelt, which it doesn't grow. */
    public static boolean harvestCraftReplaces(GrainKind kind) {
        return kind.harvestCraftName() != null && HarvestCraftCompat.isLoaded(HarvestCraftCompat.CROPS)
                && Config.HARVESTCRAFT_INTEGRATION.get();
    }

    /** What wild grass gives, and traders sell: HarvestCraft's seed when its grain replaces this mod's, otherwise this mod's grain. */
    public static Item wildGrain(GrainKind kind) {
        if (harvestCraftReplaces(kind)) {
            Item seed = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(HarvestCraftCompat.CROPS, kind.harvestCraftName() + "seeditem"));
            if (seed != Items.AIR) {
                return seed;
            }
        }
        return of(kind).grain().get();
    }

    /** The grains that grow wild in {@code biome}'s grass. */
    public static List<GrainKind> wildIn(Holder<Biome> biome) {
        List<GrainKind> kinds = new ArrayList<>();
        for (GrainKind kind : GrainKind.values()) {
            if (biome.is(kind.wildBiomes())) {
                kinds.add(kind);
            }
        }
        return kinds;
    }

    /** Wandering traders sell four grains of one kind to plant. */
    private static void onWandererTrades(WandererTradesEvent event) {
        event.getGenericTrades().add((trader, random) -> {
            GrainKind kind = GrainKind.values()[random.nextInt(GrainKind.values().length)];
            return new MerchantOffer(new ItemCost(Items.EMERALD, TRADER_PRICE), new ItemStack(wildGrain(kind), 4), 8, 1, 0.05F);
        });
    }
}
