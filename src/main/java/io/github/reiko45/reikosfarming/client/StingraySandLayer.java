package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.StingrayEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.material.MapColor;

/** The sand a stingray has shuffled over itself, the colour of whatever it's lying on. Its eyes and its spine stick out of it. */
public class StingraySandLayer extends RenderLayer<StingrayEntity, StingrayModel> {
    private static final RenderType SAND = RenderType.entityTranslucent(ReikosFarming.id("textures/entity/stingray/sand.png"));

    public StingraySandLayer(RenderLayerParent<StingrayEntity, StingrayModel> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, StingrayEntity ray, float limbSwing, float limbSwingAmount,
            float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        float buried = ray.getBuried(partialTick);
        if (buried <= 0.0F || ray.isInvisible()) {
            return;
        }
        BlockPos under = BlockPos.containing(ray.getX(), ray.getY() - 0.1, ray.getZ());
        MapColor floor = ray.level().getBlockState(under).getMapColor(ray.level(), under);
        int colour = floor == MapColor.NONE || floor == MapColor.WATER ? MapColor.SAND.col : floor.col;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(SAND), light, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color((int) (255 * buried), colour));
    }
}
