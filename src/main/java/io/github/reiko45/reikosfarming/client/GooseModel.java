package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.goose.GooseEntity;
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
 * A goose: a big, deep body with a short upturned tail, a long neck held upright, a smallish head with a long bill (and, on a
 * brown goose or a Chinese, a knob at its base: the other textures leave it clear), wings folded along its sides that open when it
 * flaps ({@link BirdWings}), and orange legs with webbed feet. A Toulouse has a dewlap of loose skin under its bill and a deep paunch
 * hanging between its legs, clear in the other textures too.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z. The bill opens on a hinge. When it honks the alarm, it
 * stretches its neck out low in front, opens its bill and half raises its wings; when it pecks, its neck darts forward. It
 * waddles, flaps in the air and paddles in water. Goslings are the same model drawn half size, with short necks and bigger heads.
 */
public class GooseModel extends HierarchicalModel<GooseEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("goose"), "main");

    private static final float BODY_Y = 16.5F;

    private final ModelPart root;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart body;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public GooseModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.body = root.getChild("body");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -3.0F, -5.0F, 7.0F, 6.0F, 10.0F)
                        .texOffs(0, 16).addBox(-3.0F, -3.5F, -4.25F, 6.0F, 0.5F, 9.0F)
                        .texOffs(42, 26).addBox(-3.0F, -2.875F, -6.125F, 6.0F, 5.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(53, 34).addBox(-2.25F, -1.5F, -6.625F, 4.5F, 3.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(30, 16).addBox(-3.0F, 2.625F, -4.5F, 6.0F, 1.0F, 8.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 41).addBox(-3.0F, -2.75F, 4.625F, 6.0F, 4.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(41, 41).addBox(-2.25F, -2.375F, 5.625F, 4.5F, 3.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(12, 26).addBox(-2.5F, 3.0F, -0.5F, 5.0F, 2.0F, 5.5F)
                        .texOffs(27, 47).addBox(-2.0F, 1.75F, 4.75F, 4.0F, 2.5F, 1.0F),
                PartPose.offset(0.0F, 16.5F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(34, 12).addBox(-2.25F, -0.875F, -0.375F, 4.5F, 2.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, -0.085F))
                        .texOffs(35, 51).addBox(-2.0F, -0.625F, 0.875F, 4.0F, 1.0F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(55, 10).addBox(-1.25F, -0.35F, 2.5F, 2.5F, 0.5F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 5.25F, 0.3F, 0.0F, 0.0F));
        PartDefinition neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(34, 0).addBox(-1.25F, -9.5F, -1.0F, 2.5F, 9.5F, 2.5F)
                        .texOffs(0, 26).addBox(-1.5F, -5.0F, -1.375F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.offset(0.0F, 14.5F, -4.5F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 34).addBox(-1.5F, -2.5F, -2.5F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.04F))
                        .texOffs(37, 47).addBox(-1.0F, -3.0F, -1.875F, 2.0F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(47, 51).addBox(-1.0F, 0.25F, -1.75F, 2.0F, 0.5F, 2.5F)
                        .texOffs(55, 47).addBox(-1.0F, -2.125F, 1.125F, 2.0F, 2.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, -9.5F, 0.0F));
        head.addOrReplaceChild("bill", CubeListBuilder.create()
                        .texOffs(47, 47).addBox(-1.0F, -1.375F, -1.625F, 2.0F, 1.5F, 2.0F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(57, 30).addBox(-0.75F, -0.875F, -3.25F, 1.5F, 1.0F, 2.0F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -0.5F, -2.5F, 0.05F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(47, 12).addBox(-0.75F, 0.0F, -3.125F, 1.5F, 0.5F, 3.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(56, 51).addBox(-0.5F, -0.275F, -2.5F, 1.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, -0.5F, -2.5F));
        // The knob at the base of the bill, for those that have one.
        head.addOrReplaceChild("knob", CubeListBuilder.create()
                        .texOffs(0, 51).addBox(-0.75F, -1.625F, -1.25F, 1.5F, 2.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offset(0.0F, -1.5F, -2.5F));
        // A Toulouse's dewlap.
        head.addOrReplaceChild("dewlap", CubeListBuilder.create()
                        .texOffs(56, 5).addBox(-0.5F, 0.0F, -1.375F, 1.0F, 2.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, 0.25F, -1.5F, 0.1F, 0.0F, 0.0F));
        neck.addOrReplaceChild("throat", CubeListBuilder.create()
                        .texOffs(14, 34).addBox(-1.75F, -3.0F, -1.875F, 3.5F, 3.5F, 3.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, 0.5F, 0.25F, -0.1F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 5.0F, 5.0F)
                            .texOffs(33, 26).addBox(left ? -0.1F : -0.9F, 0.25F, 4.5F, 1.0F, 4.0F, 3.5F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(56, 0).addBox(left ? -0.225F : -0.775F, 0.5F, 7.0F, 1.0F, 2.0F, 3.0F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.5F * out, 13.75F, -4.0F, -0.05F, -0.03F * out, -0.05F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(6, 51).addBox(left ? 0.0F : -6.5F, -0.75F, -0.5F, 6.5F, 1.5F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                            .texOffs(8, 47).addBox(left ? 0.0F : -6.5F, -0.25F, 1.0F, 6.5F, 0.5F, 3.0F)
                            .texOffs(28, 34).addBox(left ? 0.0F : -6.5F, 0.0F, 0.0F, 6.5F, 0.0F, 6.0F),
                    PartPose.offset(3.25F * out, 14.0F, -3.5F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 10).addBox(left ? -0.05F : -4.45F, -0.5F, -0.25F, 4.5F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.125F, 0.0F))
                            .texOffs(15, 41).addBox(left ? 0.0F : -8.0F, 0.0F, 0.0F, 8.0F, 0.0F, 5.0F),
                    PartPose.offset(6.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(52, 41).addBox(-1.25F, -1.0F, -1.25F, 2.5F, 2.0F, 2.5F, new CubeDeformation(-0.125F, 0.0F, -0.125F))
                            .texOffs(59, 16).addBox(-0.5F, 0.65F, -0.5F, 1.0F, 3.5F, 1.0F, new CubeDeformation(0.0F, -0.1F, 0.0F))
                            .texOffs(22, 51).addBox(-1.75F, 4.2F, -2.75F, 3.5F, 0.0F, 3.0F),
                    PartPose.offset(1.75F * out, 19.5F, 1.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(57, 12).addBox(-0.25F, 0.0F, -2.7475F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.0525F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 47).addBox(-0.25F, 0.0F, -3.08F, 0.5F, 0.5F, 3.5F, new CubeDeformation(0.04F, 0.04F, -0.18F)),
                    PartPose.offset(0.0F, 4.0F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(57, 26).addBox(-0.25F, 0.0F, -2.7475F, 0.5F, 0.5F, 3.0F, new CubeDeformation(0.08F, 0.08F, 0.0275F)),
                    PartPose.offsetAndRotation(0.0F, 4.0F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(59, 21).addBox(-0.25F, 0.0F, -0.875F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.0F, 3.9F, 0.2F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(GooseEntity goose, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(GooseEntity goose, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // A waddle: the legs step and the body rocks from side to side with them.
        float step = limbSwing * 0.6662F;
        rightLeg.xRot = Mth.cos(step) * 1.3F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.3F * limbSwingAmount;
        body.zRot = Mth.sin(step) * 0.1F * limbSwingAmount;

        // Wings: folded, or flapping in the air.
        wings.flap(Mth.lerp(partialTick, goose.oFlapSpeed, goose.flapSpeed), Mth.lerp(partialTick, goose.oFlap, goose.flap));

        neck.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        if (goose.isBaby()) {
            // A gosling's short neck, and a head that isn't squashed with it.
            neck.yScale = 0.55F;
            head.xScale = head.zScale = 1.3F;
            head.yScale = 1.3F / 0.55F;
        }

        // The alarm: neck stretched out low in front, bill open, wings half up and out.
        float honk = goose.honkAmount(partialTick);
        if (honk > 0.0F) {
            float pose = Math.min(1.0F, honk * 3.0F);
            neck.xRot = Mth.lerp(pose, neck.xRot, 1.0F + 0.15F * Mth.sin(goose.tickCount * 1.3F));
            head.xRot = -pose * 0.7F;
            neck.z -= pose * 1.0F;
            neck.y += pose * 1.5F;
            jaw.xRot = pose * (0.45F + 0.15F * Mth.sin(goose.tickCount * 2.1F));
            wings.hold(pose * 0.65F, pose * (0.55F + 0.1F * Mth.sin(goose.tickCount * 1.3F)));
        }
        // A peck: the neck darts forward and down at whatever it's seeing off.
        float peck = goose.peckAmount(partialTick);
        if (peck > 0.0F) {
            neck.xRot = Mth.lerp(peck, neck.xRot, 1.35F);
            head.xRot = Mth.lerp(peck, head.xRot, -0.9F);
            neck.z -= peck * 2.5F;
            jaw.xRot = Math.max(jaw.xRot, peck * 0.4F);
        }
        if (goose.isInWater()) {
            // Paddling: the feet kick slowly under the water whether or not it's going anywhere.
            rightLeg.xRot = Mth.cos(goose.tickCount * 0.3F) * 0.6F;
            leftLeg.xRot = -rightLeg.xRot;
        }
        wings.rock(BODY_Y, body.zRot);
    }
}
