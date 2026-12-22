package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.steppe.WildHorseEntity;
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
 * A wild horse of the steppe: thick in the neck and heavy in the head, short in the leg, dun above and pale below, with a black brush of a mane, a dark
 * stripe down its back and faint bars on its legs. It walks, gallops, crops the grass, rears up on its hind legs and swishes its tail. Texture
 * 128x128.
 */
public class WildHorseModel extends HierarchicalModel<WildHorseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("wild_horse"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.95F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart jaw;
    private final ModelPart bridle;
    private final ModelPart tail;
    private final ModelPart tailHair;
    private final ModelPart saddle;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public WildHorseModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.jaw = head.getChild("jaw");
        this.bridle = head.getChild("bridle");
        this.tail = body.getChild("tail");
        this.tailHair = tail.getChild("tail_hair");
        this.saddle = body.getChild("saddle");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -5.9F, -9.7F, 11.0F, 12.0F, 10.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(0, 22).addBox(-6.0F, -5.3F, -1.3F, 12.0F, 11.0F, 7.0F, new CubeDeformation(-0.4F, 0.0F, -0.3F))
                        .texOffs(88, 0).addBox(-5.5F, -6.3F, 3.2F, 11.0F, 11.0F, 8.0F, new CubeDeformation(-0.3F, -0.4F, -0.2F))
                        .texOffs(44, 40).addBox(-4.0F, -5.0F, -10.9F, 8.0F, 10.0F, 2.0F, new CubeDeformation(0.0F, -0.4F, -0.1F)),
                PartPose.offset(0.0F, 7.8F, 0.4F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(102, 22).addBox(-2.5F, -13.0F, -3.2F, 5.0F, 8.0F, 7.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(38, 22).addBox(-3.0F, -7.0F, -3.7F, 6.0F, 10.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -2.4F, -8.4F, 0.66F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 40).addBox(-3.0F, -3.8F, -5.0F, 6.0F, 7.0F, 8.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(0, 55).addBox(-2.5F, -2.65F, -8.9F, 5.0F, 5.0F, 5.0F, new CubeDeformation(-0.2F, -0.15F, -0.3F))
                        .texOffs(56, 55).addBox(-2.5F, -2.3F, -11.7F, 5.0F, 5.0F, 4.0F, new CubeDeformation(0.0F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -11.6F, -0.6F, -0.26F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(122, 55).addBox(-1.0F, -3.2F, -0.5F, 2.0F, 4.0F, 1.0F, new CubeDeformation(-0.05F, -0.4F, 0.0F))
                            .texOffs(42, 19).addBox(-1.0F, -4.1F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.45F, -0.4F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, -3.0F, 1.2F, -0.1F, -0.3F * out, 0.12F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(86, 55).addBox(-2.0F, -0.5F, -4.8F, 4.0F, 2.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 1.6F, -4.6F));
        head.addOrReplaceChild("bridle", CubeListBuilder.create()
                        .texOffs(32, 65).addBox(-3.0F, -3.05F, -7.0F, 6.0F, 6.0F, 1.0F, new CubeDeformation(-0.45F, -0.35F, 0.0F))
                        .texOffs(106, 55).addBox(-3.5F, -3.75F, -1.5F, 7.0F, 7.0F, 1.0F, new CubeDeformation(-0.35F, -0.2F, 0.0F))
                        .texOffs(46, 65).addBox(-3.3F, -1.6F, -6.7F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(60, 65).addBox(2.3F, -1.6F, -6.7F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(18, 72).addBox(-3.2F, 0.1F, -7.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(24, 72).addBox(2.2F, 0.1F, -7.5F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        // It hasn't a forelock.
        head.addOrReplaceChild("mane_top", CubeListBuilder.create()
                        .texOffs(74, 65).addBox(-1.0F, -2.9F, -1.2F, 2.0F, 4.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -3.2F, 1.4F, 0.5F, 0.0F, 0.0F));
        // Its mane, a stiff brush that never falls over.
        neck.addOrReplaceChild("mane", CubeListBuilder.create()
                        .texOffs(66, 22).addBox(-1.0F, -13.0F, -1.0F, 2.0F, 14.0F, 4.0F, new CubeDeformation(-0.05F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, -0.4F, 3.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(74, 55).addBox(-1.5F, -1.0F, -1.1F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.0F, 10.6F, 0.2F, 0.0F, 0.0F));
        // Short hair at the root of its tail, and long below.
        tail.addOrReplaceChild("tail_hair", CubeListBuilder.create()
                        .texOffs(28, 40).addBox(-2.0F, -0.2F, -1.8F, 4.0F, 11.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offset(0.0F, 4.0F, 0.4F));
        // A blanket, a leather saddle and stirrups, when it has them on.
        body.addOrReplaceChild("saddle", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-6.0F, -6.6F, -5.8F, 12.0F, 8.0F, 11.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(82, 40).addBox(-4.0F, -7.5F, -4.8F, 8.0F, 2.0F, 9.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(112, 65).addBox(-3.0F, -8.8F, -5.0F, 6.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1F))
                        .texOffs(0, 72).addBox(-3.5F, -8.5F, 2.5F, 7.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F))
                        .texOffs(20, 55).addBox(-6.6F, -4.4F, -2.9F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(32, 55).addBox(5.6F, -4.4F, -2.9F, 1.0F, 5.0F, 5.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(104, 65).addBox(-6.6F, 0.2F, -1.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(108, 65).addBox(5.6F, 0.2F, -1.1F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(84, 65).addBox(-7.2F, 3.6F, -2.1F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                        .texOffs(94, 65).addBox(5.2F, 3.6F, -2.1F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(64, 40).addBox(left ? -1.9F : -2.1F, -3.1F, -2.4F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                            .texOffs(116, 40).addBox(left ? -1.45F : -1.55F, 3.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.15F, -0.2F, -0.1F))
                            .texOffs(0, 65).addBox(left ? -1.95F : -2.05F, 9.8F, -2.1F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.35F, -0.4F, -0.2F)),
                    PartPose.offset(3.0F * out, 11.6F, -6.6F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(78, 22).addBox(left ? -2.3F : -2.7F, -3.7F, -3.5F, 5.0F, 9.0F, 7.0F, new CubeDeformation(-0.23F, -0.23F, -0.03F))
                            .texOffs(44, 55).addBox(left ? -1.4F : -1.6F, 4.6F, 0.0F, 3.0F, 7.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(16, 65).addBox(left ? -1.9F : -2.1F, 10.6F, -0.7F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.4F, -0.1F)),
                    PartPose.offset(3.0F * out, 10.8F, 7.2F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private static final float HIP_Y = 11.0F;
    private static final float HIP_Z = 7.4F;

    @Override
    public void setupAnim(WildHorseEntity horse, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        saddle.visible = horse.isSaddled();
        bridle.visible = saddle.visible;
        float headScale = young ? 1.2F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float age = ageInTicks + horse.getId() * 37.0F;
        float partialTick = ageInTicks - horse.tickCount;
        float moving = Math.min(1.0F, limbSwingAmount);
        float eating = horse.getEatAnim(partialTick);
        float rearing = horse.getStandAnim(partialTick);
        float down = 1.0F - rearing;
        float gallop = Mth.clamp((limbSwingAmount - 0.55F) * 2.5F, 0.0F, 1.0F);
        float stride = limbSwing * 0.6662F;
        // At a gallop its fore legs go nearly together, and so do its hind legs.
        rightHindLeg.xRot = Mth.cos(stride) * 0.8F * moving * down;
        leftHindLeg.xRot = Mth.cos(stride + Mth.lerp(gallop, Mth.PI, 0.7F)) * 0.8F * moving * down;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.85F * moving * down;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.lerp(gallop, 0.0F, Mth.PI - 0.7F)) * 0.85F * moving * down;
        body.xRot = Mth.sin(stride) * 0.07F * gallop * down;
        body.y -= Math.abs(Mth.cos(stride)) * 0.8F * moving * down;
        neck.xRot += (0.2F * gallop + Mth.sin(stride + 0.6F) * 0.08F * moving) * down;
        float busy = Math.max(eating, rearing);
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F * (1.0F - busy);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F * (1.0F - busy);
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F * (1.0F - busy);
        neck.xRot += 1.2F * eating;
        neck.y += 1.6F * eating;
        head.xRot -= 0.38F * eating;
        jaw.xRot = 0.3F * horse.getMouthAnim(partialTick) + Math.max(0.0F, Mth.sin(age * 0.5F)) * 0.14F * eating;
        rightEar.xRot -= 0.5F * rearing;
        leftEar.xRot -= 0.5F * rearing;
        rightEar.yRot += Mth.sin(age * 0.05F) * 0.3F * down;
        leftEar.yRot += Mth.sin(age * 0.043F + 1.7F) * 0.3F * down;
        tail.xRot += 0.45F * gallop;
        tail.zRot = Mth.sin(age * (horse.tailCounter != 0 ? 0.7F : 0.08F)) * (horse.tailCounter != 0 ? 0.4F : 0.08F);
        tailHair.zRot = tail.zRot * 0.6F;
        if (rearing > 0.0F) {
            for (ModelPart part : new ModelPart[] {body, rightFrontLeg, leftFrontLeg}) {
                ModelPoses.tilt(part, HIP_Y, HIP_Z, -0.78F * rearing);
            }
            // Its fore hooves strike out.
            float strike = Mth.cos(ageInTicks * 0.6F + Mth.PI);
            rightFrontLeg.xRot += (-0.55F + strike * 0.55F) * rearing;
            leftFrontLeg.xRot += (-0.55F - strike * 0.55F) * rearing;
            neck.xRot += 0.32F * rearing;
            head.xRot += 0.2F * rearing;
            jaw.xRot += 0.25F * rearing;
        }
    }
}
