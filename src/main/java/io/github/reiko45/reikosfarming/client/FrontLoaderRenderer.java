package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.reiko.cars.car.CarEntity;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.tractor.FrontLoaderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Front Loader on its tractor, placed from where the tractor is drawn this frame (its arms reach back to the posts
 * beside the seat), and its load heaped in the bucket: blocks of what it holds most of, more of them the fuller it is.
 */
public class FrontLoaderRenderer extends EntityRenderer<FrontLoaderEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/front_loader.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** Where blocks of the load sit in the bucket, in pixels across and ahead of its hinge, and up off its floor: fullest last. */
    private static final float[][] HEAP = {
            {-5.0F, 4.5F, 0.0F}, {5.0F, 4.5F, 0.0F}, {-5.0F, 11.0F, 0.0F}, {5.0F, 11.0F, 0.0F},
            {-15.0F, 4.5F, 0.0F}, {15.0F, 4.5F, 0.0F}, {-15.0F, 11.0F, 0.0F}, {15.0F, 11.0F, 0.0F},
            {0.0F, 7.5F, 7.0F}, {-10.0F, 7.5F, 7.0F}, {10.0F, 7.5F, 7.0F}};
    /** How big a block of the load is drawn: 1 is half a block, as in an item frame. */
    private static final float BLOCK_SCALE = 1.1F;

    private final FrontLoaderModel model;
    private final ItemRenderer itemRenderer;

    public FrontLoaderRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FrontLoaderModel(context.bakeLayer(FrontLoaderModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.0F; // the tractor's own shadow covers it
    }

    @Override
    public void render(FrontLoaderEntity loader, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        Vec3 drawnAt = loader.getPosition(partialTick);
        CarEntity tractor = loader.tractor();
        float yaw = entityYaw;
        Vec3 origin;
        if (tractor != null) {
            yaw = Mth.rotLerp(partialTick, tractor.yRotO, tractor.getYRot());
            origin = tractor.getPosition(partialTick);
        } else {
            // Its tractor's out of sight: work back from where the bucket is.
            double up = loader.isRaised() ? FrontLoaderEntity.RAISED_HEIGHT : 0.0;
            origin = drawnAt.subtract(Vec3.directionFromRotation(0.0F, yaw).scale(FrontLoaderEntity.AHEAD)).subtract(0.0, up, 0.0);
        }
        pose.translate(origin.x - drawnAt.x, origin.y - drawnAt.y, origin.z - drawnAt.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: +z forward, -y up
        model.setupAnim(loader.lift(partialTick), loader.tip(partialTick));
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        renderLoad(loader, pose, buffers, packedLight);
        pose.popPose();
        super.render(loader, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Heaps blocks of the load in the bucket, as it's posed: more of them the fuller it is. */
    private void renderLoad(FrontLoaderEntity loader, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack shown = loader.shown();
        float fill = loader.fill();
        if (shown.isEmpty() || fill <= 0.0F) {
            return;
        }
        int blocks = Mth.clamp(Mth.ceil(fill * HEAP.length), 1, HEAP.length);
        pose.pushPose();
        model.toBucket(pose);
        pose.scale(-1.0F, -1.0F, 1.0F); // back to y up for the items
        for (int i = 0; i < blocks; i++) {
            float[] spot = HEAP[i];
            pose.pushPose();
            // Across, up from the floor (the floor's below the hinge), and ahead of the hinge. x is mirrored back.
            pose.translate(-spot[0] * PIXEL, (-FrontLoaderModel.BUCKET_FLOOR + 4.4F + spot[2]) * PIXEL, spot[1] * PIXEL);
            pose.mulPose(Axis.YP.rotationDegrees(i * 37.0F % 20.0F - 10.0F));
            pose.scale(BLOCK_SCALE, BLOCK_SCALE, BLOCK_SCALE);
            itemRenderer.renderStatic(shown, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, loader.level(),
                    loader.getId() * 31 + i);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FrontLoaderEntity loader) {
        return TEXTURE;
    }
}
