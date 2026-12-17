package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.plough.HorseHarrowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a Horse Harrow, its tines standing in the soil or laid back with it riding on its bars, and its traces (see
 * {@link HorseImplementRenderer}).
 */
public class HorseHarrowRenderer extends HorseImplementRenderer<HorseHarrowEntity> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/horse_harrow.png");
    private static final int[] STRAP_PATCH = {HorseHarrowModel.STRAP_U, HorseHarrowModel.STRAP_V, 8, 4,
            HorseHarrowModel.TEXTURE_WIDTH, HorseHarrowModel.TEXTURE_HEIGHT};
    /** How far it settles when its tines lie back, in pixels: down onto its bars. */
    private static final float SETTLE = 2.6F;

    private final HorseHarrowModel model;

    public HorseHarrowRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new HorseHarrowModel(context.bakeLayer(HorseHarrowModel.LAYER));
        this.shadowRadius = 1.2F;
    }

    @Override
    protected ResourceLocation texture() {
        return TEXTURE;
    }

    @Override
    protected int[] strapPatch() {
        return STRAP_PATCH;
    }

    @Override
    protected void renderBody(HorseHarrowEntity harrow, float partialTick, PoseStack pose, MultiBufferSource buffers, int packedLight) {
        float raised = harrow.raised(partialTick);
        pose.translate(0.0F, -SETTLE * PIXEL * raised, 0.0F);
        pose.scale(-1.0F, -1.0F, 1.0F); // model space: -y up, +x to its right
        model.setupAnim(raised);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)), packedLight, OverlayTexture.NO_OVERLAY);
    }

    @Override
    protected Vec3 whippletreeEnd(HorseHarrowEntity harrow, int side, float yaw, float partialTick) {
        return pointAt(side * HorseHarrowModel.WHIPPLETREE_SIDE, HorseHarrowModel.WHIPPLETREE_HEIGHT
                - SETTLE * harrow.raised(partialTick), HorseHarrowModel.WHIPPLETREE_FORWARD, yaw);
    }
}
