package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import io.github.reiko45.reikosfarming.tractor.AttachmentControls;
import io.github.reiko45.reikosfarming.tractor.AttachmentEntity;
import io.github.reiko45.reikosfarming.tractor.FarmTrailers;
import io.github.reiko45.reikosfarming.tractor.FrontLoaders;
import io.github.reiko45.reikosfarming.tractor.HayBaling;
import io.github.reiko45.reikosfarming.tractor.SnowPlows;
import io.github.reiko45.reikosfarming.tractor.SprayerBooms;
import io.github.reiko45.reikosfarming.tractor.RotaryTillers;
import io.github.reiko45.reikosfarming.tractor.ManureSpreaders;
import io.github.reiko45.reikosfarming.wagon.FarmWagons;
import io.github.reiko45.reikosfarming.tractor.TractorUpgrades;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Tractor attachments and upgrades on the client: their models, the seeder's and harvester's screens, the key that
 * lowers and raises attachments from the tractor's seat, and the one that works its Front Loader or Snow Plow.
 */
public final class AttachmentClient {
    public static final KeyMapping TOGGLE_ATTACHMENT = new KeyMapping(AttachmentControls.KEY_NAME, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, AttachmentControls.KEY_CATEGORY);
    /** Works the tractor's Front Loader (lowers, raises or tips its bucket), or lowers and raises its Snow Plow. */
    public static final KeyMapping USE_LOADER = new KeyMapping(FrontLoaders.KEY_NAME, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, AttachmentControls.KEY_CATEGORY);

    private AttachmentClient() {
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_ATTACHMENT);
        event.register(USE_LOADER);
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PlowModel.LAYER, PlowModel::createBodyLayer);
        event.registerLayerDefinition(SeederModel.LAYER, SeederModel::createBodyLayer);
        event.registerLayerDefinition(HarvesterModel.LAYER, HarvesterModel::createBodyLayer);
        event.registerLayerDefinition(BalerModel.LAYER, BalerModel::createBodyLayer);
        event.registerLayerDefinition(UpgradeModel.FRONT_TANK, UpgradeModel::createFrontTankLayer);
        event.registerLayerDefinition(UpgradeModel.TOOLBOX, UpgradeModel::createToolboxLayer);
        event.registerLayerDefinition(FarmTrailerModel.LAYER, FarmTrailerModel::createBodyLayer);
        event.registerLayerDefinition(FarmWagonModel.LAYER, FarmWagonModel::createBodyLayer);
        event.registerLayerDefinition(CabModel.LAYER, CabModel::createBodyLayer);
        event.registerLayerDefinition(WorkLightsModel.LAYER, WorkLightsModel::createBodyLayer);
        event.registerLayerDefinition(FrontLoaderModel.LAYER, FrontLoaderModel::createBodyLayer);
        event.registerLayerDefinition(SnowPlowModel.LAYER, SnowPlowModel::createBodyLayer);
        event.registerLayerDefinition(SprayerBoomModel.LAYER, SprayerBoomModel::createBodyLayer);
        event.registerLayerDefinition(RotaryTillerModel.LAYER, RotaryTillerModel::createBodyLayer);
        event.registerLayerDefinition(ManureSpreaderModel.LAYER, ManureSpreaderModel::createBodyLayer);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistries.PLOW_ENTITY.get(), context -> new AttachmentRenderer<>(context,
                new PlowModel(context.bakeLayer(PlowModel.LAYER)), ReikosFarming.id("textures/entity/plow.png")));
        event.registerEntityRenderer(ModRegistries.SEEDER_ENTITY.get(), context -> new AttachmentRenderer<>(context,
                new SeederModel(context.bakeLayer(SeederModel.LAYER)), ReikosFarming.id("textures/entity/seeder.png")));
        event.registerEntityRenderer(ModRegistries.HARVESTER_ENTITY.get(), context -> new AttachmentRenderer<>(context,
                new HarvesterModel(context.bakeLayer(HarvesterModel.LAYER)), ReikosFarming.id("textures/entity/harvester.png")));
        event.registerEntityRenderer(HayBaling.BALER_ENTITY.get(), BalerRenderer::new);
        event.registerEntityRenderer(TractorUpgrades.FRONT_TANK_ENTITY.get(), context -> new UpgradeRenderer<>(context,
                new UpgradeModel(context.bakeLayer(UpgradeModel.FRONT_TANK)), ReikosFarming.id("textures/entity/front_tank.png")));
        event.registerEntityRenderer(TractorUpgrades.TOOLBOX_ENTITY.get(), context -> new UpgradeRenderer<>(context,
                new UpgradeModel(context.bakeLayer(UpgradeModel.TOOLBOX)), ReikosFarming.id("textures/entity/tractor_toolbox.png")));
        event.registerEntityRenderer(FarmTrailers.ENTITY.get(), FarmTrailerRenderer::new);
        event.registerEntityRenderer(FarmWagons.ENTITY.get(), FarmWagonRenderer::new);
        event.registerEntityRenderer(TractorUpgrades.CAB_ENTITY.get(), RoofUpgradeRenderers.Cab::new);
        event.registerEntityRenderer(TractorUpgrades.WORK_LIGHTS_ENTITY.get(), RoofUpgradeRenderers.WorkLights::new);
        event.registerEntityRenderer(FrontLoaders.ENTITY.get(), FrontLoaderRenderer::new);
        event.registerEntityRenderer(SnowPlows.ENTITY.get(), SnowPlowRenderer::new);
        event.registerEntityRenderer(SprayerBooms.ENTITY.get(), SprayerBoomRenderer::new);
        event.registerEntityRenderer(RotaryTillers.ENTITY.get(), RotaryTillerRenderer::new);
        event.registerEntityRenderer(ManureSpreaders.ENTITY.get(), ManureSpreaderRenderer::new);
    }

    /**
     * The seeder's seed box, the harvester's bin, the baler's bale chamber, the tiller's compost hopper and the spreader's box
     * open in the vanilla chest screen.
     */
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModRegistries.SEEDER_MENU.get(), ContainerScreen::new);
        event.register(ModRegistries.HARVESTER_MENU.get(), ContainerScreen::new);
        event.register(HayBaling.BALER_MENU.get(), ContainerScreen::new);
        event.register(RotaryTillers.MENU.get(), ContainerScreen::new);
        event.register(ManureSpreaders.MENU.get(), ContainerScreen::new);
        event.register(FrontLoaders.MENU.get(), ContainerScreen::new);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE_ATTACHMENT.consumeClick()) {
            // Only from a Farm Tractor's seat, or the saddle of an animal pulling a Horse Plough, Harrow or Seeder; the server checks
            // the rest and says what happened.
            if (mc.player != null && (AttachmentEntity.isTractor(mc.player.getVehicle())
                    || mc.player.getVehicle() != null && io.github.reiko45.reikosfarming.plough.HorseImplementEntity.pulledBy(mc.player.getVehicle()) != null)) {
                PacketDistributor.sendToServer(new AttachmentControls.ToggleAttachment());
            }
        }
        while (USE_LOADER.consumeClick()) {
            if (mc.player != null && AttachmentEntity.isTractor(mc.player.getVehicle())) {
                PacketDistributor.sendToServer(new FrontLoaders.UseLoader());
            }
        }
    }
}
