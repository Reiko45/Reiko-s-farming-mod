package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a crayfish in its colour: red, brown with pale claw spots, or blue. A young one is half the size. */
public class CrayfishRenderer extends MobRenderer<CrayfishEntity, CrayfishModel> {
    private static final Map<CrayfishEntity.Variant, ResourceLocation> TEXTURES = new EnumMap<>(CrayfishEntity.Variant.class);
    private static final float YOUNG_SCALE = 0.5F;

    static {
        for (CrayfishEntity.Variant variant : CrayfishEntity.Variant.values()) {
            TEXTURES.put(variant, ReikosFarming.id("textures/entity/crayfish/" + variant.getSerializedName() + ".png"));
        }
    }

    public CrayfishRenderer(EntityRendererProvider.Context context) {
        super(context, new CrayfishModel(context.bakeLayer(CrayfishModel.LAYER)), 0.2F);
    }

    @Override
    public ResourceLocation getTextureLocation(CrayfishEntity crayfish) {
        return TEXTURES.get(crayfish.getVariant());
    }

    @Override
    protected void scale(CrayfishEntity crayfish, PoseStack pose, float partialTick) {
        if (crayfish.isBaby()) {
            pose.scale(YOUNG_SCALE, YOUNG_SCALE, YOUNG_SCALE);
        }
    }

    @Override
    public void render(CrayfishEntity crayfish, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = crayfish.isBaby() ? 0.1F : 0.2F;
        super.render(crayfish, entityYaw, partialTick, pose, buffers, light);
    }
}
