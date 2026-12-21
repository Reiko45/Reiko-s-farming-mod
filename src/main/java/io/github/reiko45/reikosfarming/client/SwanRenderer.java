package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a swan in its plumage: a white mute swan, a black swan or a whooper. Cygnets are small and fluffy grey, whatever they'll
 * grow into. Out on the water a swan sits low, the waterline halfway up its sides.
 */
public class SwanRenderer extends MobRenderer<SwanEntity, SwanModel> {
    private static final Map<SwanEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(SwanEntity.Variant.class);
    private static final ResourceLocation CYGNET = ReikosFarming.id("textures/entity/swan/cygnet.png");
    /** How small a cygnet is drawn. */
    private static final float CYGNET_SCALE = 0.45F;
    /** How far a swan sinks into the water it floats on, in blocks. */
    private static final float FLOAT_DEPTH = 0.18F;

    static {
        for (SwanEntity.Variant variant : SwanEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/swan/" + variant.getSerializedName() + ".png"));
        }
    }

    public SwanRenderer(EntityRendererProvider.Context context) {
        super(context, new SwanModel(context.bakeLayer(SwanModel.LAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(SwanEntity swan) {
        return swan.isBaby() ? CYGNET : PLUMAGES.get(swan.getVariant());
    }

    @Override
    protected void scale(SwanEntity swan, PoseStack pose, float partialTick) {
        if (swan.isBaby()) {
            pose.scale(CYGNET_SCALE, CYGNET_SCALE, CYGNET_SCALE);
        }
    }

    /** How far its wings are raised: they beat while it's in the air. */
    @Override
    protected float getBob(SwanEntity swan, float partialTick) {
        float flap = Mth.lerp(partialTick, swan.oFlap, swan.flap);
        float flapSpeed = Mth.lerp(partialTick, swan.oFlapSpeed, swan.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(SwanEntity swan, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = swan.isBaby() ? 0.2F : 0.5F;
        pose.pushPose();
        if (swan.isInWater() && !swan.isPassenger()) {
            pose.translate(0.0F, -FLOAT_DEPTH * (swan.isBaby() ? CYGNET_SCALE : 1.0F), 0.0F);
        }
        super.render(swan, entityYaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
