package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.raptor.RaptorEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A hawk or an eagle, in blocks: a deep-chested body, a flat-browed head with a hooked bill (an eagle's is much bigger), feathered
 * thighs over yellow feet, and two sets of wings: folded down its sides when it sits, and long and broad, fingered at the tips,
 * when it flies, with its tail spread in a fan.
 *
 * <p>Soaring, it holds its wings out in a shallow V and leans into its turns. Stooping, it noses over and sweeps its wings back.
 * Asleep, it sinks its head into its shoulders.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. {@link RaptorRenderer} passes the wing beat in as
 * {@code ageInTicks}, the way a parrot's is.
 */
public class RaptorModel extends HierarchicalModel<RaptorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("raptor"), "main");

    private final ModelPart root;
    private final ModelPart bird;
    private final ModelPart torso;
    private final ModelPart head;
    private final ModelPart bill;
    private final ModelPart eagleBill;
    private final ModelPart tail;
    private final ModelPart fan;
    private final ModelPart rightFolded;
    private final ModelPart leftFolded;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightTip;
    private final ModelPart leftTip;
    private final ModelPart rightFingers;
    private final ModelPart leftFingers;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    /** How far into the tick it's drawn, for how it leans. */
    private float partialTick;

    public RaptorModel(ModelPart root) {
        // The flat feathers have a top and an underside: draw only the one that's seen.
        super(RenderType::entityCutout);
        this.root = root;
        this.bird = root.getChild("bird");
        this.torso = bird.getChild("torso");
        this.head = bird.getChild("head");
        this.bill = head.getChild("bill");
        this.eagleBill = head.getChild("eagle_bill");
        this.tail = torso.getChild("tail");
        this.fan = torso.getChild("fan");
        this.rightFolded = torso.getChild("right_folded");
        this.leftFolded = torso.getChild("left_folded");
        this.rightWing = bird.getChild("right_wing");
        this.leftWing = bird.getChild("left_wing");
        this.rightTip = rightWing.getChild("tip");
        this.leftTip = leftWing.getChild("tip");
        this.rightFingers = rightTip.getChild("fingers");
        this.leftFingers = leftTip.getChild("fingers");
        this.rightLeg = bird.getChild("right_leg");
        this.leftLeg = bird.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition bird = mesh.getRoot().addOrReplaceChild("bird", CubeListBuilder.create(), PartPose.offset(0.0F, 14.0F, 0.0F));

        PartDefinition head = bird.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-2.0F, -4.0F, -3.0F, 4.0F, 4.0F, 5.0F), PartPose.offset(0.0F, 0.5F, -1.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create().texOffs(18, 0).addBox(-0.5F, -2.5F, -4.5F, 1.0F, 2.0F, 2.0F), PartPose.ZERO);
        head.addOrReplaceChild("eagle_bill", CubeListBuilder.create().texOffs(24, 0).addBox(-1.0F, -2.75F, -5.5F, 2.0F, 2.0F, 3.0F),
                PartPose.ZERO);

        PartDefinition torso = bird.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(0, 9)
                .addBox(-2.5F, -0.5F, -2.0F, 5.0F, 8.0F, 4.0F), PartPose.ZERO);
        torso.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(18, 9).addBox(-2.0F, 0.0F, -0.5F, 4.0F, 4.0F, 1.0F),
                PartPose.offset(0.0F, 7.0F, 1.0F));
        // The tail spread, flat along the body (its top is the back's side).
        torso.addOrReplaceChild("fan", CubeListBuilder.create().texOffs(18, 14).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 0.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 7.0F, 0.5F, -Mth.HALF_PI, 0.0F, 0.0F));

        // Folded: the wing down its side, its long flight feathers crossing behind over the tail.
        PartDefinition rightFolded = torso.addOrReplaceChild("right_folded", CubeListBuilder.create().texOffs(44, 0)
                .addBox(-1.0F, 0.0F, -2.0F, 1.0F, 8.0F, 5.0F), PartPose.offset(-2.5F, -0.5F, 0.0F));
        rightFolded.addOrReplaceChild("primaries", CubeListBuilder.create().texOffs(56, 0).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(0.2F, 6.0F, 0.0F, 0.2F, 0.0F, -0.25F));
        PartDefinition leftFolded = torso.addOrReplaceChild("left_folded", CubeListBuilder.create().texOffs(44, 0).mirror()
                .addBox(0.0F, 0.0F, -2.0F, 1.0F, 8.0F, 5.0F), PartPose.offset(2.5F, -0.5F, 0.0F));
        leftFolded.addOrReplaceChild("primaries", CubeListBuilder.create().texOffs(56, 0).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 3.0F),
                PartPose.offsetAndRotation(-0.2F, 6.0F, 0.0F, 0.2F, 0.0F, 0.25F));

        // Spread: the arm, the hand, and the fingers at the tip.
        PartDefinition rightWing = bird.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(0, 26)
                .addBox(-7.0F, -0.5F, -1.0F, 7.0F, 1.0F, 7.0F), PartPose.offset(-2.0F, -1.0F, 0.0F));
        PartDefinition rightTip = rightWing.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 34)
                .addBox(-8.0F, -0.5F, 0.0F, 8.0F, 1.0F, 6.0F), PartPose.offset(-7.0F, 0.0F, -1.0F));
        rightTip.addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(28, 26).addBox(-4.0F, 0.0F, 0.0F, 4.0F, 0.0F, 6.0F),
                PartPose.offset(-8.0F, 0.0F, 0.0F));
        PartDefinition leftWing = bird.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 26).mirror()
                .addBox(0.0F, -0.5F, -1.0F, 7.0F, 1.0F, 7.0F), PartPose.offset(2.0F, -1.0F, 0.0F));
        PartDefinition leftTip = leftWing.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(0, 34).mirror()
                .addBox(0.0F, -0.5F, 0.0F, 8.0F, 1.0F, 6.0F), PartPose.offset(7.0F, 0.0F, -1.0F));
        leftTip.addOrReplaceChild("fingers", CubeListBuilder.create().texOffs(28, 26).mirror().addBox(0.0F, 0.0F, 0.0F, 4.0F, 0.0F, 6.0F),
                PartPose.offset(8.0F, 0.0F, 0.0F));

        // Feathered thighs, a yellow shank and toes with dark talons.
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(0, 21).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F)
                .texOffs(8, 21).addBox(-0.5F, 3.0F, -0.5F, 1.0F, 1.0F, 1.0F)
                .texOffs(12, 21).addBox(-1.5F, 4.0F, -2.0F, 3.0F, 1.0F, 3.0F);
        bird.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.4F, 5.0F, 1.5F));
        bird.addOrReplaceChild("left_leg", leg, PartPose.offset(1.4F, 5.0F, 1.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(RaptorEntity bird, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(RaptorEntity raptor, float limbSwing, float limbSwingAmount, float wingBeat, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean eagle = raptor.kind().isEagle();
        boolean flying = raptor.isFlying();
        bill.visible = !eagle;
        eagleBill.visible = eagle;
        tail.visible = !flying;
        fan.visible = flying;
        rightFolded.visible = !flying;
        leftFolded.visible = !flying;
        rightWing.visible = flying;
        leftWing.visible = flying;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + raptor.peckAmount(partialTick) * 1.1F - raptor.callAmount(partialTick) * 0.35F;
        if (flying) {
            fly(raptor, wingBeat);
        } else {
            sit(raptor);
        }
    }

    /** Its body lies out flat behind its head and its feet are tucked up under its tail. */
    private void fly(RaptorEntity raptor, float wingBeat) {
        torso.xRot = 1.5F;
        head.y = 2.0F;
        head.z = -1.5F;
        head.yRot *= 0.4F;
        rightLeg.y = 1.0F;
        leftLeg.y = 1.0F;
        rightLeg.z = 3.5F;
        leftLeg.z = 3.5F;
        rightLeg.xRot = 1.35F;
        leftLeg.xRot = 1.35F;
        bird.zRot = raptor.bank(partialTick) * Mth.DEG_TO_RAD;
        if (raptor.isStooping()) {
            // Nose down, its wings swept back against its sides, and its feet swinging forward to strike.
            bird.xRot = 0.85F;
            rightWing.zRot = 0.25F;
            rightWing.yRot = 0.55F;
            rightTip.yRot = 0.85F;
            fan.xScale = 0.55F;
            rightLeg.xRot = 0.5F;
            leftLeg.xRot = 0.5F;
        } else {
            // A shallow V when it glides; else a slow, deep beat, the tips trailing.
            float beat = wingBeat - raptorRest(raptor);
            rightWing.zRot = 0.14F + beat * 0.55F;
            rightTip.zRot = 0.05F - beat * 0.2F;
            rightFingers.zRot = 0.3F;
        }
        leftWing.zRot = -rightWing.zRot;
        leftWing.yRot = -rightWing.yRot;
        leftTip.zRot = -rightTip.zRot;
        leftTip.yRot = -rightTip.yRot;
        leftFingers.zRot = -rightFingers.zRot;
    }

    /** The wing beat swings from 0 to twice its strength; its middle is the wings held out flat. */
    private static float raptorRest(RaptorEntity raptor) {
        return raptor.flapSpeed;
    }

    /** Upright, leaning a little forward over its feet; asleep, its head sunk between its shoulders. */
    private void sit(RaptorEntity raptor) {
        torso.xRot = 0.35F;
        tail.xRot = -0.1F;
        rightFolded.zRot = 0.04F;
        leftFolded.zRot = -0.04F;
        if (raptor.isResting()) {
            head.y = 1.5F;
            head.xRot = 0.3F;
            head.yRot *= 0.2F;
            rightFolded.zRot = 0.1F;
            leftFolded.zRot = -0.1F;
        }
    }
}
