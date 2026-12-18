package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigfarm.PigFarming;
import net.minecraft.client.model.PigModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Pig farming on the client: a pig that's had a roll in the mud comes out with mud caked on its legs, belly and snout. */
public final class PigFarmClient {
    private PigFarmClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(PigFarmClient::addMudLayer);
    }

    private static void addMudLayer(EntityRenderersEvent.AddLayers event) {
        LivingEntityRenderer<Pig, PigModel<Pig>> renderer = event.getRenderer(EntityType.PIG);
        if (renderer != null) {
            renderer.addLayer(new MudLayer(renderer));
        }
    }

    /** Mud over a muddy pig's skin, on the pig's own model. */
    public static final class MudLayer extends RenderLayer<Pig, PigModel<Pig>> {
        public static final ResourceLocation MUD = ReikosFarming.id("textures/entity/pig_mud.png");

        public MudLayer(RenderLayerParent<Pig, PigModel<Pig>> renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Pig pig, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (pig.isInvisible() || !PigFarming.isMuddy(pig)) {
                return;
            }
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(MUD));
            getParentModel().renderToBuffer(pose, consumer, light, LivingEntityRenderer.getOverlayCoords(pig, 0.0F));
        }
    }
}
