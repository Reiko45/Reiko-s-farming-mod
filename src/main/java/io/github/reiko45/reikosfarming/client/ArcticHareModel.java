package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.arctic.ArcticHareEntity;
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
 * An arctic hare: big and white, with black tips to its ears. It bounds along, stretched out as it pushes off and bunched up as it lands,
 * with its hind feet coming down in front of the fore; stands bolt upright on its hind feet to look round; crouches in a ball out of the
 * wind; and scrabbles in the snow with its forepaws. Texture 128x64.
 */
public class ArcticHareModel extends HierarchicalModel<ArcticHareEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("arctic_hare"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.45F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart snout;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightArm;
    private final ModelPart rightForepaw;
    private final ModelPart leftArm;
    private final ModelPart leftForepaw;
    private final ModelPart rightLeg;
    private final ModelPart rightFoot;
    private final ModelPart leftLeg;
    private final ModelPart leftFoot;
    private final ModelPart tail;

    public ArcticHareModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.snout = head.getChild("snout");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightArm = chest.getChild("right_arm");
        this.rightForepaw = rightArm.getChild("right_forepaw");
        this.leftArm = chest.getChild("left_arm");
        this.leftForepaw = leftArm.getChild("left_forepaw");
        this.rightLeg = body.getChild("right_leg");
        this.rightFoot = rightLeg.getChild("right_foot");
        this.leftLeg = body.getChild("left_leg");
        this.leftFoot = leftLeg.getChild("left_foot");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // The haunches, and the chest on from them, so that it can stretch out and bunch up again.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.5F, -7.0F, -5.6F, 11.0F, 12.0F, 12.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(26, 24).addBox(-4.5F, -7.7F, -5.1F, 9.0F, 2.0F, 11.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                        .texOffs(28, 41).addBox(-4.5F, -5.3F, 5.5F, 9.0F, 9.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F)),
                PartPose.offset(0.0F, 18.0F, 2.4F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(46, 0).addBox(-5.0F, -4.5F, -6.4F, 10.0F, 10.0F, 9.0F, new CubeDeformation(-0.365F, -0.065F, 0.035F))
                        .texOffs(50, 41).addBox(-4.0F, -5.5F, -5.4F, 8.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(46, 53).addBox(-3.5F, -0.0F, -7.2F, 7.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, -2.2F, -5.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(94, 24).addBox(-3.5F, -3.7F, -4.4F, 7.0F, 7.0F, 6.0F, new CubeDeformation(-0.2F, -0.1F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, -5.0F, -0.4F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(84, 0).addBox(-4.0F, -4.3F, -6.0F, 8.0F, 8.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, -0.2F))
                        .texOffs(96, 41).addBox(-3.0F, -5.0F, -4.9F, 6.0F, 2.0F, 7.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -4.4F, -3.4F, 0.34F, 0.0F, 0.0F));
        PartDefinition snout = head.addOrReplaceChild("snout", CubeListBuilder.create()
                        .texOffs(0, 53).addBox(-2.5F, -2.4F, -3.0F, 5.0F, 5.0F, 4.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F))
                        .texOffs(64, 53).addBox(-3.0F, 0.0F, -2.4F, 6.0F, 3.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.1F))
                        .texOffs(118, 0).addBox(-1.5F, -2.85F, -3.15F, 3.0F, 2.0F, 1.0F, new CubeDeformation(-0.4F, -0.25F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, -6.0F, 0.06F, 0.0F, 0.0F));
        snout.addOrReplaceChild("chin", CubeListBuilder.create()
                        .texOffs(82, 53).addBox(-2.0F, -0.65F, -2.7F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.1F, -0.35F, -0.3F)),
                PartPose.offset(0.0F, 2.4F, 0.4F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Short ears for a hare, against the cold, and black at the tips.
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 41).addBox(-2.0F, -9.4F, -1.0F, 4.0F, 10.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F)),
                    PartPose.offsetAndRotation(2.0F * out, -3.6F, 0.6F, -0.12F, -0.1F * out, 0.12F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = chest.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(82, 41).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 6.0F, 4.0F, new CubeDeformation(0.0F, -0.4F, -0.4F)),
                    PartPose.offset(2.9F * out, 3.0F, -4.6F));
            arm.addOrReplaceChild(side + "forepaw", CubeListBuilder.create().mirror(left)
                            .texOffs(98, 53).addBox(-1.5F, 0.0F, -2.45F, 3.0F, 2.0F, 4.0F, new CubeDeformation(-0.03F, 0.07F, 0.02F)),
                    PartPose.offset(0.0F, 3.2F, 0.1F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Its hind legs: folded under it, with the long foot flat on the snow.
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 24).addBox(left ? -1.7F : -2.3F, -3.9F, -4.9F, 4.0F, 8.0F, 9.0F, new CubeDeformation(0.07F, -0.03F, -0.23F))
                            .texOffs(0, 41).addBox(left ? 0.9F : -2.9F, -2.7F, -3.2F, 2.0F, 6.0F, 6.0F, new CubeDeformation(-0.13F, -0.23F, 0.07F)),
                    PartPose.offset(3.9F * out, 0.6F, 3.6F));
            leg.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 24).addBox(-2.0F, -0.8F, -8.6F, 4.0F, 3.0F, 10.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                            .texOffs(112, 53).addBox(-1.5F, -1.8F, -0.9F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F)),
                    PartPose.offset(0.3F * out, 3.9F, 3.0F));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(30, 53).addBox(-2.0F, -2.7F, -0.8F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.1F, -0.1F, -0.4F))
                        .texOffs(18, 53).addBox(-1.5F, -3.7F, -0.4F, 3.0F, 6.0F, 3.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -1.4F, 7.0F, 0.3F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(ArcticHareEntity hare, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale alone; a leveret's head is big for it.
        float headScale = hare.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float age = ageInTicks + hare.getId() * 17.0F;
        float partialTick = ageInTicks - hare.tickCount;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.8F;
        // Its nose is always going, and its ears turn this way and that, one at a time.
        snout.y += Mth.sin(age * 0.9F) * 0.12F;
        rightEar.yRot += flick(age) * 0.7F;
        leftEar.yRot -= flick(age + 41.0F) * 0.7F;

        float hop = hare.getHop(partialTick);
        if (hop >= 0.0F) {
            bound(hop, hare.isBolting() || limbSwingAmount > 0.7F ? 1.0F : 0.6F);
            return;
        }
        float up = hare.getUp(partialTick);
        if (up > 0.0F) {
            stand(up);
        }
        float sit = hare.getSit(partialTick);
        if (sit > 0.0F) {
            crouch(sit);
        }
        if (hare.getAction() == ArcticHareEntity.Action.DIGGING) {
            float scrabble = Mth.sin(age * 1.5F);
            chest.xRot += 0.28F;
            neck.xRot += 0.15F;
            rightArm.xRot -= 0.35F + scrabble * 0.7F;
            leftArm.xRot -= 0.35F - scrabble * 0.7F;
        }
    }

    /** A quick flick now and then, 0 the rest of the time. */
    private static float flick(float age) {
        float time = age % 83.0F;
        return time < 8.0F ? Mth.sin(time / 8.0F * Mth.PI) : 0.0F;
    }

    /** Through the air, {@code at} from 0 as it pushes off to 1 as it comes down, stretched as far as {@code full}. */
    private void bound(float at, float full) {
        float push = Mth.clamp(1.0F - at / 0.45F, 0.0F, 1.0F) * full;
        float gather = Mth.clamp((at - 0.45F) / 0.55F, 0.0F, 1.0F) * full;
        body.xRot += -0.28F * push + 0.3F * gather;
        body.y -= 1.0F * full;
        chest.xRot += -0.1F * push + 0.2F * gather;
        neck.xRot += 0.2F * push - 0.35F * gather;
        head.xRot += 0.1F * push - 0.15F * gather;
        arms(-0.9F * push + 0.45F * gather, 0.5F * push);
        legs(1.15F * push - 0.8F * gather, 0.9F * push + 0.45F * gather);
        rightEar.xRot -= 0.8F * full;
        leftEar.xRot -= 0.8F * full;
    }

    /** Bolt upright on its hind feet, its forepaws hanging. */
    private void stand(float up) {
        body.xRot -= 0.95F * up;
        body.y -= 1.6F * up;
        body.z += up;
        chest.xRot -= 0.3F * up;
        neck.xRot += 0.75F * up;
        head.xRot += 0.45F * up;
        arms(0.75F * up, 0.5F * up);
        legs(0.55F * up, 0.4F * up);
        tail.xRot += 0.9F * up;
    }

    /** Bunched up in a ball with its ears flat. */
    private void crouch(float down) {
        body.y += 0.9F * down;
        chest.z += 1.6F * down;
        chest.y += 0.5F * down;
        neck.xRot += 0.1F * down;
        neck.z += 1.8F * down;
        neck.y += 1.4F * down;
        rightEar.xRot -= 1.0F * down;
        leftEar.xRot -= 1.0F * down;
        arms(-0.2F * down, 0.1F * down);
    }

    private void arms(float turn, float paw) {
        rightArm.xRot += turn;
        leftArm.xRot += turn;
        rightForepaw.xRot += paw;
        leftForepaw.xRot += paw;
    }

    private void legs(float turn, float foot) {
        rightLeg.xRot += turn;
        leftLeg.xRot += turn;
        rightFoot.xRot += foot;
        leftFoot.xRot += foot;
    }
}
