package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.petdog.BallEntity;
import io.github.reiko45.reikosfarming.petdog.PetDogs;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The Ball, as round as a few boxes make it: in the air, tumbling, and in a dog's mouth. */
public final class BallModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("ball"), "main");
    private static final ResourceLocation TEXTURE = ReikosFarming.id("textures/entity/ball.png");

    private final ModelPart ball;

    BallModel(ModelPart root) {
        ball = root.getChild("ball");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeDeformation tight = new CubeDeformation(-0.35F);
        mesh.getRoot().addOrReplaceChild("ball", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.0F, -1.5F, -1.5F, 4.0F, 3.0F, 3.0F, tight)
                .texOffs(14, 0).addBox(-1.5F, -2.0F, -1.5F, 3.0F, 4.0F, 3.0F, tight)
                .texOffs(0, 7).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 3.0F, 4.0F, tight), PartPose.ZERO);
        return LayerDefinition.create(mesh, 32, 16);
    }

    void draw(PoseStack pose, MultiBufferSource buffers, int light) {
        ball.render(pose, buffers.getBuffer(RenderType.entityCutout(TEXTURE)), light, OverlayTexture.NO_OVERLAY);
    }

    /** One that has been thrown, head over heels through the air. */
    static final class Renderer extends EntityRenderer<BallEntity> {
        private final BallModel model;

        Renderer(EntityRendererProvider.Context context) {
            super(context);
            model = new BallModel(context.bakeLayer(LAYER));
            shadowRadius = 0.12F;
        }

        @Override
        public void render(BallEntity ball, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.translate(0.0F, 0.125F, 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(-ball.getViewYRot(partialTick)));
            pose.mulPose(Axis.XP.rotationDegrees((ball.tickCount + partialTick) * 24.0F));
            model.draw(pose, buffers, light);
            pose.popPose();
            super.render(ball, yaw, partialTick, pose, buffers, light);
        }

        @Override
        public ResourceLocation getTextureLocation(BallEntity ball) {
            return TEXTURE;
        }
    }

    /** What a dog has in its mouth: a Ball as round as it is, and anything else as {@link MouthItemLayer} does. */
    static final class InMouth<T extends LivingEntity, M extends EntityModel<T> & MouthItemLayer.Mouth<T>> extends MouthItemLayer<T, M> {
        private final Function<T, ItemStack> carried;
        private final BallModel model;

        InMouth(RenderLayerParent<T, M> parent, EntityRendererProvider.Context context, Function<T, ItemStack> carried, float scale) {
            super(parent, context.getItemInHandRenderer(), carried, scale);
            this.carried = carried;
            model = new BallModel(context.bakeLayer(LAYER));
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, T animal, float limbSwing, float limbSwingAmount, float partialTick,
                float ageInTicks, float netHeadYaw, float headPitch) {
            if (!carried.apply(animal).is(PetDogs.BALL.get())) {
                super.render(pose, buffers, light, animal, limbSwing, limbSwingAmount, partialTick, ageInTicks, netHeadYaw, headPitch);
                return;
            }
            pose.pushPose();
            getParentModel().translateToMouth(animal, pose);
            pose.translate(0.0F, -0.03F, -0.04F);
            model.draw(pose, buffers, light);
            pose.popPose();
        }
    }
}
