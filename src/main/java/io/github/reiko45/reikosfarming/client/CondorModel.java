package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.highland.CondorEntity;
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
 * A condor: a bare wrinkled head on a bare neck, a collar of white down, and wings like barn doors with six feathers spread like fingers at
 * each tip. It hangs on them for minutes on end with hardly a beat, leaning into its turns; tears at a carcass with one foot on it; and first
 * thing in the morning stands with its back to the sun and its wings held out to warm. Texture 128x128.
 */
public class CondorModel extends ShoreBirdModel<CondorEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("condor"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.72F;

    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart comb;
    private final ModelPart wattle;
    private final ModelPart tail;

    public CondorModel(ModelPart root) {
        super(root);
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.comb = head.getChild("comb");
        this.wattle = head.getChild("wattle");
        this.tail = body.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(42, 0).addBox(-5.5F, -5.2F, -8.2F, 11.0F, 10.0F, 16.0F, new CubeDeformation(-0.3F, 0.0F, -0.2F))
                        .texOffs(66, 27).addBox(-4.5F, -6.2F, -7.0F, 9.0F, 2.0F, 13.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(22, 58).addBox(-4.5F, -4.0F, -9.4F, 9.0F, 8.0F, 2.0F, new CubeDeformation(-0.3F, -0.2F, 0.0F))
                        .texOffs(44, 58).addBox(-4.0F, -4.3F, 7.0F, 8.0F, 7.0F, 3.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 12.0F, 1.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(110, 27).addBox(-2.0F, -9.4F, -2.1F, 4.0F, 10.0F, 4.0F, new CubeDeformation(-0.2F, 0.0F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -3.4F, -7.8F, 0.83F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 58).addBox(-2.5F, -3.5F, -4.1F, 5.0F, 5.0F, 6.0F, new CubeDeformation(-0.4F, -0.3F, -0.1F))
                        .texOffs(114, 14).addBox(-1.5F, -2.15F, -7.2F, 3.0F, 3.0F, 4.0F, new CubeDeformation(0.0F, -0.15F, -0.4F))
                        .texOffs(78, 69).addBox(-1.5F, -2.5F, -9.0F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.35F, -0.2F, -0.4F))
                        .texOffs(114, 69).addBox(-1.0F, -1.45F, -9.5F, 2.0F, 3.0F, 2.0F, new CubeDeformation(-0.2F, -0.05F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -8.8F, -0.4F, -0.25F, 0.0F, 0.0F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(114, 21).addBox(-1.0F, -0.25F, -3.6F, 2.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.05F, 0.0F)),
                PartPose.offset(0.0F, 0.4F, -3.8F));
        // Only a grown cock has a comb and wattles.
        head.addOrReplaceChild("comb", CubeListBuilder.create()
                        .texOffs(66, 58).addBox(-1.0F, -1.8F, -3.9F, 2.0F, 3.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, 0.0F))
                        .texOffs(114, 58).addBox(-1.0F, -2.8F, -3.5F, 2.0F, 2.0F, 5.0F, new CubeDeformation(-0.35F, -0.3F, -0.3F)),
                PartPose.offset(0.0F, -3.0F, -3.4F));
        head.addOrReplaceChild("wattle", CubeListBuilder.create()
                        .texOffs(118, 0).addBox(-1.0F, -0.7F, -1.1F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F, -0.3F, -0.1F)),
                PartPose.offsetAndRotation(0.0F, 1.0F, -2.6F, 0.1F, 0.0F, 0.0F));
        // The collar of white down round the foot of its bare neck.
        neck.addOrReplaceChild("ruff", CubeListBuilder.create()
                        .texOffs(94, 44).addBox(-4.0F, -3.4F, -3.3F, 8.0F, 4.0F, 7.0F, new CubeDeformation(0.0F, 0.0F, -0.3F))
                        .texOffs(84, 58).addBox(-5.0F, -2.8F, -2.0F, 10.0F, 4.0F, 5.0F, new CubeDeformation(-0.2F, -0.4F, 0.0F))
                        .texOffs(16, 69).addBox(-3.5F, -4.5F, -2.2F, 7.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.25F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "folded_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 0).addBox(left ? -0.9F : -2.1F, -0.9F, -1.7F, 3.0F, 9.0F, 18.0F, new CubeDeformation(-0.2F, -0.1F, -0.3F))
                            .texOffs(96, 0).addBox(left ? -0.55F : -1.45F, 0.4F, 13.7F, 2.0F, 5.0F, 9.0F, new CubeDeformation(-0.15F, 0.0F, -0.3F)),
                    PartPose.offsetAndRotation(5.0F * out, -4.0F, -6.0F, -0.04F, -0.03F * out, -0.06F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition wing = body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 27).addBox(left ? -0.9F : -17.1F, -1.0F, -2.5F, 18.0F, 2.0F, 15.0F, new CubeDeformation(-0.3F, -0.3F, -0.1F))
                            .texOffs(40, 69).addBox(left ? -0.7F : -15.3F, -1.5F, -2.7F, 16.0F, 3.0F, 3.0F, new CubeDeformation(-0.3F, -0.4F, 0.0F)),
                    PartPose.offset(4.2F * out, -4.2F, -6.2F));
            PartDefinition tip = wing.addOrReplaceChild(side + "tip", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 44).addBox(left ? -0.6F : -12.4F, -0.5F, -2.2F, 13.0F, 1.0F, 13.0F, new CubeDeformation(-0.4F, 0.0F, 0.0F)),
                    PartPose.offset(16.6F * out, 0.0F, 0.0F));
            // Six long feathers at each wing tip, spread like fingers.
            tip.addOrReplaceChild(side + "finger_0", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 77).addBox(left ? -0.58F : -9.42F, -0.5F, -0.9F, 10.0F, 1.0F, 2.0F, new CubeDeformation(-0.18F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, -1.2F, 0.0F, 0.16F * out, -0.1F * out));
            tip.addOrReplaceChild(side + "finger_1", CubeListBuilder.create().mirror(left)
                            .texOffs(94, 55).addBox(left ? -0.53F : -10.47F, -0.5F, -0.9F, 11.0F, 1.0F, 2.0F, new CubeDeformation(-0.13F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, 0.95F, 0.0F, -0.01F * out, -0.1F * out));
            tip.addOrReplaceChild(side + "finger_2", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 77).addBox(left ? -0.42F : -10.58F, -0.5F, -0.9F, 11.0F, 1.0F, 2.0F, new CubeDeformation(-0.02F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, 3.1F, 0.0F, -0.18F * out, -0.1F * out));
            tip.addOrReplaceChild(side + "finger_3", CubeListBuilder.create().mirror(left)
                            .texOffs(50, 77).addBox(left ? -0.47F : -9.53F, -0.5F, -0.9F, 10.0F, 1.0F, 2.0F, new CubeDeformation(-0.07F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, 5.25F, 0.0F, -0.35F * out, -0.1F * out));
            tip.addOrReplaceChild(side + "finger_4", CubeListBuilder.create().mirror(left)
                            .texOffs(74, 77).addBox(left ? -0.52F : -8.48F, -0.5F, -0.9F, 9.0F, 1.0F, 2.0F, new CubeDeformation(-0.12F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, 7.4F, 0.0F, -0.52F * out, -0.1F * out));
            tip.addOrReplaceChild(side + "finger_5", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 77).addBox(left ? -0.57F : -7.43F, -0.5F, -0.9F, 8.0F, 1.0F, 2.0F, new CubeDeformation(-0.1F, -0.13F, 0.07F)),
                    PartPose.offsetAndRotation(11.6F * out, 0.0F, 9.55F, 0.0F, -0.69F * out, -0.1F * out));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(52, 44).addBox(-4.5F, -1.0F, -1.3F, 9.0F, 2.0F, 12.0F, new CubeDeformation(-0.1F, -0.3F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 9.0F, 0.1F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(96, 14).addBox(-2.0F, -2.9F, -2.4F, 4.0F, 7.0F, 5.0F, new CubeDeformation(-0.1F, -0.3F, -0.2F))
                            .texOffs(118, 6).addBox(-1.0F, 3.2F, -0.95F, 2.0F, 4.0F, 2.0F, new CubeDeformation(-0.05F, -0.2F, -0.05F))
                            .texOffs(0, 69).addBox(-1.0F, 6.0F, -4.6F, 2.0F, 2.0F, 6.0F, new CubeDeformation(-0.4F, -0.4F, -0.2F))
                            .texOffs(90, 69).addBox(left ? 0.45F : -2.45F, 6.05F, -3.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.45F, -0.45F, -0.1F))
                            .texOffs(102, 69).addBox(left ? -2.45F : 0.45F, 6.05F, -3.5F, 2.0F, 2.0F, 4.0F, new CubeDeformation(-0.45F, -0.45F, -0.1F))
                            .texOffs(118, 12).addBox(-0.5F, 6.6F, -5.2F, 1.0F, 1.0F, 1.0F)
                            .texOffs(122, 12).addBox(left ? 0.95F : -1.95F, 6.65F, -4.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F))
                            .texOffs(66, 42).addBox(left ? -1.95F : 0.95F, 6.65F, -4.2F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.05F, 0.0F)),
                    PartPose.offset(2.7F * out, 16.4F, 2.6F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected float stride() {
        return 1.0F;
    }

    @Override
    public void setupAnim(CondorEntity condor, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(condor, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        // resetPose leaves scale and visibility alone.
        boolean grand = condor.isMale() && !condor.isBrown() && !condor.isBaby();
        comb.visible = grand;
        wattle.visible = grand;
        float headScale = condor.isBaby() ? 1.35F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
    }

    @Override
    protected void fly(CondorEntity condor, float spread, float age, float pitch) {
        body.xRot = Mth.lerp(spread, body.xRot, pitch * 0.5F);
        neck.xRot = Mth.lerp(spread, neck.xRot, 1.18F);
        neck.y += 2.0F * spread;
        head.xRot = Mth.lerp(spread, head.xRot, -1.0F - pitch * 0.4F);
        head.yRot = Mth.sin(age * 0.031F) * 0.4F * spread;
        tail.xRot = Mth.lerp(spread, tail.xRot, 0.02F);
        tail.xScale = 1.0F + 0.4F * spread;
        trail(spread, 1.42F);
        rightLeg.y -= 2.2F * spread;
        leftLeg.y -= 2.2F * spread;
        rightLeg.z += 4.0F * spread;
        leftLeg.z += 4.0F * spread;
        // It beats them only to climb, and leans into its turns.
        float climbing = Mth.clamp((float) (condor.getY() - condor.yo) * 9.0F, 0.0F, 1.0F);
        float beat = Mth.sin(age * 0.3F) * climbing;
        float tip = Mth.sin(age * 0.3F - 0.9F) * climbing;
        float wobble = Mth.sin(age * 0.09F) * 0.03F;
        wings(spread, 0.14F + wobble + beat * 0.5F, 0.06F + wobble + tip * 0.4F);
        body.zRot = -Mth.clamp(Mth.degreesDifference(condor.yRotO, condor.getYRot()) * 0.11F, -0.5F, 0.5F) * spread;
        body.y -= beat * 1.2F * spread;
    }

    @Override
    protected void stand(CondorEntity condor, float step, float moving, float age, float yaw, float pitch) {
        tail.xScale = 1.0F;
        body.zRot = Mth.sin(step) * 0.09F * moving;
        neck.zRot = -body.zRot;
        neck.yRot = yaw * 0.4F;
        head.yRot = yaw * 0.5F;
        head.xRot += pitch * 0.6F;
        switch (condor.getAction()) {
            case EATING -> tear(into(condor, 8.0F), age);
            case SUNNING -> sun(into(condor, 24.0F), age);
            default -> {
            }
        }
    }

    /** Bent down with its bill in it, hauling back with its whole weight. */
    private void tear(float down, float age) {
        float haul = Math.max(0.0F, Mth.sin(age * 0.24F));
        body.xRot += (0.62F - haul * 0.16F) * down;
        body.y += 0.8F * down;
        neck.xRot += (0.75F - haul * 0.35F) * down;
        neck.yRot = Mth.sin(age * 0.05F) * 0.25F * down;
        head.xRot += (0.35F - haul * 0.5F) * down;
        head.zRot = Mth.sin(age * 0.48F) * 0.2F * haul * down;
        jaw.xRot += 0.22F * (1.0F - haul) * down;
        leftLeg.xRot -= 0.45F * down;
    }

    /** Upright, with its wings held out and hanging a little. */
    private void sun(float open, float age) {
        show(true);
        body.xRot -= 0.12F * open;
        neck.xRot -= 0.1F * open;
        wings(open, -0.06F + Mth.sin(age * 0.05F) * 0.02F, -0.16F);
        rightWing.yRot = 0.1F * open;
        leftWing.yRot = -0.1F * open;
        head.yRot += Mth.sin(age * 0.025F) * 0.5F * open;
    }

    @Override
    public void translateToMouth(CondorEntity condor, PoseStack pose) {
        through(pose, neck, head);
        pose.translate(0.0F, 0.6F / 16.0F, -8.0F / 16.0F);
    }
}
