package io.github.reiko45.reikosfarming;

import com.mojang.logging.LogUtils;
import io.github.reiko45.reikosfarming.bees.Bees;
import io.github.reiko45.reikosfarming.bees.Pollination;
import io.github.reiko45.reikosfarming.block.ProduceCrateBlock;
import io.github.reiko45.reikosfarming.catalog.CatalogPayload;
import io.github.reiko45.reikosfarming.catalog.SeedCatalog;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklist;
import io.github.reiko45.reikosfarming.checklist.AnimalChecklistPayload;
import io.github.reiko45.reikosfarming.compat.HarvestCraftCompat;
import io.github.reiko45.reikosfarming.compat.HarvestCraftTagFixes;
import io.github.reiko45.reikosfarming.crossbreeding.Discoveries;
import io.github.reiko45.reikosfarming.crossbreeding.DiscoveriesPayload;
import io.github.reiko45.reikosfarming.disease.CropDiseases;
import io.github.reiko45.reikosfarming.disease.CropHealthPayload;
import io.github.reiko45.reikosfarming.feature.AnimalFeeding;
import io.github.reiko45.reikosfarming.fertilizer.Fertilizers;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizerItem;
import io.github.reiko45.reikosfarming.fertilizer.SoilFertilizers;
import io.github.reiko45.reikosfarming.feature.Greenhouse;
import io.github.reiko45.reikosfarming.feature.RightClickHarvest;
import io.github.reiko45.reikosfarming.feature.Scarecrows;
import io.github.reiko45.reikosfarming.item.FertilizerItem;
import io.github.reiko45.reikosfarming.feature.SeedMaking;
import io.github.reiko45.reikosfarming.pond.PondFishing;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.soil.Earthworms;
import io.github.reiko45.reikosfarming.soil.RichSoil;
import io.github.reiko45.reikosfarming.soil.SoilReport;
import io.github.reiko45.reikosfarming.soil.Soils;
import io.github.reiko45.reikosfarming.soil.VermicompostItem;
import io.github.reiko45.reikosfarming.tractor.AttachmentControls;
import io.github.reiko45.reikosfarming.tractor.AttachmentHitching;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import io.github.reiko45.reikosfarming.cart.Wheelbarrows;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import io.github.reiko45.reikosfarming.villager.Grocer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.slf4j.Logger;

/**
 * Entry point for Reiko's Farming. NeoForge constructs this class once when the mod loads.
 */
@Mod(ReikosFarming.MOD_ID)
public final class ReikosFarming {
    /** Must match {@code mod_id} in gradle.properties. */
    public static final String MOD_ID = "reikosfarming";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ReikosFarming(IEventBus modEventBus, ModContainer modContainer) {
        ModRegistries.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(HarvestCraftTagFixes::addPackFinders);
        NeoForge.EVENT_BUS.addListener(HarvestCraftCompat::onServerStarted);
        NeoForge.EVENT_BUS.addListener(RightClickHarvest::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(ProduceCrateBlock::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(SeedMaking::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(Scarecrows::onFarmlandTrample);
        NeoForge.EVENT_BUS.addListener(Scarecrows::onMobGriefing);
        NeoForge.EVENT_BUS.addListener(Greenhouse::onCropGrow);
        // Bees: crops near bees grow faster, and the Apiary is a beehive to the game.
        NeoForge.EVENT_BUS.addListener(Pollination::onCropGrow);
        modEventBus.addListener(Bees::addApiaryToBeehives);
        // Growth Fertilizer in the soil (quality and yield happen in the crop quality loot modifier).
        NeoForge.EVENT_BUS.addListener(SoilFertilizers::onCropGrow);
        NeoForge.EVENT_BUS.addListener(AnimalFeeding::onEntityInteract);
        // Low priority so a sick crop stays put whatever other growth boosts decided.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, CropDiseases::onCropGrow);
        NeoForge.EVENT_BUS.addListener(CropDiseases::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(CropDiseases::onChunkSent);
        NeoForge.EVENT_BUS.addListener(CropDiseases::onBonemeal);
        NeoForge.EVENT_BUS.addListener(CropDiseases::onRightClickBlock);
        modEventBus.addListener(CropHealthPayload::register);
        // Crossbreeding: each player's discovered crosses, sent to their client for the almanac.
        NeoForge.EVENT_BUS.addListener(Discoveries::onPlayerLoggedIn);
        modEventBus.addListener(DiscoveriesPayload::register);
        // The Seed Catalog: the crops each player has found, its gifts, and its copy on their client for the almanac.
        NeoForge.EVENT_BUS.addListener(SeedCatalog::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(SeedCatalog::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(SeedCatalog::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> SeedCatalog.forget());
        modEventBus.addListener(CatalogPayload::register);
        // The Animal Checklist: the animals each player has found, and its copy on their client for the almanac.
        NeoForge.EVENT_BUS.addListener(AnimalChecklist::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(AnimalChecklist::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(AnimalChecklist::onTagsUpdated);
        NeoForge.EVENT_BUS.addListener(AnimalChecklist::onDatapackSync);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> AnimalChecklist.forget());
        modEventBus.addListener(AnimalChecklistPayload::register);
        // The plow, seeder and harvester for Reiko's Car Mod's Farm Tractor.
        NeoForge.EVENT_BUS.addListener(AttachmentHitching::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(AttachmentHitching::onEntityMount);
        modEventBus.addListener(AttachmentControls::register);
        // The tractor's upgrades: the Front Tank, the Tractor Toolbox and the Wing Kit.
        NeoForge.EVENT_BUS.addListener(TractorUpgrades::onEntityInteract);
        // The Farm Trailer the tractor tows.
        NeoForge.EVENT_BUS.addListener(FarmTrailers::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(FarmWagons::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(FarmTrailers::onEntityMount);
        // Tipping a Wheelbarrow's load into a store or a cart while holding its handles.
        NeoForge.EVENT_BUS.addListener(Wheelbarrows::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(Wheelbarrows::onEntityInteract);
        // The Grocer villager's offers.
        NeoForge.EVENT_BUS.addListener(Grocer::onVillagerTrades);
        // Fishing in a pond with a Fish Feeder catches the pond's own fish.
        NeoForge.EVENT_BUS.addListener(PondFishing::onItemFished);
        // The soil: Earthworms from tilling, rich soil from Vermicompost, what farmland remembers for
        // crop rotation, and the report you get by right-clicking it.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Earthworms::onToolModification);
        NeoForge.EVENT_BUS.addListener(RichSoil::onCropGrow);
        NeoForge.EVENT_BUS.addListener(Soils::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(io.github.reiko45.reikosfarming.soil.SoilAcidity::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(SoilReport::onRightClickBlock);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        HarvestCraftCompat.logDetectedModules();
        event.enqueueWork(() -> {
            FertilizerItem.registerDispenserBehavior(ModRegistries.FERTILIZER.get());
            Fertilizers.ALL.forEach(fertilizer -> SoilFertilizerItem.registerDispenserBehavior(fertilizer.get()));
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.pigeon.Pigeons.PIGEON_GUANO.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.bat.BatHouses.BAT_GUANO.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.penguin.Penguins.GUANO.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.plains.Plains.TERMITE_SOIL.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.forest.ForestGrazers.DARK_EARTH.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.crawly.Crawlies.FRASS.get());
            SoilFertilizerItem.registerDispenserBehavior(io.github.reiko45.reikosfarming.island.Islands.SEABIRD_GUANO.get());
            VermicompostItem.registerDispenserBehavior(Soils.VERMICOMPOST.get());
            io.github.reiko45.reikosfarming.soil.SoilAmendmentItem.registerDispenserBehavior(
                    io.github.reiko45.reikosfarming.soil.SoilAcidity.GARDEN_LIME.get());
            io.github.reiko45.reikosfarming.soil.SoilAmendmentItem.registerDispenserBehavior(
                    io.github.reiko45.reikosfarming.soil.SoilAcidity.GARDEN_SULFUR.get());
        });
    }

    /** Builds a resource location in this mod's namespace, e.g. {@code reikosfarming:watering_can}. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
