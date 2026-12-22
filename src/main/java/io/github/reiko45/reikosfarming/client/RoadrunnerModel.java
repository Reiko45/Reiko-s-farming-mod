package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.FLAT_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.RoadrunnerEntity;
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
 * A roadrunner: long legs, a long white-tipped tail it carries cocked up, a shaggy crest, and a streak of blue and orange behind each
 * eye. It runs with its neck stretched out and its tail streaming.
 */
public class RoadrunnerModel extends HierarchicalModel<RoadrunnerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("roadrunner"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.62F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart rightWing;
    private final ModelPart leftWing;
    private final ModelPart tail;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart crest;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public RoadrunnerModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.rightWing = body.getChild("right_wing");
        this.leftWing = body.getChild("left_wing");
        this.tail = body.getChild("tail");
        this.neck = root.getChild("neck");
        this.head = neck.getChild("head");
        this.crest = head.getChild("crest");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 11.0F)
                        .texOffs(48, 21).addBox(-2.5F, -2.6F, -7.0F, 5.0F, 5.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, 13.0F, 0.0F, -0.12F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            body.addOrReplaceChild(side + "wing", CubeListBuilder.create().mirror(left)
                            .texOffs(34, 0).addBox(left ? -0.2F : -0.8F, 0.0F, 0.0F, 1.0F, 5.0F, 9.0F),
                    PartPose.offsetAndRotation(3.0F * out, -2.6F, -3.5F, 0.0F, 0.0F, -0.04F * out));
        }
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-2.0F, -0.5F, 0.0F, 4.0F, 1.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, -2.0F, 5.5F, 0.42F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(0, 17).addBox(-2.5F, -0.5F, 0.0F, 5.0F, 1.0F, 9.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 7.5F, 0.08F, 0.0F, 0.0F));
        PartDefinition neck = parts.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(34, 14).addBox(-1.5F, -7.0F, -1.5F, 3.0F, 9.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 11.5F, -5.5F, 0.35F, 0.0F, 0.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(24, 27).addBox(-2.0F, -3.0F, -3.0F, 4.0F, 4.0F, 5.0F)
                        .texOffs(48, 14).addBox(-0.5F, -1.2F, -9.0F, 1.0F, 1.0F, 6.0F)
                        .texOffs(26, 36).addBox(-0.5F, -0.2F, -9.0F, 1.0F, 1.0F, 1.0F)
                        .texOffs(52, 35).addBox(-0.5F, -0.2F, -7.5F, 1.0F, 1.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -7.0F, 0.0F, -0.35F, 0.0F, 0.0F));
        PartDefinition crest = head.addOrReplaceChild("crest", CubeListBuilder.create()
                        .texOffs(42, 28).addBox(-1.0F, -1.5F, 0.0F, 2.0F, 2.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, -2.6F, -1.5F, 0.45F, 0.0F, 0.0F));
        crest.addOrReplaceChild("crest_tip", CubeListBuilder.create()
                        .texOffs(18, 36).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 3.0F),
                PartPose.offsetAndRotation(0.0F, -0.8F, 4.4F, 0.3F, 0.0F, 0.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "leg", CubeListBuilder.create().mirror(left)
                            .texOffs(42, 35).addBox(-1.0F, -1.0F, -1.0F, 2.0F, 4.0F, 3.0F)
                            .texOffs(56, 28).addBox(-0.5F, 3.0F, 0.0F, 1.0F, 6.0F, 1.0F)
                            .texOffs(0, 36).addBox(-1.5F, 8.4F, -2.6F, 3.0F, 0.0F, 6.0F, FLAT_FACE),
                    PartPose.offset(1.6F * out, 15.5F, 0.5F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    /** Moves {@code pose} to the tip of its beak. */
    void translateToBeak(PoseStack pose) {
        root.translateAndRotate(pose);
        neck.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, -0.2F / 16.0F, -7.5F / 16.0F);
    }

    @Override
    public void setupAnim(RoadrunnerEntity bird, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        float amount = Math.min(1.0F, limbSwingAmount);
        rightLeg.xRot = Mth.cos(limbSwing * 1.1F) * 1.15F * amount;
        leftLeg.xRot = Mth.cos(limbSwing * 1.1F + Mth.PI) * 1.15F * amount;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
        if (bird.isRacing()) {
            // Flat out: neck stretched, crest down, tail straight behind.
            body.xRot = 0.05F;
            neck.xRot += 0.75F;
            neck.y += 0.8F;
            head.xRot -= 0.75F;
            crest.xRot -= 0.4F;
            tail.xRot = 0.05F + Mth.cos(limbSwing * 1.1F) * 0.05F;
            rightWing.zRot += 0.3F;
            leftWing.zRot -= 0.3F;
        } else {
            // It lets its tail sink, jerks it up again, and lifts its crest at whatever's new.
            float beat = ageInTicks % 90.0F;
            tail.xRot += beat < 6.0F ? 0.55F * ModelPoses.ease(beat, 6.0F) : 0.55F * (1.0F - ModelPoses.ease(beat - 6.0F, 60.0F));
            crest.xRot += Math.max(0.0F, Mth.sin(ageInTicks * 0.045F)) * 0.45F;
            neck.xRot += Mth.cos(limbSwing * 1.1F) * 0.12F * amount;
        }
        float flap = bird.getFlap(ageInTicks - bird.tickCount);
        if (flap > 0.0F) {
            float beat = 1.2F + Mth.sin(ageInTicks * 1.1F) * 0.4F;
            rightWing.zRot = beat * flap;
            leftWing.zRot = -beat * flap;
        }
    }
}
