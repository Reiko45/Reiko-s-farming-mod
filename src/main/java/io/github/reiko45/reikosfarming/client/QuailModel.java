package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.quail.QuailEntity;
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
 * A quail: a plump round body low on short legs, a small head on no neck to speak of with a stubby beak, wings folded at its
 * sides that open when it flaps ({@link BirdWings}) and a short, drooping tail.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. Chicks are the same model drawn half size. The Quail Cage's
 * renderer poses it with {@link #poseResting} to peck and look about.
 */
public class QuailModel extends HierarchicalModel<QuailEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("quail"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart tail;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public QuailModel(ModelPart root) {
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
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -2.75F, 5.0F, 5.0F, 5.5F)
                        .texOffs(40, 0).addBox(-2.0F, -3.0F, -2.375F, 4.0F, 0.5F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(38, 6).addBox(-2.0F, -2.25F, -3.5F, 4.0F, 4.0F, 1.0F)
                        .texOffs(27, 11).addBox(-1.5F, -1.625F, -4.125F, 3.0F, 3.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(21, 6).addBox(-2.0F, 2.25F, -2.375F, 4.0F, 0.5F, 4.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(48, 6).addBox(-2.0F, -2.25F, 2.375F, 4.0F, 4.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offset(0.0F, 20.0F, 0.0F));
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(21, 0).addBox(-1.5F, -3.0F, -2.0F, 3.0F, 3.0F, 3.0F)
                        .texOffs(0, 17).addBox(-1.0F, -3.5F, -1.625F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(7, 11).addBox(-1.25F, -0.375F, -1.375F, 2.5F, 1.5F, 2.5F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(58, 0).addBox(-1.0F, -2.75F, 0.625F, 2.0F, 2.5F, 1.0F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.offset(0.0F, 18.5F, -3.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(60, 4).addBox(-0.5F, -0.35F, -0.9F, 1.0F, 0.5F, 1.0F)
                        .texOffs(61, 11).addBox(-0.25F, 0.0F, -0.8F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, -0.1F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -1.5F, -1.9F, 0.2F, 0.0F, 0.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(17, 11).addBox(-1.5F, -0.875F, -0.875F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(34, 17).addBox(-1.0F, -0.625F, 0.75F, 2.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 19.0F, 3.0F, -0.5F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(33, 0).addBox(left ? -0.125F : -0.875F, 0.0F, 0.0F, 1.0F, 3.5F, 2.5F, new CubeDeformation(-0.125F, 0.0F, 0.0F))
                            .texOffs(0, 11).addBox(left ? -0.225F : -0.775F, 0.25F, 2.0F, 1.0F, 3.0F, 2.5F, new CubeDeformation(-0.185F, 0.04F, 0.04F))
                            .texOffs(58, 6).addBox(left ? -0.1F : -0.4F, 0.5F, 3.5F, 0.5F, 1.5F, 2.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(2.5F * out, 18.25F, -2.25F, -0.12F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(25, 17).addBox(left ? 0.0F : -3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(15, 17).addBox(left ? 0.0F : -3.0F, -0.25F, 1.0F, 3.0F, 0.5F, 2.0F)
                            .texOffs(35, 11).addBox(left ? 0.0F : -3.0F, 0.0F, 0.0F, 3.0F, 0.0F, 3.5F),
                    PartPose.offset(2.25F * out, 18.5F, -1.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(7, 15).addBox(left ? -0.0375F : -1.9625F, -0.25F, -0.25F, 2.0F, 0.5F, 1.0F, new CubeDeformation(-0.0375F, -0.025F, 0.0F))
                            .texOffs(48, 11).addBox(left ? 0.0F : -3.5F, 0.0F, 0.0F, 3.5F, 0.0F, 3.0F),
                    PartPose.offset(3.0F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(9, 17).addBox(-0.75F, -0.75F, -0.75F, 1.5F, 1.5F, 1.5F, new CubeDeformation(-0.125F, -0.125F, 0.0F))
                            .texOffs(58, 4).addBox(-0.25F, 0.2125F, -0.25F, 0.5F, 1.5F, 0.5F, new CubeDeformation(0.0F, -0.1625F, 0.0F)),
                    PartPose.offset(1.0F * out, 22.0F, 0.5F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(41, 17).addBox(-0.25F, 0.0F, -1.6875F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.1125F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 17).addBox(-0.25F, 0.0F, -1.775F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.04F, 0.04F, 0.015F)),
                    PartPose.offset(0.0F, 1.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(51, 17).addBox(-0.25F, 0.0F, -1.6438F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F, 0.08F, -0.0762F)),
                    PartPose.offsetAndRotation(0.0F, 1.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(13, 15).addBox(-0.25F, 0.0F, -0.8938F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.08F, 0.08F, -0.0263F)),
                    PartPose.offsetAndRotation(0.0F, 1.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(QuailEntity quail, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(QuailEntity quail, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // Quick little steps: it scurries rather than walks, its head bobbing.
        float step = limbSwing * 1.2F;
        rightLeg.xRot = Mth.cos(step) * 1.4F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.4F * limbSwingAmount;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.z += Mth.sin(step * 2.0F) * 0.5F * limbSwingAmount;
        wings.flap(Mth.lerp(partialTick, quail.oFlapSpeed, quail.flapSpeed), Mth.lerp(partialTick, quail.oFlap, quail.flap));
        if (quail.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.2F;
        }
    }

    /**
     * Poses it standing still, for a cage: {@code peck} from 0 (head up) to 1 (head down to the straw), its head turned by
     * {@code headYaw} radians.
     */
    public void poseResting(float peck, float headYaw) {
        root.getAllParts().forEach(ModelPart::resetPose);
        head.yRot = headYaw;
        head.xRot = peck * 1.1F;
        head.y += peck * 2.0F;
        head.z -= peck * 0.5F;
        tail.xRot += peck * 0.3F;
        wings.fold();
    }
}
