package io.github.reiko45.reikosfarming.tavern;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.brewing.Brewing;
import io.github.reiko45.reikosfarming.cocktail.Cocktails;
import io.github.reiko45.reikosfarming.distillery.Distilling;
import io.github.reiko45.reikosfarming.ferment.Fermentation;
import io.github.reiko45.reikosfarming.liqueur.Liqueurs;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sake.SakeBrewing;
import io.github.reiko45.reikosfarming.villager.QualityCropTrades;
import io.github.reiko45.reikosfarming.winery.Winery;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The tavern: the Barkeep, a villager who works at a Bar Counter, buys the farm's gold-quality drinks for emeralds and sells
 * the {@link RareYeast rare yeasts} that make better ones.
 *
 * <p>Each offer to buy asks for one gold drink, picked at random from what the Barkeep takes at that level, so two Barkeeps
 * rarely want the same things:
 *
 * <ul>
 *   <li>Novice: a gold beer or cider, and Brewer's Yeast for sale.</li>
 *   <li>Apprentice: a gold wine, mead or sake, and Champagne Yeast for sale.</li>
 *   <li>Journeyman: a gold spirit, and Distiller's Yeast for sale.</li>
 *   <li>Expert: a gold liqueur, and Abbey Yeast for sale.</li>
 *   <li>Master: a gold cocktail, and Heirloom Yeast for sale.</li>
 * </ul>
 *
 * <p>Only drinks in {@code reikosfarming:barkeep_buys} (every alcoholic drink, unless a data pack narrows it) that can actually
 * be made in this game are asked for: no fruit wine of a HarvestCraft 2 fruit without that module, and no cocktail whose
 * recipe didn't load. Any unemployed villager near a Bar Counter can take the job.
 */
public final class Tavern {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, ReikosFarming.MOD_ID);

    // --- Rare yeasts

    public static final DeferredItem<RareYeastItem> CHAMPAGNE_YEAST = rareYeast(RareYeast.CHAMPAGNE);
    public static final DeferredItem<RareYeastItem> DISTILLERS_YEAST = rareYeast(RareYeast.DISTILLERS);
    public static final DeferredItem<RareYeastItem> ABBEY_YEAST = rareYeast(RareYeast.ABBEY);
    public static final DeferredItem<RareYeastItem> HEIRLOOM_YEAST = rareYeast(RareYeast.HEIRLOOM);

    /** The rare yeasts, right after the Lager Yeast in the creative tab. */
    public static final List<DeferredItem<? extends Item>> RARE_YEASTS = List.of(CHAMPAGNE_YEAST, DISTILLERS_YEAST, ABBEY_YEAST,
            HEIRLOOM_YEAST);

    // --- The Barkeep

    public static final ResourceKey<PoiType> JOB_SITE_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, ReikosFarming.id("barkeep"));

    /** The Bar Counter, as the Barkeep's job site. */
    public static final DeferredHolder<PoiType, PoiType> JOB_SITE = ModRegistries.POI_TYPES.register("barkeep",
            () -> new PoiType(ImmutableSet.copyOf(Cocktails.BAR_COUNTER.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> BARKEEP = PROFESSIONS.register("barkeep",
            () -> new VillagerProfession("barkeep", poi -> poi.is(JOB_SITE_KEY), poi -> poi.is(JOB_SITE_KEY),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.BOTTLE_FILL));

    // --- Tags

    /** Every drink a Barkeep may ask for: every alcoholic drink, unless a data pack narrows it. */
    public static final TagKey<Item> BARKEEP_BUYS = ItemTags.create(ReikosFarming.id("barkeep_buys"));
    /** Champagne, Distiller's, Abbey and Heirloom Yeast. */
    public static final TagKey<Item> RARE_YEASTS_TAG = ItemTags.create(ReikosFarming.id("rare_yeasts"));

    private Tavern() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        PROFESSIONS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Tavern::onVillagerTrades);
    }

    private static DeferredItem<RareYeastItem> rareYeast(RareYeast yeast) {
        return ModRegistries.ITEMS.register(yeast.getSerializedName(), () -> new RareYeastItem(yeast, new Item.Properties()));
    }

    /**
     * The Barkeep's offers at each level: one gold drink to buy and one thing to sell. A villager gets two offers from each
     * level's list as it levels up, and every list here has exactly two, so every Barkeep has the same kinds of offer.
     */
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != BARKEEP.get()) {
            return;
        }
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();
        trades.get(1).add(new BarkeepTrades.BuyDrink(List.of(Brewing.BEERS_TAG, Winery.CIDERS), Quality.GOLD, 2, 12, 5));
        trades.get(1).add(new QualityCropTrades.Sell(Brewing.BREWERS_YEAST, 1, 2, 16, 2));

        trades.get(2).add(new BarkeepTrades.BuyDrink(List.of(Fermentation.WINES, Brewing.MEADS, SakeBrewing.SAKES), Quality.GOLD, 3, 12, 10));
        trades.get(2).add(new QualityCropTrades.Sell(CHAMPAGNE_YEAST, 4, 1, 8, 10));

        trades.get(3).add(new BarkeepTrades.BuyDrink(List.of(Distilling.SPIRITS), Quality.GOLD, 4, 12, 20));
        trades.get(3).add(new QualityCropTrades.Sell(DISTILLERS_YEAST, 4, 1, 8, 15));

        trades.get(4).add(new BarkeepTrades.BuyDrink(List.of(Liqueurs.LIQUEURS), Quality.GOLD, 4, 12, 25));
        trades.get(4).add(new QualityCropTrades.Sell(ABBEY_YEAST, 6, 1, 8, 20));

        trades.get(5).add(new BarkeepTrades.BuyDrink(List.of(Cocktails.COCKTAILS), Quality.GOLD, 5, 12, 30));
        trades.get(5).add(new QualityCropTrades.Sell(HEIRLOOM_YEAST, 16, 1, 3, 30));
    }
}
