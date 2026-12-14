package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.greywater.Greywater;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Vector3f;

/** Greywater looks like soapy grey water; a Wash Tub's bathwater takes the colour of the biome's water, like a cauldron. */
public final class GreywaterClient {
    private GreywaterClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(GreywaterClient::registerClientExtensions);
        modEventBus.addListener(GreywaterClient::registerBlockColors);
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(GreywaterClient::registerFluidRenderTypes));
    }

    private static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override
            public ResourceLocation getStillTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_still");
            }

            @Override
            public ResourceLocation getFlowingTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_flow");
            }

            @Override
            public ResourceLocation getOverlayTexture() {
                return ResourceLocation.withDefaultNamespace("block/water_overlay");
            }

            @Override
            public int getTintColor() {
                return Greywater.COLOR;
            }

            @Override
            public Vector3f modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance,
                    float darkenWorldAmount, Vector3f fluidFogColor) {
                return new Vector3f(0.5F, 0.52F, 0.49F);
            }
        }, Greywater.TYPE.get());
    }

    private static void registerBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tintIndex) -> level != null && pos != null
                ? BiomeColors.getAverageWaterColor(level, pos) : 0x3F76E4, Greywater.WASH_TUB.get());
    }

    @SuppressWarnings("deprecation") // NeoForge still reads fluid render types from here
    private static void registerFluidRenderTypes() {
        ItemBlockRenderTypes.setRenderLayer(Greywater.SOURCE.get(), RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(Greywater.FLOWING.get(), RenderType.translucent());
    }
}
