package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.porcupine.PorcupineEntity;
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
 * A porcupine: a round, humped body on short legs, a blunt face, a stout tail, and rows of quills down its back and tail that lie
 * back sleek till it's frightened, then stand up all round. It waddles, tips up to hug a tree trunk as it climbs, tucks its head
 * down to doze there, and works its jaws on the bark. Texture 64x64.
 */
public class PorcupineModel extends HierarchicalModel<PorcupineEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("porcupine"), "main");
    /** How many rows of quills it has across its back. */
    private static final int ROWS = 5;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart tail;
    private final ModelPart tailQuills;
    private final ModelPart crest;
    private final ModelPart[] rows = new ModelPart[ROWS];
    private final ModelPart rightQuills;
    private final ModelPart leftQuills;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public PorcupineModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.crest = head.getChild("crest");
        this.tail = body.getChild("tail");
        this.tailQuills = tail.getChild("tail_quills");
        for (int row = 0; row < ROWS; row++) {
            rows[row] = body.getChild("quills_" + row);
        }
        this.rightQuills = body.getChild("right_quills");
        this.leftQuills = body.getChild("left_quills");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.0F, -4.0F, -5.0F, 8.0F, 7.0F, 10.0F)
                        // The hump of long guard hair over its shoulders and back.
                        .texOffs(0, 17).addBox(-3.0F, -5.0F, -4.0F, 6.0F, 1.0F, 8.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 0).addBox(-2.5F, -2.5F, -4.0F, 5.0F, 5.0F, 4.0F)
                        // Its blunt nose.
                        .texOffs(54, 0).addBox(-1.5F, -0.5F, -5.0F, 3.0F, 3.0F, 1.0F)
                        .texOffs(54, 4).addBox(-3.0F, -2.0F, -1.5F, 1.0F, 2.0F, 1.0F)
                        .texOffs(54, 4).mirror().addBox(2.0F, -2.0F, -1.5F, 1.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, 0.0F, -5.0F));
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(36, 10).addBox(-3.5F, -4.0F, 0.0F, 7.0F, 4.0F, 0.0F),
                PartPose.offset(0.0F, -2.2F, -1.5F));
        // The quills: rows across its back, each a flat fringe leaning back over the next.
        for (int row = 0; row < ROWS; row++) {
            body.addOrReplaceChild("quills_" + row, CubeListBuilder.create().texOffs(0, 26 + row % 3 * 7).addBox(-6.0F, -7.0F, 0.0F, 12.0F, 7.0F, 0.0F),
                    PartPose.offset(0.0F, -3.5F + Math.abs(row - 2) * 0.35F, -3.5F + row * 2.1F));
        }
        // And one along each flank.
        body.addOrReplaceChild("right_quills", CubeListBuilder.create().texOffs(26, 26).addBox(0.0F, -6.0F, -5.0F, 0.0F, 6.0F, 10.0F),
                PartPose.offset(-3.9F, 0.0F, 0.5F));
        body.addOrReplaceChild("left_quills", CubeListBuilder.create().texOffs(26, 26).mirror().addBox(0.0F, -6.0F, -5.0F, 0.0F, 6.0F, 10.0F),
                PartPose.offset(3.9F, 0.0F, 0.5F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(36, 15).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 5.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 4.5F, -0.35F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_quills", CubeListBuilder.create().texOffs(0, 48).addBox(-4.0F, 0.0F, 0.0F, 8.0F, 0.0F, 7.0F),
                PartPose.offset(0.0F, -1.6F, 1.0F));
        CubeListBuilder leg = CubeListBuilder.create().texOffs(28, 17).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(28, 17).mirror().addBox(-1.0F, 0.0F, -1.0F, 2.0F, 3.0F, 2.0F);
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-2.6F, 3.0F, -3.5F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offset(2.6F, 3.0F, -3.5F));
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-2.6F, 3.0F, 3.0F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offset(2.6F, 3.0F, 3.0F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(PorcupineEntity porcupine, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        float bristle = porcupine.getBristle(partialTick);
        float climb = porcupine.getClimb(partialTick);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F * (1.0F - climb);
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F * (1.0F - climb) + 0.15F;

        // A slow, flat-footed waddle, rolling from side to side.
        float moving = Math.min(1.0F, limbSwingAmount * 2.2F) * (1.0F - climb);
        float stride = limbSwing * 1.2F;
        rightFrontLeg.xRot = Mth.cos(stride) * 0.8F * moving;
        leftFrontLeg.xRot = Mth.cos(stride + Mth.PI) * 0.8F * moving;
        rightHindLeg.xRot = leftFrontLeg.xRot;
        leftHindLeg.xRot = rightFrontLeg.xRot;
        body.zRot = Mth.sin(stride) * 0.09F * moving;
        tail.yRot = Mth.cos(stride) * 0.2F * moving;

        // Sleek, the quills lie back along it; bristling, they stand right up and shiver, and it swells to twice the size.
        float shiver = Mth.sin(ageInTicks * 2.7F) * 0.04F * bristle;
        for (int row = 0; row < ROWS; row++) {
            float lying = -1.22F + row * 0.03F;
            float standing = 0.35F - row * 0.27F;
            rows[row].xRot = Mth.lerp(bristle, lying, standing) + shiver * (row % 2 == 0 ? 1.0F : -1.0F);
        }
        crest.xRot = Mth.lerp(bristle, -1.2F, -0.15F) + shiver;
        rightQuills.zRot = Mth.lerp(bristle, -0.12F, -0.85F) + shiver;
        leftQuills.zRot = Mth.lerp(bristle, 0.12F, 0.85F) - shiver;
        rightQuills.xRot = Mth.lerp(bristle, -0.15F, 0.0F);
        leftQuills.xRot = rightQuills.xRot;
        tailQuills.xRot = Mth.lerp(bristle, 0.05F, 0.55F);
        if (bristle > 0.0F) {
            // Back arched, head down, the tail up and swinging, ready to slap.
            body.xRot += 0.12F * bristle;
            head.xRot += 0.3F * bristle;
            tail.xRot += 0.55F * bristle;
            tail.yRot += Mth.sin(ageInTicks * 0.8F) * 0.4F * bristle;
        }

        PorcupineEntity.Action action = porcupine.getAction();
        if (climb > 0.0F) {
            // Belly to the bark, its arms and legs round the trunk, the stiff tail propping it from below.
            body.xRot = Mth.lerp(climb, body.xRot, -Mth.HALF_PI);
            body.y -= 1.5F * climb;
            tail.xRot = Mth.lerp(climb, tail.xRot, -0.15F);
            boolean dozing = action == PorcupineEntity.Action.DOZING;
            float reach = dozing ? 0.0F : Mth.sin(ageInTicks * 0.45F) * 0.45F;
            rightFrontLeg.xRot = (-0.5F + reach) * climb;
            leftFrontLeg.xRot = (-0.5F - reach) * climb;
            rightHindLeg.xRot = (0.2F - reach) * climb;
            leftHindLeg.xRot = (0.2F + reach) * climb;
            rightFrontLeg.zRot = 0.3F * climb;
            leftFrontLeg.zRot = -0.3F * climb;
            rightHindLeg.zRot = 0.3F * climb;
            leftHindLeg.zRot = -0.3F * climb;
            if (dozing) {
                // Nose tucked down to its chest, breathing slowly.
                head.xRot = 0.75F + Mth.sin(ageInTicks * 0.06F) * 0.04F;
                body.yScale = 1.0F + Mth.sin(ageInTicks * 0.06F) * 0.015F;
            } else {
                head.xRot = -0.35F;
            }
        } else if (action == PorcupineEntity.Action.GNAWING) {
            // Up on its hind feet against the trunk, its head going at the bark.
            body.xRot = -0.55F;
            body.y -= 1.0F;
            rightFrontLeg.xRot = -0.8F;
            leftFrontLeg.xRot = -0.8F;
            rightHindLeg.xRot = 0.5F;
            leftHindLeg.xRot = 0.5F;
            head.xRot = 0.35F + Mth.sin(ageInTicks * 1.1F) * 0.12F;
            head.yRot = Mth.sin(ageInTicks * 0.4F) * 0.15F;
        }

        if (young) {
            // A porcupette: a big head, and short soft quills.
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
            for (ModelPart row : rows) {
                row.yScale = 0.55F;
            }
            rightQuills.yScale = 0.5F;
            leftQuills.yScale = 0.5F;
            crest.yScale = 0.5F;
        }
    }
}
