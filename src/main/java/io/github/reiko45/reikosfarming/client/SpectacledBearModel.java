package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.highland.SpectacledBearEntity;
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
 * A spectacled bear: round and black and shaggy, with cream rings round its eyes that run down over its muzzle and onto its chest, no two alike. It
 * ambles along on its great paws; stands up against a tree and shakes it with its whole weight; sits down and eats with both hands; goes up
 * a trunk hugging it; and sleeps flat on its belly with its legs hanging down. Texture 128x128.
 */
public class SpectacledBearModel extends HierarchicalModel<SpectacledBearEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("spectacled_bear"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.95F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightEar;
    private final ModelPart jaw;
    private final ModelPart rightFrontLeg;
    private final ModelPart rightFrontPaw;
    private final ModelPart leftFrontLeg;
    private final ModelPart leftFrontPaw;
    private final ModelPart rightHindLeg;
    private final ModelPart leftHindLeg;

    public SpectacledBearModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.chest = body.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.rightEar = head.getChild("right_ear");
        this.jaw = head.getChild("jaw");
        this.rightFrontLeg = root.getChild("right_front_leg");
        this.rightFrontPaw = rightFrontLeg.getChild("right_front_paw");
        this.leftFrontLeg = root.getChild("left_front_leg");
        this.leftFrontPaw = leftFrontLeg.getChild("left_front_paw");
        this.rightHindLeg = root.getChild("right_hind_leg");
        this.leftHindLeg = root.getChild("left_hind_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-7.5F, -7.3F, -3.0F, 15.0F, 15.0F, 12.0F, new CubeDeformation(-0.1F, -0.3F, 0.0F))
                        .texOffs(26, 45).addBox(-6.5F, -7.9F, -2.0F, 13.0F, 2.0F, 10.0F, new CubeDeformation(-0.3F, -0.1F, 0.0F))
                        .texOffs(90, 27).addBox(-6.0F, -5.4F, 8.0F, 12.0F, 11.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.4F)),
                PartPose.offset(0.0F, 10.0F, 1.6F));
        PartDefinition chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                        .texOffs(54, 0).addBox(-7.0F, -7.0F, -5.4F, 14.0F, 14.0F, 9.0F)
                        .texOffs(0, 59).addBox(-6.0F, -8.0F, -4.0F, 12.0F, 2.0F, 8.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F))
                        .texOffs(0, 45).addBox(-5.0F, -5.3F, -7.4F, 10.0F, 11.0F, 3.0F, new CubeDeformation(0.0F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -0.6F, -6.0F));
        PartDefinition neck = chest.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(36, 27).addBox(-5.0F, -4.9F, -5.0F, 10.0F, 10.0F, 5.0F, new CubeDeformation(-0.2F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, -1.4F, -4.0F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 27).addBox(-5.0F, -5.2F, -5.4F, 10.0F, 10.0F, 8.0F, new CubeDeformation(0.035F, -0.165F, 0.035F))
                        .texOffs(92, 59).addBox(-4.0F, -6.1F, -4.5F, 8.0F, 2.0F, 7.0F, new CubeDeformation(0.0F, -0.2F, -0.3F))
                        .texOffs(72, 45).addBox(-6.0F, -2.0F, -3.7F, 12.0F, 6.0F, 6.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(20, 69).addBox(-2.5F, -0.6F, -9.5F, 5.0F, 3.0F, 5.0F, new CubeDeformation(-0.3F, 0.0F, -0.3F))
                        .texOffs(54, 23).addBox(-1.5F, -1.2F, -10.0F, 3.0F, 2.0F, 2.0F, new CubeDeformation(-0.1F, -0.2F, -0.3F))
                        .texOffs(52, 69).addBox(-1.5F, -1.9F, -7.6F, 3.0F, 2.0F, 3.0F, new CubeDeformation(0.035F, 0.035F, -0.165F)),
                PartPose.offsetAndRotation(0.0F, -0.8F, -4.4F, 0.06F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 69).addBox(left ? -1.9F : -2.1F, -3.1F, -0.9F, 4.0F, 4.0F, 2.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F)),
                    PartPose.offsetAndRotation(3.8F * out, -4.6F, -0.6F, 0.0F, -0.25F * out, 0.3F * out));
        }
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(112, 16).addBox(-2.0F, -0.5F, -3.2F, 4.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 2.3F, -5.2F));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(100, 16).addBox(-1.5F, -0.8F, -1.0F, 3.0F, 4.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, -0.4F)),
                PartPose.offsetAndRotation(0.0F, -2.6F, 10.4F, 0.4F, 0.0F, 0.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition frontLeg = parts.addOrReplaceChild(side + "front_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 27).addBox(left ? -2.9F : -3.1F, -2.6F, -2.9F, 6.0F, 9.0F, 6.0F, new CubeDeformation(-0.4F, 0.0F, -0.2F))
                            .texOffs(108, 45).addBox(left ? -2.45F : -2.55F, 5.5F, -2.45F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.15F, -0.3F, -0.15F)),
                    PartPose.offset(4.6F * out, 13.4F, -7.6F));
            // Its paws, with the long claws it climbs with.
            frontLeg.addOrReplaceChild(side + "front_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(40, 59).addBox(-3.0F, -0.6F, -4.2F, 6.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, -0.3F))
                            .texOffs(64, 23).addBox(left ? 1.15F : -2.15F, 0.85F, -5.35F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(70, 23).addBox(left ? 0.0F : -1.0F, 0.85F, -5.35F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(76, 23).addBox(left ? -1.15F : 0.15F, 0.85F, -5.35F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(82, 23).addBox(left ? -2.3F : 1.3F, 0.85F, -5.35F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F)),
                    PartPose.offset(0.0F, 8.6F, 0.0F));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition hindLeg = parts.addOrReplaceChild(side + "hind_leg", CubeListBuilder.create().mirror(left)
                            .texOffs(100, 0).addBox(left ? -2.9F : -3.1F, -3.4F, -3.5F, 6.0F, 9.0F, 7.0F, new CubeDeformation(-0.1F, -0.2F, -0.1F))
                            .texOffs(0, 69).addBox(left ? -2.4F : -2.6F, 4.9F, -2.35F, 5.0F, 4.0F, 5.0F, new CubeDeformation(-0.1F, -0.1F, -0.05F)),
                    PartPose.offset(4.5F * out, 13.6F, 8.0F));
            hindLeg.addOrReplaceChild(side + "hind_paw", CubeListBuilder.create().mirror(left)
                            .texOffs(66, 59).addBox(-3.0F, -0.6F, -4.1F, 6.0F, 3.0F, 7.0F, new CubeDeformation(-0.4F, -0.4F, 0.0F))
                            .texOffs(88, 23).addBox(left ? 1.15F : -2.15F, 0.85F, -5.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(94, 23).addBox(left ? 0.0F : -1.0F, 0.85F, -5.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(100, 23).addBox(left ? -1.15F : 0.15F, 0.85F, -5.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F))
                            .texOffs(106, 23).addBox(left ? -2.3F : 1.3F, 0.85F, -5.45F, 1.0F, 1.0F, 2.0F, new CubeDeformation(-0.15F, -0.05F, -0.15F)),
                    PartPose.offset(0.0F, 8.4F, 0.0F));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    private static final float HIP_Y = 14.0F;
    private static final float HIP_Z = 8.0F;

    @Override
    public void setupAnim(SpectacledBearEntity bear, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        // resetPose leaves scale alone.
        float headScale = young ? 1.3F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        float age = ageInTicks + bear.getId() * 29.0F;
        float partialTick = ageInTicks - bear.tickCount;
        rightEar.zRot += Math.max(0.0F, Mth.sin(age * 0.05F) - 0.9F) * 3.0F;
        if (bear.isClimbing()) {
            climb(bear, age);
            return;
        }
        if (bear.isAsleep()) {
            sleep(age);
            return;
        }
        float moving = Math.min(1.0F, limbSwingAmount * 1.3F);
        ModelPoses.walk(rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg, limbSwing, moving, 0.62F, 0.75F);
        // It rolls from side to side, pigeon-toed.
        body.zRot = Mth.sin(limbSwing * 0.62F) * 0.05F * moving;
        chest.yRot = Mth.sin(limbSwing * 0.62F) * 0.05F * moving;
        rightFrontPaw.yRot = -0.2F;
        leftFrontPaw.yRot = 0.2F;
        rightFrontPaw.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.62F + Mth.PI)) * 0.6F * moving;
        leftFrontPaw.xRot = Math.max(0.0F, Mth.sin(limbSwing * 0.62F)) * 0.6F * moving;
        neck.xRot += Mth.sin(limbSwing * 1.24F) * 0.05F * moving;
        chest.yScale = 1.0F + Mth.sin(age * 0.07F) * 0.008F;
        neck.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.35F;
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
        head.xRot += headPitch * Mth.DEG_TO_RAD * 0.7F;
        float up = bear.getUp(partialTick);
        float sat = bear.getSat(partialTick);
        if (up > 0.0F) {
            stand(up, age);
        }
        if (sat > 0.0F) {
            sit(sat, age, bear.getAction() == SpectacledBearEntity.Action.EATING);
        }
    }

    /** Swings everything in front of its hips up by {@code angle}. */
    private void rear(float angle) {
        for (ModelPart part : new ModelPart[] {body, rightFrontLeg, leftFrontLeg}) {
            ModelPoses.tilt(part, HIP_Y, HIP_Z, angle);
        }
    }

    /** Up on its hind legs with both paws on the trunk, shoving. */
    private void stand(float up, float age) {
        float shove = Mth.sin(age * 0.75F) * up;
        rear((-1.15F + shove * 0.1F) * up);
        neck.xRot += 0.55F * up;
        head.xRot += 0.45F * up;
        rightFrontLeg.xRot += (-0.75F - shove * 0.14F) * up;
        leftFrontLeg.xRot += (-0.75F - shove * 0.14F) * up;
        rightHindLeg.xRot += 0.08F * up;
        leftHindLeg.xRot += 0.08F * up;
    }

    /** Sat down on its rump with its hind legs stuck out, and its hands in front of its mouth if there's something in them. */
    private void sit(float down, float age, boolean eating) {
        rear(-0.92F * down);
        for (ModelPart part : new ModelPart[] {body, rightFrontLeg, leftFrontLeg}) {
            part.y += 3.6F * down;
        }
        neck.xRot += 0.5F * down;
        head.xRot += 0.4F * down;
        for (ModelPart leg : new ModelPart[] {rightHindLeg, leftHindLeg}) {
            float out = leg == leftHindLeg ? -1.0F : 1.0F;
            leg.y += 6.6F * down;
            leg.z -= 1.0F * down;
            leg.xRot = Mth.lerp(down, leg.xRot, -1.45F);
            leg.yRot = 0.42F * out * down;
        }
        float munch = eating ? 1.0F : 0.0F;
        rightFrontLeg.xRot += (0.35F - 1.0F * munch) * down;
        leftFrontLeg.xRot += (0.35F - 1.0F * munch) * down;
        rightFrontLeg.zRot -= 0.32F * munch * down;
        leftFrontLeg.zRot += 0.32F * munch * down;
        jaw.xRot = Math.max(0.0F, Mth.sin(age * 0.6F)) * 0.32F * munch * down;
        head.xRot += Mth.sin(age * 0.3F) * 0.05F * munch * down;
    }

    /** Hugging the trunk, one paw over the other. */
    private void climb(SpectacledBearEntity bear, float age) {
        rear(-1.42F);
        float reach = Mth.sin(age * 0.35F) * climbing(bear);
        neck.xRot += 0.3F;
        head.xRot += 0.2F;
        rightFrontLeg.xRot -= 0.1F + reach * 0.45F;
        leftFrontLeg.xRot -= 0.1F - reach * 0.45F;
        rightFrontLeg.zRot = -0.25F;
        leftFrontLeg.zRot = 0.25F;
        rightHindLeg.xRot = -0.95F + reach * 0.4F;
        leftHindLeg.xRot = -0.95F - reach * 0.4F;
        rightHindLeg.zRot = 0.3F;
        leftHindLeg.zRot = -0.3F;
        rightHindLeg.y -= 1.0F;
        leftHindLeg.y -= 1.0F;
    }

    private static float climbing(SpectacledBearEntity bear) {
        return Mth.clamp((float) Math.abs(bear.getY() - bear.yOld) * 10.0F, 0.0F, 1.0F);
    }

    /** Flat out, chin down, legs hanging either side. */
    private void sleep(float age) {
        float breath = Mth.sin(age * 0.05F);
        body.y += 6.4F;
        chest.yScale = 1.0F + breath * 0.02F;
        neck.xRot += 0.28F;
        head.xRot -= 0.1F;
        head.zRot = 0.18F;
        for (ModelPart leg : new ModelPart[] {rightFrontLeg, leftFrontLeg, rightHindLeg, leftHindLeg}) {
            float out = leg == leftFrontLeg || leg == leftHindLeg ? -1.0F : 1.0F;
            leg.y += 5.0F;
            leg.x -= 1.6F * out;
            leg.zRot = 0.75F * out;
        }
    }

    /** Moves {@code pose} to what it's holding between its paws. */
    void translateToPaws(PoseStack pose) {
        root.translateAndRotate(pose);
        rightFrontLeg.translateAndRotate(pose);
        pose.translate(3.4F / 16.0F, 9.4F / 16.0F, -2.6F / 16.0F);
    }
}
