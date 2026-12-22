package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.southwilds.CoatiEntity;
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
 * A coati: a raccoon's long-nosed cousin, trotting along with its ringed tail straight up in the air. It noses through the leaves, digs with both
 * hands, sits down and rubs mint into its tail, climbs, and sleeps curled up under its own tail. Texture 128x64.
 */
public class CoatiModel extends PartsModel<CoatiEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("coati"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.6F;

    private final Posture sniff;
    private final Posture dig;
    private final Posture sit;
    private final Posture rub;
    private final Posture climb;
    private final Posture sleep;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart nose;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailUpper;
    private final ModelPart tailTip;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftFoot;

    public CoatiModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.nose = head.getChild("nose");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailUpper = tailMiddle.getChild("tail_upper");
        this.tailTip = tailUpper.getChild("tail_tip");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftLeg = root.getChild("left_leg");
        this.leftFoot = leftLeg.getChild("left_foot");
        this.sniff = new Posture(this).turn("neck", 0.55F, 0.0F, 0.0F).turn("head", 0.25F, 0.0F, 0.0F);
        this.dig = new Posture(this).move("body", 0.0F, 0.8F, 0.0F, 0.18F, 0.0F, 0.0F).turn("neck", 0.6F, 0.0F, 0.0F)
                .turn("head", 0.35F, 0.0F, 0.0F).move("arm", 0.0F, 1.0F, 0.0F, -0.35F, 0.0F, 0.0F).turn("nose", 0.3F, 0.0F, 0.0F);
        this.sit = new Posture(this).move("body", 0.0F, 0.853F, 2.33F, -0.85F, 0.0F, 0.0F)
                .move("arm", 0.0F, -2.997F, 2.624F, -0.25F, 0.0F, 0.0F).turn("neck", 0.45F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F)
                .move("leg", 0.0F, 5.4F, -1.6F, -1.4F, -0.3F, 0.0F).turn("tail", 0.2F, 0.0F, 0.0F).turn("tail_middle", -0.6F, 0.0F, 0.0F)
                .turn("tail_upper", -0.5F, 0.0F, 0.0F).turn("tail_tip", -0.4F, 0.0F, 0.0F);
        this.rub = new Posture(this).turn("arm", -0.95F, 0.0F, -0.35F).turn("neck", 0.2F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F);
        this.climb = new Posture(this).move("body", 0.0F, -3.161F, 4.451F, -1.35F, 0.0F, 0.0F)
                .move("arm", 0.0F, -8.704F, 6.326F, -1.8F, 0.0F, 0.2F).turn("neck", 0.35F, 0.0F, 0.0F).turn("head", 0.3F, 0.0F, 0.0F)
                .turn("leg", -1.0F, 0.0F, 0.3F).turn("tail", -0.2F, 0.0F, 0.0F);
        this.sleep = new Posture(this).move("body", 0.0F, 4.8F, 0.0F, 0.0F, 0.0F, 0.0F).turn("neck", 0.35F, 0.6F, 0.0F)
                .turn("head", 0.1F, 0.5F, 0.0F).move("arm", 0.0F, 5.6F, 0.0F, -1.4F, 0.2F, 0.0F)
                .move("leg", 0.0F, 5.6F, 0.0F, -1.45F, 0.1F, 0.0F).turn("tail", -1.0F, 0.9F, 0.0F).turn("tail_middle", -0.18F, 0.7F, 0.0F)
                .turn("tail_upper", -0.12F, 0.7F, 0.0F).turn("tail_tip", 0.2F, 0.5F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.2F, -6.9F, 8.0F, 7.0F, 8.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(32, 0).addBox(-4.0F, -3.8F, 0.0F, 8.0F, 8.0F, 7.0F, new CubeDeformation(-0.1F, -0.3F, -0.4F))
                        .texOffs(62, 0).addBox(-3.0F, -4.7F, -5.4F, 6.0F, 2.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 14.4F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(24, 15).addBox(-2.5F, -2.4F, -5.2F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, -0.6F, -5.4F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(90, 15).addBox(-3.0F, -2.9F, -2.6F, 6.0F, 5.0F, 5.0F)
                        .texOffs(78, 27).addBox(-2.5F, -3.5F, -1.9F, 5.0F, 1.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F))
                        .texOffs(66, 27).addBox(-1.5F, -1.15F, -4.9F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.15F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -5.0F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 36).addBox(left ? -1.35F : -1.65F, -1.35F, -0.45F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.45F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(2.5F * out, -2.4F, 0.9F, 0.0F, -0.2F * out, 0.35F * out));
        }
        // A long nose that turns up at the end, and is never still.
        head.addOrReplaceChild("nose", CubeListBuilder.create()
                        .texOffs(108, 27).addBox(-1.0F, -1.0F, -2.6F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.05F, -0.1F, 0.0F))
                        .texOffs(118, 27).addBox(-1.5F, -1.3F, -3.8F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.45F, -0.15F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 0.1F, -4.2F, -0.35F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(96, 27).addBox(-1.0F, -0.4F, -3.4F, 2.0F, 1.0F, 4.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 1.5F, -2.2F));
        // A ringed tail, carried straight up like a flag.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 15).addBox(-1.5F, -1.5F, -1.1F, 3.0F, 3.0F, 9.0F, new CubeDeformation(0.0F, 0.0F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 6.0F, 1.15F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(96, 0).addBox(-2.0F, -2.0F, -0.5F, 4.0F, 4.0F, 9.0F, new CubeDeformation(-0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, 0.18F, 0.0F, 0.0F));
        PartDefinition tailUpper = tailMiddle.addOrReplaceChild("tail_upper", CubeListBuilder.create()
                        .texOffs(46, 15).addBox(-1.5F, -1.5F, -0.4F, 3.0F, 3.0F, 8.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.8F, 0.12F, 0.0F, 0.0F));
        tailUpper.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(68, 15).addBox(-1.5F, -1.5F, -0.5F, 3.0F, 3.0F, 8.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.0F, -0.25F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = parts.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 27).addBox(left ? -1.45F : -1.55F, -1.9F, -1.45F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.15F, -0.3F, -0.05F))
                            .texOffs(28, 27).addBox(left ? -1.45F : -1.55F, 2.9F, -1.45F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.4F, -0.3F, -0.35F)),
                    PartPose.offset(2.5F * out, 16.0F, -4.4F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 27).addBox(left ? -1.45F : -1.55F, -0.35F, -2.5F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.15F, -0.25F, -0.3F))
                            .texOffs(0, 36).addBox(left ? 0.525F : -1.525F, 0.45F, -4.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F))
                            .texOffs(8, 36).addBox(left ? -0.325F : -0.675F, 0.45F, -4.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F))
                            .texOffs(16, 36).addBox(left ? -1.175F : 0.175F, 0.45F, -4.4F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F)),
                    PartPose.offset(0.0F, 6.6F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(112, 15).addBox(left ? -1.95F : -2.05F, -2.2F, -2.0F, 4.0F, 6.0F, 4.0F, new CubeDeformation(-0.35F, -0.2F, 0.0F))
                            .texOffs(40, 27).addBox(left ? -1.45F : -1.55F, 3.0F, -1.05F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.35F, 0.0F, -0.25F)),
                    PartPose.offset(2.6F * out, 15.6F, 4.2F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 27).addBox(left ? -1.45F : -1.55F, -0.35F, -2.9F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.15F, -0.25F, -0.1F))
                            .texOffs(122, 0).addBox(left ? 0.525F : -1.525F, 0.55F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F))
                            .texOffs(122, 3).addBox(left ? -0.325F : -0.675F, 0.55F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F))
                            .texOffs(122, 6).addBox(left ? -1.175F : 0.175F, 0.55F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.225F, -0.15F, -0.4F)),
                    PartPose.offset(0.0F, 7.0F, 0.4F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(CoatiEntity coati, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + coati.getId() * 41.0F;
        nose.xRot += Mth.sin(age * 0.55F) * 0.14F;
        nose.yRot = Mth.sin(age * 0.37F) * 0.18F;
        if (coati.isAsleep() && !coati.isClimbing()) {
            sleep.apply(1.0F);
            body.yScale = 1.0F + Mth.sin(age * 0.06F) * 0.025F;
            return;
        }
        // The tail sways as it goes, the end of it last.
        float moving = Math.min(1.0F, limbSwingAmount * 1.2F);
        float sway = 0.05F + 0.1F * moving;
        tail.zRot = Mth.sin(age * 0.09F + limbSwing * 0.4F) * sway;
        tailMiddle.zRot = Mth.sin(age * 0.09F + limbSwing * 0.4F - 0.7F) * sway * 1.3F;
        tailUpper.zRot = Mth.sin(age * 0.09F + limbSwing * 0.4F - 1.4F) * sway * 1.6F;
        tailTip.zRot = Mth.sin(age * 0.09F + limbSwing * 0.4F - 2.1F) * sway * 2.0F;
        if (coati.isClimbing()) {
            climb.apply(1.0F);
            float reach = Mth.sin(age * 0.5F) * climbing(coati);
            rightArm.xRot -= reach * 0.45F;
            leftArm.xRot += reach * 0.45F;
            rightLeg.xRot += reach * 0.4F;
            leftLeg.xRot -= reach * 0.4F;
            return;
        }
        float sat = coati.getSat(partialTick);
        float rubbing = coati.getRub(partialTick);
        float digging = coati.getDig(partialTick);
        float seated = Math.max(sat, rubbing);
        float standing = 1.0F - seated;
        ModelPoses.walk(rightArm, leftArm, rightLeg, leftLeg, limbSwing, moving * standing, 1.05F, 0.85F);
        rightFoot.xRot += Math.max(0.0F, Mth.sin(limbSwing * 1.05F)) * 0.5F * moving * standing;
        leftFoot.xRot += Math.max(0.0F, -Mth.sin(limbSwing * 1.05F)) * 0.5F * moving * standing;
        body.y -= Math.abs(Mth.sin(limbSwing * 1.05F)) * 0.5F * moving * standing;
        // Nose to the ground, on and off, wherever it goes.
        float sniffing = Mth.clamp(Mth.sin(age * 0.03F) * 2.0F, 0.0F, 1.0F) * standing * (1.0F - digging);
        sniff.apply(sniffing);
        neck.xRot += Mth.sin(age * 0.4F) * 0.05F * sniffing;
        dig.apply(digging);
        float scrape = Mth.sin(age * 0.9F) * 0.55F * digging;
        rightArm.xRot += scrape;
        leftArm.xRot -= scrape;
        sit.apply(seated);
        rub.apply(rubbing);
        float comb = Mth.sin(age * 0.5F) * rubbing;
        rightArm.xRot += comb * 0.3F;
        leftArm.xRot -= comb * 0.3F;
        neck.yRot += comb * 0.12F;
        float free = (1.0F - digging) * (1.0F - rubbing);
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.35F * free;
        look(head, netHeadYaw * 0.55F * free, headPitch * 0.7F * free * (1.0F - sniffing));
    }
}
