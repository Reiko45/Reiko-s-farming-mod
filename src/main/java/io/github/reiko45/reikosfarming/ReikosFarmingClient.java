package io.github.reiko45.reikosfarming;

import io.github.reiko45.reikosfarming.client.DryingRackRenderer;
import io.github.reiko45.reikosfarming.client.FarmGolemModel;
import io.github.reiko45.reikosfarming.client.FarmGolemRenderer;
import io.github.reiko45.reikosfarming.client.FarmSignRenderer;
import io.github.reiko45.reikosfarming.client.ProduceCrateRenderer;
import io.github.reiko45.reikosfarming.client.DiseaseClient;
import io.github.reiko45.reikosfarming.client.AttachmentClient;
import io.github.reiko45.reikosfarming.client.CabWeather;
import io.github.reiko45.reikosfarming.client.QualityClient;
import io.github.reiko45.reikosfarming.client.SeedVaultScreen;
import io.github.reiko45.reikosfarming.catalog.ClientCatalog;
import io.github.reiko45.reikosfarming.crossbreeding.ClientDiscoveries;
import io.github.reiko45.reikosfarming.drying.Drying;
import io.github.reiko45.reikosfarming.golem.FarmGolems;
import io.github.reiko45.reikosfarming.greenhouse.IndoorFarming;
import io.github.reiko45.reikosfarming.mushroom.MushroomFarm;
import io.github.reiko45.reikosfarming.mushroom.SporeJarItem;
import io.github.reiko45.reikosfarming.mushroom.Spores;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.sign.FarmSigns;
import io.github.reiko45.reikosfarming.vault.SeedVaults;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point. Code that touches rendering, screens or key binds goes here,
 * so it never loads on a dedicated server.
 */
@Mod(value = ReikosFarming.MOD_ID, dist = Dist.CLIENT)
public final class ReikosFarmingClient {
    public ReikosFarmingClient(IEventBus modEventBus, ModContainer container) {
        // Adds a "Config" button for this mod on the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modEventBus.addListener(ReikosFarmingClient::registerRenderers);
        modEventBus.addListener(ReikosFarmingClient::registerBlockColors);
        // Silver and gold stars on quality produce, and a tooltip line.
        modEventBus.addListener(QualityClient::registerDecorations);
        NeoForge.EVENT_BUS.addListener(QualityClient::onTooltip);
        // Spores and bugs on sick crops.
        modEventBus.addListener(DiseaseClient::registerParticles);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onClientTick);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(DiseaseClient::onLoggingOut);
        // Tractor attachments: their models, the seeder's and harvester's screens, and the key to lower and raise them
        // from the tractor's seat.
        modEventBus.addListener(AttachmentClient::registerKeys);
        modEventBus.addListener(AttachmentClient::registerLayers);
        modEventBus.addListener(AttachmentClient::registerRenderers);
        modEventBus.addListener(AttachmentClient::registerScreens);
        NeoForge.EVENT_BUS.addListener(AttachmentClient::onClientTick);
        // The rain sounds quieter from inside a Tractor Cab (it stops at the cab's roof by a mixin).
        NeoForge.EVENT_BUS.addListener(CabWeather::onPlaySound);
        // The Farm Golem's model, with the harvest in its basket.
        modEventBus.addListener((EntityRenderersEvent.RegisterLayerDefinitions event) ->
                event.registerLayerDefinition(FarmGolemModel.LAYER, FarmGolemModel::createBodyLayer));
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(FarmGolems.ENTITY.get(), FarmGolemRenderer::new));
        // The Seed Vault's screen.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> event.register(SeedVaults.MENU.get(), SeedVaultScreen::new));
        // The Spore Jar shows which spores it holds.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(ReikosFarmingClient::registerItemProperties));
        // Forget the last world's discovered crosses when leaving it.
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientDiscoveries.clear());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ClientCatalog.clear());
    }

    /** The water in a Rain Collector or a Hydroponic Tray takes the colour of the biome's water, like a cauldron. */
    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4, ModRegistries.RAIN_COLLECTOR.get(), IndoorFarming.HYDROPONIC_TRAY.get());
    }

    /** {@code reikosfarming:spores}: 0 for an empty Spore Jar, then 1, 2, 3 for each mushroom crop's spores in turn. */
    private static void registerItemProperties() {
        ItemProperties.register(MushroomFarm.SPORE_JAR.get(), ReikosFarming.id("spores"), (stack, level, entity, seed) -> {
            Spores spores = SporeJarItem.getSpores(stack);
            if (spores == null) {
                return 0.0F;
            }
            for (int i = 0; i < MushroomFarm.CROPS.size(); i++) {
                if (MushroomFarm.CROPS.get(i).get() == spores.crop()) {
                    return i + 1;
                }
            }
            return 0.0F;
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        // Shows what a Produce Crate holds on its front.
        event.registerBlockEntityRenderer(ModRegistries.PRODUCE_CRATE_BLOCK_ENTITY.get(), ProduceCrateRenderer::new);
        // Shows what lies drying on a Drying Rack.
        event.registerBlockEntityRenderer(Drying.DRYING_RACK_BLOCK_ENTITY.get(), DryingRackRenderer::new);
        // Writes what's planted, and how ripe it is, on a Farm Sign's board.
        event.registerBlockEntityRenderer(FarmSigns.BLOCK_ENTITY.get(), FarmSignRenderer::new);
    }
}
