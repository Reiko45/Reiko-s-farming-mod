package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.peafowl.HatPlumes;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The plume in a worn hat's band (see {@link HatPlumes}): the feather drawn standing up from the side of the hat, leaning back,
 * on whoever wears it (players, armor stands).
 */
public class PlumeLayer<T extends LivingEntity, M extends EntityModel<T> & HeadedModel> extends RenderLayer<T, M> {
    /** Where the quill sits: just outside the hat on its left side, about level with the band, a little back. In blocks. */
    private static final float SIDE = 0.33F;
    private static final float HEIGHT = -0.44F;
    private static final float BACK = 0.1F;
    private static final float SCALE = 0.72F;
    /** How far the plume leans out from the hat, in degrees. */
    private static final float LEAN = 6.0F;

    private final ItemRenderer itemRenderer;

    public PlumeLayer(RenderLayerParent<T, M> parent, ItemRenderer itemRenderer) {
        super(parent);
        this.itemRenderer = itemRenderer;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        Item plume = HatPlumes.plume(entity.getItemBySlot(EquipmentSlot.HEAD));
        if (plume == null) {
            return;
        }
        pose.pushPose();
        getParentModel().getHead().translateAndRotate(pose);
        pose.translate(SIDE, HEIGHT, BACK);
        pose.mulPose(Axis.ZP.rotationDegrees(LEAN));
        // The feather's flat face turned outward, its quill (the icon's bottom left corner) at the band and its tip up and back.
        // An item drawn FIXED is turned half round first, so that corner sits at +x, -y of the icon's middle.
        pose.mulPose(Axis.YP.rotationDegrees(-90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
        pose.scale(SCALE, SCALE, SCALE);
        pose.translate(-(0.5F - 0.5F / 16.0F), 0.5F - 0.5F / 16.0F, 0.0F);
        itemRenderer.renderStatic(entity, new ItemStack(plume), ItemDisplayContext.FIXED, false, pose, buffers, entity.level(), light,
                OverlayTexture.NO_OVERLAY, entity.getId());
        pose.popPose();
    }
}
