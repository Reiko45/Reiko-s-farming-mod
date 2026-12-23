package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.owl.BarnOwlEntity;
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
 * A barn owl: a big round head with a crown, its flat, heart-shaped facial disc standing out in front of it (a thin plane
 * cut to the heart in the texture, wider than the head so it frames it like a ruff) and a small hooked beak; an upright
 * body with a rounded white breast; long wings folded down its sides, their barred flight feathers crossing behind over a
 * short barred tail; and long feathered legs on grey toes with dark talons.
 *
 * <p>Perched, it sits a little forward and now and then cocks its head; asleep, it sinks its head into its shoulders. In
 * flight its body lies out behind its head, its legs trail under its tail, and its broad wings open and beat slowly
 * ({@link BirdWings}), the flight feathers spread out at their ends.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z; {@link BarnOwlRenderer} draws it a little smaller.
 */
public class BarnOwlModel extends HierarchicalModel<BarnOwlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("barn_owl"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final BirdWings wings;
    private final ModelPart rightPrimaries;
    private final ModelPart leftPrimaries;
    private final ModelPart tail;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public BarnOwlModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.wings = new BirdWings(root);
        this.rightPrimaries = rightWing.getChild("right_primaries");
        this.leftPrimaries = leftWing.getChild("left_primaries");
        this.tail = root.getChild("tail");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, 0.0F, -2.0F, 5.0F, 6.5F, 4.0F)
                        .texOffs(0, 11).addBox(-2.0F, 0.125F, -2.75F, 4.0F, 6.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(51, 18).addBox(-1.5F, 1.125F, -3.1F, 3.0F, 4.0F, 0.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(26, 11).addBox(-2.0F, 0.5F, 1.75F, 4.0F, 5.5F, 0.5F),
                PartPose.offset(0.0F, 14.0F, 0.0F));
        body.addOrReplaceChild("rump", CubeListBuilder.create()
                        .texOffs(15, 24).addBox(-1.75F, 6.125F, -1.875F, 3.5F, 1.5F, 3.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.ZERO);
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(18, 0).addBox(-3.0F, -5.0F, -3.0F, 6.0F, 5.0F, 5.0F)
                        .texOffs(0, 24).addBox(-2.0F, -0.625F, -2.0F, 4.0F, 1.5F, 3.5F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offset(0.0F, 14.5F, -0.5F));
        head.addOrReplaceChild("crown", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-2.25F, -5.875F, -2.5F, 4.5F, 1.0F, 4.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(18, 18).addBox(-2.0F, -4.875F, 1.625F, 4.0F, 4.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.ZERO);
        PartDefinition face = head.addOrReplaceChild("face", CubeListBuilder.create(),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            face.addOrReplaceChild(side + "cheek", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 11).addBox(left ? 0.0F : -4.0F, -6.0F, 0.0F, 4.0F, 7.0F, 0.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -3.45F, 0.0F, -0.16F * out, 0.0F));
        }
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(41, 29).addBox(-0.5F, -3.375F, -4.1F, 1.0F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(61, 24).addBox(-0.25F, -2.375F, -4.375F, 0.5F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.ZERO);
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            PartDefinition wing = root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 0).addBox(left ? 0.0F : -1.0F, -0.125F, -2.0F, 1.0F, 4.0F, 4.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(51, 0).addBox(left ? -0.075F : -0.925F, 3.125F, -1.75F, 1.0F, 3.0F, 4.5F, new CubeDeformation(-0.035F, -0.085F, 0.04F))
                            .texOffs(57, 11).addBox(left ? 0.675F : -1.175F, 0.5F, -1.5F, 0.5F, 2.5F, 3.0F, new CubeDeformation(-0.075F, 0.0F, 0.0F)),
                    PartPose.offset(2.5F * out, 14.5F, 0.0F));
            // The flight feathers, crossed over its tail as it perches.
            wing.addOrReplaceChild(side + "primaries", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 11).addBox(left ? -0.125F : -0.875F, -0.125F, -1.625F, 1.0F, 4.0F, 3.0F, new CubeDeformation(-0.125F))
                            .texOffs(58, 18).addBox(left ? -0.2F : -0.8F, 3.25F, -0.875F, 1.0F, 1.5F, 2.0F, new CubeDeformation(-0.16F, 0.04F, -0.085F)),
                    PartPose.offset(0.0F, 4.5F, 1.5F));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(17, 29).addBox(left ? 0.0F : -5.5F, -0.5F, -0.5F, 5.5F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(0, 29).addBox(left ? 0.0F : -5.5F, -0.25F, 1.0F, 5.5F, 0.5F, 3.0F)
                            .texOffs(35, 11).addBox(left ? 0.0F : -5.5F, 0.0F, 0.0F, 5.5F, 0.0F, 5.5F),
                    PartPose.offset(2.25F * out, 14.75F, 0.0F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(49, 29).addBox(left ? -0.2125F : -3.7875F, -0.25F, -0.25F, 4.0F, 0.5F, 1.0F, new CubeDeformation(-0.2125F, -0.025F, 0.0F))
                            .texOffs(28, 18).addBox(left ? 0.0F : -6.5F, 0.0F, 0.0F, 6.5F, 0.0F, 5.0F),
                    PartPose.offset(5.5F * out, 0.0F, 0.0F));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(29, 24).addBox(-1.75F, -0.125F, -0.25F, 3.5F, 1.0F, 3.0F, new CubeDeformation(0.04F, -0.085F, 0.04F))
                        .texOffs(0, 33).addBox(-1.25F, 0.1F, 2.375F, 2.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 20.5F, 1.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 24).addBox(-1.0F, -0.25F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.04F))
                            .texOffs(50, 24).addBox(-0.75F, 1.5F, -0.75F, 1.5F, 1.5F, 1.5F)
                            .texOffs(45, 29).addBox(-0.5F, 2.75F, -0.5F, 1.0F, 1.0F, 1.0F),
                    PartPose.offset(1.2F * out, 20.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 24).addBox(-0.25F, 0.0F, -1.625F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.25F * out, 3.5F, -0.25F, 0.0F, -0.35F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(31, 29).addBox(-0.25F, 0.0F, -1.625F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                    PartPose.offset(0.0F, 3.5F, -0.25F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(36, 29).addBox(-0.25F, 0.0F, -1.625F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F, 0.08F, -0.045F)),
                    PartPose.offsetAndRotation(-0.25F * out, 3.5F, -0.25F, 0.0F, 0.35F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 29).addBox(-0.25F, 0.0F, -0.875F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.0F, 3.45F, 0.25F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(BarnOwlEntity owl, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(BarnOwlEntity owl, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        if (owl.isFlying()) {
            // Its body lies out behind its head, its legs trail under its tail, and its wings beat, spread to their tips.
            body.xRot = 1.2F;
            head.y = 15.5F;
            head.z = -2.0F;
            // Looking down for mice as it goes.
            head.xRot += 0.3F;
            tail.y = 16.0F;
            tail.z = 6.5F;
            tail.xRot = -0.15F;
            rightLeg.y = 17.0F;
            leftLeg.y = 17.0F;
            rightLeg.z = 4.0F;
            leftLeg.z = 4.0F;
            rightLeg.xRot = 1.45F;
            leftLeg.xRot = 1.45F;
            wings.flap(1.0F, Mth.lerp(partialTick, owl.oFlap, owl.flap));
            return;
        }
        // Perched, leaning a little forward, its wings folded and their flight feathers crossed behind over the tail.
        wings.fold();
        body.xRot = 0.15F;
        tail.xRot = -1.0F;
        rightWing.zRot = 0.05F;
        leftWing.zRot = -0.05F;
        rightPrimaries.xRot = 0.4F;
        leftPrimaries.xRot = 0.4F;
        rightPrimaries.zRot = -0.25F;
        leftPrimaries.zRot = 0.25F;
        if (owl.isResting()) {
            // Asleep: its head sunk into its shoulders and tipped down, its wings fluffed out a little.
            head.y += 0.7F;
            head.xRot = 0.25F;
            head.yRot *= 0.2F;
            rightWing.zRot = 0.12F;
            leftWing.zRot = -0.12F;
            return;
        }
        // Awake, now and then it cocks its head one way or the other, as owls do.
        float time = owl.tickCount + owl.getId() * 37.0F;
        float cocking = Mth.clamp((Mth.sin(time * 0.05F) - 0.6F) * 2.5F, 0.0F, 1.0F);
        head.zRot = 0.4F * Mth.sin(time * 0.02F) * cocking;
    }
}
