package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.steppe.SaigaEntity;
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
 * A saiga: a sandy antelope no bigger than a sheep, with a great soft trunk of a nose that wobbles as it goes, and in the ram's case a pair of clear
 * amber horns. In the winter it's nearly white, and half as big again round the neck. It trots along with its head down, runs flat out with
 * its nose to the ground, and grazes. Texture 128x128.
 */
public class SaigaModel extends HierarchicalModel<SaigaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("saiga"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.82F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart nose;
    private final ModelPart trunk;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightHorn;
    private final ModelPart leftHorn;
    private final ModelPart jaw;
    private final ModelPart ruff;
    private final ModelPart winterCoat;
    private final ModelPart tail;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public SaigaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.nose = head.getChild("nose");
        this.trunk = nose.getChild("trunk");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightHorn = head.getChild("right_horn");
        this.leftHorn = head.getChild("left_horn");
        this.jaw = head.getChild("jaw");
        this.ruff = neck.getChild("ruff");
        this.winterCoat = body.getChild("winter_coat");
        this.tail = body.getChild("tail");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-4.5F, -5.2F, -8.2F, 9.0F, 10.0F, 9.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                        .texOffs(92, 0).addBox(-4.5F, -5.0F, -0.3F, 9.0F, 9.0F, 9.0F, new CubeDeformation(-0.3F, -0.1F, -0.1F))
                        .texOffs(56, 19).addBox(-3.5F, -4.0F, 7.5F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(74, 19).addBox(-3.5F, -3.4F, -9.3F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                PartPose.offset(0.0F, 9.8F, 0.6F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(30, 28).addBox(-2.5F, -8.0F, -2.9F, 5.0F, 10.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.8F, -7.0F, 0.62F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(52, 28).addBox(-3.0F, -3.7F, -3.9F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(100, 19).addBox(-2.5F, -4.6F, -2.8F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -7.6F, -0.6F, -0.42F, 0.0F, 0.0F));
        // The bulge of its nose, that warms the air it breathes in the winter and keeps the dust out in the summer.
        PartDefinition nose = head.addOrReplaceChild("nose", CubeListBuilder.create()
                        .texOffs(98, 28).addBox(-3.0F, -2.05F, -4.9F, 6.0F, 5.0F, 6.0F, new CubeDeformation(-0.165F, -0.115F, -0.265F))
                        .texOffs(44, 45).addBox(-2.5F, -3.0F, -4.2F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.2F, 0.42F, 0.0F, 0.0F));
        // And the end of it, hanging down over its mouth.
        nose.addOrReplaceChild("trunk", CubeListBuilder.create()
                        .texOffs(0, 45).addBox(-2.5F, -1.3F, -3.4F, 5.0F, 6.0F, 5.0F, new CubeDeformation(0.0F, -0.1F, -0.3F))
                        .texOffs(64, 45).addBox(-3.0F, 0.6F, -2.9F, 6.0F, 3.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 1.4F, -4.2F, 0.02F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 28).addBox(-1.0F, -3.3F, -0.45F, 2.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, -0.05F)),
                    PartPose.offsetAndRotation(2.7F * out, -2.4F, 1.0F, 0.1F, -0.5F * out, 0.9F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The ram's horns, amber and ringed.
            PartDefinition horn = head.addOrReplaceChild(side + "horn", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 19).addBox(-1.0F, -4.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                    PartPose.offsetAndRotation(1.5F * out, -3.2F, 0.0F, -0.22F, 0.0F, 0.16F * out));
            PartDefinition hornMiddle = horn.addOrReplaceChild(side + "horn_middle", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 45).addBox(-1.0F, -3.8F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, -4.2F, 0.0F, -0.2F, 0.0F, 0.12F * out));
            hornMiddle.addOrReplaceChild(side + "horn_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 33).addBox(-0.5F, -3.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, -3.6F, 0.0F, 0.3F, 0.0F, -0.3F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(84, 45).addBox(-2.0F, -0.4F, -2.6F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 1.6F, -3.4F));
        // Its winter coat, twice as thick.
        neck.addOrReplaceChild("ruff", CubeListBuilder.create()
                        .texOffs(0, 28).addBox(-3.5F, -6.4F, -3.9F, 7.0F, 9.0F, 8.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("winter_coat", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -6.1F, -8.9F, 10.0F, 10.0F, 18.0F, new CubeDeformation(0.035F, -0.265F, 0.035F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(108, 45).addBox(-1.0F, -0.4F, -0.7F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.8F, 8.6F, 0.3F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(20, 45).addBox(left ? -1.45F : -1.55F, -2.6F, -1.9F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.05F, -0.4F, -0.2F))
                            .texOffs(92, 19).addBox(-1.0F, 2.3F, -0.95F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.05F))
                            .texOffs(116, 45).addBox(-1.5F, 8.7F, -1.55F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, -0.15F)),
                    PartPose.offset(2.6F * out, 13.4F, -5.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 28).addBox(left ? -1.85F : -2.15F, -2.9F, -3.2F, 4.0F, 7.0F, 6.0F, new CubeDeformation(-0.25F, -0.1F, -0.4F))
                            .texOffs(34, 45).addBox(left ? -0.95F : -1.05F, 3.2F, -0.35F, 2.0F, 7.0F, 3.0F, new CubeDeformation(-0.05F, -0.4F, -0.45F))
                            .texOffs(0, 56).addBox(left ? -1.4F : -1.6F, 9.5F, -0.7F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.33F, -0.03F, -0.03F)),
                    PartPose.offset(2.5F * out, 12.6F, 6.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SaigaEntity saiga, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        boolean shaggy = saiga.isInWinterCoat() && !young;
        ruff.visible = shaggy;
        winterCoat.visible = shaggy;
        rightHorn.visible = saiga.isMale() && !young;
        leftHorn.visible = rightHorn.visible;
        float headScale = young ? 1.25F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float noseScale = saiga.isMale() && !young ? 1.0F : 0.88F;
        trunk.xScale = noseScale;
        trunk.yScale = noseScale;
        trunk.zScale = noseScale;
        float age = ageInTicks + saiga.getId() * 31.0F;
        float partialTick = ageInTicks - saiga.tickCount;
        float moving = Math.min(1.0F, limbSwingAmount);
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.8F, 1.0F);
        body.y -= Math.abs(Mth.sin(limbSwing * 0.8F)) * 0.7F * moving;
        float grazing = saiga.getHeadDown(partialTick);
        // The faster it goes, the lower it carries its head.
        neck.xRot += 0.73F * grazing + 0.35F * moving * (1.0F - grazing) + Mth.sin(limbSwing * 1.6F) * 0.07F * moving;
        neck.y += 1.4F * grazing;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F * (1.0F - grazing);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F * (1.0F - grazing);
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F * (1.0F - grazing) - 0.33F * grazing - 0.1F * moving;
        // Its nose is never still: it wobbles as it goes, snuffles at the grass, and blows out when it calls.
        float call = saiga.getCall(partialTick);
        float snuffle = Mth.sin(age * 0.75F) * (0.25F + 0.75F * grazing);
        trunk.xRot += Mth.sin(limbSwing * 1.6F + 0.8F) * 0.22F * moving + snuffle * 0.07F - call * 0.4F;
        trunk.zRot = Mth.sin(limbSwing * 0.8F) * 0.16F * moving + Mth.sin(age * 0.4F) * 0.05F * grazing;
        nose.xRot += snuffle * 0.02F;
        jaw.xRot = 0.35F * call + Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.14F * grazing;
        rightEar.yRot += Mth.sin(age * 0.055F) * 0.3F;
        leftEar.yRot += Mth.sin(age * 0.047F + 2.0F) * 0.3F;
        tail.zRot = Mth.sin(age * 0.5F) * 0.3F * Math.max(0.0F, Mth.sin(age * 0.04F));
    }
}
