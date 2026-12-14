package io.github.reiko45.reikosfarming.baker;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bakery.Bakery;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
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
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Baker: a villager who works at a Bakery Oven, buys the farm's good bread for emeralds and sells the flours and sourdough
 * starters that make it.
 *
 * <p>Each offer to buy asks for one kind of bread, picked at random from what the Baker takes at that level, so two Bakers rarely
 * want the same things. Only bread that can come out of an oven bronze, silver or gold is asked for (see
 * {@link BakerTrades#wantedBakes}).
 *
 * <ul>
 *   <li>Novice: two bronze loaves, and a flour you might not grow (rye, barley, oat or spelt) for sale.</li>
 *   <li>Apprentice: a silver loaf, and an awake Sourdough Starter whose levain is bronze.</li>
 *   <li>Journeyman: a gold loaf, and another flour.</li>
 *   <li>Expert: a gold sourdough bake (a sourdough loaf, bagel, pretzel, pumpernickel or boule), and an established starter whose
 *       levain is silver.</li>
 *   <li>Master: a gold loaf from a Stone Hearth Oven, and an heirloom starter whose levain is gold.</li>
 * </ul>
 *
 * <p>Any unemployed villager near a Bakery Oven can take the job.
 */
public final class Baker {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, ReikosFarming.MOD_ID);

    public static final ResourceKey<PoiType> JOB_SITE_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, ReikosFarming.id("baker"));

    /** The Bakery Oven, as the Baker's job site. */
    public static final DeferredHolder<PoiType, PoiType> JOB_SITE = ModRegistries.POI_TYPES.register("baker",
            () -> new PoiType(ImmutableSet.copyOf(Bakery.BAKERY_OVEN.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> BAKER = PROFESSIONS.register("baker",
            () -> new VillagerProfession("baker", poi -> poi.is(JOB_SITE_KEY), poi -> poi.is(JOB_SITE_KEY),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.FURNACE_FIRE_CRACKLE));

    // --- Tags

    /** Every bake a Baker may ask for at the first three levels: all the bread, pies and pastries, unless a data pack narrows it. */
    public static final TagKey<Item> BAKER_BUYS = ItemTags.create(ReikosFarming.id("baker_buys"));
    /** The sourdough bakes an expert Baker asks for. */
    public static final TagKey<Item> BAKER_BUYS_SOURDOUGH = ItemTags.create(ReikosFarming.id("baker_buys_sourdough"));
    /** The hearth loaves a master Baker asks for. */
    public static final TagKey<Item> BAKER_BUYS_HEARTH = ItemTags.create(ReikosFarming.id("baker_buys_hearth"));
    /** The flours a Baker sells: rye, barley, oat and spelt, the ones a farm may not grow. */
    public static final TagKey<Item> BAKER_FLOURS = ItemTags.create(ReikosFarming.id("baker_flours"));

    private Baker() {
    }

    /** Called from {@link ModRegistries#register}, so the entries above are added in time. */
    public static void register(IEventBus modEventBus) {
        PROFESSIONS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Baker::onVillagerTrades);
    }

    /**
     * The Baker's offers at each level: one bake to buy and one thing to sell. A villager gets two offers from each level's list as
     * it levels up, and every list here has exactly two, so every Baker has the same kinds of offer.
     */
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != BAKER.get()) {
            return;
        }
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();
        trades.get(1).add(new BakerTrades.BuyBread(BAKER_BUYS, Quality.BRONZE, 2, 1, 16, 2));
        trades.get(1).add(new BakerTrades.SellFlour(BAKER_FLOURS, 1, 3, 16, 1));

        trades.get(2).add(new BakerTrades.BuyBread(BAKER_BUYS, Quality.SILVER, 1, 1, 16, 10));
        trades.get(2).add(new BakerTrades.SellStarter(Quality.BRONZE, 4, 4, 10));

        trades.get(3).add(new BakerTrades.BuyBread(BAKER_BUYS, Quality.GOLD, 1, 2, 12, 20));
        trades.get(3).add(new BakerTrades.SellFlour(BAKER_FLOURS, 1, 3, 16, 10));

        trades.get(4).add(new BakerTrades.BuyBread(BAKER_BUYS_SOURDOUGH, Quality.GOLD, 1, 3, 12, 25));
        trades.get(4).add(new BakerTrades.SellStarter(Quality.SILVER, 8, 4, 20));

        trades.get(5).add(new BakerTrades.BuyBread(BAKER_BUYS_HEARTH, Quality.GOLD, 1, 4, 12, 30));
        trades.get(5).add(new BakerTrades.SellStarter(Quality.GOLD, 16, 3, 30));
    }
}
