package io.github.reiko45.reikosfarming.villager;

import com.google.common.collect.ImmutableSet;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quality.Quality;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The Grocer: a villager who works at a Produce Crate and buys silver and gold quality crops for
 * emeralds. Each offer asks for one crop, picked at random from {@code reikosfarming:grocer_buys}
 * (every crop, unless a data pack narrows it), so two Grocers rarely want the same things.
 *
 * <ul>
 *   <li>Novice and Apprentice: silver crops, and Fertilizer for sale.</li>
 *   <li>Journeyman and Expert: gold crops, and Crop Spray for sale.</li>
 *   <li>Master: gold hybrid crops (Sunroot, Butterspud and so on), for more emeralds.</li>
 * </ul>
 *
 * <p>Any unemployed villager near a Produce Crate can take the job, the way a composter makes a
 * farmer. Breaking the crate before trading with them lets another villager try for different
 * offers, as with any profession.
 */
public final class Grocer {
    public static final DeferredRegister<VillagerProfession> PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, ReikosFarming.MOD_ID);

    public static final ResourceKey<PoiType> JOB_SITE_KEY = ResourceKey.create(Registries.POINT_OF_INTEREST_TYPE, ReikosFarming.id("grocer"));

    /** The Produce Crate, as the Grocer's job site. */
    public static final DeferredHolder<PoiType, PoiType> JOB_SITE = ModRegistries.POI_TYPES.register("grocer",
            () -> new PoiType(ImmutableSet.copyOf(ModRegistries.PRODUCE_CRATE.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final DeferredHolder<VillagerProfession, VillagerProfession> PROFESSION = PROFESSIONS.register("grocer",
            () -> new VillagerProfession("grocer", poi -> poi.is(JOB_SITE_KEY), poi -> poi.is(JOB_SITE_KEY),
                    ImmutableSet.of(), ImmutableSet.of(), SoundEvents.VILLAGER_WORK_FISHERMAN));

    private Grocer() {
    }

    /** Called from {@link ModRegistries#register}. */
    public static void register(IEventBus modEventBus) {
        PROFESSIONS.register(modEventBus);
    }

    /**
     * The Grocer's offers at each level. A villager gets two offers from each level's list as it
     * levels up; every list here has exactly two, so every Grocer has the same kinds of offer.
     * Experience and price changes follow vanilla's Farmer.
     */
    public static void onVillagerTrades(VillagerTradesEvent event) {
        if (event.getType() != PROFESSION.get()) {
            return;
        }
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = event.getTrades();
        trades.get(1).add(new QualityCropTrades.BuyCrop(Quality.SILVER, 5, 1, 16, 2, false));
        trades.get(1).add(new QualityCropTrades.BuyCrop(Quality.SILVER, 5, 1, 16, 2, false));

        trades.get(2).add(new QualityCropTrades.BuyCrop(Quality.SILVER, 5, 1, 16, 10, false));
        trades.get(2).add(new QualityCropTrades.Sell(ModRegistries.FERTILIZER, 1, 6, 12, 5));

        trades.get(3).add(new QualityCropTrades.BuyCrop(Quality.GOLD, 1, 1, 12, 20, false));
        trades.get(3).add(new QualityCropTrades.BuyCrop(Quality.GOLD, 1, 1, 12, 20, false));

        trades.get(4).add(new QualityCropTrades.BuyCrop(Quality.GOLD, 1, 1, 12, 30, false));
        trades.get(4).add(new QualityCropTrades.Sell(ModRegistries.CROP_SPRAY, 1, 2, 12, 15));

        trades.get(5).add(new QualityCropTrades.BuyCrop(Quality.GOLD, 1, 2, 12, 30, true));
        trades.get(5).add(new QualityCropTrades.BuyCrop(Quality.GOLD, 1, 2, 12, 30, true));
    }
}
