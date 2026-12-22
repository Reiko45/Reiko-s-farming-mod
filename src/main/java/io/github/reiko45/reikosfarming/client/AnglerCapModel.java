package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.reiko45.reikosfarming.ReikosFarming;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.LivingEntity;

/** An Angler Cap on someone's head: a leather cap with a peak and ear flaps, and an anglerfish's light hanging before it, that shines. */
public class AnglerCapModel extends HumanoidModel<LivingEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("angler_cap"), "main");

    private final ModelPart rod;
    private final ModelPart rodTip;
    private final ModelPart lure;

    public AnglerCapModel(ModelPart root) {
        super(root);
        rod = head.getChild("rod");
        rodTip = rod.getChild("rod_tip");
        lure = rodTip.getChild("lure");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        for (String part : new String[] {"hat", "body", "right_arm", "left_arm", "right_leg", "left_leg"}) {
            root.addOrReplaceChild(part, CubeListBuilder.create(), PartPose.ZERO);
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -9.0F, -4.5F, 9.0F, 4.0F, 9.0F, new CubeDeformation(0.15F))
                        .texOffs(0, 13).addBox(-4.5F, -5.9F, -7.4F, 9.0F, 1.0F, 3.0F)
                        .texOffs(36, 0).addBox(-5.0F, -5.0F, -1.5F, 1.0F, 5.0F, 3.0F)
                        .texOffs(36, 0).mirror().addBox(4.0F, -5.0F, -1.5F, 1.0F, 5.0F, 3.0F).mirror(false)
                        .texOffs(0, 17).addBox(-1.5F, -9.9F, -3.6F, 3.0F, 1.0F, 3.0F),
                PartPose.ZERO);
        PartDefinition rod = head.addOrReplaceChild("rod", CubeListBuilder.create()
                        .texOffs(24, 13).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -9.4F, -2.2F, 0.5F, 0.0F, 0.0F));
        PartDefinition tip = rod.addOrReplaceChild("rod_tip", CubeListBuilder.create()
                        .texOffs(28, 13).addBox(-0.5F, -5.0F, -0.5F, 1.0F, 5.0F, 1.0F, new CubeDeformation(-0.18F, 0.0F, -0.18F)),
                PartPose.offsetAndRotation(0.0F, -4.8F, 0.0F, 1.15F, 0.0F, 0.0F));
        tip.addOrReplaceChild("lure", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-1.5F, -3.0F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F)),
                PartPose.offsetAndRotation(0.0F, -4.6F, 0.0F, 0.9F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    /** The light's drawn by itself, as bright as can be. */
    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour) {
        lure.visible = false;
        super.renderToBuffer(pose, buffer, light, overlay, colour);
        lure.visible = true;
        pose.pushPose();
        head.translateAndRotate(pose);
        rod.translateAndRotate(pose);
        rodTip.translateAndRotate(pose);
        lure.render(pose, buffer, LightTexture.FULL_BRIGHT, overlay, colour);
        pose.popPose();
    }
}
