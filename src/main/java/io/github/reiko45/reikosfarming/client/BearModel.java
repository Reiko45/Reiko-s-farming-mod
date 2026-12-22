package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.bear.BearEntity;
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
 * A bear: a great barrel of a body on thick legs, a broad head with a long muzzle and round ears, and a stub of a tail. A
 * grizzly has the hump of muscle over its shoulders that a black bear lacks. The front of a bear hangs from its body, so that
 * warning somebody off it rears up on its hind legs, forelegs and all. It noses into hives and bushes head down, swipes at fish
 * with a forepaw, and sleeps flat on its belly. Texture 128x64.
 */
public class BearModel extends HierarchicalModel<BearEntity> implements MouthItemLayer.Mouth<BearEntity> {
    public static final ModelLayerLocation BLACK_LAYER = new ModelLayerLocation(ReikosFarming.id("black_bear"), "main");
    public static final ModelLayerLocation GRIZZLY_LAYER = new ModelLayerLocation(ReikosFarming.id("grizzly_bear"), "main");

    /** How far back a bear leans when it stands up, in radians. */
    private static final float REARED = -1.25F;
    /** Where the hips are, from the middle of the body: what it turns about when it stands up. */
    private static final float HIP_Y = 3.0F;
    private static final float HIP_Z = 7.0F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart leftEar;
    private final ModelPart rightFrontLeg;
    private final ModelPart leftFrontLeg;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public BearModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.head = body.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.leftEar = head.getChild("left_ear");
        this.rightFrontLeg = body.getChild("right_front_leg");
        this.leftFrontLeg = body.getChild("left_front_leg");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBlackBearLayer() {
        return createLayer(false);
    }

    public static LayerDefinition createGrizzlyLayer() {
        return createLayer(true);
    }

    private static LayerDefinition createLayer(boolean grizzly) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6.0F, -6.0F, -10.0F, 12.0F, 12.0F, 20.0F), PartPose.offset(0.0F, 11.0F, 0.0F));
        body.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-4.5F, -4.5F, -3.0F, 9.0F, 9.0F, 5.0F), PartPose.offset(0.0F, -1.0F, -10.0F));
        if (grizzly) {
            body.addOrReplaceChild("hump", CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-4.0F, -3.0F, -4.0F, 8.0F, 3.0F, 8.0F), PartPose.offset(0.0F, -6.0F, -6.0F));
        }
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(72, 36).addBox(-1.5F, -1.0F, 0.0F, 3.0F, 3.0F, 2.0F),
                PartPose.offsetAndRotation(0.0F, -4.0F, 10.0F, -0.5F, 0.0F, 0.0F));
        PartDefinition head = body.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(64, 14).addBox(-4.5F, -4.5F, -6.0F, 9.0F, 8.0F, 7.0F)
                        .texOffs(96, 14).addBox(-2.5F, -0.5F, -11.0F, 5.0F, 4.0F, 5.0F)
                        // The nose, on the end of the muzzle.
                        .texOffs(100, 0).addBox(-1.5F, -1.0F, -11.5F, 3.0F, 2.0F, 1.0F),
                PartPose.offset(0.0F, -2.5F, -11.5F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create().texOffs(92, 0).addBox(-1.5F, -2.5F, -0.5F, 3.0F, 3.0F, 1.0F),
                PartPose.offsetAndRotation(-3.5F, -4.0F, -3.0F, 0.0F, 0.0F, -0.2F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create().texOffs(92, 0).mirror()
                .addBox(-1.5F, -2.5F, -0.5F, 3.0F, 3.0F, 1.0F), PartPose.offsetAndRotation(3.5F, -4.0F, -3.0F, 0.0F, 0.0F, 0.2F));
        body.addOrReplaceChild("right_front_leg", leg(32, false), PartPose.offset(-3.6F, 3.0F, -7.0F));
        body.addOrReplaceChild("left_front_leg", leg(32, true), PartPose.offset(3.6F, 3.0F, -7.0F));
        parts.addOrReplaceChild("right_hind_leg", leg(52, false), PartPose.offset(-3.6F, 14.0F, HIP_Z));
        parts.addOrReplaceChild("left_hind_leg", leg(52, true), PartPose.offset(3.6F, 14.0F, HIP_Z));
        return LayerDefinition.create(mesh, 128, 64);
    }

    /** A leg, with a clawed foot that sticks out in front of it. */
    private static CubeListBuilder leg(int u, boolean mirror) {
        return CubeListBuilder.create().mirror(mirror)
                .texOffs(u, 32).addBox(-2.5F, 0.0F, -2.5F, 5.0F, 10.0F, 5.0F)
                .texOffs(72, 32).addBox(-2.5F, 8.0F, -4.0F, 5.0F, 2.0F, 2.0F);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(BearEntity bear, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
            float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - bear.tickCount;
        if (young) {
            // A cub is all head and ears.
            head.xScale = 1.3F;
            head.yScale = 1.3F;
            head.zScale = 1.3F;
        }
        if (bear.isAsleep()) {
            // Flat on its belly, its legs out in front and its chin on a paw, breathing slowly.
            float breath = Mth.sin(ageInTicks * 0.05F);
            body.y += 7.0F;
            body.yScale = 1.0F + 0.012F * breath;
            head.y += 4.0F;
            head.xRot = 0.1F;
            head.yRot = 0.55F;
            head.zRot = 0.1F;
            rightFrontLeg.y += 0.5F;
            leftFrontLeg.y += 0.5F;
            rightFrontLeg.xRot = -1.5F;
            leftFrontLeg.xRot = -1.5F;
            rightHindLeg.y += 7.5F;
            leftHindLeg.y += 7.5F;
            rightHindLeg.xRot = -1.5F;
            leftHindLeg.xRot = -1.5F;
            return;
        }

        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.8F;
        head.xRot = headPitch * Mth.DEG_TO_RAD;
        // A rolling, flat-footed walk, the head swinging low from side to side.
        float amount = Math.min(1.0F, limbSwingAmount);
        float stride = limbSwing * 0.7F;
        rightHindLeg.xRot = Mth.cos(stride) * amount;
        leftHindLeg.xRot = Mth.cos(stride + Mth.PI) * amount;
        rightFrontLeg.xRot = Mth.cos(stride + Mth.PI) * amount;
        leftFrontLeg.xRot = Mth.cos(stride) * amount;
        body.zRot = Mth.cos(stride) * 0.04F * amount;
        head.zRot = Mth.cos(stride) * 0.05F * amount;
        // An ear flicks now and then.
        float flick = Mth.sin(ageInTicks * 0.09F + bear.getId());
        if (flick > 0.97F) {
            rightEar.zRot -= Mth.sin(ageInTicks * 1.6F) * 0.25F;
        } else if (flick < -0.97F) {
            leftEar.zRot += Mth.sin(ageInTicks * 1.6F) * 0.25F;
        }

        float nose = bear.getNose(partialTick);
        if (nose > 0.0F) {
            // Nose down in it, munching.
            head.y += 3.0F * nose;
            head.xRot = Mth.lerp(nose, head.xRot, 0.75F + Mth.sin(ageInTicks * 0.7F) * 0.08F);
            head.yRot *= 1.0F - nose;
            body.xRot += 0.12F * nose;
        }
        float swipe = bear.getSwipe(partialTick);
        if (swipe > 0.0F) {
            // A forepaw raised and brought round into the water.
            rightFrontLeg.xRot = Mth.lerp(swipe, rightFrontLeg.xRot, -1.5F);
            rightFrontLeg.zRot = -0.3F * swipe;
            head.xRot += 0.3F * swipe;
        }
        float stand = bear.getStand(partialTick);
        if (stand > 0.0F) {
            // Up on its hind legs: the body turns about the hips, taking everything but the hind legs with it.
            float lean = REARED * stand;
            body.xRot += lean;
            body.y = 11.0F + HIP_Y - (HIP_Y * Mth.cos(lean) - HIP_Z * Mth.sin(lean));
            body.z = HIP_Z - (HIP_Y * Mth.sin(lean) + HIP_Z * Mth.cos(lean));
            head.xRot += -lean * 0.95F;
            head.z += stand;
            float paw = Mth.sin(ageInTicks * 0.15F) * 0.12F;
            rightFrontLeg.xRot = Mth.lerp(stand, rightFrontLeg.xRot, 0.75F + paw);
            leftFrontLeg.xRot = Mth.lerp(stand, leftFrontLeg.xRot, 0.75F - paw);
            rightHindLeg.xRot *= 1.0F - stand;
            leftHindLeg.xRot *= 1.0F - stand;
        }
    }

    @Override
    public void translateToMouth(BearEntity bear, PoseStack pose) {
        body.translateAndRotate(pose);
        head.translateAndRotate(pose);
        pose.translate(0.0F, 3.2F / 16.0F, -10.0F / 16.0F);
    }
}
