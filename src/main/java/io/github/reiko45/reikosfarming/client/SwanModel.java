package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.swan.SwanEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * A swan: a long, boat-shaped body with a pointed tail turned up at the back, wings folded along its sides that open when it flaps
 * ({@link BirdWings}), a long neck in an S (leaning forward low down, upright above), a small head with a long bill (a mute swan's has
 * a black knob at its base, clear in the textures of swans without one), and short black legs with broad webbed feet.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Everything hangs off the body, so it all tips with it when the
 * swan upends to graze. It glides and paddles on the water, busks (wings arched up over its back, neck drawn back) when it warns
 * something off, beats its wings to strike, and spreads them in the air. Cygnets are the same model drawn small, with a shorter
 * neck.
 */
public class SwanModel extends HierarchicalModel<SwanEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("swan"), "main");

    /** How far its head tips down from the top of its neck, in radians. */
    private static final float HEAD_TILT = 0.2F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart upperNeck;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public SwanModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.upperNeck = neck.getChild("upper_neck");
        this.head = upperNeck.getChild("head");
        this.tail = body.getChild("tail");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.wings = new BirdWings(body);
        this.rightLeg = body.getChild("right_leg");
        this.leftLeg = body.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -3.5F, -6.0F, 8.0F, 7.0F, 12.0F)
                        .texOffs(68, 0).addBox(-3.5F, -4.0F, -5.0F, 7.0F, 0.5F, 10.5F)
                        .texOffs(66, 19).addBox(-3.5F, -3.0F, -7.25F, 7.0F, 6.0F, 1.5F)
                        .texOffs(82, 13).addBox(-2.75F, -2.0F, -7.875F, 5.5F, 4.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(0, 19).addBox(-3.5F, 3.0F, -5.25F, 7.0F, 1.0F, 10.0F)
                        .texOffs(58, 13).addBox(-3.5F, -3.25F, 5.75F, 7.0F, 5.0F, 1.0F)
                        .texOffs(58, 30).addBox(-2.75F, -2.75F, 6.375F, 5.5F, 3.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(105, 13).addBox(-2.5F, -1.0F, -0.5F, 5.0F, 2.5F, 2.0F)
                        .texOffs(54, 27).addBox(-2.25F, -0.75F, 1.125F, 4.5F, 1.0F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(102, 27).addBox(-1.25F, -0.5F, 2.625F, 2.5F, 0.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -1.75F, 6.25F, 0.42F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(56, 0).addBox(-1.5F, -7.875F, -1.5F, 3.0F, 8.5F, 3.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(98, 19).addBox(-2.0F, -3.0F, -1.75F, 4.0F, 3.5F, 3.5F, new CubeDeformation(0.04F))
                        .texOffs(40, 13).addBox(-2.5F, -1.0F, -1.75F, 5.0F, 2.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, -2.5F, -5.5F, 0.35F, 0.0F, 0.0F));
        PartDefinition upperNeck = neck.addOrReplaceChild("upper_neck", CubeListBuilder.create()
                        .texOffs(103, 0).addBox(-1.0F, -7.5F, -1.0F, 2.0F, 8.0F, 2.0F)
                        .texOffs(95, 13).addBox(-1.25F, -2.0F, -1.25F, 2.5F, 2.5F, 2.5F, new CubeDeformation(0.04F)),
                PartPose.offsetAndRotation(0.0F, -7.25F, 0.0F, -0.55F, 0.0F, 0.0F));
        PartDefinition head = upperNeck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(113, 19).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(115, 30).addBox(-1.0F, -3.0F, -1.875F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(24, 37).addBox(-1.0F, -2.25F, 1.125F, 2.0F, 2.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(67, 27).addBox(-1.0F, 0.25F, -1.75F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.04F))
                        .texOffs(76, 27).addBox(-1.0F, -1.25F, -3.75F, 2.0F, 1.5F, 1.5F)
                        .texOffs(14, 37).addBox(-1.25F, -0.75F, -5.875F, 2.5F, 1.0F, 2.5F, new CubeDeformation(0.04F, 0.04F, -0.085F))
                        .texOffs(110, 27).addBox(-0.75F, -1.0F, -5.0F, 1.5F, 0.5F, 1.5F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, 0.2F, 0.0F, 0.0F));
        // The knob at the base of the bill, for those that have one.
        head.addOrReplaceChild("knob", CubeListBuilder.create()
                        .texOffs(83, 27).addBox(-0.75F, -1.125F, -1.0F, 1.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.25F, -2.75F, 0.3F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(71, 30).addBox(-0.75F, 0.0F, -3.25F, 1.5F, 0.5F, 3.5F),
                PartPose.offset(0.0F, 0.25F, -2.25F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 0).addBox(left ? -0.125F : -1.375F, 0.0F, 0.0F, 1.5F, 6.0F, 6.5F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(111, 0).addBox(left ? -0.225F : -1.275F, 0.25F, 6.0F, 1.5F, 5.0F, 4.5F, new CubeDeformation(-0.185F, 0.04F, 0.04F))
                            .texOffs(74, 13).addBox(left ? -0.1F : -0.9F, 0.5F, 9.5F, 1.0F, 2.5F, 3.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(83, 19).addBox(left ? -0.125F : -0.875F, -0.75F, 2.5F, 1.0F, 1.0F, 6.5F, new CubeDeformation(-0.085F, 0.04F, 0.04F))
                            .texOffs(119, 13).addBox(left ? 0.0F : -0.5F, -1.375F, 4.5F, 0.5F, 1.0F, 3.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                    PartPose.offsetAndRotation(4.0F * out, -3.75F, -4.75F, -0.02F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = body.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 27).addBox(left ? 0.0F : -8.5F, -0.75F, -0.5F, 8.5F, 1.5F, 1.5F)
                            .texOffs(33, 30).addBox(left ? 0.0F : -8.5F, -0.25F, 1.0F, 8.5F, 0.5F, 4.0F, new CubeDeformation(0.04F))
                            .texOffs(34, 19).addBox(left ? 0.0F : -8.5F, 0.0F, 0.0F, 8.5F, 0.0F, 7.5F),
                    PartPose.offset(3.75F * out, -3.25F, -4.0F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(89, 27).addBox(left ? 0.0F : -5.5F, -0.5F, -0.25F, 5.5F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.05F, 0.0F))
                            .texOffs(0, 30).addBox(left ? 0.0F : -10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 6.5F),
                    PartPose.offset(8.5F * out, 0.0F, 0.0F));
            PartDefinition leg = body.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(81, 30).addBox(-1.25F, -0.75F, -1.25F, 2.5F, 1.5F, 2.5F, new CubeDeformation(-0.125F, 0.0F, -0.125F))
                            .texOffs(123, 0).addBox(-0.5F, 0.275F, -0.5F, 1.0F, 3.5F, 1.0F, new CubeDeformation(0.0F, -0.225F, 0.0F))
                            .texOffs(0, 37).addBox(-1.75F, 3.7F, -3.125F, 3.5F, 0.0F, 3.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offset(2.0F * out, 3.0F, 1.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(91, 30).addBox(-0.25F, 0.0F, -3.12F, 0.5F, 0.5F, 3.5F, new CubeDeformation(0.0F, 0.0F, -0.18F)),
                    PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(99, 30).addBox(-0.25F, 0.0F, -3.21F, 0.5F, 0.5F, 3.5F, new CubeDeformation(0.04F, 0.04F, -0.05F)),
                    PartPose.offset(0.0F, 3.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(107, 30).addBox(-0.25F, 0.0F, -3.12F, 0.5F, 0.5F, 3.5F, new CubeDeformation(0.08F, 0.08F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(123, 5).addBox(-0.25F, 0.0F, -0.875F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.0F, 3.4F, 0.2F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(SwanEntity swan, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(SwanEntity swan, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A cygnet's neck is short and stubby.
        if (swan.isBaby()) {
            neck.y += 1.5F;
            upperNeck.y += 2.5F;
            head.y += 2.5F;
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
        wings.flap(Mth.lerp(partialTick, swan.oFlapSpeed, swan.flapSpeed), Mth.lerp(partialTick, swan.oFlap, swan.flap));

        // Busking: wings arched up over the back, neck drawn back into an S, head low and forward.
        if (swan.isBusking()) {
            rightWing.xRot += 0.3F;
            leftWing.xRot += 0.3F;
            rightWing.yRot += 0.1F;
            leftWing.yRot -= 0.1F;
            wings.droop(0.34F);
            wings.move(0.0F, -2.0F, 0.0F);
            neck.xRot = -0.25F;
            upperNeck.xRot = 0.9F;
            head.xRot = -0.35F;
            tail.xRot += 0.3F;
        }

        // A strike: the wings swing out hard and back.
        float beat = swan.wingBeatAmount(partialTick);
        if (beat > 0.0F) {
            wings.hold(beat, beat * 0.9F - 0.2F);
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
