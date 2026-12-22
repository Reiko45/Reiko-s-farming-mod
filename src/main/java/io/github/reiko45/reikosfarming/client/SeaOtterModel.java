package io.github.reiko45.reikosfarming.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikosfarming.ReikosFarming;
import io.github.reiko45.reikosfarming.kelpcoast.SeaOtterEntity;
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
 * A sea otter: a thick brown bolster of fur with a pale round face, a black nose and flippers for hind feet. Most of the time it's on its back:
 * paws up, rubbing its cheeks, hammering a shell on the stone on its chest, or asleep with its paw in another's and kelp round its middle.
 * Texture 128x128.
 */
public class SeaOtterModel extends HierarchicalModel<SeaOtterEntity> implements MouthItemLayer.Mouth<SeaOtterEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ReikosFarming.id("sea_otter"), "main");
    /** How big it's drawn: it's built finer than its size in the world, for the detail in its skin. */
    public static final float SCALE = 0.6F;

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart rightWhiskers;
    private final ModelPart leftWhiskers;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart hips;
    private final ModelPart rightFoot;
    private final ModelPart leftFoot;
    private final ModelPart tail;
    private final ModelPart kelp;
    private final ModelPart stone;

    public SeaOtterModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.rightWhiskers = head.getChild("right_whiskers");
        this.leftWhiskers = head.getChild("left_whiskers");
        this.rightArm = body.getChild("right_arm");
        this.leftArm = body.getChild("left_arm");
        this.hips = body.getChild("hips");
        this.rightFoot = hips.getChild("right_foot");
        this.leftFoot = hips.getChild("left_foot");
        this.tail = hips.getChild("tail");
        this.kelp = body.getChild("kelp");
        this.stone = body.getChild("stone");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parts = mesh.getRoot();
        PartDefinition body = parts.addOrReplaceChild("body", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-5.0F, -4.6F, -9.7F, 10.0F, 9.0F, 13.0F, new CubeDeformation(-0.2F, 0.0F, -0.3F))
                        .texOffs(46, 0).addBox(-5.5F, -3.5F, -8.2F, 11.0F, 7.0F, 11.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(0, 22).addBox(-4.0F, -5.5F, -8.0F, 8.0F, 2.0F, 14.0F, new CubeDeformation(-0.3F, -0.3F, 0.0F)),
                PartPose.offset(0.0F, 18.4F, 1.0F));
        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create()
                        .texOffs(0, 38).addBox(-4.5F, -3.95F, -4.8F, 9.0F, 8.0F, 6.0F, new CubeDeformation(-0.265F, -0.015F, -0.165F))
                        .texOffs(60, 38).addBox(-3.5F, -4.6F, -4.0F, 7.0F, 9.0F, 5.0F, new CubeDeformation(-0.23F, 0.07F, 0.07F)),
                PartPose.offset(0.0F, -0.6F, -8.4F));
        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(44, 22).addBox(-4.0F, -4.6F, -7.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F, -0.2F, 0.0F))
                        .texOffs(24, 52).addBox(-5.0F, -0.9F, -5.8F, 10.0F, 4.0F, 6.0F, new CubeDeformation(-0.1F, -0.1F, -0.2F))
                        .texOffs(56, 52).addBox(-4.5F, -3.9F, -4.6F, 9.0F, 4.0F, 5.0F, new CubeDeformation(0.0F, -0.3F, 0.0F))
                        .texOffs(0, 63).addBox(-3.0F, -5.6F, -5.6F, 6.0F, 2.0F, 6.0F, new CubeDeformation(0.0F, -0.4F, 0.0F))
                        .texOffs(64, 63).addBox(-3.0F, -0.4F, -9.1F, 6.0F, 3.0F, 3.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F))
                        .texOffs(118, 18).addBox(-1.5F, -1.15F, -9.4F, 3.0F, 2.0F, 2.0F, new CubeDeformation(0.0F, -0.05F, -0.2F)),
                PartPose.offset(0.0F, -2.0F, -3.6F));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                        .texOffs(82, 63).addBox(-2.5F, -0.2F, -2.4F, 5.0F, 2.0F, 4.0F, new CubeDeformation(-0.4F, -0.2F, 0.0F)),
                PartPose.offset(0.0F, 2.2F, -6.0F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "ear", CubeListBuilder.create().mirror(left)
                            .texOffs(114, 38).addBox(left ? -0.6F : -1.4F, -1.05F, -0.5F, 2.0F, 2.0F, 1.0F, new CubeDeformation(-0.3F, -0.15F, 0.0F)),
                    PartPose.offsetAndRotation(4.2F * out, -2.6F, -1.0F, 0.0F, -0.3F * out, 0.35F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            head.addOrReplaceChild(side + "whiskers", CubeListBuilder.create().mirror(left)
                            .texOffs(120, 38).addBox(left ? 0.0F : -3.0F, -1.4F, -0.39F, 3.0F, 1.0F, 1.0F, new CubeDeformation(0.0F, -0.39F, -0.39F))
                            .texOffs(114, 41).addBox(left ? -0.2F : -3.8F, -0.4F, -0.04F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.2F, -0.39F, -0.39F))
                            .texOffs(114, 43).addBox(left ? -0.4F : -3.6F, 0.6F, 0.31F, 4.0F, 1.0F, 1.0F, new CubeDeformation(-0.4F, -0.39F, -0.39F)),
                    PartPose.offsetAndRotation(2.6F * out, 0.9F, -8.2F, 0.1F, 0.35F * out, -0.05F * out));
        }
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            PartDefinition arm = body.addOrReplaceChild(side + "arm", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 22).addBox(-1.5F, -1.2F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F, -0.2F, 0.0F)),
                    PartPose.offset(3.6F * out, 2.2F, -6.4F));
            arm.addOrReplaceChild(side + "paw", CubeListBuilder.create().mirror(left)
                            .texOffs(116, 30).addBox(-1.5F, -0.6F, -1.6F, 3.0F, 3.0F, 3.0F, new CubeDeformation(-0.13F, -0.33F, -0.03F)),
                    PartPose.offset(0.0F, 3.4F, 0.0F));
        }
        PartDefinition hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
                        .texOffs(90, 0).addBox(-5.0F, -4.6F, -1.2F, 10.0F, 9.0F, 9.0F, new CubeDeformation(0.0F, -0.1F, -0.2F))
                        .texOffs(76, 22).addBox(-6.0F, -3.5F, -1.2F, 12.0F, 7.0F, 8.0F, new CubeDeformation(-0.4F, -0.3F, -0.4F))
                        .texOffs(0, 52).addBox(-4.0F, -3.5F, 6.5F, 8.0F, 7.0F, 4.0F, new CubeDeformation(-0.1F, 0.0F, -0.3F)),
                PartPose.offset(0.0F, 0.0F, 2.6F));
        for (boolean left : new boolean[] {false, true}) {
            String side = left ? "left_" : "right_";
            float out = left ? 1.0F : -1.0F;
            // Hind feet like flippers, webbed to the tips.
            hips.addOrReplaceChild(side + "foot", CubeListBuilder.create().mirror(left)
                            .texOffs(48, 63).addBox(-2.0F, -1.4F, -1.9F, 4.0F, 3.0F, 4.0F, new CubeDeformation(-0.3F, -0.2F, -0.3F))
                            .texOffs(24, 63).addBox(-2.5F, -0.5F, 1.2F, 5.0F, 1.0F, 7.0F, new CubeDeformation(-0.1F, 0.0F, 0.0F))
                            .texOffs(100, 18).addBox(left ? -2.6F : -3.4F, -0.5F, 5.0F, 6.0F, 1.0F, 3.0F, new CubeDeformation(-0.4F, -0.1F, 0.0F)),
                    PartPose.offsetAndRotation(3.2F * out, 2.0F, 7.2F, 0.1F, 0.18F * out, 0.0F));
        }
        hips.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(84, 52).addBox(-2.5F, -1.5F, -1.1F, 5.0F, 3.0F, 6.0F, new CubeDeformation(-0.2F, -0.3F, -0.3F))
                        .texOffs(106, 52).addBox(-2.0F, -1.0F, 4.0F, 4.0F, 2.0F, 5.0F, new CubeDeformation(-0.3F, -0.1F, -0.2F)),
                PartPose.offset(0.0F, 0.6F, 9.6F));
        // A couple of strands of kelp round its middle, so it doesn't drift off while it sleeps.
        PartDefinition kelp = body.addOrReplaceChild("kelp", CubeListBuilder.create()
                        .texOffs(30, 38).addBox(-6.0F, -5.7F, -3.6F, 12.0F, 11.0F, 3.0F, new CubeDeformation(-0.2F))
                        .texOffs(84, 38).addBox(-6.0F, -5.1F, 3.0F, 12.0F, 10.0F, 3.0F, new CubeDeformation(0.0F, 0.0F, -0.2F)),
                PartPose.offset(0.0F, 0.0F, 0.0F));
        kelp.addOrReplaceChild("strand", CubeListBuilder.create()
                        .texOffs(74, 18).addBox(-9.3F, -0.5F, -1.5F, 10.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(-5.4F, 1.0F, -2.0F, 0.25F, 0.5F, 0.35F));
        kelp.addOrReplaceChild("strand_end", CubeListBuilder.create()
                        .texOffs(46, 18).addBox(-0.7F, -0.5F, -1.5F, 11.0F, 1.0F, 3.0F, new CubeDeformation(-0.3F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(5.4F, 0.4F, 4.4F, -0.2F, 0.3F, -0.25F));
        // The stone on its chest that it cracks shells on.
        body.addOrReplaceChild("stone", CubeListBuilder.create()
                        .texOffs(100, 63).addBox(-2.0F, -0.9F, -2.0F, 4.0F, 2.0F, 4.0F, new CubeDeformation(0.0F, -0.1F, -0.3F)),
                PartPose.offsetAndRotation(0.0F, 5.2F, -3.6F, 0.0F, 0.3F, 0.0F));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(SeaOtterEntity otter, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        float partialTick = ageInTicks - otter.tickCount;
        float age = ageInTicks + otter.getId() * 17.0F;
        float over = (float) Mth.smoothstep(otter.onBack(partialTick));
        float going = Math.min(1.0F, limbSwingAmount * 1.6F);
        SeaOtterEntity.Action action = otter.getAction();
        // resetPose leaves scale and visibility alone.
        kelp.visible = otter.isWrapped();
        stone.visible = action == SeaOtterEntity.Action.CRACKING && over > 0.6F;
        float headScale = otter.isBaby() ? 1.3F : 1.0F;
        head.xScale = headScale;
        head.yScale = headScale;
        head.zScale = headScale;
        rightWhiskers.xRot += Mth.sin(age * 0.6F) * Math.max(0.0F, Mth.sin(age * 0.05F)) * 0.1F;
        leftWhiskers.xRot = rightWhiskers.xRot;
        if (over < 1.0F) {
            float belly = 1.0F - over;
            neck.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F * belly;
            head.yRot += netHeadYaw * Mth.DEG_TO_RAD * 0.4F * belly;
            head.xRot += headPitch * Mth.DEG_TO_RAD * 0.5F * belly;
            if (otter.isInWater()) {
                swim(age, going, headPitch * Mth.DEG_TO_RAD, belly);
            } else if (!otter.isPassenger()) {
                waddle(limbSwing * 1.4F, going);
            }
        }
        if (over > 0.0F) {
            lieBack(otter, over, age, partialTick);
        }
        if (otter.isPassenger()) {
            // A pup flat out on its mother's chest.
            rightArm.xRot -= 1.0F;
            leftArm.xRot -= 1.0F;
            head.xRot += 0.15F + Mth.sin(age * 0.04F) * 0.1F;
        }
    }

    /** It humps along under water, its feet going up and down together like a pair of flippers. */
    private void swim(float age, float going, float pitch, float much) {
        float beat = age * (0.18F + 0.3F * going);
        float swing = (0.06F + 0.22F * going) * much;
        body.xRot += pitch * much + Mth.sin(beat) * swing * 0.4F;
        hips.xRot += Mth.sin(beat - 0.8F) * swing;
        rightFoot.xRot += Mth.sin(beat - 1.6F) * swing * 2.2F;
        leftFoot.xRot += Mth.sin(beat - 1.6F) * swing * 2.2F;
        tail.xRot += Mth.sin(beat - 1.4F) * swing;
        // Forepaws tucked in on its chest.
        rightArm.xRot -= 1.15F * much;
        leftArm.xRot -= 1.15F * much;
        rightArm.zRot -= 0.3F * much;
        leftArm.zRot += 0.3F * much;
    }

    /** On land its hind feet are all in the way: it humps itself along. */
    private void waddle(float step, float going) {
        float hump = Mth.sin(step) * going;
        body.xRot += hump * 0.12F;
        hips.xRot -= hump * 0.22F;
        rightArm.xRot += Mth.cos(step) * 0.7F * going;
        leftArm.xRot -= Mth.cos(step) * 0.7F * going;
        rightFoot.xRot += 0.1F + Math.max(0.0F, hump) * 0.4F;
        leftFoot.xRot += 0.1F + Math.max(0.0F, -hump) * 0.4F;
        body.zRot += Mth.cos(step) * 0.07F * going;
    }

    /** On its back, bobbing: what its paws are up to is up to what it's doing. */
    private void lieBack(SeaOtterEntity otter, float over, float age, float partialTick) {
        float time = otter.actionTicks(partialTick);
        body.zRot += Mth.PI * over;
        body.xRot += (0.05F + Mth.sin(age * 0.07F) * 0.035F) * over;
        body.zRot += Mth.sin(age * 0.053F) * 0.05F * over;
        neck.xRot += 0.3F * over;
        rightFoot.xRot += (0.55F + Mth.sin(age * 0.08F) * 0.1F) * over;
        leftFoot.xRot += (0.55F + Mth.sin(age * 0.08F + 1.2F) * 0.1F) * over;
        tail.xRot += 0.12F * over;
        switch (otter.getAction()) {
            case GROOMING -> {
                // It scrubs its cheeks, then its chest, then its cheeks again.
                float up = 0.5F + 0.5F * Mth.clamp(Mth.sin(age * 0.045F) * 4.0F, -1.0F, 1.0F);
                float rub = Mth.sin(age * 0.85F);
                head.xRot += (0.65F + rub * 0.05F) * over;
                head.zRot += Mth.sin(age * 0.21F) * 0.14F * over;
                rightArm.xRot += (-0.2F - 0.95F * up + rub * 0.22F) * over;
                leftArm.xRot += (-0.2F - 0.95F * up - rub * 0.22F) * over;
                rightArm.zRot -= (0.4F - 0.25F * up) * over;
                leftArm.zRot += (0.4F - 0.25F * up) * over;
            }
            case CRACKING -> {
                // Both paws up, and down on the stone: bang.
                float blow = Math.max(0.0F, Mth.sin(time * 0.75F));
                head.xRot += (0.78F + blow * 0.06F) * over;
                rightArm.xRot += (0.42F - 0.75F * blow) * over;
                leftArm.xRot += (0.42F - 0.75F * blow) * over;
                rightArm.zRot -= 0.45F * over;
                leftArm.zRot += 0.45F * over;
            }
            case SLEEPING -> {
                head.xRot += (0.3F + Mth.sin(age * 0.04F) * 0.04F) * over;
                head.zRot += 0.12F * over;
                rightArm.xRot -= 0.5F * over;
                leftArm.xRot -= 0.5F * over;
                rightArm.zRot += 0.5F * over;
                leftArm.zRot -= 0.5F * over;
            }
            default -> {
                head.xRot += (0.55F + Mth.sin(age * 0.05F) * 0.06F) * over;
                rightArm.xRot -= (0.35F + Mth.sin(age * 0.11F) * 0.15F) * over;
                leftArm.xRot -= (0.35F + Mth.sin(age * 0.11F + 2.0F) * 0.15F) * over;
                rightArm.zRot += 0.4F * over;
                leftArm.zRot -= 0.4F * over;
            }
        }
        // Holding paws. With it on its back, the arm on the model's left is the one on its own right.
        if (otter.getPaw() == 1) {
            reach(leftArm, -1.45F * over);
        } else if (otter.getPaw() == 2) {
            reach(rightArm, 1.45F * over);
        }
    }

    private static void reach(ModelPart arm, float out) {
        arm.xRot = 0.0F;
        arm.yRot = 0.0F;
        arm.zRot = out;
    }

    @Override
    public void translateToMouth(SeaOtterEntity otter, PoseStack pose) {
        root.translateAndRotate(pose);
        body.translateAndRotate(pose);
        if (otter.getAction() == SeaOtterEntity.Action.CRACKING) {
            // Between its paws, going up and down with them.
            leftArm.translateAndRotate(pose);
            pose.translate(-3.4F / 16.0F, 5.2F / 16.0F, 0.0F);
        } else {
            neck.translateAndRotate(pose);
            head.translateAndRotate(pose);
            pose.translate(0.0F, 2.4F / 16.0F, -8.6F / 16.0F);
        }
    }
}
