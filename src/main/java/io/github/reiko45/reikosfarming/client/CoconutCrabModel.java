package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.island.CoconutCrabEntity;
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
 * A coconut crab: a knobbly shell with red stalked eyes, a plated tail end, six long legs, and two claws as big as its head, the left one bigger. It
 * walks high on the tips of its toes, goes straight up a trunk with its legs round it, hammers coconuts open, holds its claws up at whoever
 * comes too close, and by day lies low with its legs pulled in. Texture 128x128.
 */
public class CoconutCrabModel extends PartsModel<CoconutCrabEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("coconut_crab"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.6F;

    private final Posture rest;
    private final Posture threat;
    private final Posture climb;
    private final Posture carry;
    private final ModelPart[][] legs;
    private final ModelPart[] feelers;
    private final ModelPart[] eyes;

    private final ModelPart body;
    private final ModelPart mouth;
    private final ModelPart abdomen;
    private final ModelPart coconut;
    private final ModelPart rightClaw;
    private final ModelPart rightPalm;
    private final ModelPart rightThumb;
    private final ModelPart leftClaw;
    private final ModelPart leftPalm;
    private final ModelPart leftThumb;

    public CoconutCrabModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.mouth = body.getChild("mouth");
        this.abdomen = body.getChild("abdomen");
        this.coconut = body.getChild("coconut");
        this.rightClaw = body.getChild("right_claw");
        this.rightPalm = rightClaw.getChild("right_palm");
        this.rightThumb = rightPalm.getChild("right_thumb");
        this.leftClaw = body.getChild("left_claw");
        this.leftPalm = leftClaw.getChild("left_palm");
        this.leftThumb = leftPalm.getChild("left_thumb");
        this.rest = new Posture(this).move("body", 0.0F, 5.6F, 0.0F, 0.06F, 0.0F, 0.0F).turn("front_leg", 0.0F, 0.2F, 0.28F)
                .turn("middle_leg", 0.0F, 0.0F, 0.28F).turn("back_leg", 0.0F, -0.1F, 0.28F).turn("front_shin", 0.0F, 0.0F, -0.95F)
                .turn("middle_shin", 0.0F, 0.0F, -0.95F).turn("back_shin", 0.0F, 0.0F, -0.95F).turn("claw", 0.1F, -0.3F, 0.0F)
                .turn("palm", -0.1F, -0.35F, 0.0F).turn("eye", 0.5F, 0.0F, 0.0F).turn("feeler", 0.3F, 0.0F, 0.0F)
                .turn("abdomen", 0.1F, 0.0F, 0.0F);
        this.threat = new Posture(this).move("body", 0.0F, -1.9F, 0.0F, -0.42F, 0.0F, 0.0F).turn("claw", -0.75F, 0.35F, 0.0F)
                .turn("palm", -0.75F, -0.45F, 0.0F).turn("thumb", 0.55F, 0.0F, 0.0F).turn("front_leg", 0.0F, -0.2F, 0.2F)
                .turn("back_leg", 0.0F, 0.0F, -0.35F).turn("eye", 0.3F, 0.0F, 0.0F);
        this.climb = new Posture(this).move("body", 0.0F, -4.4F, 0.0F, -1.5F, 0.0F, 0.0F).turn("front_leg", 0.0F, -0.7F, -0.12F)
                .turn("middle_leg", 0.0F, -0.1F, -0.12F).turn("back_leg", 0.0F, 0.3F, -0.12F).turn("front_shin", 0.0F, 0.0F, 0.35F)
                .turn("middle_shin", 0.0F, 0.0F, 0.35F).turn("back_shin", 0.0F, 0.0F, 0.35F).turn("claw", -0.2F, 0.1F, 0.0F)
                .turn("palm", -0.2F, 0.0F, 0.0F).turn("eye", 0.35F, 0.0F, 0.0F);
        this.carry = new Posture(this).turn("claw", 0.12F, -0.1F, 0.0F).turn("palm", 0.05F, -0.55F, 0.0F).turn("thumb", 0.35F, 0.0F, 0.0F);
        this.legs = new ModelPart[][] {pair("front_leg"), pair("middle_leg"), pair("back_leg")};
        this.feelers = pair("feeler");
        this.eyes = pair("eye");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 21).addBox(-4.5F, -3.1F, -3.4F, 9.0F, 6.0F, 9.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(68, 36).addBox(-3.5F, -3.2F, -7.3F, 7.0F, 6.0F, 5.0F, new CubeDeformation(-0.3F, -0.4F, -0.3F))
                        .texOffs(114, 36).addBox(-1.5F, -2.9F, -9.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, -0.4F))
                        .texOffs(64, 48).addBox(-3.5F, -4.2F, -2.4F, 7.0F, 2.0F, 7.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(0, 36).addBox(-4.0F, 1.7F, -5.3F, 8.0F, 2.0F, 10.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, 13.4F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(88, 15).addBox(-1.0F, -1.0F, -2.7F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(1.1F * out, -1.9F, -8.0F, -0.1F, -0.18F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition feeler = body.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 15).addBox(-0.5F, -0.5F, -3.5F, 1.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(1.9F * out, -0.6F, -7.8F, 0.35F, -0.55F * out, 0.0F));
            feeler.addOrReplaceChild(side + "feeler_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(92, 36).addBox(-0.5F, -0.5F, -9.4F, 1.0F, 1.0F, 10.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.2F, -0.75F, -0.25F * out, 0.0F));
        }
        body.addOrReplaceChild("mouth", CubeListBuilder.create()
                        .texOffs(76, 15).addBox(-2.0F, -0.6F, -1.4F, 4.0F, 3.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                PartPose.offset(0.0F, 1.2F, -7.6F));
        // Its back end, in plates, folded under at the tip.
        PartDefinition abdomen = body.addOrReplaceChild("abdomen", CubeListBuilder.create()
                        .texOffs(36, 36).addBox(-5.0F, -3.0F, -0.7F, 10.0F, 6.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(20, 48).addBox(-4.0F, -2.8F, 4.6F, 8.0F, 6.0F, 4.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 4.4F, -0.12F, 0.0F, 0.0F));
        abdomen.addOrReplaceChild("abdomen_tip", CubeListBuilder.create()
                        .texOffs(92, 48).addBox(-3.0F, -2.0F, -0.8F, 6.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, 7.8F, -0.9F, 0.0F, 0.0F));
        // A young one's back is soft: it wears half a coconut over it.
        body.addOrReplaceChild("coconut", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-6.5F, -6.2F, -1.6F, 13.0F, 12.0F, 9.0F, new CubeDeformation(-0.3F, -0.2F, -0.2F))
                        .texOffs(36, 21).addBox(-5.0F, -5.2F, 6.4F, 10.0F, 10.0F, 3.0F, new CubeDeformation(-0.2F, -0.4F, -0.2F))
                        .texOffs(44, 0).addBox(-5.0F, -7.4F, 0.2F, 10.0F, 14.0F, 6.0F, new CubeDeformation(-0.365F, -0.165F, -0.165F))
                        .texOffs(76, 0).addBox(-7.5F, -4.7F, 0.2F, 15.0F, 9.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -0.4F, 5.6F, -0.35F, 0.0F, 0.0F));
        PartDefinition rightClaw = body.addOrReplaceChild("right_claw", CubeListBuilder.create()
                        .texOffs(110, 21).addBox(-2.0F, -1.916F, -4.348F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.488F, -0.488F, -0.148F)),
                PartPose.offsetAndRotation(-4.4F, 0.6F, -4.8F, -0.15F, -0.62F, 0.0F));
        PartDefinition rightPalm = rightClaw.addOrReplaceChild("right_palm", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-2.0F, -2.416F, -5.184F, 4.0F, 5.0F, 6.0F, new CubeDeformation(-0.068F, -0.232F, -0.144F))
                        .texOffs(18, 59).addBox(-1.5F, 0.26F, -9.304F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.24F, -0.076F, -0.4F))
                        .texOffs(110, 30).addBox(-1.0F, 0.26F, -10.408F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.244F, -0.328F, -0.16F)),
                PartPose.offsetAndRotation(-0.2F, 0.6F, -3.528F, 0.35F, 0.75F, 0.0F));
        rightPalm.addOrReplaceChild("right_thumb", CubeListBuilder.create()
                        .texOffs(34, 59).addBox(-1.5F, -1.168F, -4.516F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.408F, -0.16F, -0.148F))
                        .texOffs(118, 30).addBox(-1.0F, -1.126F, -5.788F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.328F, -0.37F, -0.244F)),
                PartPose.offsetAndRotation(0.4F, -0.588F, -4.536F, -0.2F, 0.0F, 0.0F));
        // The big claw is the left one, on nearly all of them.
        PartDefinition leftClaw = body.addOrReplaceChild("left_claw", CubeListBuilder.create()
                        .texOffs(44, 48).addBox(-2.0F, -1.9F, -5.2F, 4.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F)),
                PartPose.offsetAndRotation(4.4F, 0.6F, -4.8F, -0.15F, 0.62F, 0.0F));
        PartDefinition leftPalm = leftClaw.addOrReplaceChild("left_palm", CubeListBuilder.create()
                        .texOffs(62, 21).addBox(-2.5F, -2.9F, -6.1F, 5.0F, 6.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.1F))
                        .texOffs(112, 48).addBox(-1.5F, 0.0F, -10.6F, 3.0F, 3.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(114, 42).addBox(-1.0F, 0.5F, -12.2F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.2F, 0.6F, -4.2F, 0.35F, -0.75F, 0.0F));
        leftPalm.addOrReplaceChild("left_thumb", CubeListBuilder.create()
                        .texOffs(0, 59).addBox(-1.5F, -1.2F, -5.4F, 3.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(0, 67).addBox(-1.0F, -1.15F, -6.7F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.25F, -0.1F)),
                PartPose.offsetAndRotation(-0.4F, -0.7F, -5.4F, -0.2F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 59).addBox(left ? -1.1F : -9.9F, -1.5F, -1.5F, 11.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(4.4F * out, 0.8F, -2.0F, 0.0F, 0.42F * out, -0.42F * out));
            PartDefinition frontShin = frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(86, 21).addBox(-1.5F, -1.0F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.444F, -0.2F, -0.444F)),
                    PartPose.offset(9.0F * out, 0.0F, 0.0F));
            frontShin.addOrReplaceChild(side + "front_toe", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 9).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.184F, -0.2F, -0.184F))
                            .texOffs(122, 42).addBox(-0.5F, 2.9F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.02F, -0.1F, -0.02F)),
                    PartPose.offsetAndRotation(0.0F, 8.28F, 0.0F, 0.0F, 0.0F, 0.32F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition middleLeg = body.addOrReplaceChild(side + "middle_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 59).addBox(left ? -1.0F : -10.0F, -1.5F, -1.5F, 11.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.35F, -0.35F)),
                    PartPose.offsetAndRotation(4.4F * out, 0.8F, 1.0F, 0.0F, -0.02F * out, -0.42F * out));
            PartDefinition middleShin = middleLeg.addOrReplaceChild(side + "middle_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 21).addBox(-1.5F, -0.9F, -1.5F, 3.0F, 10.0F, 3.0F, new CubeDeformation(-0.488F, -0.1F, -0.488F)),
                    PartPose.offset(9.2F * out, 0.0F, 0.0F));
            middleShin.addOrReplaceChild(side + "middle_toe", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 59).addBox(-1.0F, -0.6F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.218F, -0.2F, -0.218F))
                            .texOffs(122, 59).addBox(-0.5F, 2.9F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.04F, -0.1F, -0.04F)),
                    PartPose.offsetAndRotation(0.0F, 8.464F, 0.0F, 0.0F, 0.0F, 0.32F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition backLeg = body.addOrReplaceChild(side + "back_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(108, 15).addBox(left ? -1.0F : -7.0F, -1.0F, -1.0F, 8.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(4.4F * out, 0.8F, 3.6F, 0.0F, -0.6F * out, -0.42F * out));
            PartDefinition backShin = backLeg.addOrReplaceChild(side + "back_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(118, 0).addBox(-1.0F, -0.9F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.252F, -0.1F, -0.252F)),
                    PartPose.offset(6.2F * out, 0.0F, 0.0F));
            backShin.addOrReplaceChild(side + "back_toe", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 59).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.422F, -0.1F, -0.422F))
                            .texOffs(122, 62).addBox(-0.5F, 3.1F, -0.5F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.16F, -0.1F, -0.16F)),
                    PartPose.offsetAndRotation(0.0F, 5.704F, 0.0F, 0.0F, 0.0F, 0.32F * out));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(CoconutCrabEntity crab, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        coconut.visible = young;
        abdomen.visible = !young;
        float age = ageInTicks + crab.getId() * 19.0F;
        float resting = crab.getResting(partialTick);
        float going = crab.getClimbing(partialTick) * (1.0F - resting);
        float cracking = crab.getCracking(partialTick) * (1.0F - resting);
        float threatening = crab.getThreatening(partialTick) * (1.0F - resting) * (1.0F - going);
        rest.apply(resting);
        climb.apply(going);
        threat.apply(threatening);
        carry.apply((crab.getCarried().isEmpty() ? 0.0F : 1.0F) * (1.0F - resting) * (1.0F - going));
        float walking = Math.min(1.0F, limbSwingAmount * 2.2F) * (1.0F - resting) * (1.0F - going);
        step(limbSwing * 1.6F, walking);
        step(age * 0.55F, climbing(crab) * going);
        body.y += Mth.sin(limbSwing * 3.2F) * 0.3F * walking;
        // The hammer comes down, and down, and down.
        float blow = Math.max(0.0F, Mth.sin(age * 0.39F)) * cracking;
        body.xRot += 0.12F * cracking;
        leftClaw.xRot -= blow * 0.95F;
        leftPalm.xRot += (0.35F - blow * 0.5F) * cracking;
        rightClaw.xRot += 0.15F * cracking;
        rightPalm.yRot += 0.3F * cracking;
        // Snapping at the air, and feeling about.
        float snap = Math.max(0.0F, Mth.sin(age * 0.5F)) * threatening;
        rightThumb.xRot += snap * 0.35F;
        leftThumb.xRot += Math.max(0.0F, Mth.sin(age * 0.5F + 1.7F)) * 0.35F * threatening + 0.12F * going * Math.max(0.0F, Mth.sin(age * 0.8F));
        float awake = 1.0F - resting * 0.85F;
        for (int i = 0; i < 2; i++) {
            feelers[i].xRot += Mth.sin(age * 0.17F + i * 1.9F) * 0.22F * awake;
            feelers[i].yRot += Mth.sin(age * 0.11F + i * 2.7F) * 0.16F * awake;
            eyes[i].yRot += Mth.clamp(netHeadYaw, -40.0F, 40.0F) * 0.5F * Mth.DEG_TO_RAD * awake;
        }
        mouth.y += Mth.sin(age * 0.6F) * 0.12F * awake;
        body.yScale = 1.0F + Mth.sin(age * 0.07F) * 0.01F;
    }

    /** Three legs lift and swing on while the other three stand. */
    private void step(float stride, float amount) {
        for (int pair = 0; pair < legs.length; pair++) {
            for (int i = 0; i < 2; i++) {
                float out = i == 0 ? 1.0F : -1.0F;
                float phase = stride + ((pair + i) % 2) * Mth.PI;
                legs[pair][i].yRot += Mth.cos(phase) * 0.3F * out * amount * out;
                legs[pair][i].zRot += Math.max(0.0F, Mth.sin(phase)) * 0.3F * out * amount;
            }
        }
    }

    /** Between its claws, in front of its mouth. {@code pose} is at the model's origin. */
    public void translateToClaws(PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        pose.translate(0.0F, 2.0F / 16.0F, -13.0F / 16.0F);
    }
}
