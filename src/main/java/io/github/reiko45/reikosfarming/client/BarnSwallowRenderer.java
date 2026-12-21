package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swallow.BarnSwallowEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a barn swallow: its wings beating and swept back in flight, folded past its tail when it sits. */
public class BarnSwallowRenderer extends MobRenderer<BarnSwallowEntity, BarnSwallowModel> {
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/barn_swallow.png");
    /** A young one fresh from the nest: duller, with a pale throat and short tail streamers. */
    private static final ResourceLocation YOUNG = ReikosFarming.id("textures/entity/barn_swallow_young.png");
    private static final float SCALE = 0.7F;

    public BarnSwallowRenderer(EntityRendererProvider.Context context) {
        super(context, new BarnSwallowModel(context.bakeLayer(BarnSwallowModel.LAYER)), 0.15F);
    }

    /** The model's pixels are drawn smaller than a block's sixteenth, so a slim little bird keeps a detailed head. */
    @Override
    protected void scale(BarnSwallowEntity swallow, PoseStack poseStack, float partialTick) {
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(BarnSwallowEntity swallow) {
        return swallow.isYoungLooking() ? YOUNG : TEXTURE;
    }

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(BarnSwallowEntity swallow, float partialTick) {
        float flap = Mth.lerp(partialTick, swallow.oFlap, swallow.flap);
        float speed = Mth.lerp(partialTick, swallow.oFlapSpeed, swallow.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }
}
