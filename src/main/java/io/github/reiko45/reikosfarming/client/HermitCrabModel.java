package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reef.HermitCrabEntity;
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
 * A hermit crab: eyes on stalks, feelers that are never still, one claw bigger than the other, and whatever it's living in on its back: any
 * of four sea shells, a nautilus shell or a flower pot. It trundles along with its house rocking behind it, and draws in with a claw across the door
 * when it's frightened. Texture 128x128.
 */
public class HermitCrabModel extends HierarchicalModel<HermitCrabEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("hermit_crab"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.5F;

    /** Its shells, in the order of {@link HermitCrabEntity.Shell}. */
    private final ModelPart[] shells = new ModelPart[HermitCrabEntity.Shell.values().length];
    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart front;
    private final ModelPart rightEye;
    private final ModelPart leftEye;
    private final ModelPart rightFeeler;
    private final ModelPart leftFeeler;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontShin;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontShin;
    private final ModelPart rightHindLeg;
    private final ModelPart rightHindShin;
    private final ModelPart leftHindLeg;
    private final ModelPart leftHindShin;
    private final ModelPart bigClaw;
    private final ModelPart bigPincer;
    private final ModelPart bigThumb;
    private final ModelPart smallThumb;

    public HermitCrabModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.front = body.getChild("front");
        this.rightEye = front.getChild("right_eye");
        this.leftEye = front.getChild("left_eye");
        this.rightFeeler = front.getChild("right_feeler");
        this.leftFeeler = front.getChild("left_feeler");
        this.rightFrontLeg = front.getChild("right_front_leg");
        this.rightFrontShin = rightFrontLeg.getChild("right_front_shin");
        this.leftFrontLeg = front.getChild("left_front_leg");
        this.leftFrontShin = leftFrontLeg.getChild("left_front_shin");
        this.rightHindLeg = front.getChild("right_hind_leg");
        this.rightHindShin = rightHindLeg.getChild("right_hind_shin");
        this.leftHindLeg = front.getChild("left_hind_leg");
        this.leftHindShin = leftHindLeg.getChild("left_hind_shin");
        this.bigClaw = front.getChild("big_claw");
        this.bigPincer = bigClaw.getChild("big_pincer");
        this.bigThumb = bigPincer.getChild("big_thumb");
        this.smallThumb = front.getChild("small_claw").getChild("small_pincer").getChild("small_thumb");
        for (HermitCrabEntity.Shell shell : HermitCrabEntity.Shell.values()) {
            String name = shell.getSerializedName();
            shells[shell.ordinal()] = body.getChild(shell == HermitCrabEntity.Shell.FLOWER_POT ? name : name + "_shell");
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create(),
                PartPose.offset(0.0F, 20.6F, 0.0F));
        // What there is of it outside its shell.
        PartDefinition front = body.addOrReplaceChild("front", CubeListBuilder.create()
                        .texOffs(104, 37).addBox(-3.0F, -2.1F, -4.3F, 6.0F, 4.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(62, 68).addBox(-2.0F, -2.4F, -3.6F, 4.0F, 1.0F, 5.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, -0.2F, -1.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            front.addOrReplaceChild(side + "eye", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 0).addBox(-0.5F, -3.4F, -0.5F, 1.0F, 4.0F, 1.0F, new CubeDeformation(-0.1F, -0.4F, -0.1F))
                            .texOffs(120, 12).addBox(-1.0F, -4.6F, -1.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F)),
                    PartPose.offsetAndRotation(1.1F * out, -1.7F, -3.4F, 0.25F, -0.15F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            front.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 0).addBox(-0.5F, -7.7F, -0.5F, 1.0F, 8.0F, 1.0F, new CubeDeformation(-0.25F, -0.2F, -0.25F)),
                    PartPose.offsetAndRotation(0.5F * out, -1.2F, -3.8F, -0.75F, -0.55F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            front.addOrReplaceChild(side + "feeler_short", CubeListBuilder.create().mirror(left)
                            .texOffs(124, 5).addBox(-0.5F, -2.65F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.25F)),
                    PartPose.offsetAndRotation(1.6F * out, -0.6F, -3.9F, 0.4F, -0.3F * out, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = front.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(10, 75).addBox(left ? -0.7F : -4.3F, -0.95F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(2.2F * out, 0.4F, -1.6F, 0.0F, 0.45F * out, -0.55F * out));
            frontLeg.addOrReplaceChild(side + "front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(38, 75).addBox(left ? -0.3F : -3.7F, -0.95F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.45F, -0.45F))
                            .texOffs(120, 9).addBox(left ? 2.8F : -4.8F, -0.45F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(3.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = front.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 75).addBox(left ? -0.7F : -4.3F, -0.95F, -1.0F, 5.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F)),
                    PartPose.offsetAndRotation(2.2F * out, 0.4F, 0.0F, 0.0F, -0.05F * out, -0.55F * out));
            hindLeg.addOrReplaceChild(side + "hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 75).addBox(left ? -0.3F : -3.7F, -0.95F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.45F, -0.45F))
                            .texOffs(32, 18).addBox(left ? 2.8F : -4.8F, -0.45F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.15F, -0.15F)),
                    PartPose.offsetAndRotation(3.7F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.35F * out));
        }
        // One claw is bigger than the other: it shuts the door with it.
        PartDefinition bigClaw = front.addOrReplaceChild("big_claw", CubeListBuilder.create()
                        .texOffs(116, 68).addBox(-1.0F, -1.0F, -2.6F, 2.0F, 2.0F, 3.0F),
                PartPose.offsetAndRotation(-2.4F, 0.6F, -3.0F, 0.1F, 0.35F, 0.0F));
        PartDefinition bigPincer = bigClaw.addOrReplaceChild("big_pincer", CubeListBuilder.create()
                        .texOffs(104, 49).addBox(-2.0F, -2.0F, -4.3F, 4.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.3F))
                        .texOffs(108, 12).addBox(-1.5F, -1.85F, -6.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.15F, -0.1F)),
                PartPose.offsetAndRotation(-0.2F, 0.0F, -2.4F, 0.1F, -0.5F, 0.0F));
        bigPincer.addOrReplaceChild("big_thumb", CubeListBuilder.create()
                        .texOffs(92, 68).addBox(-1.5F, -0.65F, -2.65F, 3.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.35F, -0.05F)),
                PartPose.offsetAndRotation(0.0F, 0.6F, -3.8F, 0.12F, 0.0F, 0.0F));
        PartDefinition smallClaw = front.addOrReplaceChild("small_claw", CubeListBuilder.create()
                        .texOffs(0, 75).addBox(-1.0F, -1.0F, -2.5F, 2.0F, 2.0F, 3.0F, new CubeDeformation(-0.2F, -0.2F, -0.1F)),
                PartPose.offsetAndRotation(2.4F, 0.8F, -3.0F, 0.1F, -0.35F, 0.0F));
        PartDefinition smallPincer = smallClaw.addOrReplaceChild("small_pincer", CubeListBuilder.create()
                        .texOffs(34, 68).addBox(-1.5F, -1.5F, -3.2F, 3.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.4F))
                        .texOffs(62, 75).addBox(-1.0F, -1.0F, -5.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                PartPose.offsetAndRotation(0.1F, 0.0F, -2.2F, 0.1F, 0.5F, 0.0F));
        smallPincer.addOrReplaceChild("small_thumb", CubeListBuilder.create()
                        .texOffs(72, 75).addBox(-1.0F, -0.3F, -2.35F, 2.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.45F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -2.6F, 0.12F, 0.0F, 0.0F));
        // What it lives in: only one of these is ever drawn.
        body.addOrReplaceChild("turban_shell", CubeListBuilder.create()
                        .texOffs(72, 0).addBox(-4.5F, -5.5F, -2.9F, 9.0F, 8.0F, 9.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F))
                        .texOffs(0, 49).addBox(-4.0F, -7.9F, -1.6F, 8.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(12, 59).addBox(-3.0F, -10.2F, -0.5F, 6.0F, 3.0F, 5.0F, new CubeDeformation(-0.4F, -0.4F, -0.1F))
                        .texOffs(104, 68).addBox(-1.5F, -11.5F, 0.5F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.0F, -0.1F, -0.1F))
                        .texOffs(70, 59).addBox(-4.0F, -2.4F, -3.9F, 8.0F, 5.0F, 2.0F, new CubeDeformation(-0.4F, -0.2F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 1.0F, -0.5F, 0.0F, 0.12F));
        body.addOrReplaceChild("whelk_shell", CubeListBuilder.create()
                        .texOffs(34, 20).addBox(-4.0F, -5.6F, -3.1F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(0, 37).addBox(-4.5F, -5.4F, -3.6F, 9.0F, 3.0F, 9.0F, new CubeDeformation(-0.1F, -0.4F, -0.4F))
                        .texOffs(30, 49).addBox(-3.5F, -8.1F, -2.0F, 7.0F, 3.0F, 6.0F, new CubeDeformation(-0.4F, -0.1F, -0.2F))
                        .texOffs(110, 59).addBox(-2.5F, -10.6F, -0.95F, 5.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.05F))
                        .texOffs(80, 68).addBox(-1.5F, -12.9F, -0.45F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, -0.3F, -0.25F))
                        .texOffs(92, 75).addBox(-1.0F, -14.3F, 0.05F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.3F, -0.1F, -0.35F))
                        .texOffs(54, 59).addBox(-2.0F, 1.5F, -2.5F, 4.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 0.6F, -1.15F, 0.0F, 0.0F));
        body.addOrReplaceChild("moon_shell", CubeListBuilder.create()
                        .texOffs(32, 0).addBox(-5.0F, -5.6F, -3.3F, 10.0F, 8.0F, 10.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                        .texOffs(72, 37).addBox(-4.0F, -7.0F, -2.3F, 8.0F, 2.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(90, 59).addBox(-2.5F, -8.25F, -0.9F, 5.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.35F, -0.3F))
                        .texOffs(34, 59).addBox(-4.0F, -3.4F, -4.2F, 8.0F, 6.0F, 2.0F, new CubeDeformation(-0.165F, -0.365F, -0.365F)),
                PartPose.offsetAndRotation(0.0F, -0.6F, 1.2F, -0.35F, 0.0F, 0.0F));
        body.addOrReplaceChild("conch_shell", CubeListBuilder.create()
                        .texOffs(0, 20).addBox(-4.5F, -5.0F, -3.0F, 9.0F, 9.0F, 8.0F, new CubeDeformation(-0.1F, 0.0F, -0.2F))
                        .texOffs(108, 0).addBox(-7.7F, -4.7F, -2.0F, 4.0F, 10.0F, 2.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F))
                        .texOffs(56, 49).addBox(-3.5F, -7.6F, -1.9F, 7.0F, 3.0F, 6.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                        .texOffs(0, 68).addBox(-2.5F, -9.9F, -0.9F, 5.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                        .texOffs(82, 75).addBox(-1.5F, -11.4F, 0.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F))
                        .texOffs(100, 75).addBox(-5.0F, -5.9F, -0.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(100, 75).addBox(3.0F, -5.9F, -0.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(100, 75).addBox(-1.0F, -5.9F, 3.6F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F))
                        .texOffs(100, 75).addBox(-4.2F, -5.9F, 3.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.165F, 0.035F, -0.165F))
                        .texOffs(100, 75).addBox(2.2F, -5.9F, 3.0F, 2.0F, 2.0F, 2.0F, new CubeDeformation(-0.165F, 0.035F, -0.165F))
                        .texOffs(18, 68).addBox(-2.0F, 3.6F, -1.9F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, 0.8F, -0.95F, 0.0F, 0.0F));
        body.addOrReplaceChild("nautilus_shell", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -5.9F, -4.6F, 6.0F, 10.0F, 10.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F))
                        .texOffs(98, 20).addBox(-3.5F, -4.3F, -3.7F, 7.0F, 7.0F, 8.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                        .texOffs(82, 49).addBox(-2.0F, -7.0F, -3.2F, 4.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.2F))
                        .texOffs(0, 59).addBox(-2.0F, -4.3F, 4.7F, 4.0F, 7.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.3F))
                        .texOffs(48, 68).addBox(-2.5F, -1.4F, -5.8F, 5.0F, 5.0F, 2.0F, new CubeDeformation(-0.1F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, -3.4F, 2.6F));
        body.addOrReplaceChild("flower_pot", CubeListBuilder.create()
                        .texOffs(66, 20).addBox(-4.0F, -7.3F, -3.8F, 8.0F, 8.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(36, 37).addBox(-4.5F, -0.3F, -4.3F, 9.0F, 3.0F, 9.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, -1.0F, 0.6F, -1.25F, 0.0F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(HermitCrabEntity crab, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale and visibility alone.
        ModelPart shell = shells[0];
        for (HermitCrabEntity.Shell one : HermitCrabEntity.Shell.values()) {
            boolean worn = one == crab.getShell();
            shells[one.ordinal()].visible = worn;
            if (worn) {
                shell = shells[one.ordinal()];
            }
        }
        float age = ageInTicks + crab.getId() * 11.0F;
        float hidden = crab.getHidden(ageInTicks - crab.tickCount);
        float moving = Math.min(1.0F, limbSwingAmount * 3.0F);
        float step = limbSwing * 2.4F;
        // Each leg's half a step off the one in front of it and the one across from it.
        step(rightFrontLeg, rightFrontShin, step, moving, 1.0F);
        step(leftHindLeg, leftHindShin, step + 0.4F, moving, -1.0F);
        step(leftFrontLeg, leftFrontShin, step + Mth.PI, moving, -1.0F);
        step(rightHindLeg, rightHindShin, step + Mth.PI + 0.4F, moving, 1.0F);
        shell.zRot += Mth.sin(step * 0.5F) * 0.07F * moving;
        shell.xRot += Mth.sin(step) * 0.03F * moving;

        rightEye.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        leftEye.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        rightEye.xRot += Mth.sin(age * 0.05F) * 0.14F;
        leftEye.xRot += Mth.sin(age * 0.05F + 1.4F) * 0.14F;
        rightFeeler.xRot += Mth.sin(age * 0.23F) * 0.25F;
        leftFeeler.xRot += Mth.sin(age * 0.19F + 2.0F) * 0.25F;
        float nip = Math.max(0.0F, Mth.sin(age * 0.06F) - 0.7F) * 2.2F;
        bigThumb.xRot += nip * 0.5F;
        smallThumb.xRot += Math.max(0.0F, Mth.sin(age * 0.09F + 2.0F) - 0.6F) * 1.4F;
        bigClaw.xRot -= nip * 0.25F;

        // In it goes, and the big claw's drawn across after it.
        float out = 1.0F - hidden;
        float size = 1.0F - 0.42F * hidden;
        front.xScale = size;
        front.yScale = size;
        front.zScale = size;
        front.z += 2.6F * hidden;
        body.y += 1.7F * hidden;
        for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
            leg.visible = hidden < 0.6F;
        }
        rightFeeler.visible = hidden < 0.6F;
        leftFeeler.visible = hidden < 0.6F;
        bigClaw.yRot *= out;
        bigPincer.yRot = Mth.lerp(hidden, bigPincer.yRot, -1.35F);
        bigClaw.x += 1.2F * hidden;
    }

    /** One leg's step: forward and up, then back along the ground. {@code side} is 1 on its right and -1 on its left. */
    private static void step(ModelPart leg, ModelPart shin, float at, float moving, float side) {
        leg.yRot -= Mth.sin(at) * 0.45F * moving * side;
        float lift = Math.max(0.0F, Mth.cos(at)) * moving * side;
        leg.zRot += lift * 0.4F;
        shin.zRot -= lift * 0.2F;
    }
}
