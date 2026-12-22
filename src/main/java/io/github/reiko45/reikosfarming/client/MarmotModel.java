package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.ONE_FACE;
import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.tilt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.crag.MarmotEntity;
import io.github.reiko45.reikosfarming.den.BurrowAnimal;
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
 * A marmot: a fat, low ground squirrel with a white band across its nose, small round ears and a bushy tail. It sits bolt upright to
 * keep watch, throws its head back to whistle, and lies flat out in the sun.
 */
public class MarmotModel extends HierarchicalModel<MarmotEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("marmot"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.6F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public MarmotModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.head = root.getChild("head");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-4.5F, -4.0F, -6.0F, 9.0F, 8.0F, 13.0F)
                        .texOffs(0, 21).addBox(-5.0F, -2.4F, -3.5F, 10.0F, 7.0F, 10.0F),
                PartPose.offset(0.0F, 17.0F, 0.0F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(40, 21).addBox(-2.0F, -1.5F, 0.0F, 4.0F, 3.0F, 8.0F),
                PartPose.offsetAndRotation(0.0F, 0.5F, 6.5F, -0.18F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-3.5F, -3.5F, -5.0F, 7.0F, 6.0F, 6.0F)
                        .texOffs(40, 47).addBox(-2.0F, -1.0F, -7.0F, 4.0F, 3.0F, 2.0F)
                        .texOffs(60, 32).addBox(-1.0F, 2.0F, -6.8F, 2.0F, 1.0F, 0.0F, ONE_FACE),
                PartPose.offset(0.0F, 14.5F, -5.5F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(54, 32).addBox(-1.0F, -1.6F, -0.5F, 2.0F, 2.0F, 1.0F),
                    PartPose.offsetAndRotation(3.0F * out, -2.8F, -0.8F, 0.0F, -0.3F * out, 0.25F * out));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(26, 38).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F)
                            .texOffs(26, 47).addBox(-1.5F, 3.5F, -2.6F, 3.0F, 1.0F, 4.0F, new CubeDeformation(0.06F)),
                    PartPose.offset(2.8F * out, 19.5F, -4.0F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 32).addBox(left ? -1.3F : -1.7F, -1.0F, -2.0F, 3.0F, 5.0F, 4.0F)
                            .texOffs(38, 41).addBox(left ? -1.3F : -1.7F, 3.5F, -3.0F, 3.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)),
                    PartPose.offset(3.2F * out, 19.5F, 4.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MarmotEntity marmot, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        float partial = ageInTicks - marmot.tickCount;
        float up = marmot.getUpright(partial);
        float ticks = marmot.getActionTicks() + partial;
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.9F, 1.1F);
        BurrowAnimal.Action action = marmot.getAction();
        if (up > 0.0F) {
            for (ModelPart part : new ModelPart[] {body, head, rightFrontLeg, leftFrontLeg}) {
                tilt(part, 19.0F, 4.0F, -1.2F * up);
            }
            head.xRot += 1.2F * up;
            rightFrontLeg.xRot += 0.45F * up;
            leftFrontLeg.xRot += 0.45F * up;
            rightHindLeg.z -= 0.5F * up;
            leftHindLeg.z -= 0.5F * up;
            tail.xRot += 1.25F * up;
        }
        switch (action) {
            case SUNNING -> {
                // Flat out on its belly with its legs any old how.
                float flat = ModelPoses.ease(ticks, 10.0F);
                body.y += 2.8F * flat;
                head.y += 4.2F * flat;
                head.z -= 0.8F * flat;
                tail.xRot = -0.05F;
                for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
                    leg.y += 2.6F * flat;
                    leg.zRot = (leg.x < 0.0F ? 1.35F : -1.35F) * flat;
                }
                return;
            }
            case ALARM -> head.xRot -= 0.45F * ModelPoses.ease(ticks, 3.0F) - 0.1F * Mth.sin(ticks * 2.2F);
            case DIGGING -> dig(ageInTicks);
            case PLAYING -> {
                // Boxing.
                rightFrontLeg.xRot -= (0.9F + Mth.sin(ageInTicks * 0.7F) * 0.5F) * up;
                leftFrontLeg.xRot -= (0.9F - Mth.sin(ageInTicks * 0.7F) * 0.5F) * up;
            }
            default -> {
            }
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
    }

    /** Head down, its front paws a blur. */
    private void dig(float ageInTicks) {
        head.y += 2.5F;
        head.xRot += 0.6F;
        body.xRot += 0.18F;
        rightFrontLeg.xRot = -0.4F + Mth.sin(ageInTicks * 1.8F) * 0.8F;
        leftFrontLeg.xRot = -0.4F - Mth.sin(ageInTicks * 1.8F) * 0.8F;
    }
}
