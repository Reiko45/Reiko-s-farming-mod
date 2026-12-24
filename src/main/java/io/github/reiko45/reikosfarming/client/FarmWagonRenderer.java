package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.wagon.FarmWagonEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Farm Wagon, its front axle turned towards the animal pulling it, and its load heaped in its bed like the
 * trailer's (see {@link FarmTrailerRenderer}). A hitched wagon is placed from where its animal is drawn this frame, so
 * the shafts stay either side of it.
 */
public class FarmWagonRenderer extends EntityRenderer<FarmWagonEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/farm_wagon.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /** Spots in a layer of the load, three across and four along, in the order they fill. */
    private static final int[] SPOTS = {4, 7, 1, 10, 3, 8, 0, 11, 5, 6, 2, 9};
    /** How high the heap rises over the floor when the bed's full, in pixels: a little over the sides' tops. */
    private static final float HEAP = 9.0F;

    private final FarmWagonModel model;
    private final ItemRenderer itemRenderer;

    public FarmWagonRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new FarmWagonModel(context.bakeLayer(FarmWagonModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.9F;
    }

    @Override
    public void render(FarmWagonEntity wagon, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, wagon.yRotO, wagon.getYRot());
        Mob puller = wagon.puller();
        if (puller != null) {
            float pullerYaw = FarmWagonEntity.pullerYaw(puller, partialTick);
            Vec3 at = FarmWagonEntity.middleFor(FarmWagonEntity.kingpinFor(FarmWagonEntity.hitchPoint(puller, partialTick), pullerYaw), yaw);
            Vec3 drawnAt = wagon.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, 0.0, at.z - drawnAt.z);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        renderLoad(wagon, pose, buffers, packedLight);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(wagon.spin(partialTick), wagon.frontTurn(partialTick), wagon.isHitched());
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(wagon, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Lays what it carries in its bed: a spot for every 24th of the bed that's full, in two layers. */
    private void renderLoad(FarmWagonEntity wagon, PoseStack pose, MultiBufferSource buffers, int light) {
        float fill = wagon.fill();
        List<ItemStack> shown = wagon.shown();
        if (fill <= 0.0F || shown.isEmpty()) {
            return;
        }
        int spots = Mth.clamp(Math.round(fill * SPOTS.length * 2), 1, SPOTS.length * 2);
        float height = FarmWagonModel.FLOOR + 1.0F + fill * HEAP;
        for (int i = 0; i < spots; i++) {
            int layer = i / SPOTS.length;
            int spot = SPOTS[i % SPOTS.length];
            ItemStack stack = shown.get((i + layer) % shown.size());
            boolean block = ShownItems.isBlock(itemRenderer.getModel(stack, wagon.level(), null, 0));
            float x = -7.0F + 7.0F * (spot % 3) + layer * (spot % 3 == 2 ? -3.5F : 3.5F);
            float z = -12.75F + 8.5F * (spot / 3) + layer * (spot / 3 == 3 ? -4.25F : 4.25F);
            float rise = ((spot * 5) % 3 - 1) * 0.4F + layer * 1.5F - (1 - layer) * fill * 2.0F;
            pose.pushPose();
            pose.translate(x * PIXEL, (height + rise) * PIXEL, z * PIXEL);
            pose.mulPose(Axis.YP.rotationDegrees(spot * 47.0F + layer * 90.0F));
            if (block) {
                pose.translate(0.0F, 3.0F * PIXEL, 0.0F); // a crate sits on the heap, not in it
                pose.scale(0.8F, 0.8F, 0.8F);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90.0F + ((spot * 7 + layer) % 5 - 2) * 6.0F)); // lying down, tipped a little
                pose.scale(0.55F, 0.55F, 0.55F);
            }
            itemRenderer.renderStatic(stack, block ? ItemDisplayContext.FIXED : ShownItems.LYING, light, OverlayTexture.NO_OVERLAY, pose, buffers, wagon.level(),
                    wagon.getId() * 31 + i);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(FarmWagonEntity wagon) {
        return TEXTURE;
    }
}
