package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.peafowl.PeafowlEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a peafowl in its plumage (or, of a breed, in its breed's): a peacock at 0.85 size, a peahen a little smaller, a chick half
 * a peahen, downy buff whatever it grows into. One roosting on a fence or a wall sits on its rail, as a guinea fowl does.
 */
public class PeafowlRenderer extends MobRenderer<PeafowlEntity, PeafowlModel> {
    private static final Map<PeafowlEntity.Variant, ResourceLocation> PEACOCKS = new EnumMap<>(PeafowlEntity.Variant.class);
    private static final Map<PeafowlEntity.Variant, ResourceLocation> PEAHENS = new EnumMap<>(PeafowlEntity.Variant.class);
    private static final ResourceLocation CHICK = ReikosFarming.id("textures/entity/peafowl/peachick.png");
    private static final float PEACOCK_SCALE = 0.85F;
    private static final float PEAHEN_SCALE = 0.78F;

    static {
        for (PeafowlEntity.Variant variant : PeafowlEntity.Variant.values()) {
            PEACOCKS.put(variant, ReikosFarming.id("textures/entity/peafowl/peacock_" + variant.getSerializedName() + ".png"));
            PEAHENS.put(variant, ReikosFarming.id("textures/entity/peafowl/peahen_" + variant.getSerializedName() + ".png"));
        }
    }

    public PeafowlRenderer(EntityRendererProvider.Context context) {
        super(context, new PeafowlModel(context.bakeLayer(PeafowlModel.LAYER)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(PeafowlEntity peafowl) {
        if (peafowl.isBaby()) {
            return CHICK;
        }
        ResourceLocation breed = BreedTextures.skin(peafowl, !peafowl.isMale());
        return breed != null ? breed : (peafowl.isMale() ? PEACOCKS : PEAHENS).get(peafowl.getVariant());
    }

    @Override
    protected void scale(PeafowlEntity peafowl, PoseStack pose, float partialTick) {
        float scale = peafowl.isBaby() ? PEAHEN_SCALE * 0.5F : peafowl.isMale() ? PEACOCK_SCALE : PEAHEN_SCALE;
        pose.scale(scale, scale, scale);
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(PeafowlEntity peafowl, float partialTick) {
        float flap = Mth.lerp(partialTick, peafowl.oFlap, peafowl.flap);
        float flapSpeed = Mth.lerp(partialTick, peafowl.oFlapSpeed, peafowl.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(PeafowlEntity peafowl, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = peafowl.isBaby() ? 0.18F : 0.35F;
        double drop = GuineaFowlRenderer.perchDrop(peafowl);
        if (drop <= 0.0) {
            super.render(peafowl, entityYaw, partialTick, pose, buffers, light);
            return;
        }
        pose.pushPose();
        pose.translate(0.0, -drop, 0.0);
        super.render(peafowl, entityYaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
