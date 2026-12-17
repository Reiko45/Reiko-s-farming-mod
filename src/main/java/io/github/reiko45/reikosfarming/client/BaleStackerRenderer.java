package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.BaleStackerEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws a Bale Stacker behind its tractor, its loader folding with it, and the bales on its bed stacked up against the posts at
 * its back as they'll stand in the field (drawn half size): two across, two long, three high.
 */
public class BaleStackerRenderer extends EntityRenderer<BaleStackerEntity> {
    /** How big each bale on the bed is drawn, in blocks. */
    private static final float BALE_SCALE = 0.5F;
    /** A bale's size on the bed, in model pixels. */
    private static final float BALE_PX = BALE_SCALE * 16.0F;

    private final BaleStackerModel model;
    private final ResourceLocation texture = ReikosFarming.id("textures/entity/bale_stacker.png");

    public BaleStackerRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new BaleStackerModel(context.bakeLayer(BaleStackerModel.LAYER));
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(BaleStackerEntity stacker, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers,
            int packedLight) {
        poseStack.pushPose();
        AttachmentRenderer.turnToModel(stacker, entityYaw, partialTick, poseStack);
        float lift = stacker.lift(partialTick);
        model.setupAnim(lift, stacker.spin(partialTick), false);
        model.pose(lift, stacker.spin(partialTick), stacker.tip(partialTick));
        model.render(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), packedLight, OverlayTexture.NO_OVERLAY);
        List<BlockState> load = stacker.load();
        if (!load.isEmpty()) {
            poseStack.pushPose();
            model.frame().translateAndRotate(poseStack);
            model.bed().translateAndRotate(poseStack);
            for (int i = 0; i < load.size(); i++) {
                drawBale(load.get(i), i, poseStack, buffers, packedLight);
            }
            poseStack.popPose();
        }
        poseStack.popPose();
        super.render(stacker, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /**
     * Draws the {@code index}th bale on the bed, where it'll stand in the stack: the near row at the front, the far row against
     * the posts, on the tractor's line or to the right of it, layer on layer.
     */
    private static void drawBale(BlockState bale, int index, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        int perLayer = BaleStackerEntity.ACROSS * BaleStackerEntity.ALONG;
        int layer = index / perLayer;
        int across = index % perLayer % BaleStackerEntity.ACROSS;
        int along = index % perLayer / BaleStackerEntity.ACROSS;
        float x = (across - 0.5F) * BALE_PX; // +x is to the right in model space
        float z = 2.0F + (BaleStackerEntity.ALONG - 1 - along + 0.5F) * BALE_PX;
        float y = -layer * BALE_PX;
        poseStack.pushPose();
        poseStack.translate(x / 16.0F, y / 16.0F, z / 16.0F);
        poseStack.scale(-1.0F, -1.0F, 1.0F); // back from model space, with -y up, to the world's
        poseStack.translate(-BALE_SCALE / 2.0F, 0.0F, -BALE_SCALE / 2.0F);
        poseStack.scale(BALE_SCALE, BALE_SCALE, BALE_SCALE);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(bale, poseStack, buffers, packedLight, OverlayTexture.NO_OVERLAY,
                ModelData.EMPTY, null);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BaleStackerEntity stacker) {
        return texture;
    }
}
