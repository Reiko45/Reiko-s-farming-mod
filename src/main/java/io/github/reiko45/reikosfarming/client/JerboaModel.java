package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.dune.JerboaEntity;
import java.util.Set;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * A jerboa: a ball of sandy fur with huge ears and eyes, on hind legs like a kangaroo's, its hands tucked up under its chin, and a tail twice as
 * long as it is with a black and white tuft to steer by. It bounds along on both feet, tail streaming; potters about on one and the other;
 * sits up to stuff its cheeks; and sleeps rolled up with its ears folded. Texture 64x32.
 */
public class JerboaModel extends HierarchicalModel<JerboaEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("jerboa"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.36F;
    /** A sheet is drawn once and seen from both sides: its front and back drawn in one place would flicker into each other. */
    private static final Set<Direction> ONE_FACE = Set.of(Direction.NORTH);

    private final JointedLeg right;
    private final JointedLeg left;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart lids;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart tail;
    private final ModelPart tailMiddle;
    private final ModelPart tailTip;

    public JerboaModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightWhiskers = head.getChild("right_whiskers");
        this.leftWhiskers = head.getChild("left_whiskers");
        this.lids = head.getChild("lids");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.tail = body.getChild("tail");
        this.tailMiddle = tail.getChild("tail_middle");
        this.tailTip = tailMiddle.getChild("tail_tip");
        this.right = ModelPoses.leg(root, "right_hind_leg", "right_hind_shin", "right_hind_foot", true);
        this.left = ModelPoses.leg(root, "left_hind_leg", "left_hind_shin", "left_hind_foot", true);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -3.0F, -3.8F, 5.0F, 6.0F, 8.0F, new CubeDeformation(0.0F, -0.4F, -0.4F))
                        .texOffs(26, 0).addBox(-3.0F, -3.0F, -0.8F, 6.0F, 6.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, 13.6F, 0.0F, -0.62F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 14).addBox(-2.5F, -5.0F, -4.2F, 5.0F, 5.0F, 5.0F, new CubeDeformation(0.035F, 0.035F, -0.165F))
                        .texOffs(40, 24).addBox(-1.0F, -2.2F, -5.4F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -1.6F, -3.0F, 0.62F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 14).addBox(-1.5F, -6.0F, -0.5F, 3.0F, 6.0F, 1.0F),
                    PartPose.offsetAndRotation(1.5F * out, -4.2F, -0.4F, 0.12F, -0.35F * out, 0.2F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 11).addBox(left ? 0.0F : -6.0F, -1.5F, 0.0F, 6.0F, 3.0F, 0.0F, ONE_FACE),
                    PartPose.offsetAndRotation(1.0F * out, -1.6F, -4.6F, 0.0F, -0.5F * out, 0.0F));
        }
        head.addOrReplaceChild("lids", CubeListBuilder.create()
                        .texOffs(48, 9).addBox(-2.5F, 0.0F, 0.0F, 5.0F, 2.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, -4.0F, -4.1F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 24).addBox(-0.5F, -0.7F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(1.4F * out, 1.8F, -2.6F, -0.9F, 0.0F, 0.0F));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(20, 14).addBox(-1.0F, -1.0F, -0.4F, 2.0F, 2.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 1.2F, 3.4F, -0.15F, 0.0F, 0.0F));
        PartDefinition tailMiddle = tail.addOrReplaceChild("tail_middle", CubeListBuilder.create()
                        .texOffs(38, 14).addBox(-0.5F, -0.5F, -0.4F, 1.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.4F, 0.5F, 0.0F, 0.0F));
        // The tuft that steers it in the air, black with a white end.
        tailMiddle.addOrReplaceChild("tail_tip", CubeListBuilder.create()
                        .texOffs(48, 24).addBox(-0.5F, -0.5F, -0.3F, 1.0F, 1.0F, 3.0F, new CubeDeformation(0.035F))
                        .texOffs(0, 24).addBox(-1.5F, -1.0F, 1.6F, 3.0F, 2.0F, 5.0F, new CubeDeformation(0.0F, -0.4F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.4F, 0.5F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 0).addBox(-1.5F, -1.8F, -2.3F, 3.0F, 5.0F, 4.0F, new CubeDeformation(-0.4F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(2.6F * out, 17.7618F, 1.8F, -0.7F, 0.0F, 0.0F));
            PartDefinition hindShin = hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 24).addBox(-0.5F, -0.7F, -0.5F, 1.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 3.0F, -1.0F, 1.2F, 0.0F, 0.0F));
            hindShin.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(16, 24).addBox(-1.0F, -0.8F, -5.0F, 2.0F, 1.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, -0.5F, 0.0F, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(JerboaEntity jerboa, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partial = ageInTicks - jerboa.tickCount;
        float age = ageInTicks + jerboa.getId() * 17.0F;
        float sleep = jerboa.getSleep(partial);
        float awake = 1.0F - sleep;
        float bound = jerboa.getBound(partial) * awake;
        float nibble = jerboa.getNibbling(partial) * awake * (1.0F - bound);
        float moving = Math.min(1.0F, limbSwingAmount * 1.5F) * awake * (1.0F - bound);
        float headScale = young ? 1.3F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        lids.visible = sleep > 0.6F || (age % 90.0F) < 3.0F;

        // Crouched down over its feet to sleep; leaning into a bound; sitting right up to eat.
        float bob = Math.abs(Mth.sin(limbSwing)) * 0.8F * moving;
        body.y += 5.4F * sleep - bob;
        body.xRot = Mth.lerp(sleep, body.xRot, 0.0F) + 0.55F * bound - 0.35F * nibble;
        float neckPitch = body.xRot;
        ModelPoses.face(head, neckPitch, netHeadYaw * Mth.DEG_TO_RAD * awake, headPitch * Mth.DEG_TO_RAD * awake + 0.75F * sleep + 0.15F * nibble
                + Mth.sin(age * 1.1F) * 0.08F * nibble);
        head.z += 1.2F * sleep;
        head.y += 1.6F * sleep;

        float twitch = Mth.sin(age * 0.05F) > 0.93F ? Mth.sin(age * 1.3F) * 0.25F : 0.0F;
        rightEar.xRot -= 0.55F * bound + 1.25F * sleep;
        leftEar.xRot -= 0.55F * bound + 1.25F * sleep;
        rightEar.zRot += twitch;
        rightWhiskers.yRot += Mth.sin(age * 0.9F) * 0.06F;
        leftWhiskers.yRot -= Mth.sin(age * 0.9F) * 0.06F;

        // Its hands: up to its mouth to eat, tucked in otherwise.
        float hands = -0.9F - 0.75F * nibble + Mth.sin(age * 1.4F) * 0.14F * nibble;
        rightFrontLeg.xRot = hands;
        leftFrontLeg.xRot = hands;
        rightFrontLeg.yRot = -0.45F * nibble;
        leftFrontLeg.yRot = 0.45F * nibble;

        right.step(limbSwing * 1.1F, 2.4F * moving, 1.4F * moving, 5.4F * sleep, 1.6F * sleep);
        left.step(limbSwing * 1.1F + Mth.PI, 2.4F * moving, 1.4F * moving, 5.4F * sleep, 1.6F * sleep);
        right.stretch(bound, 0.75F, 0.35F, -0.2F);
        left.stretch(bound, 0.75F, 0.35F, -0.2F);

        // Its tail props it up, streams out behind it in the air, and is wrapped round it to sleep.
        float sway = Mth.sin(age * 0.09F) * 0.12F * awake;
        tail.xRot = Mth.lerp(sleep, tail.xRot - 0.1F * bound, 0.0F);
        tail.yRot = sway - 1.15F * sleep;
        tailMiddle.xRot = Mth.lerp(Math.max(bound, sleep), tailMiddle.xRot, 0.05F);
        tailMiddle.yRot = sway - 1.25F * sleep;
        tailTip.xRot = Mth.lerp(Math.max(bound, sleep), tailTip.xRot, 0.0F);
        tailTip.yRot = sway * 1.5F - 0.9F * sleep;
        tail.y += 1.2F * sleep;
    }
}
