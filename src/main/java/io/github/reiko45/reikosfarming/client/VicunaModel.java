package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.highland.VicunaEntity;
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
 * A vicuña: a small, light, long-necked cousin of the llama in cinnamon and white, with a silky bib hanging off its chest and a fleece as fine as
 * smoke. It steps along on its toes with its head up, crops the grass, chews, turns its ears about, and runs with its neck stretched out.
 * Texture 128x64.
 */
public class VicunaModel extends HierarchicalModel<VicunaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("vicuna"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.8F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart bib;
    private final ModelPart fleece;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontFoot;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontFoot;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindFoot;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindFoot;

    public VicunaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.bib = body.getChild("bib");
        this.fleece = body.getChild("fleece");
        this.tail = body.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.rightFrontFoot = rightFrontLeg.getChild("right_front_foot");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.leftFrontFoot = leftFrontLeg.getChild("left_front_foot");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.rightHindFoot = rightHindLeg.getChild("right_hind_foot");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.leftHindFoot = leftHindLeg.getChild("left_hind_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(52, 0).addBox(-4.0F, -4.8F, -8.5F, 8.0F, 10.0F, 9.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(86, 0).addBox(-4.0F, -5.0F, -0.8F, 8.0F, 9.0F, 9.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F))
                        .texOffs(30, 40).addBox(-3.5F, -3.6F, 7.0F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 10.0F, 0.6F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(64, 25).addBox(-2.0F, -13.9F, -2.6F, 4.0F, 9.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(42, 25).addBox(-2.5F, -6.6F, -3.0F, 5.0F, 9.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -6.6F, 0.28F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(100, 25).addBox(-2.5F, -3.9F, -3.5F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F))
                        .texOffs(88, 40).addBox(-2.0F, -4.9F, -2.8F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(0, 51).addBox(-1.5F, -1.8F, -6.8F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -13.2F, -0.4F, 0.02F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 9).addBox(-1.5F, -3.8F, -0.5F, 3.0F, 4.0F, 1.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                            .texOffs(76, 19).addBox(-1.0F, -0.4F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, 0.0F, -0.05F))
                            .texOffs(120, 14).addBox(-1.0F, -4.8F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(1.8F * out, -3.4F, 0.8F, -0.15F, -0.4F * out, 0.42F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(106, 40).addBox(-1.5F, -0.6F, -3.6F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, 1.0F, -3.0F));
        // The long white hair on its chest.
        body.addOrReplaceChild("bib", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0F, -2.8F, -1.6F, 6.0F, 8.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(74, 40).addBox(-2.5F, 2.3F, -1.3F, 5.0F, 6.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F))
                        .texOffs(14, 51).addBox(-1.5F, 5.0F, -1.7F, 3.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.8F, -8.6F, 0.12F, 0.0F, 0.0F));
        // Its fleece: gone for a while once it's shorn.
        body.addOrReplaceChild("fleece", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -5.7F, -7.8F, 10.0F, 9.0F, 16.0F, new CubeDeformation(-0.065F, -0.265F, -0.165F))
                        .texOffs(0, 25).addBox(-4.0F, -6.4F, -6.3F, 8.0F, 2.0F, 13.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(62, 40).addBox(-2.0F, -1.0F, -0.6F, 4.0F, 7.0F, 2.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.6F, 7.8F, 0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 40).addBox(left ? -1.45F : -1.55F, -2.1F, -1.9F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.05F, -0.1F, -0.3F))
                            .texOffs(120, 0).addBox(-1.0F, 2.4F, -1.0F, 2.0F, 7.0F, 2.0F),
                    PartPose.offset(2.4F * out, 13.6F, -5.0F));
            frontLeg.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 19).addBox(-1.5F, -0.3F, -1.7F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 9.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 25).addBox(left ? -1.85F : -2.15F, -2.8F, -2.9F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.35F, -0.2F, -0.1F))
                            .texOffs(18, 40).addBox(-1.5F, 3.2F, -0.45F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.4F, -0.2F, -0.45F)),
                    PartPose.offset(2.3F * out, 12.6F, 6.0F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 19).addBox(-1.5F, -0.3F, -1.8F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                    PartPose.offset(0.0F, 10.0F, 0.8F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(VicunaEntity vicuna, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        fleece.visible = vicuna.isFleeced();
        bib.visible = !young;
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float age = ageInTicks + vicuna.getId() * 23.0F;
        float moving = Math.min(1.0F, limbSwingAmount);
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.75F, 0.9F);
        // Its feet flick back as they leave the ground.
        rightFrontFoot.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.75F + Mth.PI)) * 0.7F * moving;
        leftFrontFoot.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.75F)) * 0.7F * moving;
        rightHindFoot.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.75F)) * 0.7F * moving;
        leftHindFoot.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.75F + Mth.PI)) * 0.7F * moving;
        // Now and then it crops the grass, if it's standing about.
        float graze = Mth.clamp(Mth.sin(age * 0.013F) * 3.0F - 1.4F, 0.0F, 1.0F) * (1.0F - Math.min(1.0F, moving * 6.0F));
        neck.xRot += 1.5F * graze + 0.35F * moving + Mth.sin(limbSwing * 1.5F) * 0.06F * moving;
        neck.y += 1.5F * graze;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F * (1.0F - graze);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F * (1.0F - graze);
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F * (1.0F - graze) - 0.45F * graze - 0.3F * moving;
        float chew = Math.max(graze, Mth.clamp(Mth.sin(age * 0.021F + 2.0F) * 2.0F, 0.0F, 1.0F));
        jaw.xRot = Math.max(0.0F, Mth.sin(age * 0.45F)) * 0.14F * chew;
        jaw.zRot = Mth.cos(age * 0.45F) * 0.08F * chew;
        rightEar.yRot += Mth.sin(age * 0.06F) * 0.35F;
        leftEar.yRot += Mth.sin(age * 0.052F + 1.4F) * 0.35F;
        tail.zRot = Mth.sin(age * 0.12F) * 0.16F;
        bib.xRot += Mth.sin(limbSwing * 1.5F) * 0.14F * moving;
        body.y -= Math.abs(Mth.sin(limbSwing * 0.75F)) * 0.8F * moving;
    }
}
