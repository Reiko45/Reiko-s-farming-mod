package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.southwilds.MaraEntity;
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
 * A mara: a guinea pig that grew up to be a deer. It walks on long thin legs, sits down like a dog to look about, goes off in bounds with all four feet in
 * the air, crops the grass and digs its den with its hands. Texture 128x64.
 */
public class MaraModel extends PartsModel<MaraEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mara"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.62F;

    private final Posture graze;
    private final Posture sit;
    private final Posture bound;
    private final Posture dig;

    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightArm;
    private final ModelPart rightHand;
    private final ModelPart leftArm;
    private final ModelPart leftHand;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public MaraModel(ModelPart root) {
        super(root);
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightArm = root.getChild("right_arm");
        this.rightHand = rightArm.getChild("right_hand");
        this.leftArm = root.getChild("left_arm");
        this.leftHand = leftArm.getChild("left_hand");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
        this.graze = new Posture(this).move("body", 0.0F, 0.6F, 0.0F, 0.16F, 0.0F, 0.0F).turn("neck", 1.0F, 0.0F, 0.0F)
                .turn("head", -0.1F, 0.0F, 0.0F).turn("arm", -0.18F, 0.0F, 0.0F);
        this.sit = new Posture(this).move("body", 0.0F, 2.674F, 1.258F, -0.5F, 0.0F, 0.0F).move("arm", 0.0F, -0.255F, 0.984F, 0.0F, 0.0F, 0.0F)
                .turn("neck", 0.25F, 0.0F, 0.0F).turn("head", 0.25F, 0.0F, 0.0F).move("leg", 0.0F, 1.8F, 0.0F, -1.25F, 0.0F, 0.0F)
                .turn("shank", 1.95F, 0.0F, 0.0F).turn("foot", -0.7F, 0.0F, 0.0F);
        this.bound = new Posture(this).turn("arm", -0.7F, 0.0F, 0.0F).turn("hand", 0.5F, 0.0F, 0.0F).turn("leg", 1.0F, 0.0F, 0.0F)
                .turn("shank", 0.15F, 0.0F, 0.0F).turn("foot", 0.4F, 0.0F, 0.0F).turn("neck", 0.15F, 0.0F, 0.0F)
                .turn("body", -0.06F, 0.0F, 0.0F);
        this.dig = new Posture(this).move("body", 0.0F, 0.8F, 0.0F, 0.2F, 0.0F, 0.0F).turn("neck", 0.75F, 0.0F, 0.0F)
                .turn("head", 0.1F, 0.0F, 0.0F).move("arm", 0.0F, 1.2F, 0.0F, -0.45F, 0.0F, 0.0F);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-3.5F, -3.9F, -7.3F, 7.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, -0.3F, -0.1F))
                        .texOffs(0, 0).addBox(-4.0F, -4.1F, -0.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(62, 0).addBox(-3.0F, -5.0F, -5.4F, 6.0F, 2.0F, 12.0F, new CubeDeformation(-0.1F, -0.4F, -0.2F))
                        .texOffs(46, 16).addBox(-3.5F, -3.4F, 6.95F, 7.0F, 7.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.25F)),
                PartPose.offset(0.0F, 11.4F, 0.6F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(98, 0).addBox(-3.0F, -5.4F, -2.9F, 6.0F, 8.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.0F, -6.0F, 0.55F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(20, 16).addBox(-3.0F, -3.3F, -4.3F, 6.0F, 6.0F, 7.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F))
                        .texOffs(20, 30).addBox(-2.5F, -3.9F, -2.9F, 5.0F, 1.0F, 5.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F))
                        .texOffs(64, 16).addBox(-2.5F, -2.1F, -7.3F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                        .texOffs(0, 30).addBox(-2.0F, 2.0F, -6.0F, 4.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -1.6F, -0.45F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 30).addBox(left ? -1.4F : -1.6F, -3.4F, -0.5F, 3.0F, 4.0F, 1.0F)
                            .texOffs(122, 0).addBox(left ? -0.9F : -1.1F, -4.9F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                    PartPose.offsetAndRotation(2.1F * out, -2.9F, 1.5F, -0.1F, -0.5F * out, 0.5F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(62, 14).addBox(left ? -0.2F : -3.8F, -1.19F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.2F, -0.39F, 0.0F))
                            .texOffs(70, 14).addBox(left ? -0.2F : -3.8F, -0.29F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.2F, -0.39F, 0.0F))
                            .texOffs(78, 14).addBox(left ? -0.2F : -3.8F, 0.61F, 0.0F, 4.0F, 1.0F, 0.0F, new CubeDeformation(-0.2F, -0.39F, 0.0F)),
                    PartPose.offsetAndRotation(1.9F * out, 0.8F, -4.6F, 0.0F, -0.5F * out, 0.0F));
        }
        // A black rump with a white hem under it, like a skirt.
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(122, 3).addBox(-1.0F, -0.6F, -0.25F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, 8.4F, 0.7F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = parts.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 16).addBox(left ? -1.45F : -1.55F, -1.6F, -1.45F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.35F, -0.2F, -0.15F))
                            .texOffs(102, 16).addBox(-1.0F, 3.55F, -0.95F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F)),
                    PartPose.offset(2.2F * out, 13.4F, -5.0F));
            arm.addOrReplaceChild(side + "hand", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 30).addBox(-1.5F, -0.45F, -1.85F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.45F, -0.35F, -0.15F))
                            .texOffs(122, 6).addBox(left ? 0.2F : -1.2F, 0.3F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(122, 9).addBox(left ? -0.52F : -0.48F, 0.3F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(46, 25).addBox(left ? -1.24F : 0.24F, 0.3F, -3.0F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                    PartPose.offset(0.0F, 9.4F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Long hind legs that fold up under it like a hare's.
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 16).addBox(left ? -1.9F : -2.1F, -2.7F, -3.0F, 4.0F, 8.0F, 6.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F)),
                    PartPose.offsetAndRotation(2.5F * out, 12.9F, 5.0F, 0.15F, 0.0F, 0.0F));
            PartDefinition shank = leg.addOrReplaceChild(side + "shank", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 16).addBox(-1.0F, -0.9F, -1.0F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 4.8F, 1.8F, -0.35F, 0.0F, 0.0F));
            shank.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 16).addBox(-1.5F, -0.45F, -3.8F, 3.0F, 2.0F, 5.0F, new CubeDeformation(-0.4F, -0.35F, -0.2F))
                            .texOffs(52, 25).addBox(left ? 0.2F : -1.2F, 0.3F, -4.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(58, 25).addBox(left ? -0.52F : -0.48F, 0.3F, -4.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F))
                            .texOffs(64, 25).addBox(left ? -1.24F : 0.24F, 0.3F, -4.9F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, -0.1F, -0.4F)),
                    PartPose.offsetAndRotation(0.0F, 5.2F, -0.1F, 0.2F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(MaraEntity mara, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        reset(head);
        if (young) {
            head.xScale = 1.2F;
            head.yScale = 1.2F;
            head.zScale = 1.2F;
        }
        float age = ageInTicks + mara.getId() * 33.0F;
        float bounding = mara.isInWater() ? 0.0F : mara.getBounding(partialTick);
        float digging = mara.getDigging(partialTick);
        float grazing = mara.getHeadDown(partialTick) * (1.0F - digging);
        float moving = Math.min(1.0F, limbSwingAmount);
        // Sat down, on and off, when there's nothing doing.
        float idle = 1.0F - Math.min(1.0F, limbSwingAmount * 6.0F);
        float sitting = ModelPoses.ease(Mth.sin(age * 0.012F) * 4.0F - 1.2F, 1.0F) * idle * (1.0F - grazing) * (1.0F - digging) * (1.0F - bounding);
        ModelPoses.walk(rightArm, leftArm, rightLeg, leftLeg, limbSwing, moving * (1.0F - bounding), 0.85F, 0.9F);
        rightHand.xRot += Math.max(0.0F, Mth.sin(limbSwing * 0.85F + Mth.PI)) * 0.6F * moving;
        leftHand.xRot += Math.max(0.0F, Mth.sin(limbSwing * 0.85F)) * 0.6F * moving;
        body.y -= Math.abs(Mth.sin(limbSwing * 0.85F)) * 0.6F * moving;
        graze.apply(grazing);
        neck.xRot += Mth.sin(age * 0.35F) * 0.05F * grazing;
        dig.apply(digging);
        float scrape = Mth.sin(age * 0.9F) * 0.5F * digging;
        rightArm.xRot += scrape;
        leftArm.xRot -= scrape;
        sit.apply(sitting);
        bound.apply(bounding);
        float lift = Mth.clamp((float) (mara.getY() - mara.yo) * 1.6F, -0.35F, 0.35F) * bounding;
        ModelPoses.tilt(body, 12.0F, 0.0F, -lift);
        rightEar.zRot += Math.max(0.0F, Mth.sin(age * 0.06F) - 0.75F) * 1.6F;
        leftEar.zRot -= Math.max(0.0F, Mth.sin(age * 0.05F + 2.0F) - 0.75F) * 1.6F;
        rightEar.yRot += Mth.sin(age * 0.045F) * 0.25F;
        leftEar.yRot += Mth.sin(age * 0.039F + 1.0F) * 0.25F;
        float free = (1.0F - grazing) * (1.0F - digging);
        neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.3F * free;
        look(head, netHeadYaw * 0.6F * free, headPitch * 0.7F * free);
    }
}
