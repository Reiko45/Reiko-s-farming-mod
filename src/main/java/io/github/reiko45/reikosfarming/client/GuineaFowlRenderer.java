package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a guinea fowl in its colour, at 0.8 size. Keets are half that, striped brown, whatever colour they'll grow into. */
public class GuineaFowlRenderer extends MobRenderer<GuineaFowlEntity, GuineaFowlModel> {
    private static final Map<GuineaFowlEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(GuineaFowlEntity.Variant.class);
    private static final ResourceLocation KEET = ReikosFarming.id("textures/entity/guinea_fowl/keet.png");
    private static final float SCALE = 0.8F;

    static {
        for (GuineaFowlEntity.Variant variant : GuineaFowlEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/guinea_fowl/" + variant.getSerializedName() + ".png"));
        }
    }

    public GuineaFowlRenderer(EntityRendererProvider.Context context) {
        super(context, new GuineaFowlModel(context.bakeLayer(GuineaFowlModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(GuineaFowlEntity guinea) {
        return guinea.isBaby() ? KEET : PLUMAGES.get(guinea.getVariant());
    }

    @Override
    protected void scale(GuineaFowlEntity guinea, PoseStack pose, float partialTick) {
        float scale = guinea.isBaby() ? SCALE * 0.5F : SCALE;
        pose.scale(scale, scale, scale);
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(GuineaFowlEntity guinea, float partialTick) {
        float flap = Mth.lerp(partialTick, guinea.oFlap, guinea.flap);
        float flapSpeed = Mth.lerp(partialTick, guinea.oFlapSpeed, guinea.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(GuineaFowlEntity guinea, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = guinea.isBaby() ? 0.15F : 0.3F;
        super.render(guinea, entityYaw, partialTick, pose, buffers, light);
    }
}
