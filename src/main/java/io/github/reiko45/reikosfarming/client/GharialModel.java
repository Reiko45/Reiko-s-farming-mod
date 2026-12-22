package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.asianforest.GharialEntity;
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
 * A gharial: five blocks' worth of crocodile with a snout like a pair of tweezers, and on the end of his, a pot. It slides along on its belly out of the
 * water, sculls with its long tail in it, lies in the sun with its jaws apart, snaps sideways at fish and digs a nest with its hind feet.
 * Texture 128x128.
 */
public class GharialModel extends PartsModel<GharialEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("gharial"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.8F;

    private final Posture gape;
    private final Posture swim;
    private final Posture dig;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart ghara;
    private final ModelPart jaw;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public GharialModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.ghara = head.getChild("ghara");
        this.jaw = head.getChild("jaw");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.gape = new Posture(this).turn("head", -0.3F, 0.0F, 0.0F).turn("jaw", 0.42F, 0.0F, 0.0F);
        this.swim = new Posture(this).turn("front_leg", 0.0F, -1.0F, -0.2F).turn("hind_leg", 0.0F, -0.9F, -0.2F);
        this.dig = new Posture(this).move("body", 0.0F, -1.6F, 0.0F, -0.1F, 0.0F, 0.0F).turn("tail", 0.12F, 0.0F, 0.0F)
                .turn("neck", 0.05F, 0.0F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.0F, -4.1F, -11.8F, 12.0F, 8.0F, 13.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(50, 0).addBox(-5.5F, -3.6F, 0.4F, 11.0F, 7.0F, 12.0F, new CubeDeformation(-0.3F, 0.0F, -0.4F))
                        .texOffs(66, 58).addBox(-4.5F, -5.0F, -11.4F, 9.0F, 2.0F, 13.0F, new CubeDeformation(-0.265F, -0.365F, -0.365F))
                        .texOffs(52, 75).addBox(-4.0F, -4.8F, 0.8F, 8.0F, 2.0F, 11.0F, new CubeDeformation(-0.365F, -0.365F, 0.035F)),
                PartPose.offset(0.0F, 18.6F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(90, 75).addBox(-4.0F, -2.9F, -5.9F, 8.0F, 6.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(80, 89).addBox(-3.0F, -3.6F, -5.1F, 6.0F, 1.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, -0.4F, -11.6F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 89).addBox(-3.5F, -2.6F, -5.4F, 7.0F, 4.0F, 6.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(0, 99).addBox(-2.5F, -1.7F, -8.1F, 5.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.2F, -0.1F))
                        .texOffs(0, 58).addBox(-1.5F, -0.95F, -22.3F, 3.0F, 2.0F, 15.0F, new CubeDeformation(-0.2F, -0.25F, -0.3F))
                        .texOffs(56, 99).addBox(-2.0F, -1.1F, -24.4F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.065F, -0.065F, 0.035F))
                        .texOffs(96, 0).addBox(-1.45F, 0.1F, -22.6F, 0.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(0, 40).addBox(1.45F, 0.1F, -22.6F, 0.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, -0.6F, -4.8F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its eyes stand up out of the water.
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 99).addBox(left ? -0.9F : -1.1F, -1.15F, -1.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.03F, -0.08F, -0.13F)),
                    PartPose.offset(2.2F * out, -2.4F, -3.6F));
        }
        // The pot on the end of his nose, that a grown male has and no other crocodile does.
        head.addOrReplaceChild("ghara", CubeListBuilder.create()
                        .texOffs(84, 99).addBox(-1.5F, -1.65F, -1.3F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, -0.1F))
                        .texOffs(110, 69).addBox(-1.0F, -2.1F, -0.8F, 2.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                PartPose.offset(0.0F, -1.2F, -22.6F));
        // Teeth like needles, all the way along.
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(40, 21).addBox(-1.5F, 0.0F, -16.8F, 3.0F, 1.0F, 17.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(70, 99).addBox(-2.0F, -0.45F, -18.8F, 4.0F, 2.0F, 3.0F, new CubeDeformation(-0.265F, -0.415F, -0.165F))
                        .texOffs(26, 89).addBox(-3.0F, -0.2F, -1.7F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.065F, -0.165F, -0.065F))
                        .texOffs(32, 40).addBox(-1.35F, -1.2F, -17.6F, 0.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(64, 40).addBox(1.35F, -1.2F, -17.6F, 0.0F, 2.0F, 16.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offset(0.0F, 1.0F, -5.6F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-3.5F, -2.9F, -0.7F, 7.0F, 6.0F, 13.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F))
                        .texOffs(0, 75).addBox(-2.55F, -4.2F, 0.0F, 1.0F, 2.0F, 12.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F))
                        .texOffs(26, 75).addBox(1.55F, -4.2F, 0.0F, 1.0F, 2.0F, 12.0F, new CubeDeformation(-0.15F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -0.6F, 11.6F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(80, 21).addBox(-2.0F, -2.5F, 0.0F, 4.0F, 5.0F, 13.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(110, 58).addBox(-0.5F, -4.6F, 5.0F, 1.0F, 3.0F, 8.0F, new CubeDeformation(-0.15F, -0.4F, 0.0F))
                        .texOffs(114, 21).addBox(-1.9F, -3.7F, 0.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(114, 29).addBox(0.9F, -3.7F, 0.0F, 1.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.2F, 11.6F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(96, 40).addBox(-1.0F, -1.4F, 0.0F, 2.0F, 3.0F, 14.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                        .texOffs(36, 58).addBox(-0.5F, -3.6F, -0.3F, 1.0F, 3.0F, 14.0F, new CubeDeformation(-0.2F, -0.4F, -0.3F)),
                PartPose.offset(0.0F, 0.4F, 12.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(68, 89).addBox(-1.5F, -1.3F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(-0.1F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(5.0F * out, 19.2F, -8.0F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 99).addBox(-1.5F, -0.7F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.0F, 0.0F, 0.0F, 0.75F * out));
            frontShin.addOrReplaceChild(side + "front_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 99).addBox(-2.0F, -0.45F, -2.8F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.45F, 0.0F))
                            .texOffs(118, 69).addBox(left ? 1.05F : -2.05F, 0.2F, -4.1F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 75).addBox(left ? -0.15F : -0.85F, 0.2F, -4.4F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 78).addBox(left ? -1.45F : 0.45F, 0.2F, -4.2F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 1.4F, 0.0F, 0.0F, -0.35F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 89).addBox(-2.0F, -1.4F, -2.0F, 4.0F, 5.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(4.4F * out, 19.2F, 8.4F, 0.0F, 0.0F, -0.75F * out));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 99).addBox(-1.5F, -0.7F, -1.5F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 3.2F, 0.2F, 0.0F, 0.0F, 0.75F * out));
            hindShin.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 89).addBox(-2.5F, -0.45F, -3.5F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.2F, -0.45F, -0.1F))
                            .texOffs(120, 81).addBox(left ? 1.15F : -2.15F, 0.2F, -4.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(120, 84).addBox(left ? -0.15F : -0.85F, 0.2F, -4.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F))
                            .texOffs(106, 99).addBox(left ? -1.55F : 0.55F, 0.2F, -4.8F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.1F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 1.4F, 0.0F, 0.0F, -0.45F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(GharialEntity gharial, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        ghara.visible = gharial.hasGhara();
        float age = ageInTicks + gharial.getId() * 31.0F;
        float speed = Math.min(1.0F, limbSwingAmount * 1.4F);
        float stride = limbSwing * 0.9F;
        boolean afloat = gharial.isInWater() && !gharial.onGround();
        boolean riding = gharial.isPassenger();
        if (afloat) {
            swim.apply(1.0F); // its legs tucked along its sides
        } else if (!riding) {
            crawl(rightFrontLeg, stride, speed, 1.0F);
            crawl(leftFrontLeg, stride + Mth.PI, speed, -1.0F);
            crawl(rightHindLeg, stride + Mth.PI, speed, 1.0F);
            crawl(leftHindLeg, stride, speed, -1.0F);
        }
        body.yRot = Mth.sin(stride) * 0.07F * speed;
        float sweep = afloat ? 0.1F + 0.2F * speed : 0.02F + 0.12F * speed;
        float beat = afloat ? age * 0.11F + limbSwing * 0.5F : stride;
        tail.yRot = Mth.sin(beat) * sweep;
        tailMiddle.yRot = Mth.sin(beat - 0.9F) * sweep * 1.4F;
        tailTip.yRot = Mth.sin(beat - 1.8F) * sweep * 1.8F;
        neck.yRot = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.25F - body.yRot;
        head.yRot = Mth.clamp(netHeadYaw, -40.0F, 40.0F) * Mth.DEG_TO_RAD * 0.25F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.15F;
        gape.apply(Math.max(gharial.getBask(partialTick), gharial.getWarning(partialTick)));
        float call = gharial.getCall(partialTick);
        jaw.xRot += 0.16F * call;
        head.xRot -= 0.1F * call;
        // A whip of its head to one side, jaws open, and shut on the fish.
        float snap = gharial.getBlow(partialTick);
        neck.yRot += Mth.sin(snap * Mth.PI) * 0.35F;
        head.yRot += Mth.sin(snap * Mth.PI) * 0.75F;
        jaw.xRot += snap * 0.4F;
        if (gharial.isDigging()) {
            dig.apply(1.0F);
            float scrape = Mth.sin(age * 0.45F);
            rightHindLeg.yRot += Math.max(0.0F, scrape) * 0.9F;
            leftHindLeg.yRot -= Math.max(0.0F, -scrape) * 0.9F;
            tail.yRot += scrape * 0.12F;
            body.zRot = scrape * 0.05F;
        }
    }

    /** Swings a leg that sticks out to the side: forward through the air, and back along the ground. {@code side} is 1 for a right leg. */
    private static void crawl(ModelPart leg, float stride, float speed, float side) {
        leg.yRot += Mth.cos(stride) * 0.5F * speed;
        leg.zRot += Math.max(0.0F, Mth.sin(stride)) * 0.35F * speed * side;
    }
}
