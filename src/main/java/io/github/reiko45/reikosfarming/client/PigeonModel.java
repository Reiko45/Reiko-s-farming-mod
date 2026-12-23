package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.pigeon.PigeonEntity;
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
 * A pigeon: a plump body with a full, rounded breast, a short neck that shines green and purple, a small round head with a
 * short dark beak, long wings folded over its back to the tail, a squared-off tail fan, and short pink legs.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z (the renderer draws it at 0.65 size). Walking, it bobs its
 * head back and forth with every step, as pigeons do. In the air its wings spread wide and beat, its legs are tucked back and
 * its tail fans out; pecking, its head dips to the ground.
 */
public class PigeonModel extends HierarchicalModel<PigeonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("pigeon"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public PigeonModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.tail = root.getChild("tail");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -3.0F, 5.0F, 5.0F, 6.5F)
                        .texOffs(32, 0).addBox(-2.0F, -2.9F, -2.375F, 4.0F, 0.5F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(43, 12).addBox(-2.0F, -2.25F, -3.75F, 4.0F, 4.0F, 1.0F)
                        .texOffs(42, 8).addBox(-1.5F, -1.625F, -4.5F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 12).addBox(-2.0F, 2.25F, -2.625F, 4.0F, 0.5F, 5.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(31, 18).addBox(-2.0F, -2.0F, 3.125F, 4.0F, 3.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 19.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(19, 12).addBox(-1.25F, -4.0F, -2.0F, 2.5F, 2.5F, 3.0F)
                        .texOffs(7, 23).addBox(-1.0F, -4.375F, -1.625F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 17.0F, -3.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(58, 18).addBox(-0.5F, -0.525F, -1.75F, 1.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(59, 4).addBox(-0.75F, -0.65F, -0.775F, 1.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -2.5F, -1.9F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(53, 12).addBox(-1.25F, -2.0F, -1.375F, 2.5F, 2.5F, 2.5F, new CubeDeformation(0.04F, 0.04F, -0.085F))
                        .texOffs(30, 12).addBox(-1.75F, -0.5F, -1.5F, 3.5F, 2.0F, 3.0F, new CubeDeformation(0.04F)),
                PartPose.ZERO);
        PartDefinition tail = root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(50, 8).addBox(-1.75F, -0.75F, -0.75F, 3.5F, 1.5F, 2.0F)
                        .texOffs(17, 18).addBox(-1.5F, -0.35F, 1.0F, 3.0F, 0.5F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 17.5F, 3.0F, -0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            tail.addOrReplaceChild(side + "tail_side", CubeListBuilder.create().mirror(left)
                            .texOffs(41, 18).addBox(left ? 0.0F : -1.0F, -0.225F, 0.0F, 1.0F, 0.5F, 4.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                    PartPose.offsetAndRotation(0.75F * out, 0.0F, 0.75F, 0.0F, 0.1F * out, -0.06F * out));
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 0).addBox(left ? -0.125F : -0.875F, -0.125F, 0.0F, 1.0F, 4.0F, 3.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(51, 0).addBox(left ? -0.225F : -0.775F, 0.25F, 3.0F, 1.0F, 3.0F, 3.0F, new CubeDeformation(-0.185F, 0.04F, 0.04F))
                            .texOffs(51, 18).addBox(left ? -0.1F : -0.4F, 0.5F, 5.0F, 0.5F, 1.5F, 3.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(2.5F * out, 16.6F, -2.75F, -0.06F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 23).addBox(left ? 0.0F : -4.0F, -0.5F, -0.5F, 4.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(16, 23).addBox(left ? 0.0F : -4.0F, -0.25F, 1.0F, 4.0F, 0.5F, 2.0F)
                            .texOffs(0, 18).addBox(left ? 0.0F : -4.0F, 0.0F, 0.0F, 4.0F, 0.0F, 4.5F),
                    PartPose.offset(2.25F * out, 17.0F, -2.25F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 6).addBox(left ? -0.2375F : -3.2625F, -0.25F, -0.25F, 3.5F, 0.5F, 1.0F, new CubeDeformation(-0.2375F, -0.025F, 0.0F))
                            .texOffs(23, 8).addBox(left ? 0.0F : -5.5F, 0.0F, 0.0F, 5.5F, 0.0F, 4.0F),
                    PartPose.offset(4.0F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 23).addBox(-0.75F, -0.75F, -1.0F, 1.5F, 1.5F, 2.0F, new CubeDeformation(0.12F, 0.12F, -0.005F))
                            .texOffs(59, 0).addBox(-0.5F, 0.275F, -0.5F, 1.0F, 2.5F, 1.0F, new CubeDeformation(-0.125F, -0.225F, -0.125F)),
                    PartPose.offset(1.2F * out, 21.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(39, 23).addBox(-0.25F, 0.0F, -1.6875F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1125F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 23).addBox(-0.25F, 0.0F, -1.775F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 2.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(49, 23).addBox(-0.25F, 0.0F, -1.6438F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F, 0.08F, -0.0762F)),
                    PartPose.offsetAndRotation(0.0F, 2.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(41, 6).addBox(-0.25F, 0.0F, -0.8938F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.08F, 0.08F, -0.0263F)),
                    PartPose.offsetAndRotation(0.0F, 2.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(PigeonEntity pigeon, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(PigeonEntity pigeon, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float air = Mth.lerp(partialTick, pigeon.oFlapSpeed, pigeon.flapSpeed);

        // Little steps, and the head thrust forward and drawn back with each one.
        float step = limbSwing * 1.1F;
        float walking = limbSwingAmount * (1.0F - air);
        rightLeg.xRot = Mth.cos(step) * 1.1F * walking;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.1F * walking;
        head.z += Mth.sin(step) * 1.2F * Math.min(1.0F, walking * 2.5F);

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // In the air: wings spread wide and beating, legs tucked back, tail fanned.
        wings.flap(air, Mth.lerp(partialTick, pigeon.oFlap, pigeon.flap));
        rightLeg.xRot += air * 1.3F;
        leftLeg.xRot += air * 1.3F;
        rightLeg.visible = air < 0.6F;
        leftLeg.visible = air < 0.6F;
        tail.xRot += air * 0.2F;
        tail.xScale = 1.0F + air * 0.4F;

        // A peck: the head dips to the ground.
        float peck = pigeon.peckAmount(partialTick);
        if (peck > 0.0F) {
            head.xRot = Mth.lerp(peck, head.xRot, 1.3F);
            head.z -= peck * 1.2F;
            head.y += peck * 1.2F;
        }
    }
}
