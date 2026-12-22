package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.southwilds.GiantOtterEntity;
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
 * A giant otter: as long as a person's tall, chocolate brown and sleek, with cream splashes on its throat and an oar for a tail. It pours itself through
 * the water, puts its whole neck up out of it to look, screams at what it finds, and holds its fish in both hands to eat it head first.
 * Texture 128x128.
 */
public class GiantOtterModel extends PartsModel<GiantOtterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("giant_otter"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.86F;

    private final Posture swim;
    private final Posture periscope;
    private final Posture perch;
    private final Posture eat;
    private final Posture graze;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public GiantOtterModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.swim = new Posture(this).turn("arm", 1.3F, 0.0F, 0.0F).turn("leg", 1.35F, 0.0F, 0.0F).turn("neck", -0.12F, 0.0F, 0.0F)
                .turn("head", 0.05F, 0.0F, 0.0F);
        this.periscope = new Posture(this).move("body", 0.0F, -1.0F, 1.0F, -1.1F, 0.0F, 0.0F).turn("neck", 0.35F, 0.0F, 0.0F)
                .turn("head", 0.75F, 0.0F, 0.0F).move("arm", 0.0F, -4.4F, 5.6F, -0.7F, 0.0F, 0.0F)
                .move("leg", 0.0F, 3.4F, -1.4F, 0.35F, 0.0F, 0.0F);
        this.perch = new Posture(this).move("body", 0.0F, -1.825F, 1.385F, -0.5F, 0.0F, 0.0F)
                .move("arm", 0.0F, -5.328F, 1.667F, 0.05F, 0.0F, 0.0F).turn("neck", 0.2F, 0.0F, 0.0F).turn("head", 0.3F, 0.0F, 0.0F)
                .move("leg", 0.0F, 0.3F, 0.0F, -0.5F, 0.0F, 0.0F).turn("foot", 0.5F, 0.0F, 0.0F).turn("tail", 0.42F, 0.0F, 0.0F);
        this.eat = new Posture(this).turn("neck", 0.35F, 0.0F, 0.0F).turn("head", 0.35F, 0.0F, 0.0F).turn("arm", -0.85F, 0.0F, -0.35F);
        this.graze = new Posture(this).turn("neck", 0.45F, 0.0F, 0.0F).turn("head", 0.25F, 0.0F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-4.0F, -3.4F, -10.4F, 8.0F, 7.0F, 11.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(50, 0).addBox(-4.5F, -4.0F, -0.2F, 9.0F, 8.0F, 11.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(0, 0).addBox(-3.5F, -4.7F, -8.5F, 7.0F, 2.0F, 18.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F))
                        .texOffs(72, 34).addBox(-3.5F, -3.0F, 10.0F, 7.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 17.6F, 0.0F));
        // The cream on its throat is like a thumbprint: no two have the same.
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-3.5F, -2.9F, -7.0F, 7.0F, 6.0F, 8.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                PartPose.offset(0.0F, -0.5F, -9.6F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(30, 20).addBox(-4.0F, -2.7F, -3.6F, 8.0F, 5.0F, 7.0F, new CubeDeformation(-0.4F, -0.2F, -0.4F))
                        .texOffs(120, 20).addBox(-3.55F, -2.6F, -3.7F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, -0.35F, -0.1F))
                        .texOffs(120, 23).addBox(1.55F, -2.6F, -3.7F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.35F, -0.35F, -0.1F))
                        .texOffs(0, 45).addBox(-3.0F, -3.05F, -2.3F, 6.0F, 1.0F, 5.0F, new CubeDeformation(-0.2F, -0.05F, -0.1F))
                        .texOffs(110, 34).addBox(-2.5F, -1.3F, -5.8F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F))
                        .texOffs(106, 30).addBox(-1.0F, -1.5F, -6.15F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, -0.6F, -5.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 26).addBox(left ? -0.85F : -1.15F, -1.1F, -0.4F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(3.3F * out, -1.8F, 0.6F, 0.0F, -0.35F * out, 0.25F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 18).addBox(left ? -0.1F : -3.9F, -1.39F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.1F, -0.39F, 0.0F))
                            .texOffs(98, 18).addBox(left ? -0.1F : -3.9F, -0.39F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.1F, -0.39F, 0.0F))
                            .texOffs(106, 18).addBox(left ? -0.1F : -3.9F, 0.61F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.1F, -0.39F, 0.0F)),
                    PartPose.offsetAndRotation(2.3F * out, 0.5F, -4.4F, 0.0F, -0.55F * out, 0.0F));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(22, 45).addBox(-2.0F, -0.5F, -3.1F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.4F, -0.2F)),
                PartPose.offset(0.0F, 1.4F, -2.6F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(60, 20).addBox(-3.0F, -2.0F, -0.9F, 6.0F, 4.0F, 8.0F, new CubeDeformation(-0.4F, -0.1F, -0.3F)),
                PartPose.offset(0.0F, -0.2F, 11.0F));
        // A tail as flat as an oar.
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-3.0F, -1.5F, -0.2F, 6.0F, 3.0F, 8.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 0.1F, 6.4F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(28, 34).addBox(-2.5F, -1.05F, -0.2F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.25F, 0.0F))
                        .texOffs(38, 45).addBox(-1.5F, -1.0F, 5.2F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F)),
                PartPose.offset(0.0F, 0.1F, 7.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = parts.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 20).addBox(-1.5F, -1.5F, -1.95F, 3.0F, 6.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.45F)),
                    PartPose.offset(3.4F * out, 18.8F, -7.0F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 34).addBox(-2.5F, -0.4F, -3.4F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                            .texOffs(28, 42).addBox(left ? 1.15F : -2.15F, 0.25F, -4.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(34, 42).addBox(left ? 0.05F : -1.05F, 0.25F, -4.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(40, 42).addBox(left ? -1.05F : 0.05F, 0.25F, -4.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(46, 42).addBox(left ? -2.15F : 1.15F, 0.25F, -4.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, -0.2F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 20).addBox(left ? -1.95F : -2.05F, -2.1F, -2.4F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.35F, -0.3F, -0.4F)),
                    PartPose.offset(3.4F * out, 18.6F, 7.4F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 34).addBox(-2.5F, -0.4F, -4.0F, 5.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                            .texOffs(52, 42).addBox(left ? 1.35F : -2.35F, 0.25F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(58, 42).addBox(left ? 0.15F : -1.15F, 0.25F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(64, 42).addBox(left ? -1.15F : 0.15F, 0.25F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F))
                            .texOffs(70, 42).addBox(left ? -2.35F : 1.35F, 0.25F, -5.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.15F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 4.2F, 0.0F, 0.0F, -0.2F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(GiantOtterEntity otter, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        float age = ageInTicks + otter.getId() * 19.0F;
        GiantOtterEntity.Action action = otter.getAction();
        boolean wet = otter.isInWater();
        float up = otter.getUp(partialTick);
        float eating = otter.getEating(partialTick);
        float moving = Math.min(1.0F, limbSwingAmount * 1.2F);
        if (wet) {
            float stroke = age * 0.42F;
            swim.apply(1.0F);
            rightLeg.xRot += Mth.sin(stroke) * 0.35F;
            leftLeg.xRot -= Mth.sin(stroke) * 0.35F;
            float roll = 0.35F + 0.65F * moving;
            body.xRot += Mth.sin(stroke) * 0.06F * roll;
            neck.xRot -= Mth.sin(stroke - 0.5F) * 0.07F * roll;
            tail.xRot += Mth.sin(stroke - 1.0F) * 0.16F * roll;
            tailMiddle.xRot += Mth.sin(stroke - 1.8F) * 0.22F * roll;
            tailTip.xRot += Mth.sin(stroke - 2.6F) * 0.28F * roll;
            if (action == GiantOtterEntity.Action.DIVING) {
                // Down after it, nose first.
                float down = Mth.clamp((float) (otter.yo - otter.getY()) * 5.0F, -0.8F, 0.9F);
                tip(down, 17.0F, 17.0F, 0.0F);
            }
        } else {
            // A humping run, back arched, front feet and then hind.
            float stride = limbSwing * 1.0F;
            rightArm.xRot += Mth.cos(stride) * 0.8F * moving;
            leftArm.xRot += Mth.cos(stride - 0.5F) * 0.8F * moving;
            rightLeg.xRot += Mth.cos(stride + Mth.PI) * 0.8F * moving;
            leftLeg.xRot += Mth.cos(stride + Mth.PI - 0.5F) * 0.8F * moving;
            body.xRot += Mth.sin(stride) * 0.08F * moving;
            body.y -= Math.abs(Mth.sin(stride)) * 0.6F * moving;
            tail.xRot += 0.12F + Mth.sin(stride + 1.0F) * 0.1F * moving;
            tail.yRot = Mth.sin(age * 0.07F) * 0.06F;
            tailMiddle.yRot = Mth.sin(age * 0.07F - 0.8F) * 0.08F;
        }
        if (!wet) {
            // On land it carries its head high, with its throat for all to see.
            float high = (1.0F - otter.getHeadDown(partialTick)) * (1.0F - eating) * (1.0F - up);
            neck.xRot -= 0.38F * high;
            head.xRot += 0.3F * high;
        }
        graze.apply(otter.getHeadDown(partialTick) * (1.0F - eating) * (1.0F - up));
        // Up out of the water like a periscope, or up on its haunches on the bank.
        (wet ? periscope : perch).apply(up);
        neck.xRot += Mth.sin(age * 0.5F) * 0.06F * up;
        if (action == GiantOtterEntity.Action.SCREAMING || otter.getWarning(partialTick) > 0.0F) {
            float cross = action == GiantOtterEntity.Action.SCREAMING ? 1.0F : otter.getWarning(partialTick);
            jaw.xRot += (0.5F + Mth.sin(age * 1.3F) * 0.12F) * cross;
            head.xRot -= 0.3F * cross;
            head.zRot += Mth.sin(age * 1.1F) * 0.07F * cross;
        }
        jaw.xRot += 0.35F * otter.getCall(partialTick) + 0.5F * otter.getBlow(partialTick);
        if (eating > 0.0F) {
            perch.apply(wet ? 0.0F : eating);
            eat.apply(eating);
            if (wet) {
                rightArm.xRot -= 1.3F * eating;
                leftArm.xRot -= 1.3F * eating;
                body.xRot -= 0.35F * eating;
            }
            jaw.xRot += Math.max(0.0F, Mth.sin(age * 0.8F)) * 0.45F * eating;
            head.zRot += Mth.sin(age * 0.4F) * 0.1F * eating;
        }
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F * (1.0F - eating);
        look(head, netHeadYaw * 0.5F * (1.0F - eating), headPitch * 0.6F * (1.0F - eating) * (1.0F - up));
    }

    /** Moves {@code pose} to its mouth, or as it eats to just before it, between its hands. */
    void translateToMouth(PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 2.0F / 16.0F, -5.2F / 16.0F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.mulPose(Axis.ZP.rotationDegrees(45.0F));
    }
}
