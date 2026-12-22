package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.cleanup.DungBeetleEntity;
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
 * A dung beetle: a shiny round shell in two halves, a shovel of a head with rays round it, and six legs with combs down them; the rainbow
 * scarab has a horn. It pushes its ball standing on its front legs with its hind ones up on the ball. Texture 64x64.
 */
public class DungBeetleModel extends HierarchicalModel<DungBeetleEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("dung_beetle"), "main");

    private static final String[] PAIRS = {"leg_front", "leg_mid", "leg_hind"};

    /** How far it tips over to push its ball, and where its front feet stand, which it tips over on. */
    private static final float TIPPED = 0.62F;
    private static final float FEET_Y = 24.0F;
    private static final float FEET_Z = -4.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart horn;
    private final ModelPart rightCase;
    private final ModelPart leftCase;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart[] right = new ModelPart[PAIRS.length];
    private final ModelPart[] left = new ModelPart[PAIRS.length];

    public DungBeetleModel(ModelPart root) {
        super(RenderType::entityCutoutNoCull);
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.horn = head.getChild("horn");
        this.rightCase = body.getChild("right_case");
        this.leftCase = body.getChild("left_case");
        this.rightWing = body.getChild("right_fly_wing");
        this.leftWing = body.getChild("left_fly_wing");
        for (int i = 0; i < PAIRS.length; i++) {
            right[i] = root.getChild("right_" + PAIRS[i]);
            left[i] = root.getChild("left_" + PAIRS[i]);
        }
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.5F, -0.05F, -2.8F, 7.0F, 2.0F, 9.0F, new CubeDeformation(-0.2F, -0.25F, -0.2F))
                        .texOffs(0, 11).addBox(-4.0F, -2.6F, -3.6F, 8.0F, 4.0F, 4.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F))
                        .texOffs(40, 11).addBox(-3.0F, -3.05F, -3.4F, 6.0F, 1.0F, 4.0F, new CubeDeformation(0.0F, -0.05F, -0.4F))
                        .texOffs(44, 19).addBox(-3.0F, -1.7F, 5.75F, 6.0F, 3.0F, 1.0F, new CubeDeformation(-0.4F, -0.2F, -0.05F)),
                PartPose.offset(0.0F, 19.4F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(28, 19).addBox(-2.5F, -0.75F, -2.3F, 5.0F, 2.0F, 3.0F, new CubeDeformation(-0.3F, -0.05F, -0.3F))
                        .texOffs(60, 8).addBox(-2.7F, -0.4F, -0.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.25F, -0.05F, 0.0F))
                        .texOffs(60, 11).addBox(1.7F, -0.4F, -0.9F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.25F, -0.05F, 0.0F)),
                PartPose.offsetAndRotation(0.0F, 0.4F, -3.4F, 0.15F, 0.0F, 0.0F));
        head.addOrReplaceChild("ray_0", CubeListBuilder.create()
                        .texOffs(54, 8).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F)),
                PartPose.offsetAndRotation(-1.5F, 0.9F, -1.9F, 0.0F, 0.55F, 0.0F));
        head.addOrReplaceChild("ray_1", CubeListBuilder.create()
                        .texOffs(58, 19).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F)),
                PartPose.offsetAndRotation(-0.8F, 0.9F, -1.9F, 0.0F, 0.22F, 0.0F));
        head.addOrReplaceChild("ray_2", CubeListBuilder.create()
                        .texOffs(36, 24).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F)),
                PartPose.offset(0.0F, 0.9F, -1.9F));
        head.addOrReplaceChild("ray_3", CubeListBuilder.create()
                        .texOffs(42, 24).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F)),
                PartPose.offsetAndRotation(0.8F, 0.9F, -1.9F, 0.0F, -0.22F, 0.0F));
        head.addOrReplaceChild("ray_4", CubeListBuilder.create()
                        .texOffs(48, 24).addBox(-0.5F, -0.5F, -1.65F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.25F, -0.15F)),
                PartPose.offsetAndRotation(1.5F, 0.9F, -1.9F, 0.0F, -0.55F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "feeler", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 24).addBox(-0.5F, -0.5F, -1.7F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.35F, -0.35F, -0.1F))
                            .texOffs(60, 13).addBox(-0.5F, -0.5F, -2.4F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.05F, -0.2F, 0.0F)),
                    PartPose.offsetAndRotation(1.7F * out, 0.4F, -1.0F, 0.1F, -0.8F * out, 0.0F));
        }
        PartDefinition horn = head.addOrReplaceChild("horn", CubeListBuilder.create()
                        .texOffs(54, 4).addBox(-0.5F, -2.8F, -0.5F, 1.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(0.0F, -0.4F, -0.8F, -0.35F, 0.0F, 0.0F));
        horn.addOrReplaceChild("horn_2", CubeListBuilder.create()
                        .texOffs(58, 4).addBox(-0.5F, -2.5F, -0.5F, 1.0F, 3.0F, 1.0F, new CubeDeformation(-0.2F, -0.3F, -0.2F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 0.0F, -0.6F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            body.addOrReplaceChild(side + "case", CubeListBuilder.create().mirror(left)
                            .texOffs(32, 0).addBox(left ? -0.2F : -3.8F, -0.4F, -0.3F, 4.0F, 4.0F, 7.0F, new CubeDeformation(-0.2F, -0.2F, -0.3F))
                            .texOffs(24, 11).addBox(left ? 0.0225F : -3.0225F, -0.95F, 0.6F, 3.0F, 1.0F, 5.0F, new CubeDeformation(-0.0225F, -0.05F, 0.0F)),
                    PartPose.offset(0.0F, -2.6F, 0.2F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "fly_wing", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 19).addBox(left ? 0.0F : -9.0F, 0.0F, -1.0F, 9.0F, 0.0F, 5.0F),
                    PartPose.offset(1.6F * out, -2.4F, 1.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition legFront = parts.addOrReplaceChild(side + "leg_front", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 0).addBox(left ? -0.4F : -2.6F, -1.0F, -1.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.45F, -0.35F)),
                    PartPose.offsetAndRotation(2.8F * out, 20.6F, -2.6F, 0.0F, 0.75F * out, -0.42F * out));
            legFront.addOrReplaceChild(side + "leg_front_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 24).addBox(left ? -0.2F : -3.8F, -0.5F, -1.0F, 4.0F, 1.0F, 2.0F, new CubeDeformation(-0.2F, 0.0F, -0.4F))
                            .texOffs(58, 17).addBox(left ? 3.1F : -5.1F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                            .texOffs(60, 24).addBox(left ? 2.65F : -3.65F, -0.5F, -1.35F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.05F))
                            .texOffs(20, 28).addBox(left ? 1.25F : -2.25F, -0.5F, -1.3F, 1.0F, 1.0F, 1.0F, new CubeDeformation(-0.15F, -0.1F, -0.1F)),
                    PartPose.offsetAndRotation(2.6F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.04F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition legMid = parts.addOrReplaceChild(side + "leg_mid", CubeListBuilder.create().mirror(left)
                            .texOffs(0, 24).addBox(left ? -0.8F : -3.2F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.4F, -0.45F, -0.35F)),
                    PartPose.offsetAndRotation(3.0F * out, 20.6F, 0.6F, 0.0F, -0.15F * out, -0.42F * out));
            legMid.addOrReplaceChild(side + "leg_mid_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 17).addBox(left ? -0.1F : -3.9F, -0.5F, -0.5F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.1F, 0.0F, -0.05F))
                            .texOffs(8, 28).addBox(left ? 3.3F : -5.3F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                            .texOffs(0, 28).addBox(left ? 0.4F : -3.4F, -0.5F, 0.2F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.35F, -0.15F)),
                    PartPose.offsetAndRotation(2.8F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.04F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition legHind = parts.addOrReplaceChild(side + "leg_hind", CubeListBuilder.create().mirror(left)
                            .texOffs(12, 24).addBox(left ? -0.5F : -3.5F, -1.0F, -1.0F, 4.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.45F, -0.35F)),
                    PartPose.offsetAndRotation(2.8F * out, 20.6F, 3.2F, 0.0F, -0.75F * out, -0.46F * out));
            legHind.addOrReplaceChild(side + "leg_hind_shin", CubeListBuilder.create().mirror(left)
                            .texOffs(24, 17).addBox(left ? 0.0F : -5.0F, -0.5F, -0.5F, 5.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, 0.0F, -0.05F))
                            .texOffs(14, 28).addBox(left ? 4.5F : -6.5F, -0.5F, -0.5F, 2.0F, 1.0F, 1.0F, new CubeDeformation(-0.3F, -0.25F, -0.25F))
                            .texOffs(36, 17).addBox(left ? 0.0F : -5.0F, -0.5F, 0.2F, 5.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.35F, -0.15F)),
                    PartPose.offsetAndRotation(3.4F * out, 0.0F, 0.0F, 0.0F, 0.0F, 1.08F * out));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(DungBeetleEntity beetle, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        horn.visible = beetle.getKind().equals(DungBeetleEntity.RAINBOW_SCARAB);
        root.y = 1.2F;
        boolean flying = !beetle.onGround() && !beetle.isInWater() && !beetle.isPassenger();
        rightWing.visible = flying;
        leftWing.visible = flying;
        if (flying) {
            float buzz = Mth.sin(ageInTicks * 2.6F) * 0.55F;
            rightCase.yRot = -0.75F;
            leftCase.yRot = 0.75F;
            rightCase.zRot = 0.45F;
            leftCase.zRot = -0.45F;
            rightWing.zRot = 0.25F + buzz;
            leftWing.zRot = -0.25F - buzz;
            return;
        }
        float moving = Math.min(1.0F, limbSwingAmount * 8.0F);
        boolean pushing = beetle.getBall() > 0 && !beetle.isDigging();
        if (beetle.isDigging()) {
            moving = 1.0F;
        }
        for (int i = 0; i < PAIRS.length; i++) {
            // Three feet down, three feet up, by turns.
            float phase = ageInTicks * (beetle.isDigging() ? 0.9F : 0.7F) + (i % 2) * Mth.PI;
            right[i].yRot += Mth.sin(phase) * 0.32F * moving;
            left[i].yRot += Mth.sin(phase) * 0.32F * moving;
            right[i].zRot += Math.max(0.0F, Mth.cos(phase)) * 0.25F * moving;
            left[i].zRot += Math.max(0.0F, -Mth.cos(phase)) * 0.25F * moving;
        }
        head.xRot += Mth.sin(ageInTicks * 0.2F) * 0.05F;
        if (pushing) {
            // Head down, tail up, tipped over its front feet, and its hind legs walking up the ball.
            root.xRot = TIPPED;
            root.y += FEET_Y - FEET_Y * Mth.cos(TIPPED) + FEET_Z * Mth.sin(TIPPED);
            root.z = FEET_Z - FEET_Y * Mth.sin(TIPPED) - FEET_Z * Mth.cos(TIPPED);
            head.xRot -= 0.45F;
            right[2].yRot += 0.5F;
            left[2].yRot -= 0.5F;
            right[2].zRot -= 0.3F;
            left[2].zRot += 0.3F;
        } else if (beetle.isDigging()) {
            body.xRot = 0.22F;
            head.xRot += 0.25F + Mth.sin(ageInTicks * 0.8F) * 0.15F;
        }
    }
}
