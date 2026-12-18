package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.duck.DuckEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a duck in its plumage, or its breed's. Ducklings are half size and fluffy yellow, whatever they'll grow into.
 */
public class DuckRenderer extends MobRenderer<DuckEntity, DuckModel> {
    /** How far an Indian Runner tips back to stand tall, in degrees. */
    private static final float RUNNER_STANCE = 35.0F;
    private static final Map<DuckEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(DuckEntity.Variant.class);
    private static final ResourceLocation DUCKLING = ReikosFarming.id("textures/entity/duck/duckling.png");

    static {
        for (DuckEntity.Variant variant : DuckEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/duck/" + variant.getSerializedName() + ".png"));
        }
    }

    public DuckRenderer(EntityRendererProvider.Context context) {
        super(context, new DuckModel(context.bakeLayer(DuckModel.LAYER)), 0.3F);
    }

    /** A duckling's fluff, a breed's plumage, or else the duck's own. */
    @Override
    public ResourceLocation getTextureLocation(DuckEntity duck) {
        if (duck.isBaby()) {
            return DUCKLING;
        }
        ResourceLocation breed = BreedTextures.skin(duck);
        return breed != null ? breed : PLUMAGES.get(duck.getVariant());
    }

    /**
     * Ducklings are half size. An Indian Runner stands tall, like a bottle on legs: tipped back onto its tail and a little
     * slimmer; a Pekin is a big duck and a Muscovy a heavy one.
     */
    @Override
    protected void scale(DuckEntity duck, PoseStack pose, float partialTick) {
        if (duck.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
            return;
        }
        switch (Breeds.breed(duck)) {
            case INDIAN_RUNNER -> {
                // Here the pose's origin is at its feet: turning it about x there tips it up onto its tail.
                pose.mulPose(Axis.XP.rotationDegrees(-RUNNER_STANCE));
                pose.scale(0.9F, 1.1F, 0.9F);
            }
            case PEKIN -> pose.scale(1.12F, 1.12F, 1.12F);
            case MUSCOVY -> pose.scale(1.15F, 1.08F, 1.15F);
            default -> {
            }
        }
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(DuckEntity duck, float partialTick) {
        float flap = Mth.lerp(partialTick, duck.oFlap, duck.flap);
        float flapSpeed = Mth.lerp(partialTick, duck.oFlapSpeed, duck.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(DuckEntity duck, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = duck.isBaby() ? 0.15F : 0.3F;
        super.render(duck, entityYaw, partialTick, pose, buffers, light);
    }
}
