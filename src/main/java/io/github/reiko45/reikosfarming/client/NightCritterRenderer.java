package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.critter.NightCritter;
import io.github.reiko45.reikosfarming.critter.OpossumEntity;
import io.github.reiko45.reikosfarming.critter.RaccoonEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a raccoon, skunk or opossum in its coat ({@code textures/entity/<kind>/<coat>.png}); a baby at half size. An opossum
 * playing dead is tipped over onto its side.
 */
public class NightCritterRenderer<T extends NightCritter, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private static final float BABY_SCALE = 0.5F;

    private final String kind;
    private final float scale;
    private final Map<String, ResourceLocation> textures = new HashMap<>();

    public NightCritterRenderer(EntityRendererProvider.Context context, M model, String kind, float scale, float shadow) {
        super(context, model, shadow);
        this.kind = kind;
        this.scale = scale;
    }

    /** A raccoon's renderer, with what it carries drawn in its hands. */
    public static NightCritterRenderer<RaccoonEntity, RaccoonModel> raccoon(EntityRendererProvider.Context context) {
        NightCritterRenderer<RaccoonEntity, RaccoonModel> renderer = new NightCritterRenderer<>(context,
                new RaccoonModel(context.bakeLayer(RaccoonModel.LAYER)), "raccoon", 1.0F, 0.35F);
        renderer.addLayer(new HeldFoodLayer(renderer, context.getItemInHandRenderer()));
        return renderer;
    }

    @Override
    public ResourceLocation getTextureLocation(T critter) {
        return textures.computeIfAbsent(critter.variantName(),
                coat -> ReikosFarming.id("textures/entity/" + kind + "/" + coat + ".png"));
    }

    @Override
    protected void scale(T critter, PoseStack pose, float partialTick) {
        float size = critter.isBaby() ? scale * BABY_SCALE : scale;
        pose.scale(size, size, size);
    }

    @Override
    protected void setupRotations(T critter, PoseStack pose, float bob, float yBodyRot, float partialTick, float scale) {
        super.setupRotations(critter, pose, bob, yBodyRot, partialTick, scale);
        if (critter instanceof OpossumEntity opossum) {
            float keel = opossum.getKeel(partialTick);
            if (keel > 0.0F) {
                // Keeled over on its side, like the dead.
                pose.translate(0.0F, 0.2F * keel * scale, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(90.0F * keel));
            }
        }
    }

    @Override
    public void render(T critter, float entityYaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        shadowRadius = critter.isBaby() ? 0.15F : 0.3F;
        super.render(critter, entityYaw, partialTick, pose, buffers, light);
    }

    /** What a raccoon has taken, held up between its hands. */
    private static final class HeldFoodLayer extends RenderLayer<RaccoonEntity, RaccoonModel> {
        private final ItemInHandRenderer itemInHandRenderer;

        HeldFoodLayer(RenderLayerParent<RaccoonEntity, RaccoonModel> parent, ItemInHandRenderer itemInHandRenderer) {
            super(parent);
            this.itemInHandRenderer = itemInHandRenderer;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, RaccoonEntity raccoon, float limbSwing,
                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
            ItemStack held = raccoon.loot();
            if (held.isEmpty()) {
                return;
            }
            pose.pushPose();
            getParentModel().translateToHands(pose);
            if (raccoon.getBusy() == RaccoonEntity.WASHING) {
                // Dabbled about: turned over and over in its hands.
                pose.mulPose(Axis.YP.rotationDegrees(ageInTicks * 12.0F));
            }
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(0.7F, 0.7F, 0.7F);
            itemInHandRenderer.renderItem(raccoon, held, ItemDisplayContext.GROUND, false, pose, buffers, light);
            pose.popPose();
        }
    }
}
