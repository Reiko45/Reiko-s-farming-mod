package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what an animal has in its mouth (a squirrel's nut, an otter's fish, a beaver's stick), held crosswise in its jaws and
 * moving with its head. The model says where its mouth is.
 */
public class MouthItemLayer<T extends LivingEntity, M extends EntityModel<T> & MouthItemLayer.Mouth<T>> extends RenderLayer<T, M> {
    /** A model with a mouth to carry things in. */
    public interface Mouth<T> {
        /** Moves {@code pose} from the model's origin to the middle of {@code animal}'s mouth, turned as its head is. */
        void translateToMouth(T animal, PoseStack pose);
    }

    private final ItemInHandRenderer itemInHandRenderer;
    private final Function<T, ItemStack> carried;
    private final float scale;

    public MouthItemLayer(RenderLayerParent<T, M> parent, ItemInHandRenderer itemInHandRenderer, Function<T, ItemStack> carried,
            float scale) {
        super(parent);
        this.itemInHandRenderer = itemInHandRenderer;
        this.carried = carried;
        this.scale = scale;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack stack = carried.apply(animal);
        if (stack.isEmpty()) {
            return;
        }
        pose.pushPose();
        getParentModel().translateToMouth(animal, pose);
        hold(pose);
        pose.scale(scale, scale, scale);
        pose.translate(0.0F, -0.125F, 0.0F);
        itemInHandRenderer.renderItem(animal, stack, ItemDisplayContext.GROUND, false, pose, buffers, light);
        pose.popPose();
    }

    /** Crosswise in the jaws: laid flat, then turned so the item's long diagonal runs from cheek to cheek. */
    protected void hold(PoseStack pose) {
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
    }
}
