package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gamebird.GameBirdEntity;
import io.github.reiko45.reikosfarming.gamebird.PartridgeEntity;
import io.github.reiko45.reikosfarming.gamebird.PheasantEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws a pheasant (a cock in his finery, a hen in mottled buff) or a partridge in its plumage, at 0.7 size. Chicks are half that,
 * in striped brown down.
 */
public class GameBirdRenderer<T extends GameBirdEntity> extends MobRenderer<T, GameBirdModel<T>> {
    public static final float SCALE = 0.7F;
    private static final ResourceLocation PHEASANT_CHICK = ReikosFarming.id("textures/entity/pheasant/chick.png");
    private static final ResourceLocation PARTRIDGE_CHICK = ReikosFarming.id("textures/entity/partridge/chick.png");

    public GameBirdRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer) {
        super(context, new GameBirdModel<>(context.bakeLayer(layer)), 0.3F);
    }

    public static GameBirdRenderer<PheasantEntity> pheasant(EntityRendererProvider.Context context) {
        return new GameBirdRenderer<>(context, GameBirdModel.PHEASANT);
    }

    public static GameBirdRenderer<PartridgeEntity> partridge(EntityRendererProvider.Context context) {
        return new GameBirdRenderer<>(context, GameBirdModel.PARTRIDGE);
    }

    /** The skin of {@code bird}: a pheasant's by sex and plumage, a partridge's by plumage, or a chick's. */
    public static ResourceLocation texture(GameBirdEntity bird) {
        return texture(bird instanceof PheasantEntity, bird.variantName(bird.getVariantId()), bird.isMale(), bird.isBaby());
    }

    /** The skin of a pheasant (or a partridge) of plumage {@code variant}, a cock or a hen, or a chick. */
    public static ResourceLocation texture(boolean pheasant, String variant, boolean male, boolean chick) {
        if (chick) {
            return pheasant ? PHEASANT_CHICK : PARTRIDGE_CHICK;
        }
        return pheasant ? ReikosFarming.id("textures/entity/pheasant/" + variant + (male ? "_cock" : "_hen") + ".png")
                : ReikosFarming.id("textures/entity/partridge/" + variant + ".png");
    }

    @Override
    public ResourceLocation getTextureLocation(T bird) {
        return texture(bird);
    }

    @Override
    protected void scale(T bird, PoseStack pose, float partialTick) {
        float scale = bird.isBaby() ? SCALE * 0.5F : SCALE;
        pose.scale(scale, scale, scale);
    }
}
