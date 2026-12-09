package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.reiko45.reikosfarming.plow.PlowControls;
import io.github.reiko45.reikosfarming.plow.PlowEntity;
import io.github.reiko45.reikosfarming.registry.ModRegistries;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** The plow on the client: its model, and the key that lowers and raises it from the tractor's seat. */
public final class PlowClient {
    public static final KeyMapping TOGGLE_PLOW = new KeyMapping(PlowControls.KEY_NAME, KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_J, PlowControls.KEY_CATEGORY);

    private PlowClient() {
    }

    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_PLOW);
    }

    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(PlowModel.LAYER, PlowModel::createBodyLayer);
    }

    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistries.PLOW_ENTITY.get(), PlowRenderer::new);
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (TOGGLE_PLOW.consumeClick()) {
            // Only from a Farm Tractor's seat; the server checks the rest and says what happened.
            if (mc.player != null && PlowEntity.isTractor(mc.player.getVehicle())) {
                PacketDistributor.sendToServer(new PlowControls.TogglePlow());
            }
        }
    }
}
