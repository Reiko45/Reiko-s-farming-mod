package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.paper.Papermaking;
import io.github.reiko45.reikosfarming.paper.SeedPacketItem;
import io.github.reiko45.reikosfarming.storage.BulkContents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/**
 * Papermaking on the client: Labels with the item and writing on them, and Seed Packets with their seeds printed on the front.
 */
public final class PapermakingClient {
    /** The paper packet itself, drawn under the seeds it holds (the item's own model hands drawing over to {@link PacketRenderer}). */
    public static final ModelResourceLocation PACKET = ModelResourceLocation.standalone(ReikosFarming.id("item/seed_packet_base"));

    private PapermakingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(Papermaking.LABEL_BLOCK_ENTITY.get(), LabelRenderer::new));
        modEventBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(PACKET));
        modEventBus.addListener((RegisterClientExtensionsEvent event) -> event.registerItem(new IClientItemExtensions() {
            private PacketRenderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    Minecraft minecraft = Minecraft.getInstance();
                    renderer = new PacketRenderer(minecraft);
                }
                return renderer;
            }
        }, Papermaking.SEED_PACKET.get()));
    }

    /** Draws a Seed Packet: the paper packet, then the seeds inside it, small, on its front. */
    private static final class PacketRenderer extends BlockEntityWithoutLevelRenderer {
        PacketRenderer(Minecraft minecraft) {
            super(minecraft.getBlockEntityRenderDispatcher(), minecraft.getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light,
                int overlay) {
            Minecraft minecraft = Minecraft.getInstance();
            ItemRenderer items = minecraft.getItemRenderer();
            BakedModel packet = minecraft.getModelManager().getModel(PACKET);
            for (RenderType type : packet.getRenderTypes(stack, true)) {
                items.renderModelLists(packet, stack, light, overlay, pose, ItemRenderer.getFoilBufferDirect(buffers, type, true, stack.hasFoil()));
            }
            BulkContents contents = SeedPacketItem.contents(stack);
            if (contents.isEmpty()) {
                return;
            }
            // The seeds, on the window low on the packet's front (the packet's model is one pixel thick about the middle).
            pose.pushPose();
            pose.translate(0.5F, 0.40F, 0.5F + 0.6F / 16.0F);
            pose.scale(0.5F, 0.5F, 0.05F);
            items.renderStatic(contents.stack(1), ItemDisplayContext.NONE, light, overlay, pose, buffers, minecraft.level, 0);
            pose.popPose();
            // And on the back, so it reads from both sides when it's held or dropped.
            pose.pushPose();
            pose.translate(0.5F, 0.40F, 0.5F - 0.6F / 16.0F);
            pose.mulPose(Axis.YP.rotationDegrees(180.0F));
            pose.scale(0.5F, 0.5F, 0.05F);
            items.renderStatic(contents.stack(1), ItemDisplayContext.NONE, light, overlay, pose, buffers, minecraft.level, 0);
            pose.popPose();
        }
    }
}
