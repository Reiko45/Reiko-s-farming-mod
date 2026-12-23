package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a barn owl: its eyes shut while it roosts, and its wings beating in flight. */
public class BarnOwlRenderer extends MobRenderer<BarnOwlEntity, BarnOwlModel> {
    private static final ResourceLocation AWAKE = ReikosFarming.id("textures/entity/barn_owl/barn_owl.png");
    private static final ResourceLocation ASLEEP = ReikosFarming.id("textures/entity/barn_owl/barn_owl_sleeping.png");
    private static final float SCALE = 0.8F;

    public BarnOwlRenderer(EntityRendererProvider.Context context) {
        super(context, new BarnOwlModel(context.bakeLayer(BarnOwlModel.LAYER)), 0.3F);
    }

    /** The model is drawn a fifth smaller than its pixels, so the bird fits its box with a detailed face. */
    @Override
    protected void scale(BarnOwlEntity owl, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(BarnOwlEntity owl) {
        return owl.isResting() ? ASLEEP : AWAKE;
    }
}
