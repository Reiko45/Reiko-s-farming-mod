package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.AROUND;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.tilt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.MountainGoatEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A mountain goat: shaggy and white, humped at the shoulder, with a beard and two black daggers of horns. Its long winter coat
 * hangs off it like a skirt till it has rubbed it off.
 */
public class MountainGoatModel extends HierarchicalModel<MountainGoatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mountain_goat"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.72F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart wool;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public MountainGoatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.wool = body.getChild("wool");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -6.0F, -9.0F, 12.0F, 13.0F, 19.0F)
                        .texOffs(62, 0).addBox(-6.5F, -9.0F, -11.5F, 13.0F, 15.0F, 11.0F)
                        .texOffs(0, 32).addBox(-6.5F, -6.0F, 3.5F, 13.0F, 13.0F, 8.0F, new CubeDeformation(0.06F)),
                PartPose.offset(0.0F, 5.0F, 0.0F));
        body.addOrReplaceChild("wool", CubeListBuilder.create()
                        .texOffs(100, 65).addBox(-1.5F, -10.6F, -10.5F, 3.0F, 2.0F, 9.0F)
                        .texOffs(62, 26).addBox(-7.0F, 5.0F, -8.5F, 14.0F, 6.0F, 19.0F, AROUND),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(32, 64).addBox(-1.5F, 0.0F, -1.0F, 3.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 11.5F, 0.35F, 0.0F, 0.0F));
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(42, 51).addBox(-4.0F, -9.0F, -4.0F, 8.0F, 12.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 1.5F, -9.5F, 0.95F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(100, 51).addBox(-3.0F, -3.5F, -5.0F, 6.0F, 7.0F, 7.0F)
                        .texOffs(20, 53).addBox(-2.0F, -1.5F, -11.0F, 4.0F, 5.0F, 6.0F)
                        .texOffs(76, 69).addBox(-1.5F, 3.5F, -9.5F, 3.0F, 6.0F, 3.0F)
                        .texOffs(32, 71).addBox(-1.0F, 9.5F, -9.0F, 2.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -8.0F, 0.0F, -0.95F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 72).addBox(left ? 0.0F : -4.0F, -1.0F, -0.5F, 4.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(2.8F * out, -2.0F, 0.4F, 0.15F, -0.55F * out, -0.25F * out));
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 66).addBox(-1.0F, -4.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                    PartPose.offsetAndRotation(1.5F * out, -3.2F, -0.6F, -0.2F, 0.0F, 0.14F * out));
            PartDefinition hornMid = horn.addOrReplaceChild(side + "horn_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 69).addBox(-0.75F, -3.0F, -0.75F, 1.5F, 3.0F, 1.5F),
                    PartPose.offsetAndRotation(0.0F, -3.8F, 0.0F, -0.28F, 0.0F, -0.03F * out));
            hornMid.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 65).addBox(-0.5F, -3.0F, -0.5F, 1.0F, 3.0F, 1.0F),
                    PartPose.offsetAndRotation(0.0F, -2.8F, 0.0F, -0.3F, 0.0F, -0.03F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 53).addBox(-2.5F, -1.0F, -2.5F, 5.0F, 8.0F, 5.0F)
                            .texOffs(0, 66).addBox(-1.5F, 6.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                    PartPose.offset(3.7F * out, 11.0F, -7.0F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(76, 51).addBox(left ? -2.4F : -2.6F, -3.0F, -3.6F, 5.0F, 11.0F, 7.0F)
                            .texOffs(20, 64).addBox(-1.5F, 7.0F, -0.6F, 3.0F, 7.0F, 3.0F),
                    PartPose.offset(3.7F * out, 10.0F, 7.5F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MountainGoatEntity goat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
        wool.visible = goat.isWoolly() && !young;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.4F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
        if (goat.isLeaping()) {
            tilt(body, 14.0F, 8.0F, -0.3F);
            tilt(neck, 14.0F, 8.0F, -0.3F);
            rightFrontLeg.y -= 4.0F;
            leftFrontLeg.y -= 4.0F;
            rightFrontLeg.xRot = -1.1F;
            leftFrontLeg.xRot = -0.9F;
            rightHindLeg.xRot = 0.8F;
            leftHindLeg.xRot = 0.95F;
            return;
        }
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.6662F, 1.1F);
        if (goat.isRubbing()) {
            // Leaning its shoulder into the post and rocking back and forth, eyes on the sky.
            float rock = Mth.sin(ageInTicks * 0.45F);
            body.zRot = 0.1F;
            body.z += rock * 1.5F;
            neck.z += rock * 1.5F;
            neck.zRot = 0.12F;
            head.xRot -= 0.35F;
            for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                leg.xRot += rock * 0.11F;
            }
        }
    }
}
