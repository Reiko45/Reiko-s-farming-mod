package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crayfish.CrayfishEntity;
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
 * A crayfish: a smooth carapace with a pointed rostrum and two stalked eyes, a jointed tail ending in a fan, a big claw held
 * out to each side of the head, four pairs of thin walking legs, and two long antennae sweeping back. Its legs ripple as it
 * walks, its claws open and close, and its antennae feel about. Texture 32x32.
 */
public class CrayfishModel extends HierarchicalModel<CrayfishEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("crayfish"), "main");
    /** How many pairs of walking legs, and where along the body each pair sits. */
    private static final float[] LEG_Z = {-1.8F, -0.6F, 0.6F, 1.8F};

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart rightClaw;
    private final ModelPart leftClaw;
    private final ModelPart rightFinger;
    private final ModelPart leftFinger;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart[] rightLegs = new ModelPart[LEG_Z.length];
    private final ModelPart[] leftLegs = new ModelPart[LEG_Z.length];

    public CrayfishModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
        this.rightClaw = body.getChild("right_claw");
        this.leftClaw = body.getChild("left_claw");
        this.rightFinger = rightClaw.getChild("hand").getChild("finger");
        this.leftFinger = leftClaw.getChild("hand").getChild("finger");
        this.rightAntenna = body.getChild("right_antenna");
        this.leftAntenna = body.getChild("left_antenna");
        for (int i = 0; i < LEG_Z.length; i++) {
            rightLegs[i] = body.getChild("right_leg_" + i);
            leftLegs[i] = body.getChild("left_leg_" + i);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        // The carapace, with the rostrum poking out in front and an eye on a stalk to each side of it.
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.5F, -2.5F, 4.0F, 3.0F, 5.0F)
                        .texOffs(0, 8).addBox(-1.0F, -1.0F, -4.0F, 2.0F, 1.0F, 2.0F)
                        .texOffs(14, 17).addBox(-1.6F, -1.8F, -3.1F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F))
                        .texOffs(14, 17).mirror().addBox(0.6F, -1.8F, -3.1F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F)),
                PartPose.offset(0.0F, 21.6F, -0.5F));
        // The tail: two segments and the fan, each hinged on the last so it can curl under.
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(18, 0).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, -0.2F, 2.3F));
        PartDefinition tailEnd = tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(18, 4).addBox(-1.5F, -0.8F, 0.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.15F)),
                PartPose.offset(0.0F, 0.1F, 1.8F));
        tailEnd.addOrReplaceChild("fan", CubeListBuilder.create()
                        .texOffs(10, 8).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 0.4F, 1.6F, -0.1F, 0.0F, 0.0F));
        // A claw each side: the arm reaching forward and out, the hand with its fixed finger, and the finger that opens.
        for (int side : new int[] {-1, 1}) {
            String name = side < 0 ? "right" : "left";
            PartDefinition claw = body.addOrReplaceChild(name + "_claw", mirrored(CubeListBuilder.create().texOffs(0, 11), side)
                            .addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(side * 1.4F, 0.6F, -2.0F, 0.0F, -side * 0.45F, 0.0F));
            PartDefinition hand = claw.addOrReplaceChild("hand", mirrored(CubeListBuilder.create().texOffs(8, 11), side)
                            .addBox(-1.0F, -0.5F, -3.0F, 2.0F, 1.0F, 3.0F),
                    PartPose.offsetAndRotation(0.0F, 0.0F, -2.8F, 0.0F, side * 0.5F, 0.0F));
            hand.addOrReplaceChild("finger", mirrored(CubeListBuilder.create().texOffs(18, 11), side)
                            .addBox(-0.5F, -0.5F, -3.0F, 1.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F)),
                    PartPose.offset(-side * 0.5F, 0.0F, -2.6F));
            // An antenna from beside each eye, long and thin, swept back over the shoulder.
            body.addOrReplaceChild(name + "_antenna", mirrored(CubeListBuilder.create().texOffs(0, 17), side)
                            .addBox(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new CubeDeformation(-0.3F)),
                    PartPose.offsetAndRotation(side * 0.6F, -0.8F, -3.6F, -0.25F, -side * 0.55F, 0.0F));
            // Four walking legs a side, out of the underside, splayed out and down to the ground.
            for (int i = 0; i < LEG_Z.length; i++) {
                body.addOrReplaceChild(name + "_leg_" + i, mirrored(CubeListBuilder.create().texOffs(0, 15), side)
                                .addBox(side < 0 ? -3.0F : 0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F)),
                        PartPose.offset(side * 1.6F, 1.2F, LEG_Z[i]));
            }
        }
        return LayerDefinition.create(mesh, 32, 32);
    }

    private static CubeListBuilder mirrored(CubeListBuilder builder, int side) {
        return side > 0 ? builder.mirror() : builder;
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CrayfishEntity crayfish, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // The legs ripple front to back as it walks, each pair a step behind the one before, and splay down to the ground.
        float walk = Math.min(1.0F, limbSwingAmount * 1.6F);
        for (int i = 0; i < LEG_Z.length; i++) {
            float phase = limbSwing * 2.2F + i * 1.3F;
            float swing = Mth.cos(phase) * 0.45F * walk;
            float lift = Math.max(0.0F, Mth.sin(phase)) * 0.3F * walk;
            rightLegs[i].yRot = swing;
            leftLegs[i].yRot = -swing;
            rightLegs[i].zRot = -0.55F + lift;
            leftLegs[i].zRot = 0.55F - lift;
        }
        // The claws sway as it goes, and open and close now and then as it picks at the bottom.
        float sway = Mth.sin(ageInTicks * 0.08F) * 0.06F + Mth.cos(limbSwing * 1.1F) * 0.1F * walk;
        rightClaw.yRot -= sway;
        leftClaw.yRot += sway;
        rightClaw.xRot = -0.05F + Mth.sin(ageInTicks * 0.05F) * 0.05F;
        leftClaw.xRot = -0.05F + Mth.sin(ageInTicks * 0.05F + 1.0F) * 0.05F;
        float pinch = Math.max(0.0F, Mth.sin(ageInTicks * 0.11F)) * 0.45F;
        rightFinger.yRot = -pinch;
        leftFinger.yRot = pinch;
        // The antennae feel about, slowly and out of step.
        rightAntenna.yRot += Mth.sin(ageInTicks * 0.09F) * 0.15F;
        leftAntenna.yRot += Mth.sin(ageInTicks * 0.09F + 2.1F) * 0.15F;
        rightAntenna.xRot += Mth.cos(ageInTicks * 0.07F) * 0.08F;
        leftAntenna.xRot += Mth.cos(ageInTicks * 0.07F + 1.3F) * 0.08F;
        // The tail held a little curled down, flicking under when it bolts (a negative turn about x brings its tip down).
        float curl = crayfish.getDeltaMovement().horizontalDistanceSqr() > 0.004 && walk > 0.6F ? 0.35F : 0.0F;
        tail.xRot = -(0.08F + curl + Mth.sin(ageInTicks * 0.06F) * 0.03F);
        tailEnd.xRot = -(0.1F + curl);
    }
}
