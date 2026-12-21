package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.pony.PonyEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.Markings;
import net.minecraft.world.entity.animal.horse.Variant;

/**
 * Draws a pony in vanilla's horse coats and markings, on {@link PonyModel}, a little smaller than a horse (its breed's size on
 * top of that comes from its scale). An Exmoor wears its pale mealy muzzle, eye rings and belly over the coat.
 */
public class PonyRenderer extends AbstractHorseRenderer<PonyEntity, PonyModel> {
    /** How big a pony is drawn against a horse, before its breed's size. */
    public static final float SCALE = 0.85F;
    private static final ResourceLocation[] COATS = new ResourceLocation[Variant.values().length];
    private static final ResourceLocation[] MARKINGS = new ResourceLocation[Markings.values().length];
    private static final ResourceLocation EXMOOR = ReikosFarming.id("textures/entity/pony/exmoor_mealy.png");

    static {
        for (Variant variant : Variant.values()) {
            COATS[variant.ordinal()] = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_" + variant.getSerializedName() + ".png");
        }
        MARKINGS[Markings.WHITE.ordinal()] = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_markings_white.png");
        MARKINGS[Markings.WHITE_FIELD.ordinal()] = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_markings_whitefield.png");
        MARKINGS[Markings.WHITE_DOTS.ordinal()] = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_markings_whitedots.png");
        MARKINGS[Markings.BLACK_DOTS.ordinal()] = ResourceLocation.withDefaultNamespace("textures/entity/horse/horse_markings_blackdots.png");
    }

    public PonyRenderer(EntityRendererProvider.Context context) {
        super(context, new PonyModel(context.bakeLayer(PonyModel.LAYER)), SCALE);
        addLayer(new MarkingsLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(PonyEntity pony) {
        return COATS[pony.getVariant().ordinal()];
    }

    @Override
    public void render(PonyEntity pony, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = pony.isBaby() ? 0.4F : 0.6F;
        super.render(pony, entityYaw, partialTick, pose, buffers, light);
    }

    /** The pony's markings (vanilla's horse markings), and an Exmoor's mealy points, drawn over its coat. */
    private static class MarkingsLayer extends RenderLayer<PonyEntity, PonyModel> {
        MarkingsLayer(RenderLayerParent<PonyEntity, PonyModel> parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, PonyEntity pony, float limbSwing, float limbSwingAmount,
                float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            if (pony.isInvisible()) {
                return;
            }
            int overlay = LivingEntityRenderer.getOverlayCoords(pony, 0.0F);
            ResourceLocation markings = MARKINGS[pony.getMarkings().ordinal()];
            if (markings != null) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(markings)), light, overlay);
            }
            if (pony.breed() == AnimalBreed.EXMOOR) {
                getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(EXMOOR)), light, overlay);
            }
        }
    }
}
