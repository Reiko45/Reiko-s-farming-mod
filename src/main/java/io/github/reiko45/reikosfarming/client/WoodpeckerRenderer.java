package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.woodpecker.WoodpeckerEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a downy, a red-headed or a pileated woodpecker, clinging to its trunk, drumming, or on the wing. */
public class WoodpeckerRenderer extends MobRenderer<WoodpeckerEntity, WoodpeckerModel> {
    public WoodpeckerRenderer(EntityRendererProvider.Context context) {
        super(context, new WoodpeckerModel(context.bakeLayer(WoodpeckerModel.LAYER)), 0.15F);
    }

    /** A downy is no bigger than a sparrow, a pileated as big as a crow. */
    @Override
    protected void scale(WoodpeckerEntity bird, PoseStack poseStack, float partialTick) {
        float scale = switch (bird.kind()) {
            case DOWNY -> 0.55F;
            case RED_HEADED -> 0.68F;
            case PILEATED -> 0.92F;
        };
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(WoodpeckerEntity bird) {
        // Red-headed woodpeckers look alike; the others' males have the more red.
        String sex = bird.kind() == WoodpeckerEntity.Kind.RED_HEADED ? "" : bird.isFemale() ? "_female" : "_male";
        return ReikosFarming.id("textures/entity/woodpecker/" + bird.kindName() + sex + ".png");
    }

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(WoodpeckerEntity bird, float partialTick) {
        float flap = Mth.lerp(partialTick, bird.oFlap, bird.flap);
        float speed = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }
}
