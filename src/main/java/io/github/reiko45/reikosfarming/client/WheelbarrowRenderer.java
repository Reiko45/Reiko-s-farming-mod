package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cart.WheelbarrowEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Wheelbarrow, tipped up on its wheel when someone's pushing it, and its load heaped in its tub: the kinds of thing
 * it carries most, more of them and higher up the fuller it is. One someone's pushing is placed from where they're drawn
 * this frame, so it stays in front of them.
 */
public class WheelbarrowRenderer extends EntityRenderer<WheelbarrowEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/wheelbarrow.png");
    private static final float PIXEL = 1.0F / 16.0F;
    /**
     * Where things lie in the tub: in pixels across, back from the axle, and up from its floor. Three layers, each middle
     * first: nine on the floor, eight on those, and six heaped up in the middle.
     */
    private static final float[][] SPOTS = {
            {0.0F, -12.0F, 0.6F}, {-2.5F, -16.5F, 0.6F}, {2.5F, -7.5F, 0.6F}, {2.5F, -16.5F, 0.6F}, {-2.5F, -7.5F, 0.6F},
            {0.0F, -16.5F, 0.6F}, {0.0F, -7.5F, 0.6F}, {-2.5F, -12.0F, 0.6F}, {2.5F, -12.0F, 0.6F},
            {-1.3F, -10.0F, 2.6F}, {1.3F, -14.5F, 2.6F}, {1.3F, -7.0F, 2.6F}, {-1.3F, -17.0F, 2.6F}, {1.3F, -10.0F, 2.6F},
            {-1.3F, -14.5F, 2.6F}, {-1.3F, -7.0F, 2.6F}, {1.3F, -17.0F, 2.6F},
            {0.0F, -12.0F, 4.8F}, {-1.5F, -9.0F, 4.8F}, {1.5F, -15.0F, 4.8F}, {1.5F, -9.0F, 4.8F}, {-1.5F, -15.0F, 4.8F},
            {0.0F, -7.5F, 4.8F}};

    private final WheelbarrowModel model;
    private final ItemRenderer itemRenderer;

    public WheelbarrowRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new WheelbarrowModel(context.bakeLayer(WheelbarrowModel.LAYER));
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.6F;
    }

    @Override
    public void render(WheelbarrowEntity barrow, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        pose.pushPose();
        float yaw = Mth.rotLerp(partialTick, barrow.yRotO, barrow.getYRot());
        Player pusher = barrow.pusher();
        if (pusher != null) {
            Vec3 at = barrow.placeFor(pusher.getPosition(partialTick), yaw);
            Vec3 drawnAt = barrow.getPosition(partialTick);
            pose.translate(at.x - drawnAt.x, 0.0, at.z - drawnAt.z);
        }
        pose.mulPose(Axis.YP.rotationDegrees(-yaw)); // +z forward, +x to its left, +y up
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up
        model.setupAnim(barrow.spin(partialTick), pusher != null);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
        renderLoad(barrow, pose, buffers, packedLight);
        pose.popPose();
        super.render(barrow, entityYaw, partialTick, pose, buffers, packedLight);
    }

    /** Lays what's in the tub on its floor, tipped with it: more of it, and heaped higher, the fuller it is. */
    private void renderLoad(WheelbarrowEntity barrow, PoseStack pose, MultiBufferSource buffers, int light) {
        List<ItemStack> kinds = barrow.shown();
        float fill = barrow.fill();
        if (kinds.isEmpty() || fill <= 0.0F) {
            return;
        }
        // Even a few things show as a layer on the floor; it heaps up as the tub fills.
        int shown = Mth.clamp(Mth.ceil(Mth.sqrt(fill) * SPOTS.length), 1, SPOTS.length);
        pose.pushPose();
        model.toTub(pose);
        pose.scale(-1.0F, -1.0F, 1.0F); // back to y up for the items
        for (int i = 0; i < shown; i++) {
            ItemStack stack = kinds.get(i % kinds.size());
            float[] spot = SPOTS[i];
            pose.pushPose();
            pose.translate(-spot[0] * PIXEL, (WheelbarrowModel.FLOOR_ABOVE_AXLE + spot[2]) * PIXEL, spot[1] * PIXEL);
            // Turned a quarter at a time, give or take, so they lie square in the tub and don't poke through its sides.
            pose.mulPose(Axis.YP.rotationDegrees(i * 90.0F + (i * 37 % 30) - 15.0F));
            pose.mulPose(Axis.XP.rotationDegrees(90.0F)); // lying down
            pose.scale(0.5F, 0.5F, 0.5F);
            itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY, pose, buffers, barrow.level(),
                    barrow.getId() * 31 + i);
            pose.popPose();
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(WheelbarrowEntity barrow) {
        return TEXTURE;
    }
}
