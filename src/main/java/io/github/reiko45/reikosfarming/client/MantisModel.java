package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.gardenbug.MantisEntity;
import java.util.List;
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
 * A praying mantis: a long upright neck with a wide, three-cornered head that turns to look at you, spiny arms folded under its chin,
 * a long body under folded wings, and legs like stilts. It sways like a leaf in the wind; too close, and it spreads its arms and wings
 * wide. An orchid mantis's legs have lobes like petals. Texture 64x64.
 */
public class MantisModel extends HierarchicalModel<MantisEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("mantis"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.45F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightAntenna;
    private final ModelPart leftAntenna;
    private final ModelPart rightArm;
    private final ModelPart rightUpperArm;
    private final ModelPart rightClaw;
    private final ModelPart leftArm;
    private final ModelPart leftUpperArm;
    private final ModelPart leftClaw;
    private final List<ModelPart> petals;

    public MantisModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.rightAntenna = head.getChild("right_antenna");
        this.leftAntenna = head.getChild("left_antenna");
        this.rightArm = neck.getChild("right_arm");
        this.rightUpperArm = rightArm.getChild("right_upper_arm");
        this.rightClaw = rightUpperArm.getChild("right_claw");
        this.leftArm = neck.getChild("left_arm");
        this.leftUpperArm = leftArm.getChild("left_upper_arm");
        this.leftClaw = leftUpperArm.getChild("left_claw");
        this.petals = List.of(root.getChild("right_middle_leg").getChild("right_middle_petal"), root.getChild("left_middle_leg").getChild("left_middle_petal"),
                root.getChild("right_hind_leg").getChild("right_hind_petal"), root.getChild("left_hind_leg").getChild("left_hind_petal"));
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        // A long belly under folded wings.
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(24, 16).addBox(-2.0F, -1.9F, -1.7F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(0, 16).addBox(-2.5F, -1.6F, 2.6F, 5.0F, 4.0F, 7.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F))
                        .texOffs(0, 27).addBox(-2.0F, -1.1F, 9.1F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 14.6F, -2.0F, -0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 0).addBox(left ? -0.45F : -2.55F, -0.5F, -0.3F, 3.0F, 1.0F, 14.0F, new CubeDeformation(-0.25F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(0.1F * out, -1.9F, 0.4F, -0.03F, 0.05F * out, -0.1F * out));
        }
        // The long upright neck, with a wide three-cornered head on the end of it.
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-1.5F, -11.7F, -1.5F, 3.0F, 13.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(16, 27).addBox(-2.0F, -10.3F, -1.5F, 4.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 14.0F, -2.4F, 0.5F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(42, 27).addBox(-3.0F, -2.8F, -2.0F, 6.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.2F))
                        .texOffs(0, 34).addBox(-2.0F, -1.05F, -2.2F, 4.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, -0.3F))
                        .texOffs(54, 16).addBox(-1.0F, 0.5F, -1.8F, 2.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -11.2F, -0.2F, -0.62F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(30, 27).addBox(left ? -1.4F : -1.6F, -2.1F, -1.6F, 3.0F, 4.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F)),
                    PartPose.offsetAndRotation(3.1F * out, -2.0F, -0.7F, 0.0F, 0.0F, -0.3F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "antenna", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 16).addBox(-0.5F, -8.0F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(0.8F * out, -2.8F, -1.2F, 0.45F, -0.3F * out, 0.2F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Spiny arms, folded as if in prayer.
            PartDefinition arm = neck.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 16).addBox(-1.0F, -0.4F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.1F)),
                    PartPose.offsetAndRotation(1.7F * out, -8.0F, -1.0F, -0.62F, 0.0F, -0.42F * out));
            PartDefinition upperArm = arm.addOrReplaceChild(side + "upper_arm", CubeListBuilder.create().mirror(left)
                            .texOffs(46, 0).addBox(-1.0F, -0.7F, -1.6F, 2.0F, 9.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                            .texOffs(50, 12).addBox(-0.5F, 1.4F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(50, 12).addBox(-0.5F, 3.4F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                            .texOffs(50, 12).addBox(-0.5F, 5.4F, -2.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(0.0F, 5.3F, 0.0F, -2.25F, -0.1F * out, 0.55F * out));
            upperArm.addOrReplaceChild(side + "claw", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 0).addBox(-1.0F, -0.6F, -1.1F, 2.0F, 7.0F, 2.0F, new CubeDeformation(-0.45F, -0.4F, -0.4F))
                            .texOffs(46, 12).addBox(-0.5F, 5.55F, -0.6F, 1.0F, 2.0F, 1.0F, new CubeDeformation(-0.15F, -0.25F, -0.1F)),
                    PartPose.offsetAndRotation(0.0F, 7.7F, -0.6F, 2.7F, 0.0F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Four stilts of legs; an orchid mantis's are lobed like petals.
            PartDefinition middleLeg = parts.addOrReplaceChild(side + "middle_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 32).addBox(left ? -0.7F : -7.3F, -0.45F, -0.45F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(1.5F * out, 15.2F, -1.4F, 0.0F, 0.55F * out, -0.5F * out));
            middleLeg.addOrReplaceChild(side + "middle_petal", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 9).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 3.0F, 0.0F),
                    PartPose.offset(3.6F * out, 0.4F, 0.0F));
            middleLeg.addOrReplaceChild(side + "middle_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 25).addBox(left ? -0.65F : -12.35F, -0.5F, -0.5F, 13.0F, 1.0F, 1.0F, new CubeDeformation(-0.35F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(6.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.95F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 32).addBox(left ? -0.7F : -7.3F, -0.45F, -0.45F, 8.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.05F, -0.05F)),
                    PartPose.offsetAndRotation(1.5F * out, 15.2F, 0.8F, 0.0F, -0.7F * out, -0.5F * out));
            hindLeg.addOrReplaceChild(side + "hind_petal", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 9).addBox(-2.0F, 0.0F, 0.0F, 4.0F, 3.0F, 0.0F),
                    PartPose.offset(3.6F * out, 0.4F, 0.0F));
            hindLeg.addOrReplaceChild(side + "hind_foot", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 25).addBox(left ? -0.65F : -12.35F, -0.5F, -0.5F, 13.0F, 1.0F, 1.0F, new CubeDeformation(-0.35F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(6.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.95F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MantisEntity mantis, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        boolean orchid = mantis.getKind() == MantisEntity.ORCHID;
        for (ModelPart petal : petals) {
            petal.visible = orchid;
        }
        float feel = Mth.sin(ageInTicks * 0.11F + mantis.getId()) * 0.12F;
        rightAntenna.zRot += feel;
        leftAntenna.zRot += feel;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.9F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.6F;
        if (!mantis.isSettled()) {
            // Flying, badly: all arms and legs.
            float beat = Mth.sin(ageInTicks * 1.8F) * 0.5F;
            root.xRot = -0.3F;
            wing(rightWing, 1.0F, 0.5F, 1.2F, 0.4F + beat);
            wing(leftWing, -1.0F, 0.5F, 1.2F, 0.4F + beat);
            return;
        }
        body.zRot = Mth.sin(ageInTicks * 0.09F + mantis.getId()) * 0.05F;
        neck.zRot = Mth.sin(ageInTicks * 0.09F + mantis.getId()) * 0.1F;
        float rear = mantis.getRear(ageInTicks - mantis.tickCount);
        if (rear > 0.0F) {
            neck.xRot -= 0.45F * rear;
            head.xRot += 0.45F * rear;
            wing(rightWing, 1.0F, 0.98F * rear, 0.7F * rear, 0.0F);
            wing(leftWing, -1.0F, 0.98F * rear, 0.7F * rear, 0.0F);
            threaten(rightArm, rightUpperArm, rightClaw, 1.0F, rear);
            threaten(leftArm, leftUpperArm, leftClaw, -1.0F, rear);
        }
    }

    private static void wing(ModelPart wing, float side, float up, float out, float flap) {
        wing.xRot += up;
        wing.yRot -= out * side;
        wing.zRot += flap * side;
    }

    /** Arms spread wide, claws open. */
    private static void threaten(ModelPart arm, ModelPart upperArm, ModelPart claw, float side, float rear) {
        turn(arm, -0.35F, 1.45F * side, rear);
        turn(upperArm, -0.3F, 1.15F * side, rear);
        turn(claw, -0.2F, -1.25F * side, rear);
    }

    private static void turn(ModelPart part, float xRot, float zRot, float rear) {
        part.xRot = Mth.lerp(rear, part.xRot, xRot);
        part.yRot *= 1.0F - rear;
        part.zRot = Mth.lerp(rear, part.zRot, zRot);
    }
}
