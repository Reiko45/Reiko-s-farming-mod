package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kangaroo.KangarooEntity;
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
 * A kangaroo: a big one leaning back on its tail, with a deer's long face, tall ears, little dark paws held in front of it and
 * great hind feet. It sails along stretched out, legs back, then swung forward to land; props itself on its paws and tail to graze;
 * stands up straight to box, and leans right back on its tail to kick with both feet; and lies about on one elbow in the heat of the
 * day. A doe has a pouch, with the joey's head out of it if there's one in there. Texture 128x128.
 */
public class KangarooModel extends HierarchicalModel<KangarooEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("kangaroo"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightArm;
    private final ModelPart rightForearm;
    private final ModelPart leftArm;
    private final ModelPart leftForearm;
    private final ModelPart pouch;
    private final ModelPart joey;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;
    private final ModelPart rightLeg;
    private final ModelPart rightShin;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftShin;
    private final ModelPart leftFoot;

    public KangarooModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightArm = chest.getChild("right_arm");
        this.rightForearm = rightArm.getChild("right_forearm");
        this.leftArm = chest.getChild("left_arm");
        this.leftForearm = leftArm.getChild("left_forearm");
        this.pouch = body.getChild("pouch");
        this.joey = body.getChild("joey");
        this.tail = root.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
        this.rightLeg = root.getChild("right_leg");
        this.rightShin = rightLeg.getChild("right_shin");
        this.rightFoot = rightShin.getChild("right_foot");
        this.leftLeg = root.getChild("left_leg");
        this.leftShin = leftLeg.getChild("left_shin");
        this.leftFoot = leftShin.getChild("left_foot");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // The hips, and up from them the waist and the chest, each its own part so it can bend.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -11.0F, -7.0F, 14.0F, 16.0F, 13.0F)
                        .texOffs(0, 65).addBox(-6.0F, 4.0F, -6.0F, 12.0F, 3.0F, 11.0F)
                        .texOffs(46, 65).addBox(-5.5F, -13.0F, -5.6F, 11.0F, 3.0F, 11.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 7.0F, 5.0F, 0.5F, 0.0F, 0.0F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-5.5F, -11.0F, -5.0F, 11.0F, 13.0F, 10.0F)
                        .texOffs(0, 79).addBox(-4.5F, -12.6F, -3.6F, 9.0F, 3.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -11.0F, 0.5F, 0.12F, 0.0F, 0.0F));
        // A long face, big ears and, on a red kangaroo, the marks beside its nose.
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(68, 48).addBox(-3.0F, -8.0F, -3.0F, 6.0F, 10.0F, 6.0F),
                PartPose.offsetAndRotation(0.0F, -11.5F, 0.0F, -0.3F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(38, 29).addBox(-4.0F, -5.0F, -6.0F, 8.0F, 8.0F, 9.0F)
                        .texOffs(92, 48).addBox(-3.0F, -2.5F, -13.0F, 6.0F, 5.0F, 7.0F)
                        .texOffs(54, 23).addBox(-2.5F, -1.8F, -15.0F, 5.0F, 4.0F, 2.0F)
                        .texOffs(92, 60).addBox(-2.0F, -2.3F, -15.4F, 4.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, -0.5F, -0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(110, 23).addBox(-1.5F, -2.25F, -1.0F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.0F, -0.25F, -0.1F))
                            .texOffs(78, 79).addBox(-2.5F, -8.0F, -1.0F, 5.0F, 6.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.25F))
                            .texOffs(104, 60).addBox(-2.0F, -9.8F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, -0.35F))
                            .texOffs(120, 23).addBox(-1.0F, -11.3F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.45F)),
                    PartPose.offsetAndRotation(2.6F * out, -4.4F, 1.0F, 0.05F, -0.35F * out, 0.22F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short arms, dark at the paws.
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(90, 65).addBox(-2.0F, -1.2F, -2.0F, 4.0F, 8.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(5.4F * out, -8.5F, -1.5F, -0.95F, 0.0F, -0.1F * out));
            arm.addOrReplaceChild(side + "forearm", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 65).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 8.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F))
                            .texOffs(68, 23).addBox(-1.5F, 7.6F, -1.8F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                    PartPose.offsetAndRotation(0.0F, 6.2F, 0.0F, -0.75F, 0.0F, 0.0F));
        }
        // The doe's pouch, and the joey looking out of it.
        body.addOrReplaceChild("pouch", CubeListBuilder.create()
                        .texOffs(34, 79).addBox(-4.5F, 0.0F, -1.8F, 9.0F, 8.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -3.5F, -6.6F, 0.1F, 0.0F, 0.0F));
        PartDefinition joey = body.addOrReplaceChild("joey", CubeListBuilder.create()
                        .texOffs(58, 79).addBox(-2.5F, -4.0F, -3.2F, 5.0F, 5.0F, 5.0F)
                        .texOffs(80, 23).addBox(-1.5F, -2.1F, -6.2F, 3.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(118, 48).addBox(-2.2F, 0.2F, -4.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F))
                        .texOffs(118, 53).addBox(0.2F, 0.2F, -4.8F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -4.2F, -7.2F, -0.35F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            joey.addOrReplaceChild(side + "joey_ear", CubeListBuilder.create().mirror(left)
                            .texOffs(104, 23).addBox(-1.0F, -4.5F, -0.5F, 2.0F, 5.0F, 1.0F),
                    PartPose.offsetAndRotation(1.6F * out, -3.6F, 0.0F, 0.0F, -0.3F * out, 0.35F * out));
        }
        // A tail as thick as a leg, in three pieces.
        PartDefinition tail = parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 29).addBox(-3.5F, -3.5F, -2.0F, 7.0F, 7.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 9.5F, 9.0F, -0.62F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(72, 29).addBox(-2.5F, -2.6F, 0.0F, 5.0F, 5.0F, 12.0F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 9.4F, 0.12F, 0.0F, 0.0F));
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(0, 48).addBox(-2.0F, -1.95F, 0.0F, 4.0F, 4.0F, 13.0F, new CubeDeformation(-0.25F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.2F, 11.4F, 0.42F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // The great hind legs: thigh, shin and a foot as long as either.
            PartDefinition leg = parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 0).addBox(-3.0F, -4.0F, -4.6F, 6.0F, 13.0F, 9.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(5.6F * out, 7.5F, 4.5F, -0.62F, 0.0F, 0.0F));
            PartDefinition shin = leg.addOrReplaceChild(side + "shin", CubeListBuilder.create().mirror(left)
                            .texOffs(106, 29).addBox(-2.0F, -1.0F, -2.0F, 4.0F, 13.0F, 4.0F, new CubeDeformation(-0.3F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 7.8F, -2.6F, 1.33F, 0.0F, 0.0F));
            shin.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 48).addBox(-2.0F, -1.5F, -10.0F, 4.0F, 3.0F, 13.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                            .texOffs(92, 23).addBox(-1.0F, -0.9F, -13.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(116, 60).addBox(-1.0F, -0.9F, -15.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                            .texOffs(122, 29).addBox(left ? 0.85F : -1.85F, -0.9F, -11.3F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F))
                            .texOffs(122, 33).addBox(left ? -1.85F : 0.85F, -0.9F, -11.3F, 1.0F, 2.0F, 2.0F, new CubeDeformation(-0.05F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(0.0F, 11.2F, 0.3F, -0.71F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(KangarooEntity kangaroo, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float headScale = young ? 1.3F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float partialTick = ageInTicks - kangaroo.tickCount;
        boolean doe = kangaroo.isFemale() && !young;
        pouch.visible = doe;
        joey.visible = doe && kangaroo.isCarrying();
        joey.yRot = Mth.sin(ageInTicks * 0.05F) * 0.35F;

        float lie = kangaroo.getLie(partialTick);
        float look = 1.0F - 0.7F * lie;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F * look;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.55F * look;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F * look;
        // Its ears turn this way and that, one at a time.
        rightEar.yRot += twitch(ageInTicks + kangaroo.getId() * 13) * 0.6F;
        leftEar.yRot -= twitch(ageInTicks + kangaroo.getId() * 13 + 47.0F) * 0.6F;
        chest.xRot += Mth.sin(ageInTicks * 0.07F) * 0.015F;

        float hop = kangaroo.getHop(partialTick);
        if (hop >= 0.0F) {
            hop(hop);
            return;
        }
        float kick = kangaroo.getKick(partialTick);
        if (kick > 0.0F) {
            kick(kick);
            return;
        }
        if (kangaroo.isBoxing()) {
            box(0.5F + 0.5F * Mth.sin(ageInTicks * 0.75F + kangaroo.getId()));
        }
        float graze = kangaroo.getGraze(partialTick);
        if (graze > 0.0F) {
            graze(graze, limbSwing, Math.min(1.0F, limbSwingAmount * 2.0F));
        }
        if (lie > 0.0F) {
            lie(lie);
        }
    }

    /** A quick flick now and then, 0 the rest of the time. */
    private static float twitch(float age) {
        float time = age % 94.0F;
        return time < 8.0F ? Mth.sin(time / 8.0F * Mth.PI) : 0.0F;
    }

    /** Through the air, {@code at} from 0 as it pushes off to 1 as it comes down. */
    private void hop(float at) {
        float push = Math.max(0.0F, 1.0F - at / 0.35F);
        float reach = Math.max(0.0F, (at - 0.55F) / 0.45F);
        float tuck = 1.0F - push - reach;
        body.xRot += 0.55F;
        body.y -= 1.0F;
        neck.xRot -= 0.15F;
        head.xRot -= 0.3F;
        arms(-0.1F, -0.5F);
        tail.y -= 2.0F;
        tail.xRot += 0.15F + 0.55F * reach + 0.25F * tuck;
        tailMiddle.xRot += 0.1F * reach;
        tailTip.xRot -= 0.4F * push;
        legs(-1.0F, 1.15F * push - 0.25F * tuck - 0.75F * reach, -0.95F * push + 0.55F * tuck - 0.25F * reach,
                1.4F * push + 0.55F * tuck + 0.55F * reach);
    }

    /** Sat back on its tail with both hind feet out in front of it, {@code out} from 0 to 1. */
    private void kick(float out) {
        body.xRot -= 0.85F * out;
        body.y -= 5.0F * out;
        body.z += 4.0F * out;
        neck.xRot += 0.4F * out;
        head.xRot += 0.3F * out;
        arms(-0.6F * out, 0.0F);
        tail.xRot -= 0.45F * out;
        tail.y -= 6.5F * out;
        tail.z += out;
        tailTip.xRot += 0.55F * out;
        legs(-5.0F * out, -0.85F * out, -0.95F * out, 0.1F * out);
    }

    /** Up on its toes, jabbing with one paw, then the other: {@code jab} is 1 with its right out and 0 with its left. */
    private void box(float jab) {
        body.xRot -= 0.42F;
        body.y -= 1.5F;
        neck.xRot += 0.1F;
        head.xRot += 0.15F;
        rightArm.xRot -= 0.55F + 0.6F * jab;
        rightArm.yRot += 0.15F;
        rightForearm.xRot += 1.4F * jab - 0.9F;
        leftArm.xRot -= 0.55F + 0.6F * (1.0F - jab);
        leftArm.yRot -= 0.15F;
        leftForearm.xRot += 1.4F * (1.0F - jab) - 0.9F;
    }

    /** Down on its paws with its nose in the grass; moving, it rocks its hind feet up past its paws. */
    private void graze(float down, float limbSwing, float moving) {
        float rock = Mth.sin(limbSwing * 0.9F) * moving * down;
        body.xRot += (0.62F + rock * 0.06F) * down;
        body.y += 2.5F * down;
        neck.xRot += (0.75F - 0.45F * moving) * down;
        head.xRot -= (0.15F + 0.35F * moving) * down;
        arms(-0.35F * down + rock * 0.3F, 0.35F * down);
        tail.y += down;
        tail.xRot -= rock * 0.05F;
        legs(1.2F * down, -0.1F * down - rock * 0.3F, 0.25F * down, -0.15F * down + rock * 0.3F);
    }

    /** Stretched out on its side, propped up on one elbow. */
    private void lie(float down) {
        root.zRot = 1.55F * down;
        root.y = 15.8F * down;
        body.xRot -= 0.35F * down;
        chest.zRot -= 0.4F * down;
        neck.xRot += 0.1F * down;
        neck.zRot -= 0.55F * down;
        head.xRot += 0.1F * down;
        head.zRot -= 0.35F * down;
        arms(-0.2F * down, -0.3F * down);
        leftArm.zRot -= 0.5F * down;
        legs(0.0F, -0.3F * down, -0.6F * down, 0.9F * down);
        leftLeg.xRot -= 0.15F * down;
        rightLeg.xRot += 0.15F * down;
        tail.xRot += 0.1F * down;
        tailMiddle.xRot -= 0.1F * down;
        tailTip.xRot -= 0.6F * down;
    }

    private void arms(float arm, float forearm) {
        rightArm.xRot += arm;
        leftArm.xRot += arm;
        rightForearm.xRot += forearm;
        leftForearm.xRot += forearm;
    }

    private void legs(float y, float thigh, float shin, float foot) {
        rightLeg.y += y;
        leftLeg.y += y;
        rightLeg.xRot += thigh;
        leftLeg.xRot += thigh;
        rightShin.xRot += shin;
        leftShin.xRot += shin;
        rightFoot.xRot += foot;
        leftFoot.xRot += foot;
    }
}
