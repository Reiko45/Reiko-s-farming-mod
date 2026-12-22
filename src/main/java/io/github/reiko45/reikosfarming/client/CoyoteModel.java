package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.predator.CoyoteEntity;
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
 * A coyote: lean and long in the leg, with a narrow muzzle, tall pointed ears, a pale bib and a brush of a tail tipped with
 * black, which it carries low even at a run. Stalking, it flattens itself to the ground; howling, it throws its head right back;
 * asleep, it curls up with its nose under its tail. Texture 64x64.
 */
public class CoyoteModel extends HierarchicalModel<CoyoteEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("coyote"), "main");

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart tail;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public CoyoteModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = root.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.tail = root.getChild("tail");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-2.5F, -2.5F, -6.0F, 5.0F, 5.0F, 13.0F)
                        // The mane over the shoulders and chest.
                        .texOffs(36, 16).addBox(-3.0F, -3.2F, -7.2F, 6.0F, 7.0F, 6.0F),
                PartPose.offset(0.0F, 13.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.5F, -3.0F, -4.0F, 5.0F, 5.0F, 4.0F)
                        .texOffs(0, 9).addBox(-1.0F, -0.4F, -8.0F, 2.0F, 2.0F, 4.0F),
                PartPose.offset(0.0F, 9.5F, -7.0F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                        .texOffs(20, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F)
                        .texOffs(20, 4).addBox(-1.0F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(-1.6F, -3.0F, -1.0F, 0.0F, 0.0F, -0.12F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().mirror()
                        .texOffs(20, 0).addBox(-1.0F, -2.0F, -0.5F, 2.0F, 2.0F, 1.0F)
                        .texOffs(20, 4).addBox(0.0F, -3.0F, -0.5F, 1.0F, 1.0F, 1.0F),
                PartPose.offsetAndRotation(1.6F, -3.0F, -1.0F, 0.0F, 0.0F, 0.12F));
        parts.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 36).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 10.0F),
                PartPose.offsetAndRotation(0.0F, 11.5F, 6.5F, -0.95F, 0.0F, 0.0F));
        parts.addOrReplaceChild("right_front_leg", leg(0, false), PartPose.offset(-1.5F, 15.0F, -4.5F));
        parts.addOrReplaceChild("left_front_leg", leg(0, true), PartPose.offset(1.5F, 15.0F, -4.5F));
        parts.addOrReplaceChild("right_hind_leg", leg(8, false), PartPose.offset(-1.5F, 15.0F, 5.5F));
        parts.addOrReplaceChild("left_hind_leg", leg(8, true), PartPose.offset(1.5F, 15.0F, 5.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static CubeListBuilder leg(int u, boolean mirror) {
        return CubeListBuilder.create().mirror(mirror).texOffs(u, 36).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 9.0F, 2.0F);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(CoyoteEntity coyote, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        if (coyote.isAsleep()) {
            // Curled round, its nose under its brush.
            body.y += 7.5F;
            head.setPos(1.0F, 20.8F, -5.5F);
            head.xRot = 0.25F;
            head.yRot = -1.3F;
            tail.y += 9.5F;
            tail.xRot = 0.0F;
            tail.yRot = 2.2F;
            for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
                leg.visible = false;
            }
            return;
        }
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg, rightFrontLeg, leftFrontLeg}) {
            leg.visible = true;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.9F;
        rightHindLeg.xRot = Mth.cos(stride) * 1.2F * amount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * 1.2F * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 1.2F * amount;
        leftFrontLeg.xRot = Mth.cos(stride) * 1.2F * amount;
        tail.xRot += 0.35F * amount;
        tail.yRot = Mth.sin(ageInTicks * 0.06F) * 0.08F + Mth.sin(stride * 0.5F) * 0.12F * amount;

        if (coyote.isStalking()) {
            // Down on its elbows, its legs drawn up under it, ears back, the tail held out flat behind.
            body.y += 3.2F;
            head.y += 4.6F;
            head.z -= 0.6F;
            rightEar.xRot = -0.5F;
            leftEar.xRot = -0.5F;
            crouch(rightFrontLeg, -0.3F);
            crouch(leftFrontLeg, -0.12F);
            crouch(rightHindLeg, 0.15F);
            crouch(leftHindLeg, 0.3F);
            tail.y += 3.0F;
            tail.xRot = -0.35F;
        }
        float howl = coyote.getHowl(ageInTicks - coyote.tickCount);
        if (howl > 0.0F) {
            // Nose to the sky, the throat trembling.
            head.xRot = Mth.lerp(howl, head.xRot, -0.95F + Mth.sin(ageInTicks * 1.3F) * 0.03F);
            head.yRot *= 1.0F - howl;
            head.y -= 0.3F * howl;
            rightEar.xRot = -0.6F * howl;
            leftEar.xRot = -0.6F * howl;
        }
    }

    /** Draws a leg up under a crouching animal, its top lost in the body, still taking short steps. */
    private static void crouch(ModelPart leg, float bend) {
        leg.xRot = bend + leg.xRot * 0.4F;
        leg.xScale = 0.96F;
    }
}
