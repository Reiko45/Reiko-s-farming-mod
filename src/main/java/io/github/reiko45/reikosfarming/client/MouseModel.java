package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.mice.MouseEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A mouse: a small round body low to the ground, a pointed head with a pink nose, whiskers and two big round ears, four
 * tiny feet and a long thin tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Its feet patter as it scurries, its tail sways
 * behind it, and its nose twitches.
 */
public class MouseModel extends HierarchicalModel<MouseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mouse"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart frontRightFoot;
    private final ModelPart frontLeftFoot;
    private final ModelPart backRightFoot;
    private final ModelPart backLeftFoot;

    public MouseModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.frontRightFoot = root.getChild("front_right_foot");
        this.frontLeftFoot = root.getChild("front_left_foot");
        this.backRightFoot = root.getChild("back_right_foot");
        this.backLeftFoot = root.getChild("back_left_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -1.5F, -2.5F, 3.0F, 3.0F, 5.0F),
                PartPose.offset(0.0F, 22.0F, 0.5F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, the nose, the ears and the whiskers.
                        .texOffs(16, 0).addBox(-1.5F, -1.5F, -3.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(28, 0).addBox(-0.5F, -0.5F, -4.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(0, 8).addBox(-2.5F, -3.0F, -1.0F, 2.0F, 2.0F, 0.0F)
                        .texOffs(0, 8).mirror().addBox(0.5F, -3.0F, -1.0F, 2.0F, 2.0F, 0.0F).mirror(false)
                        .texOffs(16, 10).addBox(-2.5F, -0.5F, -3.5F, 5.0F, 1.0F, 0.0F),
                PartPose.offset(0.0F, 22.0F, -2.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 10).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, 22.5F, 3.0F, -0.25F, 0.0F, 0.0F));
        CubeListBuilder foot = CubeListBuilder.create().texOffs(16, 6).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F);
        root.addOrReplaceChild("front_right_foot", foot, PartPose.offset(-1.0F, 23.0F, -1.0F));
        root.addOrReplaceChild("front_left_foot", foot, PartPose.offset(1.0F, 23.0F, -1.0F));
        root.addOrReplaceChild("back_right_foot", foot, PartPose.offset(-1.0F, 23.0F, 2.0F));
        root.addOrReplaceChild("back_left_foot", foot, PartPose.offset(1.0F, 23.0F, 2.0F));
        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MouseEntity mouse, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Quick little steps.
        float step = limbSwing * 1.6F;
        frontRightFoot.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        backLeftFoot.xRot = frontRightFoot.xRot;
        frontLeftFoot.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        backRightFoot.xRot = frontLeftFoot.xRot;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        // A twitching nose, and a tail that sways (faster when it runs).
        head.y += Mth.sin(ageInTicks * 1.3F) * 0.08F;
        tail.yRot = Mth.sin(ageInTicks * 0.25F + limbSwing) * (0.25F + limbSwingAmount * 0.4F);
    }
}
