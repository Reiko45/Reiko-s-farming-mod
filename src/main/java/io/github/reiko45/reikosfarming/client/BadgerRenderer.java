package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.badger.BadgerEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Draws a badger in its coat; a cub small. */
public class BadgerRenderer extends MobRenderer<BadgerEntity, BadgerModel> {
    private static final Map<BadgerEntity.Coat, ResourceLocation> COATS = new EnumMap<>(BadgerEntity.Coat.class);
    private static final float CUB_SCALE = 0.5F;

    static {
        for (BadgerEntity.Coat coat : BadgerEntity.Coat.values()) {
            COATS.put(coat, ReikosFarming.id("textures/entity/badger/" + coat.getSerializedName() + ".png"));
        }
    }

    public BadgerRenderer(EntityRendererProvider.Context context) {
        super(context, new BadgerModel(context.bakeLayer(BadgerModel.LAYER)), 0.35F);
    }

    @Override
    public ResourceLocation getTextureLocation(BadgerEntity badger) {
        return COATS.get(badger.getCoat());
    }

    @Override
    protected void scale(BadgerEntity badger, PoseStack pose, float partialTick) {
        if (badger.isBaby()) {
            pose.scale(CUB_SCALE, CUB_SCALE, CUB_SCALE);
        }
    }

    @Override
    public void render(BadgerEntity badger, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = badger.isBaby() ? 0.18F : 0.35F;
        super.render(badger, entityYaw, partialTick, pose, buffers, light);
    }
}
