package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ratite.RatiteEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws an ostrich or an emu. An ostrich cock is black with white plumes and a hen grey-brown (or, of a breed, in its breed's
 * colours: the bare neck and thighs pink-red on a Red-Necked, blue-grey on a Blue-Necked); emu cocks and hens look alike.
 * Chicks are drawn small, in their striped down.
 */
public class RatiteRenderer extends MobRenderer<RatiteEntity, RatiteModel<RatiteEntity>> {
    private final ResourceLocation cock;
    private final ResourceLocation hen;
    private final ResourceLocation chick;
    private final float shadow;
    private final float chickScale;

    private RatiteRenderer(EntityRendererProvider.Context context, RatiteModel<RatiteEntity> model, String name, boolean henLooksDifferent,
            float shadow, float chickScale) {
        super(context, model, shadow);
        this.cock = ReikosFarming.id("textures/entity/" + name + "/" + (henLooksDifferent ? "cock" : name) + ".png");
        this.hen = ReikosFarming.id("textures/entity/" + name + "/" + (henLooksDifferent ? "hen" : name) + ".png");
        this.chick = ReikosFarming.id("textures/entity/" + name + "/chick.png");
        this.shadow = shadow;
        this.chickScale = chickScale;
    }

    public static RatiteRenderer ostrich(EntityRendererProvider.Context context) {
        return new RatiteRenderer(context, new RatiteModel<>(context.bakeLayer(RatiteModel.OSTRICH_LAYER)), "ostrich", true, 0.6F, 0.4F);
    }

    public static RatiteRenderer emu(EntityRendererProvider.Context context) {
        return new RatiteRenderer(context, new RatiteModel<>(context.bakeLayer(RatiteModel.EMU_LAYER)), "emu", false, 0.5F, 0.45F);
    }

    @Override
    public ResourceLocation getTextureLocation(RatiteEntity bird) {
        if (bird.isBaby()) {
            return chick;
        }
        ResourceLocation breed = BreedTextures.skin(bird, bird.isHen());
        return breed != null ? breed : bird.isHen() ? hen : cock;
    }

    @Override
    protected void scale(RatiteEntity bird, PoseStack pose, float partialTick) {
        if (bird.isBaby()) {
            pose.scale(chickScale, chickScale, chickScale);
        }
    }

    @Override
    public void render(RatiteEntity bird, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = bird.isBaby() ? shadow * chickScale : shadow;
        super.render(bird, entityYaw, partialTick, pose, buffers, light);
    }
}
