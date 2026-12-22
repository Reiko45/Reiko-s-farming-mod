package io.github.reiko45.reikosfarming.client;

import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.sealife.MantaRayEntity;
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
 * A manta ray: broad wings in three joints that beat slowly from the shoulder out to the tips, two rolled-up lobes at the corners of its
 * mouth that it opens out to feed, and a thin tail. It turns somersaults through its food, and leans into its turns. Texture 128x128.
 */
public class MantaRayModel extends SeaAnimalModel<MantaRayEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("manta_ray"), "main");

    private final ModelPart rightWing;
    private final ModelPart rightMid;
    private final ModelPart rightTip;
    private final ModelPart leftWing;
    private final ModelPart leftMid;
    private final ModelPart leftTip;
    private final ModelPart rightLobe;
    private final ModelPart leftLobe;
    private final ModelPart tail;
    private final ModelPart tailEnd;

    public MantaRayModel(ModelPart root) {
        super(root);
        this.rightWing = body.getChild("right_wing");
        this.rightMid = rightWing.getChild("right_mid");
        this.rightTip = rightMid.getChild("right_tip");
        this.leftWing = body.getChild("left_wing");
        this.leftMid = leftWing.getChild("left_mid");
        this.leftTip = leftMid.getChild("left_tip");
        this.rightLobe = body.getChild("right_lobe");
        this.leftLobe = body.getChild("left_lobe");
        this.tail = body.getChild("tail");
        this.tailEnd = tail.getChild("tail_end");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.0F, -2.5F, -11.0F, 14.0F, 5.0F, 22.0F)
                        .texOffs(72, 0).addBox(-4.5F, -3.8F, -8.0F, 9.0F, 2.0F, 17.0F)
                        .texOffs(0, 50).addBox(-5.0F, 2.0F, -7.0F, 10.0F, 1.0F, 15.0F)
                        .texOffs(44, 66).addBox(-4.0F, -1.5F, 11.0F, 8.0F, 3.0F, 4.0F)
                        .texOffs(114, 27).addBox(-0.5F, -4.0F, 11.0F, 1.0F, 3.0F, 3.0F),
                PartPose.offset(0.0F, 18.0F, 0.0F));
        PartDefinition rightWing = body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-10.0F, -1.5F, -9.0F, 10.0F, 3.0F, 20.0F),
                PartPose.offset(-6.0F, 0.0F, 0.0F));
        PartDefinition rightMid = rightWing.addOrReplaceChild("right_mid", CubeListBuilder.create()
                        .texOffs(60, 27).addBox(-11.0F, -1.0F, -7.0F, 11.0F, 2.0F, 16.0F),
                PartPose.offset(-10.0F, 0.0F, 1.0F));
        rightMid.addOrReplaceChild("right_tip", CubeListBuilder.create()
                        .texOffs(0, 66).addBox(-11.0F, -0.5F, -3.0F, 11.0F, 1.0F, 11.0F),
                PartPose.offset(-11.0F, 0.0F, 2.0F));
        PartDefinition leftWing = body.addOrReplaceChild("left_wing", CubeListBuilder.create().mirror()
                        .texOffs(0, 27).addBox(0.0F, -1.5F, -9.0F, 10.0F, 3.0F, 20.0F),
                PartPose.offset(6.0F, 0.0F, 0.0F));
        PartDefinition leftMid = leftWing.addOrReplaceChild("left_mid", CubeListBuilder.create().mirror()
                        .texOffs(60, 27).addBox(0.0F, -1.0F, -7.0F, 11.0F, 2.0F, 16.0F),
                PartPose.offset(10.0F, 0.0F, 1.0F));
        leftMid.addOrReplaceChild("left_tip", CubeListBuilder.create().mirror()
                        .texOffs(0, 66).addBox(0.0F, -0.5F, -3.0F, 11.0F, 1.0F, 11.0F),
                PartPose.offset(11.0F, 0.0F, 2.0F));
        body.addOrReplaceChild("right_lobe", CubeListBuilder.create()
                        .texOffs(102, 50).addBox(-1.0F, -1.5F, -7.0F, 2.0F, 3.0F, 8.0F)
                        .texOffs(122, 27).addBox(-0.5F, -1.0F, -9.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(-6.0F, 0.0F, -11.0F, 0.12F, -0.12F, 0.0F));
        body.addOrReplaceChild("left_lobe", CubeListBuilder.create().mirror()
                        .texOffs(102, 50).addBox(-1.0F, -1.5F, -7.0F, 2.0F, 3.0F, 8.0F)
                        .texOffs(122, 27).addBox(-0.5F, -1.0F, -9.0F, 1.0F, 2.0F, 2.0F),
                PartPose.offsetAndRotation(6.0F, 0.0F, -11.0F, 0.12F, 0.12F, 0.0F));
        PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(50, 50).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 12.0F),
                PartPose.offset(0.0F, -0.5F, 15.0F));
        tail.addOrReplaceChild("tail_end", CubeListBuilder.create()
                        .texOffs(76, 50).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 12.0F, new CubeDeformation(-0.15F)),
                PartPose.offset(0.0F, 0.0F, 12.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    protected void swim(MantaRayEntity manta, float stroke, float going, float age) {
        float beat = age * 0.09F + stroke * 0.16F;
        float strength = 0.6F + 0.4F * going;
        wings(0.02F + Mth.sin(beat) * 0.26F * strength, Mth.sin(beat - 0.6F) * 0.3F * strength, Mth.sin(beat - 1.3F) * 0.38F * strength);
        body.y -= Mth.sin(beat) * 1.2F * strength;
        body.zRot = manta.bank(partialTick);
        tail.yRot = Mth.sin(age * 0.05F) * 0.1F;
        tail.xRot = Mth.sin(beat - 1.0F) * 0.06F;
        tailEnd.yRot = Mth.sin(age * 0.05F - 0.9F) * 0.16F;
        float ticks = manta.actionTicks(partialTick);
        switch (manta.getAction()) {
            case LOOPING -> {
                // Backwards, head over tail, its lobes opened out to funnel the krill in.
                float turned = ticks % MantaRayEntity.LOOP_TIME / MantaRayEntity.LOOP_TIME;
                body.xRot -= turned * Mth.TWO_PI;
                body.y -= Mth.sin(turned * Mth.PI) * 14.0F;
                rightLobe.xRot = 0.35F;
                leftLobe.xRot = 0.35F;
                rightLobe.yRot = 0.3F;
                leftLobe.yRot = -0.3F;
            }
            case LEAPING -> wings(0.25F, 0.15F, 0.1F);
            default -> {
            }
        }
    }

    /** Lifts the wings: {@code shoulder} from the body, {@code mid} and {@code tip} from the joint before. */
    private void wings(float shoulder, float mid, float tip) {
        rightWing.zRot = shoulder;
        leftWing.zRot = -shoulder;
        rightMid.zRot = mid;
        leftMid.zRot = -mid;
        rightTip.zRot = tip;
        leftTip.zRot = -tip;
    }
}
