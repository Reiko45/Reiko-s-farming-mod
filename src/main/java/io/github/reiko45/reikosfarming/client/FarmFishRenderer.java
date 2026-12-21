package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.fishfarm.FarmFishEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a farmed fish: a carp, trout, catfish or tilapia (and koi, see {@link KoiRenderer}). Fry are half size and paler, with
 * their markings only just showing.
 */
public class FarmFishRenderer extends MobRenderer<FarmFishEntity, FarmFishModel> {
    private final ResourceLocation texture;
    private final ResourceLocation fryTexture;

    protected FarmFishRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name) {
        super(context, new FarmFishModel(context.bakeLayer(layer)), 0.3F);
        this.texture = ReikosFarming.id("textures/entity/fish/" + name + ".png");
        this.fryTexture = ReikosFarming.id("textures/entity/fish/" + name + "_fry.png");
    }

    public static FarmFishRenderer carp(EntityRendererProvider.Context context) {
        return new FarmFishRenderer(context, FarmFishModel.CARP_LAYER, "carp");
    }

    public static FarmFishRenderer trout(EntityRendererProvider.Context context) {
        return new FarmFishRenderer(context, FarmFishModel.TROUT_LAYER, "trout");
    }

    public static FarmFishRenderer catfish(EntityRendererProvider.Context context) {
        return new FarmFishRenderer(context, FarmFishModel.CATFISH_LAYER, "catfish");
    }

    public static FarmFishRenderer tilapia(EntityRendererProvider.Context context) {
        return new FarmFishRenderer(context, FarmFishModel.TILAPIA_LAYER, "tilapia");
    }

    @Override
    public ResourceLocation getTextureLocation(FarmFishEntity fish) {
        return fish.isFry() ? fryTexture : texture;
    }

    @Override
    protected void scale(FarmFishEntity fish, PoseStack pose, float partialTick) {
        if (fish.isFry()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    /** It wags as it swims, and lies on its side flopping when out of the water, like a cod. */
    @Override
    protected void setupRotations(FarmFishEntity fish, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(fish, pose, bob, yBodyRot, partialTick, scale);
        pose.mulPose(Axis.YP.rotationDegrees(4.3F * Mth.sin(0.6F * bob)));
        if (!fish.isInWater()) {
            pose.translate(0.1F, 0.1F, -0.1F);
            pose.mulPose(Axis.ZP.rotationDegrees(90.0F));
        }
    }

    @Override
    public void render(FarmFishEntity fish, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = fish.isFry() ? 0.15F : 0.3F;
        super.render(fish, entityYaw, partialTick, pose, buffers, light);
    }
}
