package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.insect.ButterflyEntity;
import io.github.reiko45.reikosfarming.insect.ButterflyKind;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a butterfly in its kind's colours, at half the model's size. */
public class ButterflyRenderer extends MobRenderer<ButterflyEntity, ButterflyModel> {
    private static final Map<ButterflyKind, ResourceLocation> WINGS = new EnumMap<>(ButterflyKind.class);

    static {
        for (ButterflyKind kind : ButterflyKind.values()) {
            WINGS.put(kind, ReikosFarming.id("textures/entity/butterfly/" + kind.getSerializedName() + ".png"));
        }
    }

    public ButterflyRenderer(EntityRendererProvider.Context context) {
        super(context, new ButterflyModel(context.bakeLayer(ButterflyModel.LAYER)), 0.1F);
    }

    @Override
    protected void scale(ButterflyEntity butterfly, PoseStack poseStack, float partialTick) {
        poseStack.scale(0.65F, 0.65F, 0.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(ButterflyEntity butterfly) {
        return WINGS.get(butterfly.getKind());
    }
}
