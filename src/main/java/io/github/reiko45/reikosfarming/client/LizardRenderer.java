package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reptile.LizardEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a lizard of its kind; a hatchling small. */
public class LizardRenderer extends MobRenderer<LizardEntity, LizardModel> {
    private static final Map<LizardEntity.Kind, ResourceLocation> TEXTURES = new EnumMap<>(LizardEntity.Kind.class);
    private static final float SCALE = 0.55F;
    private static final float YOUNG_SCALE = 0.5F;
    private static final float SHADOW = 0.15F;

    static {
        for (LizardEntity.Kind kind : LizardEntity.Kind.values()) {
            TEXTURES.put(kind, ReikosFarming.id("textures/entity/lizard/" + kind.getSerializedName() + ".png"));
        }
    }

    public LizardRenderer(EntityRendererProvider.Context context) {
        super(context, new LizardModel(context.bakeLayer(LizardModel.LAYER)), SHADOW);
    }

    @Override
    public ResourceLocation getTextureLocation(LizardEntity animal) {
        return TEXTURES.get(animal.getKind());
    }

    @Override
    protected void scale(LizardEntity animal, PoseStack pose, float partialTick) {
        float scale = animal.isBaby() ? SCALE * YOUNG_SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(LizardEntity animal, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = animal.isBaby() ? SHADOW * YOUNG_SCALE : SHADOW;
        super.render(animal, entityYaw, partialTick, pose, buffers, light);
    }
}
