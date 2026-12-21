package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guineapig.GuineaPigEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a guinea pig in its coat; a pup small. */
public class GuineaPigRenderer extends MobRenderer<GuineaPigEntity, GuineaPigModel> {
    private static final Map<GuineaPigEntity.Coat, ResourceLocation> COATS = new EnumMap<>(GuineaPigEntity.Coat.class);
    private static final float PUP_SCALE = 0.55F;

    static {
        for (GuineaPigEntity.Coat coat : GuineaPigEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/guinea_pig/" + coat.getSerializedName() + ".png"));
        }
    }

    public GuineaPigRenderer(EntityRendererProvider.Context context) {
        super(context, new GuineaPigModel(context.bakeLayer(GuineaPigModel.LAYER)), 0.25F);
    }

    @Override
    public ResourceLocation getTextureLocation(GuineaPigEntity pig) {
        return COATS.get(pig.getCoat());
    }

    @Override
    protected void scale(GuineaPigEntity pig, PoseStack pose, float partialTick) {
        if (pig.isBaby()) {
            pose.scale(PUP_SCALE, PUP_SCALE, PUP_SCALE);
        }
    }

    @Override
    public void render(GuineaPigEntity pig, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = pig.isBaby() ? 0.14F : 0.25F;
        super.render(pig, entityYaw, partialTick, pose, buffers, light);
    }
}
