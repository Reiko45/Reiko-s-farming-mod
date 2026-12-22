package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cave.SalamanderEntity;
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
 * A salamander: a broad flat head with bulging eyes, a wet body carried low on four sprawling legs, and a tail as long as the rest of it.
 * It walks with its whole body winding from side to side, curls up nose to tail to sleep, and a cave salamander goes straight up walls.
 * Texture 64x64.
 */
public class SalamanderModel extends HierarchicalModel<SalamanderEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("salamander"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart hips;
    private final ModelPart[] tail = new ModelPart[3];
    private final ModelPart rightFront;
    private final ModelPart leftFront;
    private final ModelPart rightHind;
    private final ModelPart leftHind;

    public SalamanderModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.jaw = head.getChild("jaw");
        this.hips = body.getChild("hips");
        ModelPart part = hips;
        for (int i = 0; i < tail.length; i++) {
            part = part.getChild("tail_" + (i + 1));
            tail[i] = part;
        }
        this.rightFront = body.getChild("right_front_leg");
        this.leftFront = body.getChild("left_front_leg");
        this.rightHind = hips.getChild("right_hind_leg");
        this.leftHind = hips.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.15F, -5.8F, 5.0F, 4.0F, 7.0F, new CubeDeformation(-0.1F, -0.35F, -0.4F))
                        .texOffs(0, 11).addBox(-2.0F, -2.4F, -5.2F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, -0.2F, -0.2F)),
                PartPose.offset(0.0F, 21.4F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 11).addBox(-3.0F, -2.1775F, -3.5F, 6.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.3225F, -0.1F))
                        .texOffs(0, 24).addBox(-2.5F, -1.65F, -5.2F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.05F, 0.0F))
                        .texOffs(46, 24).addBox(-1.5F, -1.55F, -6.0F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.1F, -0.25F, -0.1F)),
                PartPose.offset(0.0F, 0.1F, -5.2F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.5F, -0.1F, -5.0F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                PartPose.offset(0.0F, 0.5F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 18).addBox(left ? -0.95F : -1.05F, -1.05F, -0.9775F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.3225F))
                            .texOffs(54, 24).addBox(-1.0F, -1.25F, -1.05F, 2.0F, 1.0F, 2.0F, new CubeDeformation(-0.45F, -0.3F, -0.15F)),
                    PartPose.offset(2.0F * out, -1.7F, -2.7F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "gland", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 24).addBox(-1.0F, -0.5F, -1.5F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.05F, -0.2F)),
                    PartPose.offsetAndRotation(1.9F * out, -1.8F, 0.2F, 0.0F, -0.12F * out, 0.0F));
        }
        PartDefinition hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(24, 0).addBox(-2.5F, -2.1225F, -0.9F, 5.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.4225F, -0.3F))
                        .texOffs(20, 18).addBox(-1.5F, -2.3F, -0.4F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 0.6F));
        PartDefinition tail1 = hips.addOrReplaceChild("tail_1", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-1.5F, -1.6F, -0.8F, 3.0F, 3.0F, 6.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 0.2F, 4.6F));
        PartDefinition tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                        .texOffs(40, 11).addBox(-1.0F, -1.0F, -0.2F, 2.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 0.1F, 4.6F));
        tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                        .texOffs(36, 18).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                        .texOffs(0, 28).addBox(-0.5F, -0.5F, 3.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, 0.0F)),
                PartPose.offset(0.0F, 0.1F, 4.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = hips.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(14, 24).addBox(left ? -0.735F : -3.265F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.405F, -0.3F, -0.2F))
                            .texOffs(54, 11).addBox(left ? 2.14F : -4.14F, -0.65F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.35F)),
                    PartPose.offsetAndRotation(1.8F * out, 0.5F, 3.4F, 0.0F, -0.35F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_0", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 28).addBox(-0.5F, -0.5F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.25F, -0.05F)),
                    PartPose.offsetAndRotation(3.19F * out, 1.9F, 0.0F, 0.0F, -1.2F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_1", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 28).addBox(-0.5F, -0.5225F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.3175F, -0.05F)),
                    PartPose.offsetAndRotation(3.19F * out, 1.9F, 0.0F, 0.0F, -0.75F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_2", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 28).addBox(-0.5F, -0.5225F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.3625F, -0.05F)),
                    PartPose.offsetAndRotation(3.19F * out, 1.9F, 0.0F, 0.0F, -0.3F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_3", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 28).addBox(-0.5F, -0.5225F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.4075F, -0.05F)),
                    PartPose.offsetAndRotation(3.19F * out, 1.9F, 0.0F, 0.0F, 0.15F * out, 0.0F));
            hindLeg.addOrReplaceChild(side + "toe_4", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 28).addBox(-0.5F, -0.5F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.25F, -0.05F)),
                    PartPose.offsetAndRotation(3.19F * out, 1.9F, 0.0F, 0.0F, 0.6F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 24).addBox(left ? -0.35F : -2.65F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.2F))
                            .texOffs(48, 18).addBox(left ? 1.8F : -3.8F, -0.65F, -1.0F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, -0.25F, -0.35F)),
                    PartPose.offsetAndRotation(1.9F * out, 0.5F, -3.8F, 0.0F, 0.3F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_0", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 28).addBox(-0.5F, -0.5F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.25F, -0.05F)),
                    PartPose.offsetAndRotation(2.9F * out, 1.9F, 0.0F, 0.0F, -0.95F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_1", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 28).addBox(-0.5F, -0.5225F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.3175F, -0.05F)),
                    PartPose.offsetAndRotation(2.9F * out, 1.9F, 0.0F, 0.0F, -0.45F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_2", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 28).addBox(-0.5F, -0.5225F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.3625F, -0.05F)),
                    PartPose.offsetAndRotation(2.9F * out, 1.9F, 0.0F, 0.0F, 0.05F * out, 0.0F));
            frontLeg.addOrReplaceChild(side + "toe_3", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 28).addBox(-0.5F, -0.5F, -1.85F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.22F, -0.25F, -0.05F)),
                    PartPose.offsetAndRotation(2.9F * out, 1.9F, 0.0F, 0.0F, 0.55F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SalamanderEntity salamander, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float curl = salamander.curl(ageInTicks - salamander.tickCount);
        float awake = 1.0F - curl;
        boolean swimming = salamander.isInWater();
        float moving = Math.min(1.0F, limbSwingAmount * (swimming ? 2.5F : 3.5F)) * awake;
        float step = limbSwing * 2.6F;

        // Round and round, from its nose to the tip of its tail, on its left side or its right.
        float way = salamander.getId() % 2 == 0 ? 1.0F : -1.0F;
        float round = 0.62F * curl * way;
        body.yRot = -0.3F * round;
        head.yRot = -1.1F * round;
        hips.yRot = 1.5F * round;
        tail[0].yRot = 1.45F * round;
        tail[1].yRot = 1.5F * round;
        tail[2].yRot = 1.6F * round;
        head.xRot = 0.1F * curl;

        // Winding along: its shoulders one way, its hips the other, and the tail after them.
        body.yRot += Mth.sin(step) * 0.22F * moving;
        head.yRot += (-Mth.sin(step) * 0.2F) * moving + netHeadYaw * Mth.DEG_TO_RAD * 0.5F * awake;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F * awake;
        hips.yRot -= Mth.sin(step) * 0.42F * moving;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(step - 0.8F * (i + 1)) * (0.3F + 0.08F * i) * moving + Mth.sin(ageInTicks * 0.05F - i * 0.8F) * 0.06F * awake;
        }
        jaw.xRot = Math.max(0.0F, Mth.sin(ageInTicks * 0.12F) - 0.93F) * 1.2F * awake; // breathing through its throat

        // One front leg and the hind leg across from it at a time; swimming, they lie back along its sides.
        float stride = Mth.cos(step) * 0.6F * moving * (swimming ? 0.2F : 1.0F);
        float back = swimming ? 0.8F * moving : 0.0F;
        rightFront.yRot += stride + back;
        leftFront.yRot += stride - back;
        rightHind.yRot -= stride - back;
        leftHind.yRot -= stride + back;
        rightFront.zRot += Math.max(0.0F, Mth.sin(step)) * 0.25F * moving;
        leftFront.zRot -= Math.max(0.0F, -Mth.sin(step)) * 0.25F * moving;
        rightHind.zRot += Math.max(0.0F, -Mth.sin(step)) * 0.25F * moving;
        leftHind.zRot -= Math.max(0.0F, Mth.sin(step)) * 0.25F * moving;

        if (salamander.isClimbing()) {
            body.xRot = -1.45F;
            body.y -= 8.0F;
            body.z -= 5.0F;
        }
    }
}
