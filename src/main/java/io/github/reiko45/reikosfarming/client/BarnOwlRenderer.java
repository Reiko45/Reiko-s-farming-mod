package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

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

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(BarnOwlEntity owl, float partialTick) {
        float flap = Mth.lerp(partialTick, owl.oFlap, owl.flap);
        float speed = Mth.lerp(partialTick, owl.oFlapSpeed, owl.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }
}
