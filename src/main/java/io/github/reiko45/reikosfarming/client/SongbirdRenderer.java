package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.songbird.SongbirdEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a robin, a cardinal (the hen in her warm brown) or a blue jay, its wings beating in flight and folded when it sits. */
public class SongbirdRenderer extends MobRenderer<SongbirdEntity, SongbirdModel> {
    private static final ResourceLocation ROBIN = ReikosFarming.id("textures/entity/songbird/robin.png");
    private static final ResourceLocation CARDINAL = ReikosFarming.id("textures/entity/songbird/cardinal.png");
    private static final ResourceLocation CARDINAL_HEN = ReikosFarming.id("textures/entity/songbird/cardinal_female.png");
    private static final ResourceLocation BLUE_JAY = ReikosFarming.id("textures/entity/songbird/blue_jay.png");
    private static final float SCALE = 0.6F;
    /** A blue jay is a good deal bigger than a cardinal or a robin. */
    private static final float JAY_SCALE = 0.72F;

    public SongbirdRenderer(EntityRendererProvider.Context context) {
        super(context, new SongbirdModel(context.bakeLayer(SongbirdModel.LAYER)), 0.15F);
    }

    @Override
    protected void scale(SongbirdEntity bird, PoseStack poseStack, float partialTick) {
        float scale = bird.species() == SongbirdEntity.Species.BLUE_JAY ? JAY_SCALE : SCALE;
        poseStack.scale(scale, scale, scale);
    }

    @Override
    public ResourceLocation getTextureLocation(SongbirdEntity bird) {
        return switch (bird.species()) {
            case ROBIN -> ROBIN;
            case CARDINAL -> bird.isFemale() ? CARDINAL_HEN : CARDINAL;
            case BLUE_JAY -> BLUE_JAY;
        };
    }

    /** How far through its wing beat it is, like a parrot's. */
    @Override
    protected float getBob(SongbirdEntity bird, float partialTick) {
        float flap = Mth.lerp(partialTick, bird.oFlap, bird.flap);
        float speed = Mth.lerp(partialTick, bird.oFlapSpeed, bird.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * speed;
    }
}
