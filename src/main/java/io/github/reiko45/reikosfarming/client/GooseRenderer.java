package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.goose.GooseEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Draws a goose in its breed's plumage. Goslings are half size and fluffy, whatever breed they'll grow into. */
public class GooseRenderer extends MobRenderer<GooseEntity, GooseModel> {
    private static final Map<GooseEntity.Variant, ResourceLocation> PLUMAGES = new EnumMap<>(GooseEntity.Variant.class);
    private static final ResourceLocation GOSLING = ReikosFarming.id("textures/entity/goose/gosling.png");

    static {
        for (GooseEntity.Variant variant : GooseEntity.Variant.values()) {
            PLUMAGES.put(variant, ReikosFarming.id("textures/entity/goose/" + variant.getSerializedName() + ".png"));
        }
    }

    public GooseRenderer(EntityRendererProvider.Context context) {
        super(context, new GooseModel(context.bakeLayer(GooseModel.LAYER)), 0.4F);
    }

    @Override
    public ResourceLocation getTextureLocation(GooseEntity goose) {
        return goose.isBaby() ? GOSLING : PLUMAGES.get(goose.getVariant());
    }

    @Override
    protected void scale(GooseEntity goose, PoseStack pose, float partialTick) {
        if (goose.isBaby()) {
            pose.scale(0.5F, 0.5F, 0.5F);
        }
    }

    /** How far its wings are raised: they beat while it's in the air, as a hen's do. */
    @Override
    protected float getBob(GooseEntity goose, float partialTick) {
        float flap = Mth.lerp(partialTick, goose.oFlap, goose.flap);
        float flapSpeed = Mth.lerp(partialTick, goose.oFlapSpeed, goose.flapSpeed);
        return (Mth.sin(flap) + 1.0F) * flapSpeed;
    }

    @Override
    public void render(GooseEntity goose, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = goose.isBaby() ? 0.2F : 0.4F;
        super.render(goose, entityYaw, partialTick, pose, buffers, light);
    }
}
