package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.reptile.LizardEntity;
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
 * A lizard: a flat body slung between four splayed legs, a wedge of a head, and a long tail that tapers away (or a stump, when it has
 * left the rest with something). It wriggles from side to side as it runs, tips up to run up walls, flattens itself out to bask,
 * and now and then does push-ups, a green anole with its pink throat fan spread. Texture 64x32.
 */
public class LizardModel extends HierarchicalModel<LizardEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("lizard"), "main");
    /** How often a basking lizard does its push-ups, and how long for, in ticks. */
    private static final int PUSH_UP_EVERY = 220;
    private static final int PUSH_UP_TIME = 50;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart fan;
    private final ModelPart tail;
    private final ModelPart midTail;
    private final ModelPart tailTip;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;

    public LizardModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.fan = head.getChild("fan");
        this.tail = body.getChild("tail");
        this.midTail = tail.getChild("mid_tail");
        this.tailTip = midTail.getChild("tail_tip");
        this.rightHindLeg = body.getChild("right_hind_leg");
        this.leftHindLeg = body.getChild("left_hind_leg");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -1.0F, -3.5F, 4.0F, 2.0F, 7.0F),
                PartPose.offset(0.0F, 21.5F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(22, 0).addBox(-1.5F, -1.3F, -3.0F, 3.0F, 2.0F, 3.0F)
                        .texOffs(34, 0).addBox(-1.0F, -0.8F, -4.0F, 2.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -0.2F, -3.5F));
        // An anole's throat fan, folded away under the chin.
        head.addOrReplaceChild("fan", CubeListBuilder.create().texOffs(40, 0).addBox(0.0F, 0.0F, -1.5F, 0.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 0.6F, -1.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 9).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 4.0F,
                        new CubeDeformation(0.0F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 3.3F));
        PartDefinition mid = tail.addOrReplaceChild("mid_tail", CubeListBuilder.create().texOffs(12, 9).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F),
                PartPose.offset(0.0F, 0.1F, 3.7F));
        mid.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(22, 9).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F,
                        new CubeDeformation(-0.15F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 0.0F, 3.8F));
        // Legs out to the sides and down to the ground.
        CubeListBuilder leg = CubeListBuilder.create().texOffs(32, 9).addBox(-3.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F);
        CubeListBuilder mirroredLeg = CubeListBuilder.create().texOffs(32, 9).mirror().addBox(0.0F, -0.5F, -0.5F, 3.0F, 1.0F, 1.0F);
        body.addOrReplaceChild("right_front_leg", leg, PartPose.offsetAndRotation(-1.6F, 0.3F, -2.6F, 0.0F, 0.3F, -0.75F));
        body.addOrReplaceChild("left_front_leg", mirroredLeg, PartPose.offsetAndRotation(1.6F, 0.3F, -2.6F, 0.0F, -0.3F, 0.75F));
        body.addOrReplaceChild("right_hind_leg", leg, PartPose.offsetAndRotation(-1.6F, 0.3F, 2.6F, 0.0F, -0.3F, -0.75F));
        body.addOrReplaceChild("left_hind_leg", mirroredLeg, PartPose.offsetAndRotation(1.6F, 0.3F, 2.6F, 0.0F, 0.3F, 0.75F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LizardEntity lizard, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = Mth.frac(ageInTicks);
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
        head.xRot = headPitch * Mth.DEG_TO_RAD * 0.4F - 0.1F;
        midTail.visible = lizard.hasTail();
        fan.visible = false;

        // Running, all of it swings from side to side in an S, the legs on each side taking turns.
        float moving = Math.min(1.0F, limbSwingAmount * 1.6F);
        float stride = limbSwing * 2.0F;
        float sway = Mth.sin(stride) * moving;
        body.yRot = sway * 0.18F;
        head.yRot -= sway * 0.25F;
        rightFrontLeg.yRot += Mth.sin(stride) * 0.75F * moving;
        leftHindLeg.yRot -= Mth.sin(stride) * 0.75F * moving;
        leftFrontLeg.yRot += Mth.sin(stride) * 0.75F * moving;
        rightHindLeg.yRot -= Mth.sin(stride) * 0.75F * moving;
        float idle = Mth.sin(ageInTicks * 0.05F + lizard.getId()) * 0.18F * (1.0F - moving);
        tail.yRot = Mth.sin(stride + 1.2F) * 0.35F * moving + idle;
        midTail.yRot = Mth.sin(stride + 2.0F) * 0.4F * moving + idle * 1.4F;
        tailTip.yRot = Mth.sin(stride + 2.8F) * 0.45F * moving + idle * 1.6F;

        if (lizard.isClimbing()) {
            // Flat to the wall, nose up.
            body.xRot = -Mth.HALF_PI;
            body.y -= 3.0F;
            body.z -= 1.0F;
            return;
        }
        float bask = lizard.getBask(partialTick);
        if (bask > 0.0F) {
            // Pressed flat to the warm stone, chin up, eyes half shut.
            body.y += 1.1F * bask;
            body.xScale = 1.0F + 0.2F * bask;
            head.xRot -= 0.25F * bask;
            rightFrontLeg.zRot = Mth.lerp(bask, -0.75F, -0.15F);
            leftFrontLeg.zRot = -rightFrontLeg.zRot;
            rightHindLeg.zRot = rightFrontLeg.zRot;
            leftHindLeg.zRot = -rightFrontLeg.zRot;
            float beat = (ageInTicks + lizard.getId() * 37) % PUSH_UP_EVERY;
            if (bask >= 1.0F && beat < PUSH_UP_TIME) {
                // Push-ups: up, down, up, down, to tell the others whose stone it is.
                float up = 0.5F - 0.5F * Mth.cos(beat / PUSH_UP_TIME * 4.0F * Mth.TWO_PI);
                body.xRot = -0.35F * up;
                body.y -= 1.3F * up;
                rightFrontLeg.zRot -= 0.9F * up;
                leftFrontLeg.zRot += 0.9F * up;
                if (lizard.getKind() == LizardEntity.Kind.ANOLE) {
                    fan.visible = true;
                    fan.yScale = 0.4F + 0.6F * up;
                }
            }
        }

        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
    }
}
