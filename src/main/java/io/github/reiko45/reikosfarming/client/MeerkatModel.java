package io.github.reiko45.reikosfarming.client;

import static io.github.reiko45.reikosfarming.client.ModelPoses.SIDES;
import static io.github.reiko45.reikosfarming.client.ModelPoses.tilt;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.desert.MeerkatEntity;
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
 * A meerkat: long and slim, with dark patches round its eyes, bars across its back and a thin tail with a black tip. It stands bolt
 * upright on watch and to warm its belly, paws on its chest, and squares up to a snake with its back arched and its tail in the air.
 */
public class MeerkatModel extends HierarchicalModel<MeerkatEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("meerkat"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its coat. */
    public static final float SCALE = 0.5F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart tail;
    private final ModelPart tailEnd;
    private final ModelPart head;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public MeerkatModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.tail = body.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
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
                        .texOffs(0, 0).addBox(-2.5F, -2.5F, -6.0F, 5.0F, 5.0F, 13.0F)
                        .texOffs(36, 0).addBox(-3.0F, -2.8F, 1.8F, 6.0F, 6.0F, 6.0F),
                PartPose.offset(0.0F, 16.0F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(0, 18).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, -1.5F, 7.5F, -0.45F, 0.0F, 0.0F));
        tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(32, 24).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 7.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 6.8F, 0.1F, 0.0F, 0.0F));
        PartDefinition head = parts.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(36, 12).addBox(-3.0F, -3.5F, -4.0F, 6.0F, 6.0F, 6.0F)
                        .texOffs(14, 27).addBox(-1.5F, -0.5F, -5.5F, 3.0F, 3.0F, 2.0F, new CubeDeformation(0.06F))
                        .texOffs(24, 27).addBox(-1.0F, 0.0F, -7.5F, 2.0F, 2.0F, 2.0F),
                PartPose.offset(0.0F, 14.0F, -6.0F));
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(56, 30).addBox(left ? -0.4F : -0.6F, -1.0F, -0.5F, 1.0F, 2.0F, 2.0F),
                    PartPose.offsetAndRotation(3.0F * out, -0.4F, 0.6F, 0.0F, -0.15F * out, 0.0F));
        }
        for (boolean left : SIDES) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 24).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 6.0F, 2.0F)
                            .texOffs(14, 32).addBox(-1.0F, 5.5F, -2.0F, 2.0F, 1.0F, 3.0F, new CubeDeformation(0.06F)),
                    PartPose.offset(1.7F * out, 17.5F, -4.5F));
            parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(18, 18).addBox(-1.5F, -1.5F, -2.0F, 3.0F, 5.0F, 4.0F, new CubeDeformation(0.06F))
                            .texOffs(56, 24).addBox(-1.0F, 3.0F, 0.0F, 2.0F, 4.0F, 2.0F)
                            .texOffs(0, 27).addBox(-1.0F, 6.0F, -2.5F, 2.0F, 1.0F, 5.0F, new CubeDeformation(0.06F)),
                    PartPose.offset(2.1F * out, 17.0F, 5.0F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(MeerkatEntity meerkat, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        if (young) {
            head.xScale = 1.25F;
            head.yScale = 1.25F;
            head.zScale = 1.25F;
        }
        float partial = ageInTicks - meerkat.tickCount;
        float up = meerkat.getUpright(partial);
        float ticks = meerkat.getActionTicks() + partial;
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, limbSwingAmount, 0.9F, 1.1F);
        if (up > 0.0F) {
            for (ModelPart part : new ModelPart[] {body, head, rightFrontLeg, leftFrontLeg}) {
                tilt(part, 18.0F, 4.6F, -1.42F * up);
            }
            head.xRot += 1.42F * up;
            rightFrontLeg.xRot += up;
            leftFrontLeg.xRot += up;
            rightHindLeg.z -= up;
            leftHindLeg.z -= up;
            tail.xRot += up;
        }
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot += headPitch * Mth.DEG_TO_RAD;
        switch (meerkat.getAction()) {
            case SENTRY -> head.y -= 0.5F * up; // craning its neck
            case ALARM -> head.xRot -= 0.12F + 0.12F * Mth.sin(ticks * 1.6F);
            case SUNNING -> {
                // Leaning back into the sun with its arms out of the way.
                head.xRot -= 0.12F * up;
                rightFrontLeg.zRot = 0.45F * up;
                leftFrontLeg.zRot = -0.45F * up;
            }
            case DIGGING -> {
                head.y += 2.0F;
                head.xRot += 0.7F;
                body.xRot += 0.2F;
                tail.xRot += 0.7F;
                rightFrontLeg.xRot = -0.4F + Mth.sin(ageInTicks * 1.9F) * 0.8F;
                leftFrontLeg.xRot = -0.4F - Mth.sin(ageInTicks * 1.9F) * 0.8F;
            }
            case THREATENING -> {
                // Up on its toes, back arched, tail straight up, rocking at its enemy.
                float rock = Mth.sin(ageInTicks * 0.8F);
                body.y -= 1.2F;
                body.xRot += 0.1F + rock * 0.06F;
                head.y += 0.5F;
                head.z -= 0.5F + rock * 0.5F;
                tail.xRot = 1.35F;
                tailEnd.xRot = 0.15F + rock * 0.1F;
            }
            case PLAYING -> {
                rightFrontLeg.xRot -= (0.6F + Mth.sin(ageInTicks * 0.8F) * 0.5F) * up;
                leftFrontLeg.xRot -= (0.6F - Mth.sin(ageInTicks * 0.8F) * 0.5F) * up;
            }
            default -> {
            }
        }
    }
}
