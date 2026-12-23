package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.guinea.GuineaFowlEntity;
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
 * A guinea fowl: a plump, round-backed body with a drooping tail, a short bare neck, a small head topped with its bony
 * helmet (the casque), a stubby beak with red wattles under it, wings folded along its sides that open when it flaps
 * ({@link BirdWings}), and short grey legs. A crested one has a mop of feathers in place of the helmet, and a vulturine a cape of long
 * striped feathers: what a guinea fowl hasn't got is left clear in its texture.
 *
 * <p>The usual mob model space: -y up, the feet at y 24, facing -z (the renderer draws it at 0.8 size). It scurries with
 * quick steps, flaps in the air, and roosts with its legs tucked under it and its head drawn in. When it raises the alarm it
 * stretches up tall, half opens its wings and jerks its head about; when it pecks, its head bobs down. A keet's head is bigger.
 */
public class GuineaFowlModel extends HierarchicalModel<GuineaFowlEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("guinea_fowl"), "main");

    /** How far it sinks when it roosts, legs tucked away. */
    private static final float ROOST_DROP = 3.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final BirdWings wings;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;
    private float partialTick;

    public GuineaFowlModel(ModelPart root) {
        super(RenderType::entityCutout);
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.wings = new BirdWings(root);
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -4.0F, 6.0F, 6.0F, 8.0F)
                        .texOffs(38, 0).addBox(-2.5F, -3.875F, -3.25F, 5.0F, 1.0F, 7.0F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(0, 22).addBox(-2.0F, -4.25F, -2.125F, 4.0F, 0.5F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(39, 14).addBox(-2.5F, -2.75F, -4.75F, 5.0F, 5.0F, 1.0F)
                        .texOffs(28, 28).addBox(-1.75F, -2.0F, -5.375F, 3.5F, 3.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(8, 14).addBox(-2.5F, 2.5F, -3.375F, 5.0F, 1.0F, 6.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(51, 14).addBox(-2.5F, -3.0F, 3.625F, 5.0F, 5.0F, 1.0F, new CubeDeformation(0.04F, 0.04F, -0.085F)),
                PartPose.offset(0.0F, 17.5F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(47, 9).addBox(-2.0F, -1.0F, -0.5F, 4.0F, 3.0F, 2.0F)
                        .texOffs(53, 28).addBox(-1.5F, -0.75F, 1.125F, 3.0F, 1.5F, 2.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(40, 36).addBox(-1.0F, -0.625F, 2.75F, 2.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.125F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 4.25F, -0.42F, 0.0F, 0.0F));
        // A vulturine's long striped feathers, over its breast and shoulders.
        body.addOrReplaceChild("cape", CubeListBuilder.create()
                        .texOffs(45, 22).addBox(-2.25F, 0.0F, -1.9F, 4.5F, 4.5F, 0.0F)
                        .texOffs(0, 32).addBox(-2.0F, -0.375F, -1.975F, 4.0F, 1.0F, 2.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -2.75F, -3.75F, 0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "cape_side", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 14).addBox(left ? 1.35F : -1.35F, 0.0F, 0.0F, 0.0F, 4.0F, 4.0F),
                    PartPose.offsetAndRotation(2.75F * out, -3.35F, -4.25F, 0.0F, -0.03F * out, -0.06F * out));
        }
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(18, 22).addBox(-1.25F, -5.5F, -1.75F, 2.5F, 2.5F, 3.0F)
                        .texOffs(27, 32).addBox(-1.0F, -5.875F, -1.375F, 2.0F, 0.5F, 2.5F, new CubeDeformation(0.0F, -0.125F, -0.125F))
                        .texOffs(29, 22).addBox(-0.75F, -3.375F, -0.75F, 1.5F, 4.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(35, 22).addBox(-1.25F, -1.125F, -1.125F, 2.5F, 2.0F, 2.5F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offset(0.0F, 15.0F, -3.5F));
        // The horny casque, or a crested one's mop of feathers instead.
        head.addOrReplaceChild("casque", CubeListBuilder.create()
                        .texOffs(37, 28).addBox(-0.75F, -1.25F, -1.125F, 1.5F, 1.5F, 2.5F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(50, 32).addBox(-0.5F, -2.375F, -0.25F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.04F, -0.085F, 0.04F)),
                PartPose.offsetAndRotation(0.0F, -5.75F, -0.5F, -0.25F, 0.0F, 0.0F));
        head.addOrReplaceChild("tuft", CubeListBuilder.create()
                        .texOffs(17, 28).addBox(-1.25F, -0.75F, -1.125F, 2.5F, 1.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.125F))
                        .texOffs(36, 32).addBox(-1.0F, -1.5F, -0.75F, 2.0F, 1.0F, 2.0F)
                        .texOffs(12, 36).addBox(-1.0F, -0.375F, 1.375F, 2.0F, 1.5F, 1.0F, new CubeDeformation(0.0F, -0.125F, -0.125F)),
                PartPose.offsetAndRotation(0.0F, -5.75F, -0.75F, 0.1F, 0.0F, 0.0F));
        head.addOrReplaceChild("beak", CubeListBuilder.create()
                        .texOffs(18, 36).addBox(-0.5F, -0.625F, -1.25F, 1.0F, 1.0F, 1.5F, new CubeDeformation(0.0F, -0.125F, 0.0F))
                        .texOffs(46, 36).addBox(-0.5F, 0.1F, -1.125F, 1.0F, 0.5F, 1.5F, new CubeDeformation(0.04F, 0.04F, -0.085F))
                        .texOffs(51, 36).addBox(-0.75F, -0.875F, -0.625F, 1.5F, 1.0F, 1.0F, new CubeDeformation(0.04F, -0.085F, -0.085F)),
                PartPose.offsetAndRotation(0.0F, -4.5F, -1.75F, 0.18F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "wattle", CubeListBuilder.create().mirror(left)
                            .texOffs(55, 32).addBox(left ? -0.25F : -0.75F, -0.25F, -0.875F, 1.0F, 1.5F, 1.5F, new CubeDeformation(0.0F, 0.0F, -0.125F)),
                    PartPose.offsetAndRotation(0.75F * out, -3.9F, -1.25F, 0.0F, 0.0F, -0.45F * out));
            // Folded along its side, in three rows: coverts, secondaries and the tips of the primaries.
            root.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 0).addBox(left ? 0.0F : -1.0F, 0.0F, 0.0F, 1.0F, 4.5F, 4.0F)
                            .texOffs(31, 14).addBox(left ? -0.1F : -0.9F, 0.25F, 3.5F, 1.0F, 3.5F, 3.0F, new CubeDeformation(-0.06F, 0.04F, 0.04F))
                            .texOffs(54, 22).addBox(left ? -0.225F : -0.775F, 0.5F, 5.5F, 1.0F, 2.0F, 2.5F, new CubeDeformation(-0.225F, 0.0F, 0.0F)),
                    PartPose.offsetAndRotation(3.0F * out, 14.25F, -3.25F, -0.1F, -0.03F * out, -0.06F * out));
            // Spread, in two joints: only shown while it flaps.
            PartDefinition openWing = root.addOrReplaceChild(side + "open_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 36).addBox(left ? 0.0F : -4.5F, -0.5F, -0.5F, 4.5F, 1.0F, 1.5F)
                            .texOffs(13, 32).addBox(left ? 0.0F : -4.5F, -0.25F, 1.0F, 4.5F, 0.5F, 2.5F)
                            .texOffs(28, 9).addBox(left ? 0.0F : -4.5F, 0.0F, 0.0F, 4.5F, 0.0F, 5.0F),
                    PartPose.offset(2.75F * out, 14.5F, -2.75F));
            openWing.addOrReplaceChild(side + "open_wing_tip", CubeListBuilder.create().mirror(left)
                            .texOffs(33, 36).addBox(left ? -0.0125F : -2.4875F, -0.5F, -0.25F, 2.5F, 1.0F, 1.0F, new CubeDeformation(-0.0125F, -0.2F, 0.0F))
                            .texOffs(0, 28).addBox(left ? 0.0F : -4.5F, 0.0F, 0.0F, 4.5F, 0.0F, 4.0F),
                    PartPose.offset(4.5F * out, 0.0F, 0.0F));
            PartDefinition leg = root.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(45, 28).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.085F, 0.04F, 0.04F))
                            .texOffs(59, 9).addBox(-0.5F, 0.65F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.125F, -0.1F, -0.125F)),
                    PartPose.offset(1.5F * out, 20.0F, 1.0F));
            leg.addOrReplaceChild(side + "toe_out", CubeListBuilder.create().mirror(left)
                            .texOffs(23, 36).addBox(-0.25F, 0.0F, -1.8F, 0.5F, 0.5F, 2.0F),
                    PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.0F, -0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(44, 32).addBox(-0.25F, 0.0F, -2.15F, 0.5F, 0.5F, 2.5F, new CubeDeformation(0.04F, 0.04F, -0.11F)),
                    PartPose.offset(0.0F, 3.5F, 0.0F));
            leg.addOrReplaceChild(side + "toe_in", CubeListBuilder.create().mirror(left)
                            .texOffs(28, 36).addBox(-0.25F, 0.0F, -1.75F, 0.5F, 0.5F, 2.0F, new CubeDeformation(0.08F, 0.08F, 0.03F)),
                    PartPose.offsetAndRotation(0.0F, 3.5F, 0.0F, 0.0F, 0.42F * out, 0.0F));
            leg.addOrReplaceChild(side + "toe_back", CubeListBuilder.create().mirror(left)
                            .texOffs(61, 22).addBox(-0.25F, 0.0F, -0.95F, 0.5F, 0.5F, 1.0F, new CubeDeformation(0.08F, 0.08F, 0.03F)),
                    PartPose.offsetAndRotation(0.0F, 3.45F, 0.1F, 0.0F, -3.1416F * out, 0.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void prepareMobModel(GuineaFowlEntity guinea, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partialTick = partialTick;
    }

    @Override
    public void setupAnim(GuineaFowlEntity guinea, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);

        // Quick little steps, the body bobbing with them.
        float step = limbSwing * 0.9F;
        rightLeg.xRot = Mth.cos(step) * 1.2F * limbSwingAmount;
        leftLeg.xRot = Mth.cos(step + Mth.PI) * 1.2F * limbSwingAmount;
        float bob = Math.abs(Mth.sin(step)) * 0.4F * limbSwingAmount;
        body.y -= bob;

        // Wings: folded, or flapping in the air.
        wings.flap(Mth.lerp(partialTick, guinea.oFlapSpeed, guinea.flapSpeed), Mth.lerp(partialTick, guinea.oFlap, guinea.flap));
        wings.move(0.0F, -bob, 0.0F);

        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.5F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        if (guinea.isBaby()) {
            head.xScale = head.yScale = head.zScale = 1.25F;
        }

        // Roosting: sunk down on its tucked-in legs, head drawn into its shoulders.
        boolean roosting = guinea.isRoosting() && !guinea.isBaby();
        rightLeg.visible = !roosting;
        leftLeg.visible = !roosting;
        if (roosting) {
            body.y += ROOST_DROP;
            wings.move(0.0F, ROOST_DROP, 0.0F);
            head.y += ROOST_DROP + 1.0F;
            head.z += 0.5F;
        }

        // The alarm: stretched up tall, wings half out, the head jerking about at whatever it's seen.
        float alarm = guinea.alarmAmount(partialTick);
        if (alarm > 0.0F) {
            float pose = Math.min(1.0F, alarm * 3.0F);
            head.y -= pose * 1.5F;
            head.xRot = Mth.lerp(pose, head.xRot, -0.35F);
            head.yRot += pose * 0.45F * Mth.sin(guinea.tickCount * 1.7F);
            wings.hold(pose * 0.55F, pose * 0.5F);
            body.xRot = -pose * 0.15F;
        }
        // A peck: the head bobs down to the ground.
        float peck = guinea.peckAmount(partialTick);
        if (peck > 0.0F) {
            head.xRot = Mth.lerp(peck, head.xRot, 1.4F);
            head.z -= peck * 1.0F;
            head.y += peck * 1.0F;
        }
    }
}
