package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.ferret.FerretEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a ferret in its coat, with its eyes shut while it sleeps; a kit small. */
public class FerretRenderer extends MobRenderer<FerretEntity, FerretModel> {
    private static final Map<FerretEntity.Coat, ResourceLocation> COATS = new EnumMap<>(FerretEntity.Coat.class);
    private static final Map<FerretEntity.Coat, ResourceLocation> SLEEPING = new EnumMap<>(FerretEntity.Coat.class);
    private static final float SCALE = 0.85F;
    private static final float KIT_SCALE = 0.6F;

    static {
        for (FerretEntity.Coat coat : FerretEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/ferret/" + coat.getSerializedName() + ".png"));
            SLEEPING.put(coat, ReikosFarming.id("textures/entity/ferret/" + coat.getSerializedName() + "_sleeping.png"));
        }
    }

    public FerretRenderer(EntityRendererProvider.Context context) {
        super(context, new FerretModel(context.bakeLayer(FerretModel.LAYER)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(FerretEntity ferret) {
        return (ferret.isInSittingPose() ? SLEEPING : COATS).get(ferret.getCoat());
    }

    @Override
    protected void scale(FerretEntity ferret, PoseStack pose, float partialTick) {
        float scale = ferret.isBaby() ? KIT_SCALE * SCALE : SCALE;
        pose.scale(scale, scale, scale);
    }

    @Override
    public void render(FerretEntity ferret, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = ferret.isBaby() ? 0.15F : 0.3F;
        super.render(ferret, entityYaw, partialTick, pose, buffers, light);
    }
}
