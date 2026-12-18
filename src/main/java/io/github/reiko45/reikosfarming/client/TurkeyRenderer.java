package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.turkey.TurkeyEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Draws a turkey in its plumage, or a turkey of a breed in its breed's. Poults are half size and fluffy, whatever colour they'll
 * grow into. (A Broad Breasted White is bigger by its scale.)
 */
public class TurkeyRenderer extends MobRenderer<TurkeyEntity, TurkeyModel> {
    private static final Map<TurkeyEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(TurkeyEntity.Variant.class);
    private static final ResourceLocation POULT = ReikosFarming.id("textures/entity/turkey/poult.png");

    static {
        for (TurkeyEntity.Variant variant : TurkeyEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/turkey/" + variant.getSerializedName() + ".png"));
        }
    }

    public TurkeyRenderer(EntityRendererProvider.Context context) {
        super(context, new TurkeyModel(context.bakeLayer(TurkeyModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(TurkeyEntity turkey) {
        if (turkey.isBaby()) {
            return POULT;
        }
        ResourceLocation breed = BreedTextures.skin(turkey);
        return breed != null ? breed : PLUMAGES.get(turkey.getVariant());
    }

    @Override
    protected void scale(TurkeyEntity turkey, PoseStack pose, float partialTick) {
        if (turkey.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(TurkeyEntity turkey, float partialTick) {
        float flap = Mth.lerp(partialTick, turkey.oFlap, turkey.flap);
        float flapSpeed = Mth.lerp(partialTick, turkey.oFlapSpeed, turkey.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(TurkeyEntity turkey, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = turkey.isBaby() ? 0.2F : 0.4F;
        super.render(turkey, entityYaw, partialTick, pose, buffers, light);
    }
}
