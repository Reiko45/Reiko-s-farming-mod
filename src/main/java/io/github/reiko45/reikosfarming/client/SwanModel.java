package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * A swan: a long, boat-shaped body with a pointed tail turned up at the back, wings folded along its sides, a long neck in an S
 * (leaning forward low down, upright above), a small head with a long bill (a mute swan's has a black knob at its base), and
 * short black legs with broad webbed feet.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Everything hangs off the body, so it all tips with it when the
 * swan upends to graze. It glides and paddles on the water, busks (wings arched up over its back, neck drawn back) when it warns
 * something off, beats its wings to strike, and spreads them in the air. Cygnets are the same model drawn small, with a shorter
 * neck.
 */
public class SwanModel extends HierarchicalModel<SwanEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("swan"), "main");

    private static final float BODY_Y = 17.0F;
    /** The lower neck's lean forward, and the upper neck's back to upright, in radians. */
    private static final float NECK_LEAN = 0.35F;
    private static final float UPPER_NECK_LEAN = -0.55F;
    private static final float HEAD_TILT = 0.2F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public SwanModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.upperNeck = neck.getChild("upper_neck");
        this.head = upperNeck.getChild("head");
        this.tail = body.getChild("tail");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.rightLeg = body.getChild("right_leg");
        this.leftLeg = body.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -7.0F, 8.0F, 7.0F, 14.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 6.0F, -0.35F, 0.0F, 0.0F));
        // The neck rises from the front of the back, the upper neck from its top, the head from the upper neck's.
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 22).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 7.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -5.5F, NECK_LEAN, 0.0F, 0.0F));
        PartDefinition upperNeck = neck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                        .texOffs(12, 22).addBox(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -6.5F, 0.0F, UPPER_NECK_LEAN, 0.0F, 0.0F));
        upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                        // The head, the long bill, and the knob at the bill's base (bare in the skins of swans without one).
                        .texOffs(24, 22).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(38, 22).addBox(-1.0F, -1.5F, -5.5F, 2.0F, 2.0F, 3.0F)
                        .texOffs(48, 22).addBox(-0.5F, -2.5F, -3.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -5.5F, 0.0F, HEAD_TILT, 0.0F, 0.0F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 32).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 6.0F, 12.0F),
                PartPose.offset(-4.0F, -3.5F, -4.5F));
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 32).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 6.0F, 12.0F),
                PartPose.offset(4.0F, -3.5F, -4.5F));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(28, 32).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(28, 36).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 3.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(28, 32).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.0F, 1.0F)
                .texOffs(28, 36).addBox(-1.5F, 3.0F, -2.5F, 3.0F, 1.0F, 3.0F);
        body.addOrReplaceChild("right_leg", leg, PartPose.offset(-2.0F, 3.0F, 1.5F));
        body.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(2.0F, 3.0F, 1.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SwanEntity swan, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap in the air (see {@link SwanRenderer#getBob}). */
    @Override
    public void setupAnim(SwanEntity swan, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A cygnet's neck is short and stubby.
        if (swan.isBaby()) {
            neck.yScale = 0.6F;
            upperNeck.yScale = 0.6F;
            upperNeck.y *= 0.6F;
            head.y *= 0.6F;
            head.xScale = head.yScale = head.zScale = 1.3F;
        }

        // Walking ashore: a heavy waddle. Afloat: the feet paddle slowly under the water.
        float step = limbSwing * 0.6662F;
        if (swan.isInWater()) {
            rightLeg.xRot = Mth.cos(swan.tickCount * 0.25F) * 0.7F;
            leftLeg.xRot = -rightLeg.xRot;
        } else {
            rightLeg.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
            leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
            body.zRot = Mth.sin(step) * 0.1F * limbSwingAmount;
        }

        // Looking about: most of the turn at the base of the neck, the rest at the head.
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot = HEAD_TILT + headPitch * Mth.DEG_TO_RAD * 0.5F;

        // Wings in the air: beating, as a hen's do.
        rightWing.zRot = flap;
        leftWing.zRot = -flap;

        // Busking: wings arched up over the back, neck drawn back into an S, head low and forward.
        if (swan.isBusking()) {
            rightWing.zRot = 2.45F;
            leftWing.zRot = -2.45F;
            rightWing.xRot = leftWing.xRot = -0.25F;
            rightWing.y += 1.0F;
            leftWing.y += 1.0F;
            neck.xRot = -0.25F;
            upperNeck.xRot = 0.9F;
            head.xRot = -0.35F;
            tail.xRot = -0.7F;
        }

        // A strike: the wings swing out hard and back.
        float beat = swan.wingBeatAmount(partialTick);
        if (beat > 0.0F) {
            rightWing.zRot = Math.max(rightWing.zRot, beat * 1.7F);
            leftWing.zRot = Math.min(leftWing.zRot, -beat * 1.7F);
            neck.xRot += beat * 0.4F;
        }

        // Upending: the body tips right forward, tail to the sky, and the neck reaches straight down under the water.
        float upend = swan.upendAmount(partialTick);
        if (upend > 0.0F) {
            body.xRot = upend * 1.35F;
            body.y += upend * 1.5F;
            neck.xRot = Mth.lerp(upend, neck.xRot, 0.2F);
            upperNeck.xRot = Mth.lerp(upend, upperNeck.xRot, 0.0F);
            head.xRot = Mth.lerp(upend, head.xRot, 0.5F);
            rightLeg.xRot = Mth.cos(swan.tickCount * 0.6F) * 0.9F;
            leftLeg.xRot = -rightLeg.xRot;
        }
    }
}
