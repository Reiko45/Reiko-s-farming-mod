package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.breed.AnimalBreed;
import io.github.reiko45.reikosfarming.breed.Breeds;
import io.github.reiko45.reikosfarming.quail.QuailEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a quail in its plumage, or a quail of a breed in its breed's. Chicks are half size, striped and fluffy, whatever colour
 * they'll grow into. (A Jumbo is bigger, and a King quail smaller, by their scale.)
 */
public class QuailRenderer extends MobRenderer<QuailEntity, QuailModel> {
    private static final Map<QuailEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(QuailEntity.Variant.class);
    public static final ResourceLocation CHICK = ReikosFarming.id("textures/entity/quail/chick.png");

    static {
        for (QuailEntity.Variant variant : QuailEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/quail/" + variant.getSerializedName() + ".png"));
        }
    }

    public QuailRenderer(EntityRendererProvider.Context context) {
        super(context, new QuailModel(context.bakeLayer(QuailModel.LAYER)), 0.25F);
    }

    /** The texture of a quail of {@code variant} (in its breed's plumage, if it's of one), or of a chick. */
    public static ResourceLocation texture(QuailEntity.Variant variant, AnimalBreed breed, boolean baby) {
        if (baby) {
            return CHICK;
        }
        ResourceLocation skin = BreedTextures.skin(breed);
        return skin != null ? skin : PLUMAGES.get(variant);
    }

    @Override
    public ResourceLocation getTextureLocation(QuailEntity quail) {
        return texture(quail.getVariant(), Breeds.breed(quail), quail.isBaby());
    }

    @Override
    protected void scale(QuailEntity quail, PoseStack pose, float partialTick) {
        if (quail.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    /** How far its wings are raised: they whirr while it's in the air. */
    @Override
    protected float getBob(QuailEntity quail, float partialTick) {
        float flap = Mth.lerp(partialTick, quail.oFlap, quail.flap);
        float flapSpeed = Mth.lerp(partialTick, quail.oFlapSpeed, quail.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(QuailEntity quail, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = quail.isBaby() ? 0.15F : 0.25F;
        super.render(quail, entityYaw, partialTick, pose, buffers, light);
    }
}
