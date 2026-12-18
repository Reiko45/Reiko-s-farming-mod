package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.goose.GooseEntity;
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
 * A goose: a big, deep body with a short upturned tail, a long neck held upright, a smallish head with a long bill (and, on a
 * brown goose or a Chinese, a knob at its base: the cube is cut out of the other textures), wings folded along its sides, and
 * orange legs with webbed feet. A Toulouse has a dewlap of loose skin under its bill and a deep paunch hanging between its legs,
 * cubes the other textures leave out too.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The bill opens on a hinge. When it honks the alarm, it
 * stretches its neck out low in front, opens its bill and half raises its wings; when it pecks, its neck darts forward. It
 * waddles, flaps in the air and paddles in water. Goslings are the same model drawn half size.
 */
public class GooseModel extends HierarchicalModel<GooseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("goose"), "main");

    private static final float BODY_Y = 16.5F;
    private static final float NECK_Y = 14.5F;
    private static final float NECK_Z = -4.5F;
    private static final float WING_Y = 14.0F;
    private static final float WING_Z = -3.5F;
    private static final float LEG_Y = 19.5F;
    private static final float LEG_Z = 1.0F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart jaw;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public GooseModel(ModelPart root) {
        this.root = root;
        this.neck = root.getChild("neck");
        this.jaw = neck.getChild("jaw");
        this.body = root.getChild("body");
        this.rightWing = root.getChild("right_wing");
        this.leftWing = root.getChild("left_wing");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        // The neck, the head on top of it, the upper bill and the knob at its base.
                        .texOffs(36, 0).addBox(-1.0F, -9.0F, -1.0F, 2.0F, 9.0F, 2.0F)
                        .texOffs(44, 0).addBox(-1.5F, -12.0F, -2.5F, 3.0F, 3.0F, 4.0F)
                        .texOffs(44, 7).addBox(-1.0F, -11.0F, -5.5F, 2.0F, 1.0F, 3.0F)
                        .texOffs(54, 7).addBox(-0.5F, -12.0F, -3.5F, 1.0F, 1.0F, 1.0F)
                        // A Toulouse's dewlap, under the bill and down the throat.
                        .texOffs(54, 11).addBox(-0.5F, -9.0F, -2.5F, 1.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, NECK_Y, NECK_Z));
        neck.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(44, 11).addBox(-1.0F, 0.0F, -3.0F, 2.0F, 1.0F, 3.0F, new net.minecraft.client.model.geom.builders.CubeDeformation(-0.05F)),
                PartPose.offset(0.0F, -10.0F, -2.5F));
        root.addOrReplaceChild("body", CubeListBuilder.create()
                        // The body, and the short tail turned up at the back.
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.5F, 7.0F, 6.0F, 11.0F)
                        .texOffs(20, 17).addBox(-2.5F, -4.0F, 4.5F, 5.0F, 2.0F, 2.0F)
                        // A Toulouse's paunch, hanging low behind its legs.
                        .texOffs(40, 25).addBox(-2.5F, 3.0F, 1.5F, 5.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, BODY_Y, 0.0F));
        root.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 9.0F),
                PartPose.offset(-3.5F, WING_Y, WING_Z));
        root.addOrReplaceChild("left_wing", CubeListBuilder.create()
                        .texOffs(0, 17).mirror().addBox(0.0F, 0.0F, 0.0F, 1.0F, 5.0F, 9.0F),
                PartPose.offset(3.5F, WING_Y, WING_Z));
        CubeListBuilder leg = CubeListBuilder.create()
                .texOffs(36, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.5F, 1.0F)
                .texOffs(40, 22).addBox(-1.0F, 3.5F, -2.0F, 2.0F, 1.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().mirror()
                .texOffs(36, 22).addBox(-0.5F, 0.0F, -0.5F, 1.0F, 3.5F, 1.0F)
                .texOffs(40, 22).addBox(-1.0F, 3.5F, -2.0F, 2.0F, 1.0F, 2.0F);
        root.addOrReplaceChild("right_leg", leg, PartPose.offset(-1.75F, LEG_Y, LEG_Z));
        root.addOrReplaceChild("left_leg", mirroredLeg, PartPose.offset(1.75F, LEG_Y, LEG_Z));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(GooseEntity goose, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    /** {@code ageInTicks} carries the wing flap, as for hens (see {@link GooseRenderer#getBob}). */
    @Override
    public void setupAnim(GooseEntity goose, float limbSwing, float limbSwingAmount, float flap, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A waddle: the legs step and the body rocks from side to side with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.3F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.3F * limbSwingAmount;
        body.zRot = Mth.sin(step) * 0.1F * limbSwingAmount;

        // Wings: folded, or flapping in the air.
        rightWing.zRot = flap;
        leftWing.zRot = -flap;

        neck.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD;

        // The alarm: neck stretched out low in front, bill open, wings half up and out.
        float honk = goose.honkAmount(partialTick);
        if (honk > 0.0F) {
            float pose = Math.min(1.0F, honk * 3.0F);
            neck.xRot = Mth.lerp(pose, neck.xRot, 1.0F + 0.15F * Mth.sin(goose.tickCount * 1.3F));
            neck.z -= pose * 1.0F;
            neck.y += pose * 1.5F;
            jaw.xRot = pose * (0.45F + 0.15F * Mth.sin(goose.tickCount * 2.1F));
            rightWing.zRot = Math.max(rightWing.zRot, pose * 0.9F);
            leftWing.zRot = Math.min(leftWing.zRot, -pose * 0.9F);
            rightWing.yRot = pose * 0.35F;
            leftWing.yRot = -pose * 0.35F;
        }
        // A peck: the neck darts forward and down at whatever it's seeing off.
        float peck = goose.peckAmount(partialTick);
        if (peck > 0.0F) {
            neck.xRot = Mth.lerp(peck, neck.xRot, 1.35F);
            neck.z -= peck * 2.5F;
            jaw.xRot = Math.max(jaw.xRot, peck * 0.4F);
        }
        if (goose.isInWater()) {
            // Paddling: the feet kick slowly under the water whether or not it's going anywhere.
            rightLeg.xRot = Mth.cos(goose.tickCount * 0.3F) * 0.6F;
            leftLeg.xRot = -rightLeg.xRot;
        }
    }
}
